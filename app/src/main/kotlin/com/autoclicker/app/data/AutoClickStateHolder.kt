package com.autoclicker.app.data

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import com.autoclicker.app.service.AutoClickAccessibilityService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

sealed interface ServiceCommand {
  data object ShowOverlay : ServiceCommand
  data object HideOverlay : ServiceCommand
  data object StartClicking : ServiceCommand
  data object StopClicking : ServiceCommand
  data object AddTarget : ServiceCommand
  data object RemoveLastTarget : ServiceCommand
  data object DisableService : ServiceCommand
}

object AutoClickStateHolder {
  private val _isServiceEnabled = MutableStateFlow(false)
  val isServiceEnabled: StateFlow<Boolean> = _isServiceEnabled.asStateFlow()

  private val _isOverlayVisible = MutableStateFlow(false)
  val isOverlayVisible: StateFlow<Boolean> = _isOverlayVisible.asStateFlow()

  private val _isClicking = MutableStateFlow(false)
  val isClicking: StateFlow<Boolean> = _isClicking.asStateFlow()

  private val _countdownSeconds = MutableStateFlow(0)
  val countdownSeconds: StateFlow<Int> = _countdownSeconds.asStateFlow()

  private val _completedClicks = MutableStateFlow(0L)
  val completedClicks: StateFlow<Long> = _completedClicks.asStateFlow()

  private val _targetCount = MutableStateFlow(1)
  val targetCount: StateFlow<Int> = _targetCount.asStateFlow()

  private val _config = MutableStateFlow(AutoClickConfig())
  val config: StateFlow<AutoClickConfig> = _config.asStateFlow()

  private val _commands = MutableSharedFlow<ServiceCommand>(extraBufferCapacity = 16)
  val commands: SharedFlow<ServiceCommand> = _commands.asSharedFlow()

  fun setServiceEnabled(enabled: Boolean) {
    _isServiceEnabled.value = enabled
    if (!enabled) {
      _isClicking.value = false
      _countdownSeconds.value = 0
      _isOverlayVisible.value = false
    }
  }

  fun setOverlayVisible(visible: Boolean) {
    _isOverlayVisible.value = visible
    if (!visible) {
      _isClicking.value = false
      _countdownSeconds.value = 0
    }
  }

  fun setClicking(clicking: Boolean) {
    _isClicking.value = clicking
    if (!clicking) {
      _countdownSeconds.value = 0
    }
  }

  fun setCountdownSeconds(seconds: Int) {
    _countdownSeconds.value = seconds.coerceAtLeast(0)
  }

  fun resetClickCount() {
    _completedClicks.value = 0L
  }

  fun incrementClickCount(): Long {
    var updated = 0L
    _completedClicks.update { current ->
      updated = current + 1L
      updated
    }
    return updated
  }

  fun setTargetCount(count: Int) {
    _targetCount.value = count.coerceIn(1, AutoClickConfig.MAX_TARGETS)
  }

  private var configPersistenceListener: ((AutoClickConfig) -> Unit)? = null
  private var initializedFromStorage = false

  fun initPersistence(context: Context) {
    if (!initializedFromStorage) {
      _config.value = ConfigStorage.load(context)
      initializedFromStorage = true
    }
    val appContext = context.applicationContext
    configPersistenceListener = { updated -> ConfigStorage.save(appContext, updated) }
  }

  fun updateConfig(transform: (AutoClickConfig) -> AutoClickConfig) {
    var updated = _config.value
    _config.update { current ->
      updated = transform(current)
      updated
    }
    configPersistenceListener?.invoke(updated)
  }

  fun sendCommand(command: ServiceCommand) {
    _commands.tryEmit(command)
  }

  fun isAccessibilityEnabledInSettings(context: Context): Boolean {
    if (_isServiceEnabled.value) return true
    val expectedComponent = ComponentName(context, AutoClickAccessibilityService::class.java)
    val enabledServices = Settings.Secure.getString(
      context.contentResolver,
      Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ) ?: return false

    val splitter = TextUtils.SimpleStringSplitter(':')
    splitter.setString(enabledServices)
    while (splitter.hasNext()) {
      val componentName = ComponentName.unflattenFromString(splitter.next())
      if (componentName == expectedComponent) {
        return true
      }
    }
    return false
  }
}
