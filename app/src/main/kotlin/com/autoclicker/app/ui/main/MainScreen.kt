package com.autoclicker.app.ui.main

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.autoclicker.app.R
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.ClickMode
import com.autoclicker.app.ui.main.components.AppBrandMark
import com.autoclicker.app.ui.main.components.BottomControlBar
import com.autoclicker.app.ui.main.components.ModeSelectorCard
import com.autoclicker.app.ui.main.components.PermissionsSection
import com.autoclicker.app.ui.main.components.QuickGuideCard
import com.autoclicker.app.ui.main.components.ReticleConfigCard
import com.autoclicker.app.ui.main.components.SectionLabel
import com.autoclicker.app.ui.main.components.ServiceStatusPill
import com.autoclicker.app.ui.main.components.TimingConfigCard
import com.autoclicker.app.ui.theme.AutoClickerTheme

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
    onDisableService = viewModel::disableService,
    onModeSelected = viewModel::setMode,
    onIntervalChange = viewModel::setIntervalMs,
    onPressDurationChange = viewModel::setPressDurationMs,
    onRepeatCountChange = viewModel::setRepeatCount,
    onStartDelayChange = viewModel::setStartDelaySeconds,
    onNaturalVariationChange = viewModel::setNaturalVariation,
    onReticleSizeChange = viewModel::setReticleSizeDp,
    onReticleOpacityChange = viewModel::setReticleOpacityPercent,
    onToggleOverlay = viewModel::toggleOverlay,
    onStopClicking = viewModel::stopClicking,
    modifier = modifier,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainScreenContent(
  uiState: AutoClickerUiState,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppInfoSettings: () -> Unit,
  onRequestBatteryExemption: () -> Unit,
  onDisableService: () -> Unit,
  onModeSelected: (ClickMode) -> Unit,
  onIntervalChange: (Long) -> Unit,
  onPressDurationChange: (Long) -> Unit,
  onRepeatCountChange: (Int) -> Unit,
  onStartDelayChange: (Int) -> Unit,
  onNaturalVariationChange: (Boolean) -> Unit,
  onReticleSizeChange: (Int) -> Unit,
  onReticleOpacityChange: (Int) -> Unit,
  onToggleOverlay: () -> Unit,
  onStopClicking: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AppBrandMark()
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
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
          containerColor = MaterialTheme.colorScheme.background,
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
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      PermissionsSection(
        isAccessibilityEnabled = uiState.isAccessibilityEnabled,
        isBatteryOptimizationIgnored = uiState.isBatteryOptimizationIgnored,
        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        onOpenAppInfoSettings = onOpenAppInfoSettings,
        onRequestBatteryExemption = onRequestBatteryExemption,
        onDisableService = onDisableService,
      )

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = stringResource(R.string.section_mode))
        ModeSelectorCard(
          selectedMode = uiState.config.mode,
          onModeSelected = onModeSelected,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = stringResource(R.string.section_config))
        TimingConfigCard(
          uiState = uiState,
          onIntervalChange = onIntervalChange,
          onPressDurationChange = onPressDurationChange,
          onRepeatCountChange = onRepeatCountChange,
          onStartDelayChange = onStartDelayChange,
          onNaturalVariationChange = onNaturalVariationChange,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(text = stringResource(R.string.section_reticle))
        ReticleConfigCard(
          config = uiState.config,
          onReticleSizeChange = onReticleSizeChange,
          onReticleOpacityChange = onReticleOpacityChange,
        )
      }

      QuickGuideCard()

      Spacer(modifier = Modifier.height(6.dp))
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

@Preview(name = "Dark Mode", showBackground = true, showSystemUi = true)
@Composable
private fun MainScreenDarkPreview() {
  AutoClickerTheme(darkTheme = true) {
    MainScreenContent(
      uiState = AutoClickerUiState(
        isAccessibilityEnabled = true,
        isBatteryOptimizationIgnored = false,
        config = AutoClickConfig(intervalMs = 250L, repeatCount = 0, naturalVariation = true),
      ),
      onOpenAccessibilitySettings = {},
      onOpenAppInfoSettings = {},
      onRequestBatteryExemption = {},
      onDisableService = {},
      onModeSelected = {},
      onIntervalChange = {},
      onPressDurationChange = {},
      onRepeatCountChange = {},
      onStartDelayChange = {},
      onNaturalVariationChange = {},
      onReticleSizeChange = {},
      onReticleOpacityChange = {},
      onToggleOverlay = {},
      onStopClicking = {},
    )
  }
}

@Preview(name = "Light Mode", showBackground = true, showSystemUi = true)
@Composable
private fun MainScreenLightPreview() {
  AutoClickerTheme(darkTheme = false) {
    MainScreenContent(
      uiState = AutoClickerUiState(
        isAccessibilityEnabled = false,
        isBatteryOptimizationIgnored = false,
        config = AutoClickConfig(intervalMs = 500L, repeatCount = 50, naturalVariation = false),
      ),
      onOpenAccessibilitySettings = {},
      onOpenAppInfoSettings = {},
      onRequestBatteryExemption = {},
      onDisableService = {},
      onModeSelected = {},
      onIntervalChange = {},
      onPressDurationChange = {},
      onRepeatCountChange = {},
      onStartDelayChange = {},
      onNaturalVariationChange = {},
      onReticleSizeChange = {},
      onReticleOpacityChange = {},
      onToggleOverlay = {},
      onStopClicking = {},
    )
  }
}
