package com.autoclicker.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigStorageTest {

  @Test
  fun encodeAndDecodePositions_roundTripsValidPairs() {
    val original = listOf(120 to 340, 540 to 960, 0 to 15)
    val encoded = ConfigStorage.encodePositions(original)
    assertEquals("120,340;540,960;0,15", encoded)
    assertEquals(original, ConfigStorage.decodePositions(encoded))
  }

  @Test
  fun decodePositions_returnsEmptyForNullOrBlank() {
    assertTrue(ConfigStorage.decodePositions(null).isEmpty())
    assertTrue(ConfigStorage.decodePositions("").isEmpty())
    assertTrue(ConfigStorage.decodePositions("   ").isEmpty())
  }

  @Test
  fun decodePositions_skipsMalformedEntries() {
    val decoded = ConfigStorage.decodePositions("10,20;invalid;30,abc;40,50,60; 70 , 80 ")
    assertEquals(listOf(10 to 20, 70 to 80), decoded)
  }
}
