package com.autoclicker.app.ui.main

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.AutoClickTiming
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.ui.theme.AutoClickerTheme
import com.autoclicker.app.ui.theme.StatusActiveColor
import com.autoclicker.app.ui.theme.StatusWarningColor
import kotlin.math.roundToLong

@Composable
fun MainScreen(
  modifier: Modifier = Modifier,
  viewModel: MainScreenViewModel = viewModel(),
) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
    viewModel.refreshSystemPermissions(context)
  }

  MainScreenContent(
    uiState = uiState,
    onOpenAccessibilitySettings = { openAccessibilitySettings(context) },
    onOpenAppInfoSettings = { openAppInfoSettings(context) },
    onRequestBatteryExemption = { requestBatteryOptimizationExemption(context) },
    onModeSelected = viewModel::setMode,
    onIntervalChange = viewModel::setIntervalMs,
    onPressDurationChange = viewModel::setPressDurationMs,
    onRepeatCountChange = viewModel::setRepeatCount,
    onNaturalVariationChange = viewModel::setNaturalVariation,
    onToggleOverlay = viewModel::toggleOverlay,
    onStopClicking = viewModel::stopClicking,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MainScreenContent(
  uiState: AutoClickerUiState,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppInfoSettings: () -> Unit,
  onRequestBatteryExemption: () -> Unit,
  onModeSelected: (ClickMode) -> Unit,
  onIntervalChange: (Long) -> Unit,
  onPressDurationChange: (Long) -> Unit,
  onRepeatCountChange: (Int) -> Unit,
  onNaturalVariationChange: (Boolean) -> Unit,
  onToggleOverlay: () -> Unit,
  onStopClicking: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.TouchApp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
              )
            }
            Text(
              text = "AutoClicker",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
        },
        actions = {
          ServiceStatusPill(
            isEnabled = uiState.isAccessibilityEnabled,
            isClicking = uiState.isClicking,
            modifier = Modifier.padding(end = 16.dp),
          )
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
      )
    },
    bottomBar = {
      BottomControlBar(
        uiState = uiState,
        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        onToggleOverlay = onToggleOverlay,
        onStopClicking = onStopClicking,
      )
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      PermissionsCard(
        isAccessibilityEnabled = uiState.isAccessibilityEnabled,
        isBatteryOptimizationIgnored = uiState.isBatteryOptimizationIgnored,
        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        onOpenAppInfoSettings = onOpenAppInfoSettings,
        onRequestBatteryExemption = onRequestBatteryExemption,
      )

      ModeAndTimingCard(
        uiState = uiState,
        onModeSelected = onModeSelected,
        onIntervalChange = onIntervalChange,
        onPressDurationChange = onPressDurationChange,
        onRepeatCountChange = onRepeatCountChange,
        onNaturalVariationChange = onNaturalVariationChange,
      )

      UsageHintCard()
      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun ServiceStatusPill(
  isEnabled: Boolean,
  isClicking: Boolean,
  modifier: Modifier = Modifier,
) {
  val (label, dotColor, bgColor) = when {
    isClicking -> Triple(
      "Activo",
      StatusActiveColor,
      StatusActiveColor.copy(alpha = 0.14f),
    )
    isEnabled -> Triple(
      "Listo",
      StatusActiveColor,
      StatusActiveColor.copy(alpha = 0.12f),
    )
    else -> Triple(
      "Sin permiso",
      StatusWarningColor,
      StatusWarningColor.copy(alpha = 0.14f),
    )
  }

  Surface(
    modifier = modifier,
    shape = CircleShape,
    color = bgColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(8.dp)
          .clip(CircleShape)
          .background(dotColor),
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

@Composable
private fun PermissionsCard(
  isAccessibilityEnabled: Boolean,
  isBatteryOptimizationIgnored: Boolean,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppInfoSettings: () -> Unit,
  onRequestBatteryExemption: () -> Unit,
) {
  var showRestrictedHelp by remember { mutableStateOf(false) }

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Permisos del sistema",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )

      // 1. Servicio de Accesibilidad (Requerido)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.AccessibilityNew,
          contentDescription = null,
          tint = if (isAccessibilityEnabled) StatusActiveColor else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Accesibilidad",
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.Medium,
            )
            Icon(
              imageVector = if (isAccessibilityEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = if (isAccessibilityEnabled) StatusActiveColor else StatusWarningColor,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = if (isAccessibilityEnabled) {
              "Permiso concedido para toques y panel flotante."
            } else {
              "Necesario para simular toques y mostrar controles sobre otras apps."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FilledTonalButton(onClick = onOpenAccessibilitySettings) {
          Text(if (isAccessibilityEnabled) "Ajustes" else "Activar")
        }
      }

      if (!isAccessibilityEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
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
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "¿Bloqueado en Android 13+?",
                  style = MaterialTheme.typography.labelLarge,
                )
              }
              TextButton(onClick = { showRestrictedHelp = !showRestrictedHelp }) {
                Text(if (showRestrictedHelp) "Ocultar" else "Ver cómo")
              }
            }

            AnimatedVisibility(visible = showRestrictedHelp) {
              Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Si instalaste el APK manualmente, abre Información de la app → menú ⋮ (arriba a la derecha) → Permitir configuración restringida, y luego vuelve a Accesibilidad.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onOpenAppInfoSettings) {
                  Text("Abrir Info de la app")
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // 2. Optimización de batería (Recomendado)
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.BatteryChargingFull,
          contentDescription = null,
          tint = if (isBatteryOptimizationIgnored) StatusActiveColor else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Segundo plano sin restricciones",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = if (isBatteryOptimizationIgnored) {
              "Optimización de batería desactivada."
            } else {
              "Recomendado para evitar cortes en sesiones largas."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (!isBatteryOptimizationIgnored) {
          OutlinedButton(onClick = onRequestBatteryExemption) {
            Text("Permitir")
          }
        } else {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Permitido",
            tint = StatusActiveColor,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ModeAndTimingCard(
  uiState: AutoClickerUiState,
  onModeSelected: (ClickMode) -> Unit,
  onIntervalChange: (Long) -> Unit,
  onPressDurationChange: (Long) -> Unit,
  onRepeatCountChange: (Int) -> Unit,
  onNaturalVariationChange: (Boolean) -> Unit,
) {
  val config = uiState.config
  val presets = listOf(100L, 250L, 500L, 1000L, 2000L)

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "Configuración de toques",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
      }

      // Modo de clic: Un punto vs Multi-punto
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Modo",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          SegmentedButton(
            selected = config.mode == ClickMode.SINGLE_POINT,
            onClick = { onModeSelected(ClickMode.SINGLE_POINT) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          ) {
            Text("Un punto")
          }
          SegmentedButton(
            selected = config.mode == ClickMode.MULTI_POINT,
            onClick = { onModeSelected(ClickMode.MULTI_POINT) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          ) {
            Text("Multi-punto")
          }
        }
      }

      // Intervalo entre toques
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Intervalo entre toques",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = AutoClickTiming.formatDurationLabel(config.intervalMs),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Slider(
          value = config.intervalMs.toFloat(),
          onValueChange = { raw ->
            val stepped = ((raw / 25f).roundToLong() * 25L)
              .coerceIn(AutoClickConfig.MIN_INTERVAL_MS, AutoClickConfig.MAX_INTERVAL_MS)
            onIntervalChange(stepped)
          },
          valueRange = AutoClickConfig.MIN_INTERVAL_MS.toFloat()..AutoClickConfig.MAX_INTERVAL_MS.toFloat(),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          presets.forEach { preset ->
            FilterChip(
              selected = config.intervalMs == preset,
              onClick = { onIntervalChange(preset) },
              label = { Text(AutoClickTiming.formatDurationLabel(preset)) },
            )
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Duración de pulsación
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Duración de cada toque",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "${config.pressDurationMs} ms",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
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
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Límite de repeticiones
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Límite de repeticiones",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = config.repeatCount == 0,
            onClick = { onRepeatCountChange(0) },
            label = { Text("Infinito") },
          )
          FilterChip(
            selected = config.repeatCount > 0,
            onClick = {
              if (config.repeatCount == 0) onRepeatCountChange(50)
            },
            label = { Text("Cantidad fija") },
          )
          if (config.repeatCount > 0) {
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
              onClick = { onRepeatCountChange((config.repeatCount - 10).coerceAtLeast(10)) },
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "Disminuir")
            }
            Text(
              text = "${config.repeatCount}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            IconButton(
              onClick = { onRepeatCountChange(config.repeatCount + 10) },
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Aumentar")
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

      // Variación natural
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
          Text(
            text = "Variación natural",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Añade un ligero desfase aleatorio en tiempo y posición.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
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
private fun UsageHintCard() {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "Cómo funciona",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "1. Activa el servicio de Accesibilidad.\n" +
          "2. Toca \"Mostrar panel flotante\" y abre tu juego o app.\n" +
          "3. Arrastra el círculo objetivo al lugar deseado y pulsa Play.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun BottomControlBar(
  uiState: AutoClickerUiState,
  onOpenAccessibilitySettings: () -> Unit,
  onToggleOverlay: () -> Unit,
  onStopClicking: () -> Unit,
) {
  Surface(
    tonalElevation = 3.dp,
    shadowElevation = 8.dp,
    color = MaterialTheme.colorScheme.surfaceContainerHigh,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (uiState.isClicking) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Toques realizados: ${uiState.completedClicks}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = StatusActiveColor,
          )
          Text(
            text = "${uiState.targetCount} punto(s)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      when {
        !uiState.isAccessibilityEnabled -> {
          Button(
            onClick = onOpenAccessibilitySettings,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(Icons.Rounded.AccessibilityNew, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Activar servicio de Accesibilidad")
          }
        }
        uiState.isClicking -> {
          Button(
            onClick = onStopClicking,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFFD93848),
              contentColor = Color.White,
            ),
          ) {
            Icon(Icons.Rounded.Stop, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Detener toques")
          }
        }
        else -> {
          Button(
            onClick = onToggleOverlay,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp),
          ) {
            Icon(
              imageVector = if (uiState.isOverlayVisible) Icons.Rounded.LayersClear else Icons.Rounded.Layers,
              contentDescription = null,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              if (uiState.isOverlayVisible) "Ocultar panel flotante" else "Mostrar panel flotante",
            )
          }
        }
      }
    }
  }
}

private fun openAccessibilitySettings(context: Context) {
  val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(intent)
}

private fun openAppInfoSettings(context: Context) {
  val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
    data = Uri.fromParts("package", context.packageName, null)
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  context.startActivity(intent)
}

@SuppressLint("BatteryLife")
private fun requestBatteryOptimizationExemption(context: Context) {
  val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
    data = Uri.parse("package:${context.packageName}")
    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
  }
  runCatching {
    context.startActivity(directIntent)
  }.onFailure {
    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(fallback)
  }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun MainScreenPreview() {
  AutoClickerTheme(darkTheme = true, dynamicColor = false) {
    MainScreenContent(
      uiState = AutoClickerUiState(
        isAccessibilityEnabled = true,
        isBatteryOptimizationIgnored = false,
        config = AutoClickConfig(intervalMs = 250L, repeatCount = 0, naturalVariation = true),
      ),
      onOpenAccessibilitySettings = {},
      onOpenAppInfoSettings = {},
      onRequestBatteryExemption = {},
      onModeSelected = {},
      onIntervalChange = {},
      onPressDurationChange = {},
      onRepeatCountChange = {},
      onNaturalVariationChange = {},
      onToggleOverlay = {},
      onStopClicking = {},
    )
  }
}
