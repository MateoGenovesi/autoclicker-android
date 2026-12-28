package com.autoclicker.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickStateHolder
import com.autoclicker.app.data.AutoClickTiming
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.data.ServiceCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AutoClickAccessibilityService : AccessibilityService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var overlayController: OverlayController? = null
  private var clickingJob: Job? = null

  override fun onServiceConnected() {
    super.onServiceConnected()
    overlayController = OverlayController(this)
    AutoClickStateHolder.setServiceEnabled(true)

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
          ServiceCommand.AddTarget -> overlayController?.addTarget()
          ServiceCommand.RemoveLastTarget -> overlayController?.removeLastTarget()
        }
      }
    }

    serviceScope.launch {
      AutoClickStateHolder.config
        .map { it.mode }
        .distinctUntilChanged()
        .collectLatest { mode ->
          overlayController?.syncMode(mode)
        }
    }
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

  private fun cleanup() {
    stopClickingLoop()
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

    clickingJob = serviceScope.launch {
      // Pequeña pausa para asegurar que WindowManager aplique FLAG_NOT_TOUCHABLE en los objetivos
      delay(65L)

      var targetIndex = 0
      while (isActive) {
        val config = AutoClickStateHolder.config.value
        val coordinates = controller.getTargetScreenCoordinates()
        if (coordinates.isEmpty()) break

        val currentIndex = when (config.mode) {
          ClickMode.SINGLE_POINT -> 0
          ClickMode.MULTI_POINT -> targetIndex % coordinates.size
        }
        val point = coordinates[currentIndex]
        targetIndex++

        val (rawTapX, rawTapY) = AutoClickTiming.computeTapCoordinates(
          xPx = point.first,
          yPx = point.second,
          config = config,
        )
        val (screenW, screenH) = controller.getRealScreenSize()
        val tapX = rawTapX.coerceIn(1f, (screenW - 1).coerceAtLeast(1).toFloat())
        val tapY = rawTapY.coerceIn(1f, (screenH - 1).coerceAtLeast(1).toFloat())
        val pressDuration = AutoClickTiming.computePressDurationMs(config)

        controller.pulseTarget(currentIndex)
        dispatchTap(tapX, tapY, pressDuration)

        val total = AutoClickStateHolder.incrementClickCount()
        controller.updateClickCount(total)

        if (config.repeatCount > 0 && total >= config.repeatCount) {
          break
        }

        val nextDelay = AutoClickTiming.computeNextDelayMs(config)
        delay(nextDelay)
      }

      stopClickingLoop()
    }
  }

  private fun stopClickingLoop() {
    clickingJob?.cancel()
    clickingJob = null
    AutoClickStateHolder.setClicking(false)
    overlayController?.setClickingMode(false)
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
