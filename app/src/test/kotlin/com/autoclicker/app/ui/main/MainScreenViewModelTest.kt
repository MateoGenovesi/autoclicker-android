package com.autoclicker.app.ui.main

import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickStateHolder
import com.autoclicker.app.data.AutoClickTiming
import com.autoclicker.app.data.ClickMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {
  private val testDispatcher = UnconfinedTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
    AutoClickStateHolder.updateConfig { AutoClickConfig() }
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun setIntervalMs_clampsWithinAllowedBounds() = runTest {
    val viewModel = MainScreenViewModel()
    viewModel.setIntervalMs(10L)
    assertEquals(AutoClickConfig.MIN_INTERVAL_MS, AutoClickStateHolder.config.value.intervalMs)

    viewModel.setIntervalMs(99_999L)
    assertEquals(AutoClickConfig.MAX_INTERVAL_MS, AutoClickStateHolder.config.value.intervalMs)
  }

  @Test
  fun setMode_updatesConfigMode() = runTest {
    val viewModel = MainScreenViewModel()
    viewModel.setMode(ClickMode.MULTI_POINT)
    assertEquals(ClickMode.MULTI_POINT, AutoClickStateHolder.config.value.mode)
  }

  @Test
  fun computeNextDelayMs_respectsMinimumWhenJitterEnabled() {
    val config = AutoClickConfig(intervalMs = 50L, naturalVariation = true)
    val random = Random(42)
    repeat(50) {
      val delay = AutoClickTiming.computeNextDelayMs(config, random)
      assertTrue(delay >= AutoClickConfig.MIN_INTERVAL_MS)
    }
  }

  @Test
  fun formatDurationLabel_formatsMillisecondsAndSeconds() {
    assertEquals("300 ms", AutoClickTiming.formatDurationLabel(300L))
    assertEquals("1 s", AutoClickTiming.formatDurationLabel(1000L))
    assertEquals("1.5 s", AutoClickTiming.formatDurationLabel(1500L))
  }
}
