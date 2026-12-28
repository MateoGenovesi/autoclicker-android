package com.autoclicker.app.data

import kotlin.math.max
import kotlin.random.Random

enum class ClickMode {
  SINGLE_POINT,
  MULTI_POINT,
}

data class ClickTarget(
  val id: Int,
  val xPx: Float,
  val yPx: Float,
)

data class AutoClickConfig(
  val mode: ClickMode = ClickMode.SINGLE_POINT,
  val intervalMs: Long = 300L,
  val pressDurationMs: Long = 45L,
  val repeatCount: Int = 0, // 0 = infinito
  val naturalVariation: Boolean = false,
) {
  companion object {
    const val MIN_INTERVAL_MS = 50L
    const val MAX_INTERVAL_MS = 5000L
    const val MIN_PRESS_DURATION_MS = 25L
    const val MAX_PRESS_DURATION_MS = 300L
    const val MAX_TARGETS = 10
  }
}

object AutoClickTiming {
  fun computeNextDelayMs(config: AutoClickConfig, random: Random = Random.Default): Long {
    val base = config.intervalMs.coerceAtLeast(AutoClickConfig.MIN_INTERVAL_MS)
    if (!config.naturalVariation) return base
    val maxJitter = max(15L, (base * 0.15f).toLong()).coerceAtMost(250L)
    val delta = random.nextLong(-maxJitter, maxJitter + 1)
    return (base + delta).coerceAtLeast(AutoClickConfig.MIN_INTERVAL_MS)
  }

  fun computePressDurationMs(config: AutoClickConfig, random: Random = Random.Default): Long {
    val base = config.pressDurationMs.coerceIn(
      AutoClickConfig.MIN_PRESS_DURATION_MS,
      AutoClickConfig.MAX_PRESS_DURATION_MS,
    )
    if (!config.naturalVariation) return base
    val delta = random.nextLong(-8L, 12L)
    return (base + delta).coerceAtLeast(AutoClickConfig.MIN_PRESS_DURATION_MS)
  }

  fun computeTapCoordinates(
    xPx: Float,
    yPx: Float,
    config: AutoClickConfig,
    random: Random = Random.Default,
  ): Pair<Float, Float> {
    if (!config.naturalVariation) return xPx to yPx
    val offsetX = random.nextInt(-6, 7).toFloat()
    val offsetY = random.nextInt(-6, 7).toFloat()
    return (xPx + offsetX).coerceAtLeast(1f) to (yPx + offsetY).coerceAtLeast(1f)
  }

  fun formatDurationLabel(ms: Long): String {
    return if (ms >= 1000L) {
      val seconds = ms / 1000.0
      if (ms % 1000L == 0L) {
        "${ms / 1000} s"
      } else {
        String.format(java.util.Locale.US, "%.1f s", seconds)
      }
    } else {
      "$ms ms"
    }
  }
}
