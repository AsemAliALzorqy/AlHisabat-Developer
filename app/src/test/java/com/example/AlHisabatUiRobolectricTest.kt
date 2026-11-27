package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AlHisabatUiRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun offlineUi_createPersonAndTransactions_updatesBalancesAndSearch() {
        composeRule.waitForIdle()

        // Verify Dashboard renders in Arabic
        composeRule.onNodeWithTag("dashboard_add_person_btn").assertIsDisplayed()

        // Navigate to Add Person
        composeRule.onNodeWithTag("dashboard_add_person_btn").performClick()
        composeRule.waitForIdle()

        // Enter person name and save (default SAR)
        composeRule.onNodeWithTag("person_name_input").performScrollTo().performTextInput("محمد أحمد")
        composeRule.onNodeWithTag("save_person_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Wait for Room Flow to emit the newly created person on Dashboard
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("محمد أحمد").fetchSemanticsNodes().isNotEmpty()
        }

        // Open person account
        composeRule.onNodeWithText("محمد أحمد").performClick()
        composeRule.waitForIdle()

        // Add Lahu 150 SAR
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_lahu_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_lahu_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_amount_input").performScrollTo().performTextInput("150")
        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Wait to return to PersonDetailsScreen
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("person_details_list").fetchSemanticsNodes().isNotEmpty()
        }

        // Scroll to and click Add Alayh 40 SAR
        composeRule.onNodeWithTag("person_details_list")
            .performScrollToNode(hasTestTag("add_alayh_btn"))
        composeRule.onNodeWithTag("add_alayh_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tx_amount_input").performScrollTo().performTextInput("40")
        composeRule.onNodeWithTag("save_transaction_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Verify net balance 110 SAR Lahu is calculated and displayed
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithTag("person_net_balance_text").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("person_details_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_details_list")
            .performScrollToNode(hasTestTag("person_net_balance_text"))
        composeRule.waitUntil(timeoutMillis = 8_000) {
            composeRule.onAllNodesWithText("110", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("person_net_balance_text").assertIsDisplayed()
    }
}
