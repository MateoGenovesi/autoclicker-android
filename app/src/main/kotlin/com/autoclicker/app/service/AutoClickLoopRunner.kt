package com.autoclicker.app.service

import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickTiming
import com.autoclicker.app.data.ClickMode
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

internal class AutoClickLoopRunner(
  private val getConfig: () -> AutoClickConfig,
  private val getTargetCoordinates: () -> List<Pair<Float, Float>>,
  private val getScreenSize: () -> Pair<Int, Int>,
  private val isLayoutDirty: () -> Boolean,
  private val clearLayoutDirty: () -> Unit,
  private val onCountdown: (Int) -> Unit,
  private val onClickCount: (Long) -> Unit,
  private val onPulseTarget: (Int) -> Unit,
  private val dispatchTap: suspend (x: Float, y: Float, durationMs: Long) -> Boolean,
  private val incrementClickCount: () -> Long,
  private val delayMs: suspend (Long) -> Unit = { delay(it) },
  private val random: Random = Random.Default,
) {
  suspend fun run() {
    val initialDelaySeconds = getConfig().startDelaySeconds
    if (initialDelaySeconds > 0) {
      for (remaining in initialDelaySeconds downTo 1) {
        if (!currentCoroutineContext().isActive) return
        onCountdown(remaining)
        delayMs(1_000L)
      }
      onCountdown(0)
      onClickCount(0L)
    } else {
      onCountdown(0)
      // Pequeña pausa para asegurar que WindowManager aplique FLAG_NOT_TOUCHABLE en los objetivos
      delayMs(INITIAL_TOUCHABLE_SETTLE_DELAY_MS)
    }

    var cachedCoordinates: List<Pair<Float, Float>> = emptyList()
    var cachedScreenSize: Pair<Int, Int> = 0 to 0
    var targetIndex = 0

    while (currentCoroutineContext().isActive) {
      val config = getConfig()

      // Cache coordinates and screen size while clicking; only re-read after layout changes.
      if (isLayoutDirty() || cachedCoordinates.isEmpty() || cachedScreenSize.first == 0) {
        cachedCoordinates = getTargetCoordinates()
        cachedScreenSize = getScreenSize()
        clearLayoutDirty()
      }
      if (cachedCoordinates.isEmpty()) break

      val currentIndex = when (config.mode) {
        ClickMode.SINGLE_POINT -> 0
        ClickMode.MULTI_POINT -> targetIndex % cachedCoordinates.size
      }
      val point = cachedCoordinates[currentIndex]
      targetIndex++

      val (rawTapX, rawTapY) = AutoClickTiming.computeTapCoordinates(
        xPx = point.first,
        yPx = point.second,
        config = config,
        random = random,
      )
      val (screenW, screenH) = cachedScreenSize
      val tapX = rawTapX.coerceIn(1f, (screenW - 1).coerceAtLeast(1).toFloat())
      val tapY = rawTapY.coerceIn(1f, (screenH - 1).coerceAtLeast(1).toFloat())
      val pressDuration = AutoClickTiming.computePressDurationMs(config, random)

      // Skip continuous pulse animation on fast intervals to save GPU/battery.
      if (config.intervalMs >= PULSE_MIN_INTERVAL_MS) {
        onPulseTarget(currentIndex)
      }
      dispatchTap(tapX, tapY, pressDuration)

      val total = incrementClickCount()
      onClickCount(total)

      if (config.repeatCount > 0 && total >= config.repeatCount) {
        break
      }

      val nextDelay = AutoClickTiming.computeNextDelayMs(config, random)
      delayMs(nextDelay)
    }
  }

  companion object {
    const val PULSE_MIN_INTERVAL_MS = 180L
    const val INITIAL_TOUCHABLE_SETTLE_DELAY_MS = 65L
  }
}
