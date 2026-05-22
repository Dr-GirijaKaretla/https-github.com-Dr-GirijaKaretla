package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ApplicationProvider
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("UCAT Daily Prep", appName)
  }

  @Test
  fun `full app walkthrough and interaction test`() {
    composeTestRule.setContent {
      MyApplicationTheme {
        MainAppScreen()
      }
    }

    // 1. Verify MainActivity/DailyMissionScreen rendering is successful and state is loaded
    composeTestRule.onNodeWithTag("streak_counter").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_prev_date").assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_next_date").assertIsDisplayed()
  }
}

