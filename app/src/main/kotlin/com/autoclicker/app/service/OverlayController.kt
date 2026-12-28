package com.autoclicker.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickStateHolder
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.data.ServiceCommand
import kotlin.math.abs

class OverlayController(
  private val context: Context,
) {
  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val density = context.resources.displayMetrics.density

  private data class TargetEntry(
    val view: TargetReticleView,
    val params: WindowManager.LayoutParams,
  )

  private val targets = mutableListOf<TargetEntry>()
  private var controlBarView: View? = null
  private var controlBarParams: WindowManager.LayoutParams? = null

  private var playPauseButton: OverlayIconButton? = null
  private var addTargetButton: OverlayIconButton? = null
  private var removeTargetButton: OverlayIconButton? = null
  private var counterTextView: TextView? = null

  private var isClicking = false
  private var isVisible = false

  fun show() {
    if (isVisible) return
    isVisible = true
    ensureControlBar()
    if (targets.isEmpty()) {
      addTargetInternal()
    } else {
      targets.forEach { entry ->
        if (entry.view.parent == null) {
          windowManager.addView(entry.view, entry.params)
        }
      }
    }
    updateTargetControlsVisibility()
    AutoClickStateHolder.setOverlayVisible(true)
    AutoClickStateHolder.setTargetCount(targets.size)
  }

  fun hide() {
    if (!isVisible) return
    isVisible = false
    setClickingMode(false)

    targets.forEach { entry ->
      if (entry.view.parent != null) {
        runCatching { windowManager.removeView(entry.view) }
      }
    }
    targets.clear()

    controlBarView?.let { bar ->
      if (bar.parent != null) {
        runCatching { windowManager.removeView(bar) }
      }
    }
    controlBarView = null
    controlBarParams = null
    playPauseButton = null
    addTargetButton = null
    removeTargetButton = null
    counterTextView = null

    AutoClickStateHolder.setOverlayVisible(false)
    AutoClickStateHolder.setTargetCount(1)
  }

  fun addTarget() {
    if (!isVisible || isClicking) return
    if (targets.size >= AutoClickConfig.MAX_TARGETS) return
    addTargetInternal()
    AutoClickStateHolder.setTargetCount(targets.size)
    updateTargetControlsVisibility()
  }

  fun removeLastTarget() {
    if (!isVisible || isClicking) return
    if (targets.size <= 1) return
    val removed = targets.removeAt(targets.lastIndex)
    if (removed.view.parent != null) {
      runCatching { windowManager.removeView(removed.view) }
    }
    AutoClickStateHolder.setTargetCount(targets.size)
    updateTargetControlsVisibility()
  }

  fun syncMode(mode: ClickMode) {
    if (!isVisible) return
    if (mode == ClickMode.SINGLE_POINT && targets.size > 1) {
      while (targets.size > 1) {
        val removed = targets.removeAt(targets.lastIndex)
        if (removed.view.parent != null) {
          runCatching { windowManager.removeView(removed.view) }
        }
      }
      AutoClickStateHolder.setTargetCount(1)
    }
    updateTargetControlsVisibility()
  }

  fun setClickingMode(clicking: Boolean) {
    isClicking = clicking
    playPauseButton?.kind = if (clicking) IconKind.PAUSE else IconKind.PLAY
    playPauseButton?.accentColor = if (clicking) Color.rgb(255, 82, 108) else Color.rgb(0, 210, 255)
    addTargetButton?.isEnabled = !clicking
    addTargetButton?.alpha = if (clicking) 0.35f else 1f
    removeTargetButton?.isEnabled = !clicking && targets.size > 1
    removeTargetButton?.alpha = if (clicking || targets.size <= 1) 0.35f else 1f

    // Crucial: while clicking, targets must be FLAG_NOT_TOUCHABLE so dispatchGesture
    // taps pass directly through to the app underneath.
    targets.forEach { entry ->
      entry.view.isRunningMode = clicking
      entry.params.flags = if (clicking) {
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      } else {
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
      }
      if (entry.view.parent != null) {
        runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
      }
    }
  }

  fun updateClickCount(count: Long) {
    counterTextView?.text = count.toString()
  }

  fun getTargetScreenCoordinates(): List<Pair<Float, Float>> {
    return targets.map { it.view.centerOnScreen() }
  }

  private fun updateTargetControlsVisibility() {
    val isMulti = AutoClickStateHolder.config.value.mode == ClickMode.MULTI_POINT
    val visibility = if (isMulti) View.VISIBLE else View.GONE
    addTargetButton?.visibility = visibility
    removeTargetButton?.visibility = visibility
    removeTargetButton?.isEnabled = !isClicking && targets.size > 1
    removeTargetButton?.alpha = if (isClicking || targets.size <= 1) 0.35f else 1f
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun addTargetInternal() {
    val (screenW, screenH) = getRealScreenSize()
    val index = targets.size + 1
    val offsetStep = (targets.size * 38 * density).toInt()
    val initialX = (screenW / 2 - (29 * density).toInt() + (offsetStep % (120 * density).toInt()))
      .coerceIn(0, (screenW - (58 * density).toInt()).coerceAtLeast(0))
    val initialY = (screenH / 2 - (29 * density).toInt() + offsetStep)
      .coerceIn((80 * density).toInt(), (screenH - (140 * density).toInt()).coerceAtLeast((80 * density).toInt()))

    val params = createOverlayParams(
      x = initialX,
      y = initialY,
      touchable = !isClicking,
    )

    val view = TargetReticleView(context, index).apply {
      isRunningMode = isClicking
    }

    attachDraggableTouchListener(view, params, canDrag = { !isClicking })
    targets.add(TargetEntry(view, params))
    windowManager.addView(view, params)
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun ensureControlBar() {
    if (controlBarView != null) return

    val (_, screenH) = getRealScreenSize()
    val params = createOverlayParams(
      x = (16 * density).toInt(),
      y = (screenH * 0.24f).toInt(),
      touchable = true,
    )

    val bar = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      val hPad = (10 * density).toInt()
      val vPad = (8 * density).toInt()
      setPadding(hPad, vPad, hPad, vPad)
      background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 28 * density
        setColor(Color.argb(236, 20, 24, 34))
        setStroke((1.2f * density).toInt(), Color.argb(65, 255, 255, 255))
      }
      elevation = 10 * density
    }

    val dragHandle = OverlayIconButton(
      context = context,
      kind = IconKind.DRAG_HANDLE,
      accentColor = Color.argb(180, 200, 210, 225),
      filledCircle = false,
    )
    attachDraggableTouchListener(dragHandle, params, targetView = bar, canDrag = { true })

    val playBtn = OverlayIconButton(
      context = context,
      kind = IconKind.PLAY,
      accentColor = Color.rgb(0, 210, 255),
      filledCircle = true,
    ).apply {
      setOnClickListener {
        if (isClicking) {
          AutoClickStateHolder.sendCommand(ServiceCommand.StopClicking)
        } else {
          AutoClickStateHolder.sendCommand(ServiceCommand.StartClicking)
        }
      }
    }

    val addBtn = OverlayIconButton(
      context = context,
      kind = IconKind.ADD,
      accentColor = Color.WHITE,
      filledCircle = false,
    ).apply {
      setOnClickListener {
        AutoClickStateHolder.sendCommand(ServiceCommand.AddTarget)
      }
    }

    val removeBtn = OverlayIconButton(
      context = context,
      kind = IconKind.REMOVE,
      accentColor = Color.WHITE,
      filledCircle = false,
    ).apply {
      setOnClickListener {
        AutoClickStateHolder.sendCommand(ServiceCommand.RemoveLastTarget)
      }
    }

    val counter = TextView(context).apply {
      text = "0"
      setTextColor(Color.rgb(210, 224, 240))
      textSize = 12f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      val pad = (6 * density).toInt()
      setPadding(pad, 0, pad, 0)
    }

    val closeBtn = OverlayIconButton(
      context = context,
      kind = IconKind.CLOSE,
      accentColor = Color.argb(210, 255, 130, 140),
      filledCircle = false,
    ).apply {
      setOnClickListener {
        AutoClickStateHolder.sendCommand(ServiceCommand.HideOverlay)
      }
    }

    val spacer = (4 * density).toInt()
    fun addWithMargin(v: View) {
      val lp = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      ).apply {
        marginStart = spacer
        marginEnd = spacer
      }
      bar.addView(v, lp)
    }

    addWithMargin(dragHandle)
    addWithMargin(playBtn)
    addWithMargin(addBtn)
    addWithMargin(removeBtn)
    addWithMargin(counter)
    addWithMargin(closeBtn)

    playPauseButton = playBtn
    addTargetButton = addBtn
    removeTargetButton = removeBtn
    counterTextView = counter

    controlBarView = bar
    controlBarParams = params
    windowManager.addView(bar, params)
  }

  private fun createOverlayParams(
    x: Int,
    y: Int,
    touchable: Boolean,
  ): WindowManager.LayoutParams {
    val flags = if (touchable) {
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    } else {
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
    }

    return WindowManager.LayoutParams(
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.WRAP_CONTENT,
      WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      flags,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.START
      this.x = x
      this.y = y
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        layoutInDisplayCutoutMode =
          WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
      }
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachDraggableTouchListener(
    touchView: View,
    params: WindowManager.LayoutParams,
    targetView: View = touchView,
    canDrag: () -> Boolean,
  ) {
    var startX = 0
    var startY = 0
    var downRawX = 0f
    var downRawY = 0f
    var moved = false
    val touchSlop = (6 * density)

    touchView.setOnTouchListener { _, event ->
      if (!canDrag()) return@setOnTouchListener false
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          startX = params.x
          startY = params.y
          downRawX = event.rawX
          downRawY = event.rawY
          moved = false
          true
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = event.rawX - downRawX
          val dy = event.rawY - downRawY
          if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
            moved = true
          }
          val (screenW, screenH) = getRealScreenSize()
          val maxX = (screenW - targetView.width).coerceAtLeast(0)
          val maxY = (screenH - targetView.height).coerceAtLeast(0)
          params.x = (startX + dx.toInt()).coerceIn(0, maxX)
          params.y = (startY + dy.toInt()).coerceIn(0, maxY)
          if (targetView.parent != null) {
            runCatching { windowManager.updateViewLayout(targetView, params) }
          }
          true
        }
        MotionEvent.ACTION_UP -> {
          if (!moved) {
            touchView.performClick()
          }
          true
        }
        else -> false
      }
    }
  }

  @Suppress("DEPRECATION")
  fun getRealScreenSize(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val dm = android.util.DisplayMetrics()
      windowManager.defaultDisplay.getRealMetrics(dm)
      dm.widthPixels to dm.heightPixels
    }
  }

  private enum class IconKind {
    DRAG_HANDLE,
    PLAY,
    PAUSE,
    ADD,
    REMOVE,
    CLOSE,
  }

  private class OverlayIconButton(
    context: Context,
    kind: IconKind,
    accentColor: Int,
    private val filledCircle: Boolean,
  ) : View(context) {
    private val density = resources.displayMetrics.density

    var kind: IconKind = kind
      set(value) {
        field = value
        invalidate()
      }

    var accentColor: Int = accentColor
      set(value) {
        field = value
        circlePaint.color = value
        iconPaint.color = if (filledCircle) Color.rgb(16, 20, 28) else value
        invalidate()
      }

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = accentColor
    }

    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL_AND_STROKE
      strokeWidth = 2.1f * density
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      color = if (filledCircle) Color.rgb(16, 20, 28) else accentColor
    }

    private val strokeOnlyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2.1f * density
      strokeCap = Paint.Cap.ROUND
      color = if (filledCircle) Color.rgb(16, 20, 28) else accentColor
    }

    private val playPath = Path()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
      val size = (34 * density).toInt()
      setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val cx = width / 2f
      val cy = height / 2f
      if (filledCircle) {
        canvas.drawCircle(cx, cy, width / 2f - 1f * density, circlePaint)
      }
      strokeOnlyPaint.color = iconPaint.color
      val r = 6.5f * density

      when (kind) {
        IconKind.PLAY -> {
          playPath.reset()
          playPath.moveTo(cx - r * 0.45f, cy - r * 0.75f)
          playPath.lineTo(cx + r * 0.85f, cy)
          playPath.lineTo(cx - r * 0.45f, cy + r * 0.75f)
          playPath.close()
          canvas.drawPath(playPath, iconPaint)
        }
        IconKind.PAUSE -> {
          val barW = 2.4f * density
          val barH = r * 1.3f
          canvas.drawRoundRect(
            cx - r * 0.55f - barW / 2f,
            cy - barH / 2f,
            cx - r * 0.55f + barW / 2f,
            cy + barH / 2f,
            density,
            density,
            iconPaint,
          )
          canvas.drawRoundRect(
            cx + r * 0.55f - barW / 2f,
            cy - barH / 2f,
            cx + r * 0.55f + barW / 2f,
            cy + barH / 2f,
            density,
            density,
            iconPaint,
          )
        }
        IconKind.ADD -> {
          canvas.drawLine(cx - r * 0.8f, cy, cx + r * 0.8f, cy, strokeOnlyPaint)
          canvas.drawLine(cx, cy - r * 0.8f, cx, cy + r * 0.8f, strokeOnlyPaint)
        }
        IconKind.REMOVE -> {
          canvas.drawLine(cx - r * 0.8f, cy, cx + r * 0.8f, cy, strokeOnlyPaint)
        }
        IconKind.CLOSE -> {
          val d = r * 0.65f
          canvas.drawLine(cx - d, cy - d, cx + d, cy + d, strokeOnlyPaint)
          canvas.drawLine(cx + d, cy - d, cx - d, cy + d, strokeOnlyPaint)
        }
        IconKind.DRAG_HANDLE -> {
          val dotR = 1.5f * density
          val dx = 3.2f * density
          val dy = 4.2f * density
          for (row in -1..1) {
            canvas.drawCircle(cx - dx, cy + row * dy, dotR, iconPaint)
            canvas.drawCircle(cx + dx, cy + row * dy, dotR, iconPaint)
          }
        }
      }
    }
  }
}
