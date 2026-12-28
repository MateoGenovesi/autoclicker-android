package com.autoclicker.app.service

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.View

class TargetReticleView(
  context: Context,
  val targetId: Int,
) : View(context) {

  private val density = resources.displayMetrics.density

  private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = Color.argb(46, 0, 210, 255)
  }

  private val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 2.5f * density
    color = Color.rgb(0, 210, 255)
  }

  private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.5f * density
    color = Color.argb(215, 255, 255, 255)
  }

  private val centerDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = Color.rgb(0, 229, 255)
  }

  private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.FILL
    color = Color.rgb(18, 22, 32)
  }

  private val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.25f * density
    color = Color.rgb(0, 210, 255)
  }

  private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = Color.WHITE
    textAlign = Paint.Align.CENTER
    textSize = 11f * density
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }

  var isRunningMode: Boolean = false
    set(value) {
      if (field != value) {
        field = value
        alpha = if (value) 0.52f else 1.0f
        outerRingPaint.color = if (value) Color.rgb(255, 92, 112) else Color.rgb(0, 210, 255)
        haloPaint.color = if (value) Color.argb(42, 255, 92, 112) else Color.argb(46, 0, 210, 255)
        centerDotPaint.color = if (value) Color.rgb(255, 92, 112) else Color.rgb(0, 229, 255)
        badgeStrokePaint.color = outerRingPaint.color
        invalidate()
      }
    }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val sizePx = (58f * density).toInt()
    setMeasuredDimension(sizePx, sizePx)
  }

  override fun onDraw(canvas: Canvas) {
    super.onDraw(canvas)
    val cx = width / 2f
    val cy = height / 2f
    val outerRadius = (width.coerceAtMost(height) / 2f) - (6f * density)

    // Soft glowing halo + crisp concentric reticle
    canvas.drawCircle(cx, cy, outerRadius, haloPaint)
    canvas.drawCircle(cx, cy, outerRadius, outerRingPaint)
    canvas.drawCircle(cx, cy, outerRadius * 0.55f, innerRingPaint)
    canvas.drawCircle(cx, cy, 3.2f * density, centerDotPaint)

    // Target index badge in top-right quadrant
    val badgeRadius = 9.5f * density
    val badgeX = cx + outerRadius * 0.72f
    val badgeY = cy - outerRadius * 0.72f
    canvas.drawCircle(badgeX, badgeY, badgeRadius, badgeBgPaint)
    canvas.drawCircle(badgeX, badgeY, badgeRadius, badgeStrokePaint)

    val textOffset = (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
    canvas.drawText(targetId.toString(), badgeX, badgeY - textOffset, badgeTextPaint)
  }

  fun centerOnScreen(): Pair<Float, Float> {
    val location = IntArray(2)
    getLocationOnScreen(location)
    return (location[0] + width / 2f) to (location[1] + height / 2f)
  }
}
