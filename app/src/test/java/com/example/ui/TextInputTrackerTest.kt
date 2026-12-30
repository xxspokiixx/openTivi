package com.example.ui

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextInputTrackerTest {
  private val fieldA = Any()
  private val fieldB = Any()

  @After
  fun tearDown() {
    TextInputTracker.release(fieldA)
    TextInputTracker.release(fieldB)
  }

  @Test
  fun activeOnlyWhileAnyTextFieldIsFocused() {
    assertFalse(TextInputTracker.isActive)
    TextInputTracker.onChange(fieldA, true)
    assertTrue(TextInputTracker.isActive)
    TextInputTracker.onChange(fieldB, true)
    TextInputTracker.onChange(fieldA, false)
    assertTrue(TextInputTracker.isActive)
    TextInputTracker.onChange(fieldB, false)
    assertFalse(TextInputTracker.isActive)
  }

  @Test
  fun releaseClearsFocusForDisposedField() {
    TextInputTracker.onChange(fieldA, true)
    TextInputTracker.release(fieldA)
    assertFalse(TextInputTracker.isActive)
  }
}
