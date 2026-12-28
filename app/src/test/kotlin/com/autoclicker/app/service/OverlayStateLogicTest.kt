package com.autoclicker.app.service

import com.autoclicker.app.data.AutoClickConfig
import com.autoclicker.app.data.ClickMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayStateLogicTest {

  @Test
  fun shouldReloadTargetsForMode_returnsTrueWhenTargetsEmptyOrModeChanged() {
    assertTrue(
      OverlayStateLogic.shouldReloadTargetsForMode(
        currentMode = null,
        newMode = ClickMode.SINGLE_POINT,
        targetsEmpty = false,
      ),
    )
    assertTrue(
      OverlayStateLogic.shouldReloadTargetsForMode(
        currentMode = ClickMode.SINGLE_POINT,
        newMode = ClickMode.MULTI_POINT,
        targetsEmpty = false,
      ),
    )
    assertTrue(
      OverlayStateLogic.shouldReloadTargetsForMode(
        currentMode = ClickMode.SINGLE_POINT,
        newMode = ClickMode.SINGLE_POINT,
        targetsEmpty = true,
      ),
    )
    assertFalse(
      OverlayStateLogic.shouldReloadTargetsForMode(
        currentMode = ClickMode.MULTI_POINT,
        newMode = ClickMode.MULTI_POINT,
        targetsEmpty = false,
      ),
    )
  }

  @Test
  fun selectPositionsToRestore_limitsSinglePointToOne() {
    val saved = listOf(100 to 200, 300 to 400, 500 to 600)
    assertEquals(
      listOf(100 to 200),
      OverlayStateLogic.selectPositionsToRestore(ClickMode.SINGLE_POINT, saved),
    )
  }

  @Test
  fun selectPositionsToRestore_capsMultiPointAtMaxTargets() {
    val saved = (1..15).map { it * 10 to it * 20 }
    val restored = OverlayStateLogic.selectPositionsToRestore(ClickMode.MULTI_POINT, saved)
    assertEquals(AutoClickConfig.MAX_TARGETS, restored.size)
    assertEquals(saved.take(AutoClickConfig.MAX_TARGETS), restored)
  }

  @Test
  fun resolveCounterDisplay_showsCountdownEvenWhenCollapsed() {
    val display = OverlayStateLogic.resolveCounterDisplay(
      isCollapsed = true,
      countdownSeconds = 3,
      clickCount = 42L,
    )
    assertTrue(display.visible)
    assertTrue(display.isCountdown)
    assertEquals("3s", display.text)
  }

  @Test
  fun resolveCounterDisplay_showsCountdownWhenExpanded() {
    val display = OverlayStateLogic.resolveCounterDisplay(
      isCollapsed = false,
      countdownSeconds = 1,
      clickCount = 0L,
    )
    assertTrue(display.visible)
    assertTrue(display.isCountdown)
    assertEquals("1s", display.text)
  }

  @Test
  fun resolveCounterDisplay_hidesClickCountWhenCollapsedAndNoCountdown() {
    val display = OverlayStateLogic.resolveCounterDisplay(
      isCollapsed = true,
      countdownSeconds = 0,
      clickCount = 17L,
    )
    assertFalse(display.visible)
    assertFalse(display.isCountdown)
    assertEquals("17", display.text)
  }

  @Test
  fun resolveCounterDisplay_showsClickCountWhenExpandedAndNoCountdown() {
    val display = OverlayStateLogic.resolveCounterDisplay(
      isCollapsed = false,
      countdownSeconds = 0,
      clickCount = 17L,
    )
    assertTrue(display.visible)
    assertFalse(display.isCountdown)
    assertEquals("17", display.text)
  }

  @Test
  fun resolveCounterDisplay_treatsNegativeCountdownAsInactive() {
    val display = OverlayStateLogic.resolveCounterDisplay(
      isCollapsed = true,
      countdownSeconds = -2,
      clickCount = 5L,
    )
    assertFalse(display.visible)
    assertFalse(display.isCountdown)
    assertEquals("5", display.text)
  }
}
