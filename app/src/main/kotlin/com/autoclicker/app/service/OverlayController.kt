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
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.autoclicker.app.R
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickStateHolder
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.data.ConfigStorage
import com.autoclicker.app.data.ControlBarState
import com.autoclicker.app.data.ServiceCommand
import kotlin.math.abs

class OverlayController(
  private val context: Context,
) {
  private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val density = context.resources.displayMetrics.density

  // Palette synced with AutoClickerTheme
  private val barSurfaceColor = Color.argb(238, 14, 20, 28)   // #EE0E141C
  private val barStrokeColor = Color.argb(58, 241, 245, 249)  // subtle slate hairline
  private val accentCyan = Color.rgb(56, 189, 248)            // #38BDF8
  private val accentRose = Color.rgb(244, 63, 94)             // #F43F5E
  private val textPrimary = Color.rgb(241, 245, 249)          // #F1F5F9
  private val iconMuted = Color.argb(200, 148, 163, 184)      // #94A3B8

  private data class TargetEntry(
    val view: TargetReticleView,
    val params: WindowManager.LayoutParams,
  )

  private val targets = mutableListOf<TargetEntry>()
  private var controlBarView: LinearLayout? = null
  private var controlBarParams: WindowManager.LayoutParams? = null

  private var dragHandleButton: OverlayIconButton? = null
  private var playPauseButton: OverlayIconButton? = null
  private var addTargetButton: OverlayIconButton? = null
  private var removeTargetButton: OverlayIconButton? = null
  private var rotateButton: OverlayIconButton? = null
  private var collapseButton: OverlayIconButton? = null
  private var closeButton: OverlayIconButton? = null
  private var counterTextView: TextView? = null
  private var dividerView: View? = null

  private var isClicking = false
  private var isVisible = false
  private var isVertical = false
  private var isCollapsed = false
  private var lastClickCount = 0L
  private var lastCountdownSeconds = 0
  private var currentOverlayMode: ClickMode? = null

  fun show() {
    if (isVisible) return
    isVisible = true
    ensureControlBar()
    val currentMode = AutoClickStateHolder.config.value.mode
    if (targets.isEmpty() || currentOverlayMode != currentMode) {
      restoreTargetsForMode(currentMode)
    } else {
      targets.forEach { entry ->
        if (entry.view.parent == null) {
          windowManager.addView(entry.view, entry.params)
        }
      }
      currentOverlayMode = currentMode
    }
    applyControlBarState()
    AutoClickStateHolder.setOverlayVisible(true)
    AutoClickStateHolder.setTargetCount(targets.size)
  }

  fun hide() {
    if (!isVisible) return
    isVisible = false
    lastCountdownSeconds = 0
    setClickingMode(false)

    clearTargets()
    currentOverlayMode = null

    controlBarView?.let { bar ->
      if (bar.parent != null) {
        runCatching { windowManager.removeView(bar) }
      }
    }
    controlBarView = null
    controlBarParams = null
    dragHandleButton = null
    playPauseButton = null
    addTargetButton = null
    removeTargetButton = null
    rotateButton = null
    collapseButton = null
    closeButton = null
    counterTextView = null
    dividerView = null

    AutoClickStateHolder.setOverlayVisible(false)
    AutoClickStateHolder.setTargetCount(1)
  }

  fun addTarget() {
    if (!isVisible || isClicking) return
    if (targets.size >= AutoClickConfig.MAX_TARGETS) return
    addTargetInternal()
    persistTargetPositions()
    AutoClickStateHolder.setTargetCount(targets.size)
    applyControlBarState()
  }

  fun removeLastTarget() {
    if (!isVisible || isClicking) return
    if (targets.size <= 1) return
    val removed = targets.removeAt(targets.lastIndex)
    if (removed.view.parent != null) {
      runCatching { windowManager.removeView(removed.view) }
    }
    persistTargetPositions()
    AutoClickStateHolder.setTargetCount(targets.size)
    applyControlBarState()
  }

  fun syncMode(mode: ClickMode) {
    if (!isVisible) return
    val previousMode = currentOverlayMode
    if (OverlayStateLogic.shouldReloadTargetsForMode(previousMode, mode, targets.isEmpty())) {
      if (previousMode != null && targets.isNotEmpty()) {
        persistTargetPositions(previousMode)
      }
      restoreTargetsForMode(mode)
      AutoClickStateHolder.setTargetCount(targets.size)
    }
    applyControlBarState()
  }

  private fun restoreTargetsForMode(mode: ClickMode) {
    clearTargets()
    val savedPositions = ConfigStorage.loadTargetPositions(context, mode)
    val positionsToRestore = OverlayStateLogic.selectPositionsToRestore(mode, savedPositions)
    if (positionsToRestore.isEmpty()) {
      addTargetInternal()
    } else {
      positionsToRestore.forEach { (x, y) ->
        addTargetInternal(savedX = x, savedY = y)
      }
    }
    currentOverlayMode = mode
  }

  private fun clearTargets() {
    targets.forEach { entry ->
      if (entry.view.parent != null) {
        runCatching { windowManager.removeView(entry.view) }
      }
    }
    targets.clear()
  }

  fun setClickingMode(clicking: Boolean) {
    isClicking = clicking
    if (!clicking) {
      lastCountdownSeconds = 0
    }
    playPauseButton?.kind = if (clicking) IconKind.PAUSE else IconKind.PLAY
    playPauseButton?.accentColor = if (clicking) accentRose else accentCyan
    playPauseButton?.contentDescription = if (clicking) {
      context.getString(R.string.overlay_cd_pause)
    } else {
      context.getString(R.string.overlay_cd_start)
    }
    addTargetButton?.isEnabled = !clicking
    addTargetButton?.alpha = if (clicking) 0.32f else 1f
    removeTargetButton?.isEnabled = !clicking && targets.size > 1
    removeTargetButton?.alpha = if (clicking || targets.size <= 1) 0.32f else 1f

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

  fun pulseTarget(index: Int) {
    if (targets.isEmpty()) return
    val entry = targets[index % targets.size]
    entry.view.triggerPulse()
  }

  fun updateClickCount(count: Long) {
    lastClickCount = count
    lastCountdownSeconds = 0
    applyCounterDisplay()
  }

  fun updateCountdown(secondsRemaining: Int) {
    lastCountdownSeconds = secondsRemaining.coerceAtLeast(0)
    applyCounterDisplay()
  }

  private fun applyCounterDisplay() {
    val counter = counterTextView ?: return
    val display = OverlayStateLogic.resolveCounterDisplay(
      isCollapsed = isCollapsed,
      countdownSeconds = lastCountdownSeconds,
      clickCount = lastClickCount,
    )
    counter.visibility = if (display.visible) View.VISIBLE else View.GONE
    if (display.visible) {
      counter.setTextColor(if (display.isCountdown) accentRose else textPrimary)
      counter.text = display.text
    }
  }

  fun applyReticleAppearance(sizeDp: Int, opacityPercent: Int) {
    val (screenW, screenH) = getRealScreenSize()
    val newSizePx = (sizeDp * density).toInt()
    val maxX = (screenW - newSizePx).coerceAtLeast(0)
    val maxY = (screenH - newSizePx).coerceAtLeast(0)
    var positionAdjusted = false
    targets.forEach { entry ->
      val oldSizePx = (entry.view.reticleSizeDp * density).toInt()
      val deltaHalf = (newSizePx - oldSizePx) / 2
      entry.view.reticleSizeDp = sizeDp
      entry.view.opacityPercent = opacityPercent
      val newX = (entry.params.x - deltaHalf).coerceIn(0, maxX)
      val newY = (entry.params.y - deltaHalf).coerceIn(0, maxY)
      if (newX != entry.params.x || newY != entry.params.y) {
        entry.params.x = newX
        entry.params.y = newY
        positionAdjusted = true
      }
      if (entry.view.parent != null) {
        runCatching { windowManager.updateViewLayout(entry.view, entry.params) }
      }
    }
    if (positionAdjusted) {
      persistTargetPositions()
    }
  }

  fun getTargetScreenCoordinates(): List<Pair<Float, Float>> {
    return targets.map { it.view.centerOnScreen() }
  }

  private fun applyControlBarState() {
    val bar = controlBarView ?: return
    val params = controlBarParams ?: return
    val isMulti = AutoClickStateHolder.config.value.mode == ClickMode.MULTI_POINT

    bar.orientation = if (isVertical) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
    val hPad = (if (isVertical) 6 else 8) * density
    val vPad = (if (isVertical) 8 else 6) * density
    bar.setPadding(hPad.toInt(), vPad.toInt(), hPad.toInt(), vPad.toInt())

    // Update hairline divider orientation
    dividerView?.let { div ->
      val lp = div.layoutParams as? LinearLayout.LayoutParams
      if (lp != null) {
        if (isVertical) {
          lp.width = (20 * density).toInt()
          lp.height = (1 * density).toInt().coerceAtLeast(1)
          lp.topMargin = (3 * density).toInt()
          lp.bottomMargin = (3 * density).toInt()
          lp.marginStart = 0
          lp.marginEnd = 0
        } else {
          lp.width = (1 * density).toInt().coerceAtLeast(1)
          lp.height = (18 * density).toInt()
          lp.marginStart = (4 * density).toInt()
          lp.marginEnd = (4 * density).toInt()
          lp.topMargin = 0
          lp.bottomMargin = 0
        }
        div.layoutParams = lp
      }
      div.visibility = if (isCollapsed) View.GONE else View.VISIBLE
    }

    val expandedMultiVisibility = if (!isCollapsed && isMulti) View.VISIBLE else View.GONE
    val expandedVisibility = if (!isCollapsed) View.VISIBLE else View.GONE

    addTargetButton?.visibility = expandedMultiVisibility
    removeTargetButton?.visibility = expandedMultiVisibility
    removeTargetButton?.isEnabled = !isClicking && targets.size > 1
    removeTargetButton?.alpha = if (isClicking || targets.size <= 1) 0.32f else 1f
    applyCounterDisplay()
    rotateButton?.visibility = expandedVisibility
    closeButton?.visibility = expandedVisibility

    rotateButton?.kind = if (isVertical) IconKind.ORIENT_HORIZONTAL else IconKind.ORIENT_VERTICAL
    collapseButton?.kind = if (isCollapsed) IconKind.EXPAND else IconKind.COLLAPSE
    collapseButton?.contentDescription = if (isCollapsed) {
      context.getString(R.string.overlay_cd_expand_bar)
    } else {
      context.getString(R.string.overlay_cd_collapse_bar)
    }
    dragHandleButton?.kind = if (isVertical) IconKind.DRAG_HANDLE_H else IconKind.DRAG_HANDLE_V

    // Clamp bar inside screen bounds after size/orientation change
    if (bar.parent != null) {
      val (screenW, screenH) = getRealScreenSize()
      val estimatedMaxX = (screenW - (48 * density).toInt()).coerceAtLeast(0)
      val estimatedMaxY = (screenH - (48 * density).toInt()).coerceAtLeast(0)
      params.x = params.x.coerceIn(0, estimatedMaxX)
      params.y = params.y.coerceIn(0, estimatedMaxY)
      runCatching { windowManager.updateViewLayout(bar, params) }
    }
  }

  private fun persistTargetPositions(mode: ClickMode = currentOverlayMode ?: AutoClickStateHolder.config.value.mode) {
    val positions = targets.map { it.params.x to it.params.y }
    ConfigStorage.saveTargetPositions(context, mode, positions)
  }

  private fun persistControlBarState() {
    val params = controlBarParams ?: return
    ConfigStorage.saveControlBarState(
      context,
      ControlBarState(
        x = params.x,
        y = params.y,
        isVertical = isVertical,
        isCollapsed = isCollapsed,
      ),
    )
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun addTargetInternal(
    savedX: Int? = null,
    savedY: Int? = null,
  ) {
    val (screenW, screenH) = getRealScreenSize()
    val index = targets.size + 1
    val config = AutoClickStateHolder.config.value
    val reticleSizePx = (config.reticleSizeDp * density).toInt()
    val halfSizePx = reticleSizePx / 2
    val maxX = (screenW - reticleSizePx).coerceAtLeast(0)
    val maxY = (screenH - reticleSizePx).coerceAtLeast(0)
    val offsetStep = (targets.size * 42 * density).toInt()
    val initialX = (savedX ?: (screenW / 2 - halfSizePx + (offsetStep % (126 * density).toInt())))
      .coerceIn(0, maxX)
    val initialY = (savedY ?: (screenH / 2 - halfSizePx + offsetStep))
      .coerceIn(0, maxY)

    val params = createOverlayParams(
      x = initialX,
      y = initialY,
      touchable = !isClicking,
    )

    val view = TargetReticleView(context, index).apply {
      reticleSizeDp = config.reticleSizeDp
      opacityPercent = config.reticleOpacityPercent
      isRunningMode = isClicking
      contentDescription = context.getString(R.string.overlay_cd_target, index)
    }

    attachDraggableTouchListener(
      touchView = view,
      params = params,
      canDrag = { !isClicking },
      onDragEnd = { persistTargetPositions() },
    )
    targets.add(TargetEntry(view, params))
    windowManager.addView(view, params)
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun ensureControlBar() {
    if (controlBarView != null) return

    val (screenW, screenH) = getRealScreenSize()
    val savedBar = ConfigStorage.loadControlBarState(context)
    isVertical = savedBar.isVertical
    isCollapsed = savedBar.isCollapsed
    val maxX = (screenW - (48 * density).toInt()).coerceAtLeast(0)
    val maxY = (screenH - (48 * density).toInt()).coerceAtLeast(0)
    val params = createOverlayParams(
      x = (savedBar.x ?: (16 * density).toInt()).coerceIn(0, maxX),
      y = (savedBar.y ?: (screenH * 0.24f).toInt()).coerceIn(0, maxY),
      touchable = true,
    )

    val bar = LinearLayout(context).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER
      background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 28 * density
        setColor(barSurfaceColor)
        setStroke((1.1f * density).toInt().coerceAtLeast(1), barStrokeColor)
      }
      elevation = 12 * density
    }

    val dragHandle = OverlayIconButton(
      context = context,
      kind = IconKind.DRAG_HANDLE_V,
      accentColor = iconMuted,
      filledCircle = false,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_drag_panel)
    }
    attachDraggableTouchListener(
      touchView = dragHandle,
      params = params,
      targetView = bar,
      canDrag = { true },
      onDragEnd = { persistControlBarState() },
    )

    val playBtn = OverlayIconButton(
      context = context,
      kind = IconKind.PLAY,
      accentColor = accentCyan,
      filledCircle = true,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_start)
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
      accentColor = textPrimary,
      filledCircle = false,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_add_target)
      setOnClickListener {
        AutoClickStateHolder.sendCommand(ServiceCommand.AddTarget)
      }
    }

    val removeBtn = OverlayIconButton(
      context = context,
      kind = IconKind.REMOVE,
      accentColor = textPrimary,
      filledCircle = false,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_remove_target)
      setOnClickListener {
        AutoClickStateHolder.sendCommand(ServiceCommand.RemoveLastTarget)
      }
    }

    val counter = TextView(context).apply {
      text = "0"
      setTextColor(textPrimary)
      textSize = 12f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      gravity = Gravity.CENTER
      minWidth = (24 * density).toInt()
      val pad = (4 * density).toInt()
      setPadding(pad, pad, pad, pad)
    }

    val divider = View(context).apply {
      setBackgroundColor(Color.argb(46, 241, 245, 249))
    }

    val rotateBtn = OverlayIconButton(
      context = context,
      kind = IconKind.ORIENT_VERTICAL,
      accentColor = iconMuted,
      filledCircle = false,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_rotate)
      setOnClickListener {
        isVertical = !isVertical
        applyControlBarState()
        persistControlBarState()
      }
    }

    val collapseBtn = OverlayIconButton(
      context = context,
      kind = IconKind.COLLAPSE,
      accentColor = iconMuted,
      filledCircle = false,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_collapse_bar)
      setOnClickListener {
        isCollapsed = !isCollapsed
        applyControlBarState()
        persistControlBarState()
      }
    }

    val closeBtn = OverlayIconButton(
      context = context,
      kind = IconKind.CLOSE,
      accentColor = Color.argb(225, 251, 113, 133),
      filledCircle = false,
    ).apply {
      contentDescription = context.getString(R.string.overlay_cd_close_panel)
      setOnClickListener {
        AutoClickStateHolder.sendCommand(ServiceCommand.HideOverlay)
      }
    }

    val spacer = (2 * density).toInt()
    fun addWithMargin(v: View) {
      val lp = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.WRAP_CONTENT,
        LinearLayout.LayoutParams.WRAP_CONTENT,
      ).apply {
        marginStart = spacer
        marginEnd = spacer
        topMargin = spacer
        bottomMargin = spacer
      }
      bar.addView(v, lp)
    }

    addWithMargin(dragHandle)
    addWithMargin(playBtn)
    addWithMargin(addBtn)
    addWithMargin(removeBtn)
    addWithMargin(counter)
    bar.addView(divider, LinearLayout.LayoutParams((1 * density).toInt().coerceAtLeast(1), (18 * density).toInt()))
    addWithMargin(rotateBtn)
    addWithMargin(collapseBtn)
    addWithMargin(closeBtn)

    dragHandleButton = dragHandle
    playPauseButton = playBtn
    addTargetButton = addBtn
    removeTargetButton = removeBtn
    counterTextView = counter
    dividerView = divider
    rotateButton = rotateBtn
    collapseButton = collapseBtn
    closeButton = closeBtn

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
      layoutInDisplayCutoutMode =
        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun attachDraggableTouchListener(
    touchView: View,
    params: WindowManager.LayoutParams,
    targetView: View = touchView,
    canDrag: () -> Boolean,
    onDragEnd: (() -> Unit)? = null,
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
          } else {
            onDragEnd?.invoke()
          }
          true
        }
        else -> false
      }
    }
  }

  fun getRealScreenSize(): Pair<Int, Int> {
    val bounds = windowManager.currentWindowMetrics.bounds
    return bounds.width() to bounds.height()
  }

  private enum class IconKind {
    DRAG_HANDLE_V,
    DRAG_HANDLE_H,
    PLAY,
    PAUSE,
    ADD,
    REMOVE,
    ORIENT_VERTICAL,
    ORIENT_HORIZONTAL,
    COLLAPSE,
    EXPAND,
    CLOSE,
  }

  private class OverlayIconButton(
    context: Context,
    kind: IconKind,
    accentColor: Int,
    private val filledCircle: Boolean,
  ) : View(context) {
    private val density = resources.displayMetrics.density
    private var pressedVisual = false

    var kind: IconKind = kind
      set(value) {
        field = value
        invalidate()
      }

    var accentColor: Int = accentColor
      set(value) {
        field = value
        circlePaint.color = value
        iconPaint.color = if (filledCircle) Color.rgb(11, 15, 20) else value
        invalidate()
      }

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = accentColor
    }

    private val pressHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = Color.argb(38, 255, 255, 255)
    }

    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL_AND_STROKE
      strokeWidth = 1.9f * density
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      color = if (filledCircle) Color.rgb(11, 15, 20) else accentColor
    }

    private val strokeOnlyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.95f * density
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
      color = if (filledCircle) Color.rgb(11, 15, 20) else accentColor
    }

    private val playPath = Path()

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
      when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          pressedVisual = true
          animate().scaleX(0.90f).scaleY(0.90f).setDuration(80).start()
          invalidate()
        }
        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
          pressedVisual = false
          animate().scaleX(1f).scaleY(1f).setDuration(110).start()
          invalidate()
        }
      }
      return super.onTouchEvent(event)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
      val size = (34 * density).toInt()
      setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val cx = width / 2f
      val cy = height / 2f
      val radius = width / 2f - 1.5f * density

      if (filledCircle) {
        canvas.drawCircle(cx, cy, radius, circlePaint)
      } else if (pressedVisual) {
        canvas.drawCircle(cx, cy, radius, pressHighlightPaint)
      }

      strokeOnlyPaint.color = iconPaint.color
      val r = 6.2f * density

      when (kind) {
        IconKind.PLAY -> {
          playPath.reset()
          playPath.moveTo(cx - r * 0.42f, cy - r * 0.72f)
          playPath.lineTo(cx + r * 0.82f, cy)
          playPath.lineTo(cx - r * 0.42f, cy + r * 0.72f)
          playPath.close()
          canvas.drawPath(playPath, iconPaint)
        }
        IconKind.PAUSE -> {
          val barW = 2.3f * density
          val barH = r * 1.26f
          canvas.drawRoundRect(
            cx - r * 0.52f - barW / 2f,
            cy - barH / 2f,
            cx - r * 0.52f + barW / 2f,
            cy + barH / 2f,
            density,
            density,
            iconPaint,
          )
          canvas.drawRoundRect(
            cx + r * 0.52f - barW / 2f,
            cy - barH / 2f,
            cx + r * 0.52f + barW / 2f,
            cy + barH / 2f,
            density,
            density,
            iconPaint,
          )
        }
        IconKind.ADD -> {
          canvas.drawLine(cx - r * 0.76f, cy, cx + r * 0.76f, cy, strokeOnlyPaint)
          canvas.drawLine(cx, cy - r * 0.76f, cx, cy + r * 0.76f, strokeOnlyPaint)
        }
        IconKind.REMOVE -> {
          canvas.drawLine(cx - r * 0.76f, cy, cx + r * 0.76f, cy, strokeOnlyPaint)
        }
        IconKind.ORIENT_VERTICAL -> {
          // Vertical pill outline icon
          val hw = 3.2f * density
          val hh = 6.0f * density
          canvas.drawRoundRect(cx - hw, cy - hh, cx + hw, cy + hh, 2f * density, 2f * density, strokeOnlyPaint)
        }
        IconKind.ORIENT_HORIZONTAL -> {
          // Horizontal pill outline icon
          val hw = 6.0f * density
          val hh = 3.2f * density
          canvas.drawRoundRect(cx - hw, cy - hh, cx + hw, cy + hh, 2f * density, 2f * density, strokeOnlyPaint)
        }
        IconKind.COLLAPSE -> {
          // Minimal chevron pointing inward (left)
          val d = r * 0.55f
          canvas.drawLine(cx + d * 0.45f, cy - d, cx - d * 0.55f, cy, strokeOnlyPaint)
          canvas.drawLine(cx - d * 0.55f, cy, cx + d * 0.45f, cy + d, strokeOnlyPaint)
        }
        IconKind.EXPAND -> {
          // Minimal chevron pointing outward (right)
          val d = r * 0.55f
          canvas.drawLine(cx - d * 0.45f, cy - d, cx + d * 0.55f, cy, strokeOnlyPaint)
          canvas.drawLine(cx + d * 0.55f, cy, cx - d * 0.45f, cy + d, strokeOnlyPaint)
        }
        IconKind.CLOSE -> {
          val d = r * 0.62f
          canvas.drawLine(cx - d, cy - d, cx + d, cy + d, strokeOnlyPaint)
          canvas.drawLine(cx + d, cy - d, cx - d, cy + d, strokeOnlyPaint)
        }
        IconKind.DRAG_HANDLE_V -> {
          val dotR = 1.4f * density
          val dx = 2.8f * density
          val dy = 4.0f * density
          for (row in -1..1) {
            canvas.drawCircle(cx - dx, cy + row * dy, dotR, iconPaint)
            canvas.drawCircle(cx + dx, cy + row * dy, dotR, iconPaint)
          }
        }
        IconKind.DRAG_HANDLE_H -> {
          val dotR = 1.4f * density
          val dx = 4.0f * density
          val dy = 2.8f * density
          for (col in -1..1) {
            canvas.drawCircle(cx + col * dx, cy - dy, dotR, iconPaint)
            canvas.drawCircle(cx + col * dx, cy + dy, dotR, iconPaint)
          }
        }
      }
    }
  }
}
