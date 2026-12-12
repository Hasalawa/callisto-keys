package com.callisto.keys

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CallistoAppInstrumentationTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun init() {
        hiltRule.inject()
    }

    @Test
    fun onboardingNavigationSettingsPersistenceAndAboutFlow() {
        // Wait for splash screen to route to Onboarding (fresh install) or Dashboard
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Welcome to Callisto Keys").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("KEYBOARD STATUS").fetchSemanticsNodes().isNotEmpty()
        }

        // If on Onboarding, verify instructions & privacy card, then advance to Dashboard
        if (composeRule.onAllNodesWithText("Welcome to Callisto Keys").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Privacy by Architecture").performScrollTo().assertIsDisplayed()
            val continueBtn = if (composeRule.onAllNodesWithText("Open Dashboard").fetchSemanticsNodes().isNotEmpty()) {
                composeRule.onNodeWithText("Open Dashboard")
            } else {
                composeRule.onNodeWithText("Continue to Dashboard")
            }
            continueBtn.performScrollTo().performClick()
        }

        // Verify Dashboard displays status, typing sandbox, and preview
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("KEYBOARD STATUS").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("TYPING SANDBOX").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("LIVE KEYBOARD PREVIEW").performScrollTo().assertIsDisplayed()

        // Navigate to Settings
        composeRule.onNodeWithText("Keyboard Settings").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Sound on keypress").fetchSemanticsNodes().isNotEmpty()
        }

        // Change height preset to Tall and toggle sound
        composeRule.onNodeWithText("Tall").performScrollTo().performClick()
        composeRule.onNodeWithText("Sound on keypress").performScrollTo().performClick()

        // Navigate back to Dashboard and check updated preview subtitle reflects Tall (284dp)
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("LIVE KEYBOARD PREVIEW").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Callisto Graphite · Tall (284dp)", substring = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Navigate to About & Privacy
        composeRule.onNodeWithText("About & Privacy").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Privacy Principles").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("com.callisto.keys").performScrollTo().assertIsDisplayed()
    }
}
