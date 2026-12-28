package com.autoclicker.app.service

import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.ClickMode

internal data class CounterDisplay(
  val visible: Boolean,
  val text: String,
  val isCountdown: Boolean,
)

internal object OverlayStateLogic {
  fun shouldReloadTargetsForMode(
    currentMode: ClickMode?,
    newMode: ClickMode,
    targetsEmpty: Boolean,
  ): Boolean = targetsEmpty || currentMode != newMode

  fun selectPositionsToRestore(
    mode: ClickMode,
    savedPositions: List<Pair<Int, Int>>,
  ): List<Pair<Int, Int>> = when (mode) {
    ClickMode.MULTI_POINT -> savedPositions.take(AutoClickConfig.MAX_TARGETS)
    ClickMode.SINGLE_POINT -> savedPositions.take(1)
  }

  fun resolveCounterDisplay(
    isCollapsed: Boolean,
    countdownSeconds: Int,
    clickCount: Long,
  ): CounterDisplay {
    val safeCountdown = countdownSeconds.coerceAtLeast(0)
    return if (safeCountdown > 0) {
      CounterDisplay(
        visible = true,
        text = "${safeCountdown}s",
        isCountdown = true,
      )
    } else if (!isCollapsed) {
      CounterDisplay(
        visible = true,
        text = clickCount.toString(),
        isCountdown = false,
      )
    } else {
      CounterDisplay(
        visible = false,
        text = clickCount.toString(),
        isCountdown = false,
      )
    }
  }
}
