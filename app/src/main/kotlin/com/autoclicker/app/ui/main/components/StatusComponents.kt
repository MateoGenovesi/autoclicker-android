package com.autoclicker.app.ui.main.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autoclicker.app.R
import com.autoclicker.app.ui.theme.StatusActiveColor
import com.autoclicker.app.ui.theme.StatusWarningColor

@Composable
fun AppBrandMark(
  modifier: Modifier = Modifier,
) {
  val accentColor = MaterialTheme.colorScheme.primary
  val containerColor = MaterialTheme.colorScheme.primaryContainer
  val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)

  Surface(
    modifier = modifier.size(34.dp),
    shape = RoundedCornerShape(10.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Canvas(modifier = Modifier.padding(6.dp)) {
      val center = Offset(size.width / 2f, size.height / 2f)
      val outerRadius = size.minDimension * 0.46f
      val midRadius = size.minDimension * 0.29f

      drawCircle(
        color = accentColor.copy(alpha = 0.35f),
        radius = outerRadius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
      )
      drawCircle(
        color = accentColor.copy(alpha = 0.7f),
        radius = midRadius,
        center = center,
        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
      )
      drawCircle(
        color = accentColor,
        radius = 2.8.dp.toPx(),
        center = center,
      )
    }
  }
}

@Composable
fun ServiceStatusPill(
  isEnabled: Boolean,
  isClicking: Boolean,
  modifier: Modifier = Modifier,
) {
  val (label, dotColor, bgColor, borderColor) = when {
    isClicking -> StatusBadgeColors(
      label = stringResource(R.string.status_active),
      dot = StatusActiveColor,
      background = StatusActiveColor.copy(alpha = 0.14f),
      border = StatusActiveColor.copy(alpha = 0.35f),
    )
    isEnabled -> StatusBadgeColors(
      label = stringResource(R.string.status_ready),
      dot = StatusActiveColor,
      background = StatusActiveColor.copy(alpha = 0.10f),
      border = StatusActiveColor.copy(alpha = 0.24f),
    )
    else -> StatusBadgeColors(
      label = stringResource(R.string.status_no_permission),
      dot = StatusWarningColor,
      background = StatusWarningColor.copy(alpha = 0.12f),
      border = StatusWarningColor.copy(alpha = 0.30f),
    )
  }

  val dotAlpha = if (isClicking) {
    val transition = rememberInfiniteTransition(label = "status_pulse")
    transition.animateFloat(
      initialValue = 1f,
      targetValue = 0.35f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 700),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "pulse_alpha",
    ).value
  } else {
    1f
  }

  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(7.dp)
          .clip(CircleShape)
          .background(dotColor.copy(alpha = dotAlpha)),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

private data class StatusBadgeColors(
  val label: String,
  val dot: Color,
  val background: Color,
  val border: Color,
)

