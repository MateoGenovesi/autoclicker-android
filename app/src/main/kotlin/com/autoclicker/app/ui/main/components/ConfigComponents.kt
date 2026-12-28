package com.autoclicker.app.ui.main.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autoclicker.app.R
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickTiming
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.ui.main.AutoClickerUiState
import com.autoclicker.app.ui.theme.NumericReadoutStyle
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun SectionLabel(
  text: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    fontWeight = FontWeight.SemiBold,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier.padding(start = 4.dp),
  )
}

@Composable
fun ModeSelectorCard(
  selectedMode: ClickMode,
  onModeSelected: (ClickMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      ModeSegmentItem(
        label = stringResource(R.string.mode_single_point),
        icon = Icons.Rounded.Adjust,
        selected = selectedMode == ClickMode.SINGLE_POINT,
        onClick = { onModeSelected(ClickMode.SINGLE_POINT) },
        modifier = Modifier.weight(1f),
      )
      ModeSegmentItem(
        label = stringResource(R.string.mode_multi_point),
        icon = Icons.Rounded.Grain,
        selected = selectedMode == ClickMode.MULTI_POINT,
        onClick = { onModeSelected(ClickMode.MULTI_POINT) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun ModeSegmentItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.surfaceContainerLow else Color.Transparent,
    label = "segment_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
    label = "segment_border",
  )
  val contentColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primary
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    },
    label = "segment_content",
  )

  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 11.dp, horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) {
          MaterialTheme.colorScheme.onSurface
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimingConfigCard(
  uiState: AutoClickerUiState,
  onIntervalChange: (Long) -> Unit,
  onPressDurationChange: (Long) -> Unit,
  onRepeatCountChange: (Int) -> Unit,
  onStartDelayChange: (Int) -> Unit,
  onNaturalVariationChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val config = uiState.config
  val presets = listOf(100L, 250L, 500L, 1000L, 2000L)
  val tapsPerSecond = 1000.0 / config.intervalMs.coerceAtLeast(1L)
  val rateLabel = if (tapsPerSecond >= 10.0) {
    String.format(Locale.US, "%.0f/s", tapsPerSecond)
  } else {
    String.format(Locale.US, "%.1f/s", tapsPerSecond)
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Intervalo entre toques
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.config_interval_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Text(
                text = rateLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Text(
              text = AutoClickTiming.formatDurationLabel(config.intervalMs),
              style = NumericReadoutStyle,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }

        Slider(
          value = config.intervalMs.toFloat(),
          onValueChange = { raw ->
            val stepped = ((raw / 25f).roundToLong() * 25L)
              .coerceIn(AutoClickConfig.MIN_INTERVAL_MS, AutoClickConfig.MAX_INTERVAL_MS)
            onIntervalChange(stepped)
          },
          valueRange = AutoClickConfig.MIN_INTERVAL_MS.toFloat()..AutoClickConfig.MAX_INTERVAL_MS.toFloat(),
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          ),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          presets.forEach { preset ->
            CompactOptionPill(
              label = AutoClickTiming.formatDurationLabel(preset),
              selected = config.intervalMs == preset,
              onClick = { onIntervalChange(preset) },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Duración de cada toque
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.TouchApp,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.config_press_duration_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "${config.pressDurationMs} ms",
            style = NumericReadoutStyle,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Slider(
          value = config.pressDurationMs.toFloat(),
          onValueChange = { raw ->
            val stepped = ((raw / 5f).roundToLong() * 5L)
              .coerceIn(AutoClickConfig.MIN_PRESS_DURATION_MS, AutoClickConfig.MAX_PRESS_DURATION_MS)
            onPressDurationChange(stepped)
          },
          valueRange = AutoClickConfig.MIN_PRESS_DURATION_MS.toFloat()..AutoClickConfig.MAX_PRESS_DURATION_MS.toFloat(),
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          ),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Límite de repeticiones
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.config_repeats_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CompactOptionPill(
            label = stringResource(R.string.config_repeats_infinite),
            leadingIcon = Icons.Rounded.AllInclusive,
            selected = config.repeatCount == 0,
            onClick = { onRepeatCountChange(0) },
          )
          CompactOptionPill(
            label = stringResource(R.string.config_repeats_fixed),
            selected = config.repeatCount > 0,
            onClick = {
              if (config.repeatCount == 0) onRepeatCountChange(50)
            },
          )
        }

        AnimatedVisibility(
          visible = config.repeatCount > 0,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                IconButton(
                  onClick = { onRepeatCountChange((config.repeatCount - 10).coerceAtLeast(10)) },
                ) {
                  Icon(
                    Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.config_repeats_decrease_cd),
                  )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    text = "${config.repeatCount}",
                    style = NumericReadoutStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = stringResource(R.string.config_repeats_total_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(
                  onClick = { onRepeatCountChange(config.repeatCount + 10) },
                ) {
                  Icon(
                    Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.config_repeats_increase_cd),
                  )
                }
              }
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(50, 100, 500, 1000).forEach { preset ->
                CompactOptionPill(
                  label = "$preset",
                  selected = config.repeatCount == preset,
                  onClick = { onRepeatCountChange(preset) },
                )
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Cuenta regresiva al iniciar
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val delayPresets = listOf(0, 3, 5, 10)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Timer,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.config_start_delay_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = if (config.startDelaySeconds == 0) {
              stringResource(R.string.config_start_delay_none)
            } else {
              stringResource(R.string.config_start_delay_seconds, config.startDelaySeconds)
            },
            style = NumericReadoutStyle,
            color = if (config.startDelaySeconds == 0) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.primary
            },
          )
        }

        Slider(
          value = config.startDelaySeconds.toFloat(),
          onValueChange = { raw ->
            val stepped = raw.roundToInt().coerceIn(
              AutoClickConfig.MIN_START_DELAY_SECONDS,
              AutoClickConfig.MAX_START_DELAY_SECONDS,
            )
            onStartDelayChange(stepped)
          },
          valueRange = AutoClickConfig.MIN_START_DELAY_SECONDS.toFloat()..AutoClickConfig.MAX_START_DELAY_SECONDS.toFloat(),
          steps = (AutoClickConfig.MAX_START_DELAY_SECONDS - AutoClickConfig.MIN_START_DELAY_SECONDS - 1).coerceAtLeast(0),
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          ),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          delayPresets.forEach { preset ->
            CompactOptionPill(
              label = if (preset == 0) {
                stringResource(R.string.config_start_delay_none)
              } else {
                stringResource(R.string.config_start_delay_seconds, preset)
              },
              selected = config.startDelaySeconds == preset,
              onClick = { onStartDelayChange(preset) },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Variación natural
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(RoundedCornerShape(10.dp))
              .background(
                if (config.naturalVariation) {
                  MaterialTheme.colorScheme.primaryContainer
                } else {
                  MaterialTheme.colorScheme.surfaceContainer
                },
              ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.BlurOn,
              contentDescription = null,
              tint = if (config.naturalVariation) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(18.dp),
            )
          }

          Column {
            Text(
              text = stringResource(R.string.config_natural_variation_title),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.config_natural_variation_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Switch(
          checked = config.naturalVariation,
          onCheckedChange = onNaturalVariationChange,
        )
      }
    }
  }
}

@Composable
fun ReticleConfigCard(
  config: AutoClickConfig,
  onReticleSizeChange: (Int) -> Unit,
  onReticleOpacityChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      // Vista previa en vivo
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(112.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        val accentColor = MaterialTheme.colorScheme.primary
        val tickColor = MaterialTheme.colorScheme.onSurface
        val previewAlpha = (config.reticleOpacityPercent / 100f).coerceIn(0.2f, 1f)
        val scale = (config.reticleSizeDp / AutoClickConfig.DEFAULT_RETICLE_SIZE_DP.toFloat())
          .coerceIn(0.75f, 1.35f)
        Box(contentAlignment = Alignment.Center) {
          Canvas(modifier = Modifier.size(config.reticleSizeDp.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (size.minDimension / 2f) - (10.dp.toPx() * scale)
            val tickInner = baseRadius * 0.62f
            val tickOuter = baseRadius * 0.96f

            drawCircle(
              color = accentColor.copy(alpha = 0.14f * previewAlpha),
              radius = baseRadius,
              center = center,
            )
            drawCircle(
              color = accentColor.copy(alpha = previewAlpha),
              radius = baseRadius,
              center = center,
              style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
              color = tickColor.copy(alpha = 0.74f * previewAlpha),
              radius = baseRadius * 0.50f,
              center = center,
              style = Stroke(width = 1.25.dp.toPx()),
            )
            drawLine(
              color = tickColor.copy(alpha = 0.84f * previewAlpha),
              start = Offset(center.x - tickOuter, center.y),
              end = Offset(center.x - tickInner, center.y),
              strokeWidth = 1.5.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawLine(
              color = tickColor.copy(alpha = 0.84f * previewAlpha),
              start = Offset(center.x + tickInner, center.y),
              end = Offset(center.x + tickOuter, center.y),
              strokeWidth = 1.5.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawLine(
              color = tickColor.copy(alpha = 0.84f * previewAlpha),
              start = Offset(center.x, center.y - tickOuter),
              end = Offset(center.x, center.y - tickInner),
              strokeWidth = 1.5.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawLine(
              color = tickColor.copy(alpha = 0.84f * previewAlpha),
              start = Offset(center.x, center.y + tickInner),
              end = Offset(center.x, center.y + tickOuter),
              strokeWidth = 1.5.dp.toPx(),
              cap = StrokeCap.Round,
            )
            drawCircle(
              color = accentColor.copy(alpha = previewAlpha),
              radius = 2.8.dp.toPx() * scale,
              center = center,
            )
          }
          Text(
            text = stringResource(R.string.reticle_preview_label),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      // Tamaño de mira
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.FilterCenterFocus,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.reticle_size_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "${config.reticleSizeDp} dp",
            style = NumericReadoutStyle,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Slider(
          value = config.reticleSizeDp.toFloat(),
          onValueChange = { raw ->
            val stepped = ((raw / 4f).roundToInt() * 4).coerceIn(
              AutoClickConfig.MIN_RETICLE_SIZE_DP,
              AutoClickConfig.MAX_RETICLE_SIZE_DP,
            )
            onReticleSizeChange(stepped)
          },
          valueRange = AutoClickConfig.MIN_RETICLE_SIZE_DP.toFloat()..AutoClickConfig.MAX_RETICLE_SIZE_DP.toFloat(),
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          ),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      // Opacidad de mira
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Opacity,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.reticle_opacity_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "${config.reticleOpacityPercent}%",
            style = NumericReadoutStyle,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Slider(
          value = config.reticleOpacityPercent.toFloat(),
          onValueChange = { raw ->
            val stepped = ((raw / 5f).roundToInt() * 5).coerceIn(
              AutoClickConfig.MIN_RETICLE_OPACITY_PERCENT,
              AutoClickConfig.MAX_RETICLE_OPACITY_PERCENT,
            )
            onReticleOpacityChange(stepped)
          },
          valueRange = AutoClickConfig.MIN_RETICLE_OPACITY_PERCENT.toFloat()..AutoClickConfig.MAX_RETICLE_OPACITY_PERCENT.toFloat(),
          colors = SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          ),
        )
      }
    }
  }
}

@Composable
private fun CompactOptionPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
) {
  val bgColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    label = "pill_bg",
  )
  val borderColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    } else {
      MaterialTheme.colorScheme.outlineVariant
    },
    label = "pill_border",
  )
  val textColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    },
    label = "pill_text",
  )

  Surface(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(10.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = textColor,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = textColor,
      )
    }
  }
}

@Composable
fun QuickGuideCard(
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.guide_title),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      GuideStepRow(number = "1", text = stringResource(R.string.guide_step_1))
      GuideStepRow(number = "2", text = stringResource(R.string.guide_step_2))
      GuideStepRow(number = "3", text = stringResource(R.string.guide_step_3))
    }
  }
}

@Composable
private fun GuideStepRow(
  number: String,
  text: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(22.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
