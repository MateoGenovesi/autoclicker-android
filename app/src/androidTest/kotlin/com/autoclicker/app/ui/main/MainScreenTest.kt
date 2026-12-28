package com.autoclicker.app.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.ui.theme.AutoClickerTheme
import org.junit.Rule
import org.junit.Test

class MainScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun accessibilityDisabled_showsActivationButton() {
    composeTestRule.setContent {
      AutoClickerTheme(dynamicColor = false) {
        MainScreenContent(
          uiState = AutoClickerUiState(
            isAccessibilityEnabled = false,
            config = AutoClickConfig(),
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

    composeTestRule.onNodeWithText("Activar servicio de Accesibilidad").assertExists()
  }
}
