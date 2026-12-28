package com.autoclicker.app.data

import android.content.Context
import android.content.SharedPreferences

object ConfigStorage {
  private const val PREFS_NAME = "autoclicker_prefs"
  private const val KEY_MODE = "mode"
  private const val KEY_INTERVAL_MS = "interval_ms"
  private const val KEY_PRESS_DURATION_MS = "press_duration_ms"
  private const val KEY_REPEAT_COUNT = "repeat_count"
  private const val KEY_NATURAL_VARIATION = "natural_variation"
  private const val KEY_RETICLE_SIZE_DP = "reticle_size_dp"
  private const val KEY_RETICLE_OPACITY_PERCENT = "reticle_opacity_percent"
  private const val KEY_START_DELAY_SECONDS = "start_delay_seconds"
  private const val KEY_TARGET_POSITIONS_SINGLE = "target_positions_single"
  private const val KEY_TARGET_POSITIONS_MULTI = "target_positions_multi"

  private fun prefs(context: Context): SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun positionsKeyFor(mode: ClickMode): String = when (mode) {
    ClickMode.SINGLE_POINT -> KEY_TARGET_POSITIONS_SINGLE
    ClickMode.MULTI_POINT -> KEY_TARGET_POSITIONS_MULTI
  }

  fun load(context: Context): AutoClickConfig {
    val p = prefs(context)
    val modeName = p.getString(KEY_MODE, ClickMode.SINGLE_POINT.name)
    val mode = runCatching { ClickMode.valueOf(modeName ?: ClickMode.SINGLE_POINT.name) }
      .getOrDefault(ClickMode.SINGLE_POINT)

    return AutoClickConfig(
      mode = mode,
      intervalMs = p.getLong(KEY_INTERVAL_MS, 300L)
        .coerceIn(AutoClickConfig.MIN_INTERVAL_MS, AutoClickConfig.MAX_INTERVAL_MS),
      pressDurationMs = p.getLong(KEY_PRESS_DURATION_MS, 45L)
        .coerceIn(AutoClickConfig.MIN_PRESS_DURATION_MS, AutoClickConfig.MAX_PRESS_DURATION_MS),
      repeatCount = p.getInt(KEY_REPEAT_COUNT, 0).coerceAtLeast(0),
      naturalVariation = p.getBoolean(KEY_NATURAL_VARIATION, false),
      reticleSizeDp = p.getInt(KEY_RETICLE_SIZE_DP, AutoClickConfig.DEFAULT_RETICLE_SIZE_DP)
        .coerceIn(AutoClickConfig.MIN_RETICLE_SIZE_DP, AutoClickConfig.MAX_RETICLE_SIZE_DP),
      reticleOpacityPercent = p.getInt(
        KEY_RETICLE_OPACITY_PERCENT,
        AutoClickConfig.DEFAULT_RETICLE_OPACITY_PERCENT,
      ).coerceIn(
        AutoClickConfig.MIN_RETICLE_OPACITY_PERCENT,
        AutoClickConfig.MAX_RETICLE_OPACITY_PERCENT,
      ),
      startDelaySeconds = p.getInt(
        KEY_START_DELAY_SECONDS,
        AutoClickConfig.DEFAULT_START_DELAY_SECONDS,
      ).coerceIn(
        AutoClickConfig.MIN_START_DELAY_SECONDS,
        AutoClickConfig.MAX_START_DELAY_SECONDS,
      ),
    )
  }

  fun save(context: Context, config: AutoClickConfig) {
    prefs(context).edit()
      .putString(KEY_MODE, config.mode.name)
      .putLong(KEY_INTERVAL_MS, config.intervalMs)
      .putLong(KEY_PRESS_DURATION_MS, config.pressDurationMs)
      .putInt(KEY_REPEAT_COUNT, config.repeatCount)
      .putBoolean(KEY_NATURAL_VARIATION, config.naturalVariation)
      .putInt(KEY_RETICLE_SIZE_DP, config.reticleSizeDp)
      .putInt(KEY_RETICLE_OPACITY_PERCENT, config.reticleOpacityPercent)
      .putInt(KEY_START_DELAY_SECONDS, config.startDelaySeconds)
      .apply()
  }

  fun loadTargetPositions(context: Context, mode: ClickMode): List<Pair<Int, Int>> {
    val raw = prefs(context).getString(positionsKeyFor(mode), null) ?: return emptyList()
    if (raw.isBlank()) return emptyList()
    return raw.split(';').mapNotNull { entry ->
      val parts = entry.split(',')
      if (parts.size != 2) return@mapNotNull null
      val x = parts[0].toIntOrNull() ?: return@mapNotNull null
      val y = parts[1].toIntOrNull() ?: return@mapNotNull null
      x to y
    }
  }

  fun saveTargetPositions(context: Context, mode: ClickMode, positions: List<Pair<Int, Int>>) {
    val encoded = positions.joinToString(";") { (x, y) -> "$x,$y" }
    prefs(context).edit().putString(positionsKeyFor(mode), encoded).apply()
  }
}
