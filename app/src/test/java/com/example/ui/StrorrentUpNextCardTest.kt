package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.screens.StrorrentUpNextCard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StrorrentUpNextCardTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `up next card shows show name episode label and actions`() {
    var played = 0
    var dismissed = 0
    composeRule.setContent {
      StrorrentUpNextCard(
        showName = "Harry Potter",
        episodeLabel = "S1E2 • Episode 2",
        imageUrl = "",
        onPlay = { played++ },
        onDismiss = { dismissed++ },
      )
    }
    composeRule.onNodeWithText("Harry Potter").assertIsDisplayed()
    composeRule.onNodeWithText("S1E2 • Episode 2").assertIsDisplayed()
    composeRule.onNodeWithTag("strorrent_up_next_play").performClick()
    composeRule.onNodeWithTag("strorrent_up_next_close").performClick()
    assertEquals(1, played)
    assertEquals(1, dismissed)
  }
}
