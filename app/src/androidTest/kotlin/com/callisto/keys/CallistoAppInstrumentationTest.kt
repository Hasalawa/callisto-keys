package com.callisto.keys

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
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
    fun onboardingThemeStoreCustomStudioSettingsPersistenceAndAboutFlow() {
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

        // Verify Dashboard displays status, typing sandbox, and live preview
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("KEYBOARD STATUS").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("TYPING SANDBOX").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("LIVE KEYBOARD PREVIEW").performScrollTo().assertIsDisplayed()

        // Navigate to Theme Store, verify built-in themes, and apply Minimal Light
        composeRule.onNodeWithText("Theme Store").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Minimal Light").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Aurora").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Minimal Light").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Apply Theme").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Apply Theme").performClick()

        // Navigate to Custom Theme Studio, create & save a custom theme
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Open Custom Theme Studio").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Open Custom Theme Studio").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Save & Apply Theme").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Theme name").performScrollTo().performTextReplacement("Instrumentation Neon")
        composeRule.onNodeWithText("Save & Apply Theme").performClick()

        // Wait until Studio saves into Room and pops back to Theme Store showing the new custom theme
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Open Custom Theme Studio").fetchSemanticsNodes().isNotEmpty() &&
                composeRule.onAllNodesWithText("Instrumentation Neon").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("LIVE KEYBOARD PREVIEW").fetchSemanticsNodes().isNotEmpty()
        }

        // Navigate to Settings, change height to Tall + key shape + toggle sound
        composeRule.onNodeWithText("Keyboard Settings").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Sound on keypress").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tall").performScrollTo().performClick()
        composeRule.onNodeWithText("Squared").performScrollTo().performClick()
        composeRule.onNodeWithText("Sound on keypress").performScrollTo().performClick()
        composeRule.onNodeWithText("Balanced").performScrollTo().performClick()
        composeRule.onNodeWithText("Enable AI suggestions").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Enable voice typing").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Keep listening until stopped").performScrollTo().performClick()
        composeRule.onNodeWithText("Show partial transcription").performScrollTo().performClick()

        // Navigate to Personal Dictionary, add "CallistoCustom", search for it, then return to Settings
        composeRule.onNodeWithText("Personal Dictionary").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Custom word or name").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Custom word or name").performTextReplacement("CallistoCustom")
        composeRule.onNodeWithText("Add Word").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("CallistoCustom").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Keyboard Settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify Clipboard settings section and Text Snippets manager screen E2E
        composeRule.onNodeWithText("Enable clipboard history").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Manage Text Snippets").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Snippet title").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Snippet title").performTextReplacement("Welcome Si")
        composeRule.onNodeWithText("Snippet text (supports Sinhala & multiple lines)")
            .performTextReplacement("ආයුබෝවන්\nCallisto")
        composeRule.onNodeWithText("Save Snippet").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Welcome Si").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Keyboard Settings").fetchSemanticsNodes().isNotEmpty()
        }

        // Verify Media settings section (Emoji skin tone, GIF toggle, Sticker packs)
        composeRule.onNodeWithText("Enable GIF search & previews").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Import Custom Sticker").performScrollTo().assertIsDisplayed()

        // Navigate back to Dashboard and verify updated preview reflects active theme + Tall (284dp)
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("LIVE KEYBOARD PREVIEW").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Instrumentation Neon · Tall (284dp)", substring = true)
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
