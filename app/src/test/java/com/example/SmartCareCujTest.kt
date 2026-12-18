package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartCareCujTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fullFlow_allScreensAndActions_succeedWithoutCrash() {
        composeTestRule.waitForIdle()
        // Enter Dashboard button must be immediately visible without scrolling
        composeTestRule.onNodeWithTag("enter_dashboard_button").assertIsDisplayed()

        // Toggle language to EN and back to AR
        composeTestRule.onNodeWithTag("language_toggle_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("language_toggle_button").performClick()
        composeTestRule.waitForIdle()

        // Enter Dashboard
        composeTestRule.onNodeWithTag("enter_dashboard_button").performClick()
        composeTestRule.waitForIdle()

        // Wait until seeded patients appear (Room IO seeding)
        composeTestRule.waitUntil(timeoutMillis = 8000) {
            composeTestRule.onAllNodesWithTag("patient_card_1").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Patient 1 Detail
        composeTestRule.onNodeWithTag("patient_card_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_vitals_button").assertIsDisplayed()

        // Navigate back to Dashboard
        composeTestRule.onNodeWithTag("detail_back_button").performClick()
        composeTestRule.waitForIdle()

        // Add a new patient
        composeTestRule.onNodeWithTag("add_patient_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("new_patient_name_input").performTextInput("Test Patient")
        composeTestRule.onNodeWithTag("new_patient_diagnosis_input").performTextInput("Test Diagnosis")
        composeTestRule.onNodeWithTag("confirm_add_patient_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_vitals_button").assertIsDisplayed()
    }
}
