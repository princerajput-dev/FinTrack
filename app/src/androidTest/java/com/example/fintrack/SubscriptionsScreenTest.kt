package com.example.fintrack

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.screens.HomeScreen
import com.example.fintrack.ui.screens.SubscriptionsScreen
import com.example.fintrack.ui.theme.FinTrackTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class SubscriptionsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeEmptyStatePromptsFirstSubscription() {
        composeRule.setContent {
            FinTrackTheme(darkTheme = false) {
                HomeScreen(activeSubscriptions = emptyList())
            }
        }

        composeRule.onNodeWithText("Expected monthly spend").assertIsDisplayed()
        composeRule.onNodeWithText("No upcoming renewals yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add your first subscription").assertIsDisplayed()
    }

    @Test
    fun subscriptionsSeparatesActivePausedAndCancelledAndShowsPermissionBanner() {
        val tomorrow = LocalDate.now().plusDays(1)
        val tomorrowMillis = SubscriptionCalculations.localDateToEpochMillis(tomorrow)
        val tomorrowIso = SubscriptionCalculations.localDateToIso(tomorrow)
        val items = listOf(
            RecurringEntity(
                id = "a1",
                title = "Netflix",
                merchant = "Netflix",
                category = TransactionCategory.Subscriptions,
                amount = 15.0,
                frequency = "MONTHLY",
                nextDueDate = tomorrowMillis,
                dueDateIso = tomorrowIso,
                billingAnchorDay = tomorrow.dayOfMonth,
                currencyCode = "USD",
                reminderLeadDays = 1,
                status = SubscriptionStatus.ACTIVE.name,
                isActive = true
            ),
            RecurringEntity(
                id = "p1",
                title = "Gym",
                merchant = "Gym",
                category = TransactionCategory.Health,
                amount = 40.0,
                frequency = "MONTHLY",
                nextDueDate = tomorrowMillis,
                dueDateIso = tomorrowIso,
                billingAnchorDay = tomorrow.dayOfMonth,
                currencyCode = "USD",
                reminderLeadDays = 1,
                status = SubscriptionStatus.PAUSED.name,
                isActive = false
            ),
            RecurringEntity(
                id = "c1",
                title = "Old Magazine",
                merchant = "Old Magazine",
                category = TransactionCategory.Subscriptions,
                amount = 9.0,
                frequency = "MONTHLY",
                nextDueDate = tomorrowMillis,
                dueDateIso = tomorrowIso,
                billingAnchorDay = tomorrow.dayOfMonth,
                currencyCode = "USD",
                reminderLeadDays = null,
                status = SubscriptionStatus.CANCELLED.name,
                isActive = false,
                cancelledDate = tomorrowMillis
            )
        )

        composeRule.setContent {
            FinTrackTheme(darkTheme = true) {
                SubscriptionsScreen(
                    recurringList = items,
                    currencyCode = "USD",
                    notificationsEnabled = false
                )
            }
        }

        // Only Netflix ($15.00) counts toward active monthly total
        composeRule.onNodeWithText("$15.00").assertIsDisplayed()
        composeRule.onNodeWithText("Reminders are muted").assertIsDisplayed()
        composeRule.onNodeWithText("Netflix").assertIsDisplayed()

        composeRule.onNodeWithText("Paused (1)").performClick()
        composeRule.onNodeWithText("Gym").assertIsDisplayed()

        composeRule.onNodeWithText("Cancelled (1)").performClick()
        composeRule.onNodeWithText("Old Magazine").assertIsDisplayed()
    }
}