@Composable
fun PermissionsSection(
  isAccessibilityEnabled: Boolean,
  isBatteryOptimizationIgnored: Boolean,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppInfoSettings: () -> Unit,
  onRequestBatteryExemption: () -> Unit,
  onDisableService: () -> Unit,
  modifier: Modifier = Modifier,
) {
  // Automatically expand when required permission is missing,
  // and collapse cleanly once Accessibility is granted.
  var isExpanded by rememberSaveable { mutableStateOf(!isAccessibilityEnabled) }
  var showRestrictedHelp by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(isAccessibilityEnabled) {
    if (!isAccessibilityEnabled) {
      isExpanded = true
    } else {
      isExpanded = false
    }
  }

  val chevronRotation by animateFloatAsState(
    targetValue = if (isExpanded) 180f else 0f,
    label = "permissions_chevron",
  )

  val allReady = isAccessibilityEnabled && isBatteryOptimizationIgnored
  val summaryAccent = when {
    !isAccessibilityEnabled -> StatusWarningColor
    allReady -> StatusActiveColor
    else -> MaterialTheme.colorScheme.primary
  }
  val summaryText = when {
    !isAccessibilityEnabled -> stringResource(R.string.permissions_summary_missing)
    allReady -> stringResource(R.string.permissions_summary_ready)
    else -> stringResource(R.string.permissions_summary_partial)
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .animateContentSize(),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(
      width = 1.dp,
      color = if (!isAccessibilityEnabled) {
        StatusWarningColor.copy(alpha = 0.45f)
      } else {
        MaterialTheme.colorScheme.outlineVariant
      },
    ),
  ) {
    Column {
      // Compact collapsible header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable { isExpanded = !isExpanded }
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(summaryAccent.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isAccessibilityEnabled) {
              Icons.Rounded.CheckCircle
            } else {
              Icons.Rounded.WarningAmber
            },
            contentDescription = null,
            tint = summaryAccent,
            modifier = Modifier.size(18.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.permissions_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = summaryText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Icon(
          imageVector = Icons.Rounded.ExpandMore,
          contentDescription = if (isExpanded) {
            stringResource(R.string.permissions_cd_collapse)
          } else {
            stringResource(R.string.permissions_cd_expand)
          },
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .size(20.dp)
            .rotate(chevronRotation),
        )
      }

      AnimatedVisibility(
        visible = isExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // 1. Accessibility Service (Required)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AccessibilityNew,
              contentDescription = null,
              tint = if (isAccessibilityEnabled) {
                StatusActiveColor
              } else {
                MaterialTheme.colorScheme.primary
              },
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.permissions_accessibility_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isAccessibilityEnabled) {
                  stringResource(R.string.permissions_accessibility_granted)
                } else {
                  stringResource(R.string.permissions_accessibility_missing)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FilledTonalButton(
              onClick = onOpenAccessibilitySettings,
              shape = RoundedCornerShape(10.dp),
            ) {
              Text(
                text = if (isAccessibilityEnabled) {
                  stringResource(R.string.permissions_action_settings)
                } else {
                  stringResource(R.string.permissions_action_enable)
                },
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }

          if (isAccessibilityEnabled) {
            OutlinedButton(
              onClick = onDisableService,
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
            ) {
              Text(
                text = stringResource(R.string.permissions_disable_service),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }

          if (!isAccessibilityEnabled) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Info,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = stringResource(R.string.permissions_restricted_title),
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  TextButton(onClick = { showRestrictedHelp = !showRestrictedHelp }) {
                    Text(
                      text = if (showRestrictedHelp) {
                        stringResource(R.string.permissions_restricted_hide)
                      } else {
                        stringResource(R.string.permissions_restricted_show)
                      },
                      style = MaterialTheme.typography.labelMedium,
                    )
                  }
                }

                AnimatedVisibility(visible = showRestrictedHelp) {
                  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text = stringResource(R.string.permissions_restricted_body),
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                      onClick = onOpenAppInfoSettings,
                      shape = RoundedCornerShape(10.dp),
                    ) {
                      Text(stringResource(R.string.permissions_open_app_info))
                    }
                  }
                }
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

          // 2. Battery Optimization (Optional)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.BatteryChargingFull,
              contentDescription = null,
              tint = if (isBatteryOptimizationIgnored) {
                StatusActiveColor
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.permissions_battery_title),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (isBatteryOptimizationIgnored) {
                  stringResource(R.string.permissions_battery_granted)
                } else {
                  stringResource(R.string.permissions_battery_missing)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (!isBatteryOptimizationIgnored) {
              OutlinedButton(
                onClick = onRequestBatteryExemption,
                shape = RoundedCornerShape(10.dp),
              ) {
                Text(
                  text = stringResource(R.string.permissions_action_allow),
                  style = MaterialTheme.typography.labelLarge,
                )
              }
            } else {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = stringResource(R.string.permissions_battery_allowed_cd),
                  tint = StatusActiveColor,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                  text = stringResource(R.string.status_ready),
                  style = MaterialTheme.typography.labelMedium,
                  color = StatusActiveColor,
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(0.dp))
        }
      }
    }
  }
}
