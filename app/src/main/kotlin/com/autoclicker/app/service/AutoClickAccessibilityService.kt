package com.autoclicker.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickStateHolder
import com.autoclicker.app.data.ServiceCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AutoClickAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var overlayController: OverlayController? = null
  private var clickingJob: Job? = null
  private var screenOffReceiverRegistered = false
  @Volatile private var layoutDirty = true

  private val screenOffReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
      if (intent?.action == Intent.ACTION_SCREEN_OFF) {
        stopClickingLoop()
      }
    }
  }

  override fun onServiceConnected() {
    super.onServiceConnected()
    AutoClickStateHolder.initPersistence(this)
    overlayController = OverlayController(this)
    AutoClickStateHolder.setServiceEnabled(true)
    registerScreenOffReceiver()

    serviceScope.launch {
      AutoClickStateHolder.commands.collect { command ->
        when (command) {
          ServiceCommand.ShowOverlay -> overlayController?.show()
          ServiceCommand.HideOverlay -> {
            stopClickingLoop()
            overlayController?.hide()
          }
          ServiceCommand.StartClicking -> startClickingLoop()
          ServiceCommand.StopClicking -> stopClickingLoop()
          ServiceCommand.AddTarget -> {
            overlayController?.addTarget()
            layoutDirty = true
          }
          ServiceCommand.RemoveLastTarget -> {
            overlayController?.removeLastTarget()
            layoutDirty = true
          }
          ServiceCommand.DisableService -> {
            cleanup()
            disableSelf()
          }
        }
      }
    }

    serviceScope.launch {
      AutoClickStateHolder.config
        .map { it.mode }
        .distinctUntilChanged()
        .collectLatest { mode ->
          overlayController?.syncMode(mode)
          layoutDirty = true
        }
    }

    serviceScope.launch {
      AutoClickStateHolder.config
        .map { it.reticleSizeDp to it.reticleOpacityPercent }
        .distinctUntilChanged()
        .collectLatest { (sizeDp, opacityPercent) ->
          overlayController?.applyReticleAppearance(sizeDp, opacityPercent)
          layoutDirty = true
        }
    }
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    layoutDirty = true
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // No necesitamos inspeccionar contenido de pantalla para preservar privacidad y batería.
  }

  override fun onInterrupt() {
    stopClickingLoop()
  }

  override fun onUnbind(intent: Intent?): Boolean {
    cleanup()
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    cleanup()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun registerScreenOffReceiver() {
    if (screenOffReceiverRegistered) return
    val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
    registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
    screenOffReceiverRegistered = true
  }

  private fun unregisterScreenOffReceiver() {
    if (!screenOffReceiverRegistered) return
    runCatching { unregisterReceiver(screenOffReceiver) }
    screenOffReceiverRegistered = false
  }

  private fun cleanup() {
    stopClickingLoop()
    unregisterScreenOffReceiver()
    overlayController?.hide()
    overlayController = null
    AutoClickStateHolder.setServiceEnabled(false)
  }

  private fun startClickingLoop() {
    val controller = overlayController ?: return
    if (clickingJob?.isActive == true) return

    controller.show()
    controller.setClickingMode(true)
    AutoClickStateHolder.resetClickCount()
    controller.updateClickCount(0L)
    AutoClickStateHolder.setClicking(true)
    layoutDirty = true

    clickingJob = serviceScope.launch {
      val runner = AutoClickLoopRunner(
        getConfig = { AutoClickStateHolder.config.value },
        getTargetCoordinates = controller::getTargetScreenCoordinates,
        getScreenSize = controller::getRealScreenSize,
        isLayoutDirty = { layoutDirty },
        clearLayoutDirty = { layoutDirty = false },
        onCountdown = { remaining ->
          AutoClickStateHolder.setCountdownSeconds(remaining)
          if (remaining > 0) {
            controller.updateCountdown(remaining)
          }
        },
        onClickCount = controller::updateClickCount,
        onPulseTarget = controller::pulseTarget,
        dispatchTap = ::dispatchTap,
        incrementClickCount = AutoClickStateHolder::incrementClickCount,
      )
      runner.run()
      stopClickingLoop()
    }
  }

  private fun stopClickingLoop() {
    clickingJob?.cancel()
    clickingJob = null
    AutoClickStateHolder.setClicking(false)
    overlayController?.setClickingMode(false)
    overlayController?.updateClickCount(AutoClickStateHolder.completedClicks.value)
  }

  private suspend fun dispatchTap(
    x: Float,
    y: Float,
    durationMs: Long,
  ): Boolean = suspendCancellableCoroutine { continuation ->
    val path = Path().apply {
      moveTo(x, y)
    }
    val stroke = GestureDescription.StrokeDescription(
      path,
      0L,
      durationMs.coerceIn(AutoClickConfig.MIN_PRESS_DURATION_MS, 500L),
    )
    val gesture = GestureDescription.Builder()
      .addStroke(stroke)
      .build()

    val dispatched = dispatchGesture(
      gesture,
      object : GestureResultCallback() {
        override fun onCompleted(gestureDescription: GestureDescription?) {
          if (continuation.isActive) continuation.resume(true)
        }

        override fun onCancelled(gestureDescription: GestureDescription?) {
          if (continuation.isActive) continuation.resume(false)
        }
      },
      null,
    )

    if (!dispatched && continuation.isActive) {
      continuation.resume(false)
    }
  }
}
