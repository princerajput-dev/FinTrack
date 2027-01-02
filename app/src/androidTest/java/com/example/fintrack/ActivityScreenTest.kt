package com.example.fintrack

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fintrack.ui.screens.ActivityScreen
import com.example.fintrack.ui.theme.FinTrackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ActivityScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyLedgerOffersSearchAndEmptyState() {
        composeRule.setContent {
            FinTrackTheme {
                ActivityScreen(
                    transactions = emptyList(),
                    onLogExpense = {},
                    onOpenDateRange = {},
                    onTransactionClick = {}
                )
            }
        }

        composeRule.onNodeWithText("Search merchants, notes, amounts").assertExists()
        composeRule.onNodeWithText("No transactions in this period yet.").assertIsDisplayed()
    }
}
