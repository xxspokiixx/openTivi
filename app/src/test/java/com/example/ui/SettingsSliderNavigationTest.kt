package com.example.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.example.ui.screens.TvSliderRow
import com.example.ui.theme.LocalTvPalette
import com.example.ui.theme.TvPalette
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsSliderNavigationTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `up down navigate and left right adjust only after enter edit mode`() {
    var value = 100f
    var commits = 0
    composeRule.setContent {
      var draft by remember { mutableStateOf(100f) }
      CompositionLocalProvider(LocalTvPalette provides TvPalette()) {
        Column {
          TvSliderRow(
            label = "Font size",
            valueText = "${draft.roundToInt()}%",
            value = draft,
            onValueChange = {
              draft = it
              value = it
            },
            onCommit = { commits++ },
            valueRange = 75f..150f,
            step = 5f,
            steps = 14,
            tag = "app_font",
          )
          Button(onClick = {}, modifier = Modifier.testTag("below")) { Text("Below") }
        }
      }
    }
    val slider = composeRule.onNodeWithTag("app_font")
    slider.requestFocus()

    // Outside edit mode arrows never change the bar.
    slider.performKeyInput { pressKey(Key.DirectionLeft) }
    slider.performKeyInput { pressKey(Key.DirectionRight) }
    assertEquals(100f, value)
    assertEquals(0, commits)

    // Up/Down leave the field instead of adjusting it.
    slider.performKeyInput { pressKey(Key.DirectionDown) }
    slider.assertIsNotFocused()
    assertEquals(100f, value)

    slider.requestFocus()
    // OK enters edit mode; Left/Right adjust; OK commits and leaves edit mode.
    slider.performKeyInput { pressKey(Key.DirectionCenter) }
    slider.performKeyInput { pressKey(Key.DirectionLeft) }
    assertEquals(95f, value)
    slider.performKeyInput { pressKey(Key.DirectionRight) }
    slider.performKeyInput { pressKey(Key.DirectionRight) }
    assertEquals(105f, value)
    slider.performKeyInput { pressKey(Key.DirectionCenter) }
    assertEquals(1, commits)

    // After leaving edit mode, Right no longer adjusts the bar.
    slider.performKeyInput { pressKey(Key.DirectionRight) }
    assertEquals(105f, value)
    assertEquals(1, commits)

    // Entering edit again and pressing Down exits edit and lets focus move.
    slider.requestFocus()
    slider.performKeyInput { pressKey(Key.DirectionCenter) }
    slider.performKeyInput { pressKey(Key.DirectionLeft) }
    assertEquals(100f, value)
    slider.performKeyInput { pressKey(Key.DirectionDown) }
    slider.assertIsNotFocused()
    assertEquals(2, commits)
  }
}
