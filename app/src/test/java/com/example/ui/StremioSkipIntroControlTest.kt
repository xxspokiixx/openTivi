package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.screens.StremioSkipIntroControl
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StremioSkipIntroControlTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `skip intro control shows label and calls skip and dismiss`() {
    var skipped = 0
    var dismissed = 0
    composeRule.setContent {
      StremioSkipIntroControl(
        label = "Skip Intro",
        dismissLabel = "Dismiss",
        onSkip = { skipped++ },
        onDismiss = { dismissed++ },
      )
    }
    composeRule.onNodeWithText("Skip Intro").assertIsDisplayed()
    composeRule.onNodeWithTag("skip_intro_button").performClick()
    composeRule.onNodeWithTag("skip_intro_dismiss").performClick()
    assertEquals(1, skipped)
    assertEquals(1, dismissed)
  }
}
