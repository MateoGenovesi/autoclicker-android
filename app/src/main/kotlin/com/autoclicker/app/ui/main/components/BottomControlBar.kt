package com.autoclicker.app.ui.main.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autoclicker.app.R
import com.autoclicker.app.ui.main.AutoClickerUiState
import com.autoclicker.app.ui.theme.NumericReadoutStyle
import com.autoclicker.app.ui.theme.StatusActiveColor

@Composable
fun BottomControlBar(
  uiState: AutoClickerUiState,
  onOpenAccessibilitySettings: () -> Unit,
  onToggleOverlay: () -> Unit,
  onStopClicking: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AnimatedVisibility(
          visible = uiState.isClicking,
          enter = expandVertically() + fadeIn(),
          exit = shrinkVertically() + fadeOut(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(StatusActiveColor),
              )
              Text(
                text = if (uiState.countdownSeconds > 0) {
                  stringResource(R.string.bottom_starting_in, uiState.countdownSeconds)
                } else {
                  stringResource(R.string.bottom_running)
                },
                style = MaterialTheme.typography.labelLarge,
                color = StatusActiveColor,
              )
            }
            Text(
              text = if (uiState.countdownSeconds > 0) {
                stringResource(R.string.bottom_countdown_label)
              } else {
                stringResource(
                  R.string.bottom_clicks_and_targets,
                  uiState.completedClicks,
                  uiState.targetCount,
                )
              },
              style = NumericReadoutStyle.copy(
                fontSize = MaterialTheme.typography.labelLarge.fontSize,
                fontWeight = FontWeight.Medium,
              ),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        when {
          !uiState.isAccessibilityEnabled -> {
            Button(
              onClick = onOpenAccessibilitySettings,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            ) {
              Icon(
                imageVector = Icons.Rounded.AccessibilityNew,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.bottom_enable_accessibility),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
          uiState.isClicking -> {
            Button(
              onClick = onStopClicking,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
            ) {
              Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.bottom_stop_clicking),
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
          else -> {
            Button(
              onClick = onToggleOverlay,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.isOverlayVisible) {
                  MaterialTheme.colorScheme.secondaryContainer
                } else {
                  MaterialTheme.colorScheme.primary
                },
                contentColor = if (uiState.isOverlayVisible) {
                  MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                  MaterialTheme.colorScheme.onPrimary
                },
              ),
            ) {
              Icon(
                imageVector = if (uiState.isOverlayVisible) {
                  Icons.Rounded.LayersClear
                } else {
                  Icons.Rounded.Layers
                },
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = if (uiState.isOverlayVisible) {
                  stringResource(R.string.bottom_hide_overlay)
                } else {
                  stringResource(R.string.bottom_show_overlay)
                },
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }
  }
}
