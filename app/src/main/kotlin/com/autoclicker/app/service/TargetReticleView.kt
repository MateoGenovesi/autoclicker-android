package com.autoclicker.app.service

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.autoclicker.app.data.AutoClickConfig

class TargetReticleView(
  context: Context,
  val targetId: Int,
) : View(context) {

  private val density = resources.displayMetrics.density

  // Palette synced with AutoClickerTheme
  private val idleAccent = Color.rgb(56, 189, 248)     // #38BDF8
  private val runningAccent = Color.rgb(244, 63, 94)   // #F43F5E
  private val badgeFill = Color.rgb(14, 20, 28)        // #0E141C

  private var pulseProgress = 0f
  private var pulseAnimator: ValueAnimator? = null

  private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = Color.argb(34, 56, 189, 248)
  }

  private val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 2.0f * density
    color = runningAccent
  }

  private val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 2.0f * density
    color = idleAccent
  }

  private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.25f * density
    color = Color.argb(190, 248, 250, 252)
  }

  private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.5f * density
    strokeCap = Paint.Cap.ROUND
    color = Color.argb(215, 248, 250, 252)
  }

  private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = idleAccent
  }

  private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = badgeFill
  }

  private val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.3f * density
    color = idleAccent
  }

  private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.rgb(248, 250, 252)
    textAlign = Paint.Align.CENTER
    textSize = 10.5f * density
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }

  var reticleSizeDp: Int = AutoClickConfig.DEFAULT_RETICLE_SIZE_DP
    set(value) {
      val clamped = value.coerceIn(
        AutoClickConfig.MIN_RETICLE_SIZE_DP,
        AutoClickConfig.MAX_RETICLE_SIZE_DP,
      )
      if (field != clamped) {
        field = clamped
        requestLayout()
        invalidate()
      }
    }

  var opacityPercent: Int = AutoClickConfig.DEFAULT_RETICLE_OPACITY_PERCENT
    set(value) {
      val clamped = value.coerceIn(
        AutoClickConfig.MIN_RETICLE_OPACITY_PERCENT,
        AutoClickConfig.MAX_RETICLE_OPACITY_PERCENT,
      )
      if (field != clamped) {
        field = clamped
        updateEffectiveAlpha()
        invalidate()
      }
    }

  var isRunningMode: Boolean = false
    set(value) {
      if (field != value) {
        field = value
        updateEffectiveAlpha()
        val accent = if (value) runningAccent else idleAccent
        outerRingPaint.color = accent
        haloPaint.color = if (value) {
          Color.argb(30, 244, 63, 94)
        } else {
          Color.argb(34, 56, 189, 248)
        }
        centerDotPaint.color = accent
        badgeStrokePaint.color = accent
        pulsePaint.color = accent
        if (!value) {
          pulseAnimator?.cancel()
          pulseProgress = 0f
        }
        invalidate()
      }
    }

  private fun updateEffectiveAlpha() {
    val baseAlpha = opacityPercent / 100f
    alpha = if (isRunningMode) (baseAlpha * 0.62f).coerceAtLeast(0.18f) else baseAlpha
  }

  fun triggerPulse() {
    pulseAnimator?.cancel()
    pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
      duration = 260L
      interpolator = DecelerateInterpolator()
      addUpdateListener { anim ->
        pulseProgress = anim.animatedValue as Float
        invalidate()
      }
      start()
    }
  }

  override fun onDetachedFromWindow() {
    pulseAnimator?.cancel()
    pulseAnimator = null
    super.onDetachedFromWindow()
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val sizePx = (reticleSizeDp * density).toInt()
    setMeasuredDimension(sizePx, sizePx)
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val scale = (reticleSizeDp / AutoClickConfig.DEFAULT_RETICLE_SIZE_DP.toFloat()).coerceIn(0.75f, 1.35f)
    val cx = width / 2f
    val cy = height / 2f
    val baseRadius = (width.coerceAtMost(height) / 2f) - (10f * density * scale)

    // Subtle tap ripple expanding when a click fires
    if (pulseProgress > 0f && pulseProgress < 1f) {
      val rippleRadius = baseRadius + (9f * density * scale * pulseProgress)
      pulsePaint.alpha = ((1f - pulseProgress) * 210f).toInt().coerceIn(0, 255)
      canvas.drawCircle(cx, cy, rippleRadius, pulsePaint)
    }

    // Minimalist crosshair reticle
    canvas.drawCircle(cx, cy, baseRadius, haloPaint)
    canvas.drawCircle(cx, cy, baseRadius, outerRingPaint)
    canvas.drawCircle(cx, cy, baseRadius * 0.50f, innerRingPaint)

    val tickInner = baseRadius * 0.62f
    val tickOuter = baseRadius * 0.96f
    canvas.drawLine(cx - tickOuter, cy, cx - tickInner, cy, tickPaint)
    canvas.drawLine(cx + tickInner, cy, cx + tickOuter, cy, tickPaint)
    canvas.drawLine(cx, cy - tickOuter, cx, cy - tickInner, tickPaint)
    canvas.drawLine(cx, cy + tickInner, cx, cy + tickOuter, tickPaint)

    canvas.drawCircle(cx, cy, 2.8f * density * scale, centerDotPaint)

    // Crisp index badge on top-right edge
    val badgeRadius = 9f * density * scale
    val badgeX = cx + baseRadius * 0.74f
    val badgeY = cy - baseRadius * 0.74f
    canvas.drawCircle(badgeX, badgeY, badgeRadius, badgeBgPaint)
    canvas.drawCircle(badgeX, badgeY, badgeRadius, badgeStrokePaint)

    badgeTextPaint.textSize = 10.5f * density * scale
    val textOffset = (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
    canvas.drawText(targetId.toString(), badgeX, badgeY - textOffset, badgeTextPaint)
  }

  fun centerOnScreen(): Pair<Float, Float> {
    val location = IntArray(2)
    getLocationOnScreen(location)
    return (location[0] + width / 2f) to (location[1] + height / 2f)
  }
}
