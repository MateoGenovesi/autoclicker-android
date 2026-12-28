package com.autoclicker.app.ui.main

import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickStateHolder
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.data.ServiceCommand
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AutoClickerUiState(
  val isAccessibilityEnabled: Boolean = false,
  val isBatteryOptimizationIgnored: Boolean = false,
  val isOverlayVisible: Boolean = false,
  val isClicking: Boolean = false,
  val countdownSeconds: Int = 0,
  val completedClicks: Long = 0L,
  val targetCount: Int = 1,
  val config: AutoClickConfig = AutoClickConfig(),
)

private data class SystemPermissionStatus(
  val accessibilitySettingsFallback: Boolean = false,
  val batteryOptimizationIgnored: Boolean = false,
)

class MainScreenViewModel : ViewModel() {
  private val systemStatus = MutableStateFlow(SystemPermissionStatus())

  private val baseServiceFlow = combine(
    AutoClickStateHolder.isServiceEnabled,
    AutoClickStateHolder.isOverlayVisible,
    AutoClickStateHolder.isClicking,
    AutoClickStateHolder.completedClicks,
    AutoClickStateHolder.targetCount,
  ) { serviceEnabled, overlayVisible, clicking, clicks, targets ->
    AutoClickerUiState(
      isAccessibilityEnabled = serviceEnabled,
      isOverlayVisible = overlayVisible,
      isClicking = clicking,
      completedClicks = clicks,
      targetCount = targets,
    )
  }

  val uiState: StateFlow<AutoClickerUiState> = combine(
    baseServiceFlow,
    AutoClickStateHolder.countdownSeconds,
    AutoClickStateHolder.config,
    systemStatus,
  ) { base, countdownSeconds, config, permissions ->
    base.copy(
      isAccessibilityEnabled = base.isAccessibilityEnabled || permissions.accessibilitySettingsFallback,
      isBatteryOptimizationIgnored = permissions.batteryOptimizationIgnored,
      countdownSeconds = countdownSeconds,
      config = config,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = AutoClickerUiState(),
  )

  fun refreshSystemPermissions(context: Context) {
    val accessibilityOn = AutoClickStateHolder.isAccessibilityEnabledInSettings(context)
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryIgnored = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    systemStatus.value = SystemPermissionStatus(
      accessibilitySettingsFallback = accessibilityOn,
      batteryOptimizationIgnored = batteryIgnored,
    )
  }

  fun setMode(mode: ClickMode) {
    AutoClickStateHolder.updateConfig { it.copy(mode = mode) }
  }

  fun setIntervalMs(intervalMs: Long) {
    val clamped = intervalMs.coerceIn(
      AutoClickConfig.MIN_INTERVAL_MS,
      AutoClickConfig.MAX_INTERVAL_MS,
    )
    AutoClickStateHolder.updateConfig { it.copy(intervalMs = clamped) }
  }

  fun setPressDurationMs(durationMs: Long) {
    val clamped = durationMs.coerceIn(
      AutoClickConfig.MIN_PRESS_DURATION_MS,
      AutoClickConfig.MAX_PRESS_DURATION_MS,
    )
    AutoClickStateHolder.updateConfig { it.copy(pressDurationMs = clamped) }
  }

  fun setRepeatCount(repeatCount: Int) {
    AutoClickStateHolder.updateConfig { it.copy(repeatCount = repeatCount.coerceAtLeast(0)) }
  }

  fun setNaturalVariation(enabled: Boolean) {
    AutoClickStateHolder.updateConfig { it.copy(naturalVariation = enabled) }
  }

  fun setReticleSizeDp(sizeDp: Int) {
    val clamped = sizeDp.coerceIn(
      AutoClickConfig.MIN_RETICLE_SIZE_DP,
      AutoClickConfig.MAX_RETICLE_SIZE_DP,
    )
    AutoClickStateHolder.updateConfig { it.copy(reticleSizeDp = clamped) }
  }

  fun setReticleOpacityPercent(opacityPercent: Int) {
    val clamped = opacityPercent.coerceIn(
      AutoClickConfig.MIN_RETICLE_OPACITY_PERCENT,
      AutoClickConfig.MAX_RETICLE_OPACITY_PERCENT,
    )
    AutoClickStateHolder.updateConfig { it.copy(reticleOpacityPercent = clamped) }
  }

  fun setStartDelaySeconds(delaySeconds: Int) {
    val clamped = delaySeconds.coerceIn(
      AutoClickConfig.MIN_START_DELAY_SECONDS,
      AutoClickConfig.MAX_START_DELAY_SECONDS,
    )
    AutoClickStateHolder.updateConfig { it.copy(startDelaySeconds = clamped) }
  }

  fun toggleOverlay() {
    if (uiState.value.isOverlayVisible) {
      AutoClickStateHolder.sendCommand(ServiceCommand.HideOverlay)
    } else {
      AutoClickStateHolder.sendCommand(ServiceCommand.ShowOverlay)
    }
  }

  fun stopClicking() {
    AutoClickStateHolder.sendCommand(ServiceCommand.StopClicking)
  }

  fun disableService() {
    AutoClickStateHolder.sendCommand(ServiceCommand.DisableService)
  }
}
