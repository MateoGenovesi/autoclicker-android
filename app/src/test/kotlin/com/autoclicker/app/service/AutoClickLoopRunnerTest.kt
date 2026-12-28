package com.autoclicker.app.service

import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.ClickMode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoClickLoopRunnerTest {

  @Test
  fun run_singlePointRepeatsAndStopsAtRepeatCount() = runTest {
    val taps = mutableListOf<Triple<Float, Float, Long>>()
    val counts = mutableListOf<Long>()
    val countdowns = mutableListOf<Int>()
    val pulses = mutableListOf<Int>()
    val delays = mutableListOf<Long>()
    var totalClicks = 0L

    val runner = AutoClickLoopRunner(
      getConfig = {
        AutoClickConfig(
          mode = ClickMode.SINGLE_POINT,
          intervalMs = 250L,
          pressDurationMs = 45L,
          repeatCount = 3,
          startDelaySeconds = 0,
        )
      },
      getTargetCoordinates = { listOf(120f to 340f, 500f to 600f) },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { true },
      clearLayoutDirty = {},
      onCountdown = { countdowns.add(it) },
      onClickCount = { counts.add(it) },
      onPulseTarget = { pulses.add(it) },
      dispatchTap = { x, y, d ->
        taps.add(Triple(x, y, d))
        true
      },
      incrementClickCount = { ++totalClicks },
      delayMs = { delays.add(it) },
    )

    runner.run()

    assertEquals(listOf(0), countdowns)
    assertEquals(3, taps.size)
    assertTrue(taps.all { it == Triple(120f, 340f, 45L) })
    assertEquals(listOf(1L, 2L, 3L), counts)
    assertEquals(listOf(0, 0, 0), pulses)
    assertEquals(listOf(AutoClickLoopRunner.INITIAL_TOUCHABLE_SETTLE_DELAY_MS, 250L, 250L), delays)
  }

  @Test
  fun run_multiPointCyclesThroughTargetsInOrder() = runTest {
    val taps = mutableListOf<Pair<Float, Float>>()
    val pulses = mutableListOf<Int>()
    var totalClicks = 0L

    val runner = AutoClickLoopRunner(
      getConfig = {
        AutoClickConfig(
          mode = ClickMode.MULTI_POINT,
          intervalMs = 200L,
          repeatCount = 5,
        )
      },
      getTargetCoordinates = { listOf(100f to 100f, 200f to 200f, 300f to 300f) },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { false },
      clearLayoutDirty = {},
      onCountdown = {},
      onClickCount = {},
      onPulseTarget = { pulses.add(it) },
      dispatchTap = { x, y, _ ->
        taps.add(x to y)
        true
      },
      incrementClickCount = { ++totalClicks },
      delayMs = {},
    )

    runner.run()

    assertEquals(
      listOf(
        100f to 100f,
        200f to 200f,
        300f to 300f,
        100f to 100f,
        200f to 200f,
      ),
      taps,
    )
    assertEquals(listOf(0, 1, 2, 0, 1), pulses)
  }

  @Test
  fun run_emitsStartDelayCountdownBeforeClicking() = runTest {
    val events = mutableListOf<String>()
    var totalClicks = 0L

    val runner = AutoClickLoopRunner(
      getConfig = {
        AutoClickConfig(
          mode = ClickMode.SINGLE_POINT,
          intervalMs = 300L,
          repeatCount = 1,
          startDelaySeconds = 3,
        )
      },
      getTargetCoordinates = { listOf(50f to 60f) },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { true },
      clearLayoutDirty = {},
      onCountdown = { events.add("countdown:$it") },
      onClickCount = { events.add("count:$it") },
      onPulseTarget = {},
      dispatchTap = { _, _, _ ->
        events.add("tap")
        true
      },
      incrementClickCount = { ++totalClicks },
      delayMs = { events.add("delay:$it") },
    )

    runner.run()

    assertEquals(
      listOf(
        "countdown:3",
        "delay:1000",
        "countdown:2",
        "delay:1000",
        "countdown:1",
        "delay:1000",
        "countdown:0",
        "count:0",
        "tap",
        "count:1",
      ),
      events,
    )
  }

  @Test
  fun run_skipsPulseOnFastIntervals() = runTest {
    val pulses = mutableListOf<Int>()
    var totalClicks = 0L

    val runner = AutoClickLoopRunner(
      getConfig = {
        AutoClickConfig(
          intervalMs = AutoClickLoopRunner.PULSE_MIN_INTERVAL_MS - 10L,
          repeatCount = 2,
        )
      },
      getTargetCoordinates = { listOf(100f to 100f) },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { true },
      clearLayoutDirty = {},
      onCountdown = {},
      onClickCount = {},
      onPulseTarget = { pulses.add(it) },
      dispatchTap = { _, _, _ -> true },
      incrementClickCount = { ++totalClicks },
      delayMs = {},
    )

    runner.run()

    assertTrue(pulses.isEmpty())
  }

  @Test
  fun run_cachesCoordinatesUntilLayoutMarkedDirty() = runTest {
    var readCount = 0
    var dirty = true
    var totalClicks = 0L
    val taps = mutableListOf<Pair<Float, Float>>()

    val runner = AutoClickLoopRunner(
      getConfig = {
        AutoClickConfig(intervalMs = 200L, repeatCount = 3)
      },
      getTargetCoordinates = {
        readCount++
        if (readCount == 1) listOf(100f to 100f) else listOf(400f to 500f)
      },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { dirty },
      clearLayoutDirty = { dirty = false },
      onCountdown = {},
      onClickCount = {},
      onPulseTarget = {},
      dispatchTap = { x, y, _ ->
        taps.add(x to y)
        if (taps.size == 2) dirty = true
        true
      },
      incrementClickCount = { ++totalClicks },
      delayMs = {},
    )

    runner.run()

    assertEquals(2, readCount)
    assertEquals(listOf(100f to 100f, 100f to 100f, 400f to 500f), taps)
  }

  @Test
  fun run_clampsCoordinatesInsideScreenBoundsAndStopsWhenNoTargets() = runTest {
    val taps = mutableListOf<Pair<Float, Float>>()
    var totalClicks = 0L

    val clampingRunner = AutoClickLoopRunner(
      getConfig = { AutoClickConfig(repeatCount = 1) },
      getTargetCoordinates = { listOf(-50f to 9999f) },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { true },
      clearLayoutDirty = {},
      onCountdown = {},
      onClickCount = {},
      onPulseTarget = {},
      dispatchTap = { x, y, _ ->
        taps.add(x to y)
        true
      },
      incrementClickCount = { ++totalClicks },
      delayMs = {},
    )
    clampingRunner.run()
    assertEquals(listOf(1f to 2399f), taps)

    var emptyTaps = 0
    val emptyRunner = AutoClickLoopRunner(
      getConfig = { AutoClickConfig(repeatCount = 5) },
      getTargetCoordinates = { emptyList() },
      getScreenSize = { 1080 to 2400 },
      isLayoutDirty = { true },
      clearLayoutDirty = {},
      onCountdown = {},
      onClickCount = {},
      onPulseTarget = {},
      dispatchTap = { _, _, _ ->
        emptyTaps++
        true
      },
      incrementClickCount = { ++totalClicks },
      delayMs = {},
    )
    emptyRunner.run()
    assertEquals(0, emptyTaps)
  }
}
