package com.example.fintrack.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.ui.components.CurrencyPill
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.NotificationPermissionBanner
import com.example.fintrack.ui.components.SecondaryOutlineButton
import com.example.fintrack.ui.components.SubscriptionGroupedCard
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals

@Composable
fun HomeScreen(
    activeSubscriptions: List<RecurringEntity>,
    pausedOrCancelledCount: Int = 0,
    expectedMonthlySpendByCurrency: Map<String, Double> = emptyMap(),
    expectedDueNext7DaysByCurrency: Map<String, Double> = emptyMap(),
    recentTransactions: List<TransactionItem> = emptyList(),
    selectedPeriodLabel: String = "This month",
    expensesText: String = "$0.00",
    currencyCode: String = "USD",
    notificationsEnabled: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenCurrencySelection: () -> Unit = {},
    onAddSubscription: () -> Unit = {},
    onLogExpense: () -> Unit = {},
    onSubscriptionClick: (RecurringEntity) -> Unit = {},
    onNavigateToSubscriptions: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues()
) {
    val palette = FinTrackTheme.palette
    val upcoming = activeSubscriptions
        .sortedBy { SubscriptionCalculations.dueDateOf(it) }
        .take(5)

    val primaryCurrency = if (
        expectedMonthlySpendByCurrency.containsKey(currencyCode.uppercase()) ||
        expectedMonthlySpendByCurrency.isEmpty()
    ) {
        currencyCode.uppercase()
    } else {
        expectedMonthlySpendByCurrency.keys.first()
    }
    val primaryTotal = expectedMonthlySpendByCurrency[primaryCurrency] ?: 0.0
    val secondaryTotals = expectedMonthlySpendByCurrency.entries.filterNot {
        it.key.equals(primaryCurrency, ignoreCase = true)
    }

    val hasActiveReminder = activeSubscriptions.any {
        ReminderLeadTime.fromDays(it.reminderLeadDays) != ReminderLeadTime.OFF
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = contentPadding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FinTrackTopHeader(title = "FinTrack") {
            CurrencyPill(currencyCode = currencyCode, onClick = onOpenCurrencySelection)
        }

        if (!notificationsEnabled && hasActiveReminder) {
            NotificationPermissionBanner(onEnableClick = onRequestNotificationPermission)
        }

        // Hero: Expected Monthly Subscription Spend
        FinTrackCard(cornerRadius = 24.dp, contentPadding = PaddingValues(22.dp)) {
            Text(
                text = "Expected monthly spend",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatCurrencyAmount(primaryTotal, primaryCurrency),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp
                ).withTabularNumerals(),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (secondaryTotals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Plus " + secondaryTotals.joinToString(" · ") { (code, value) ->
                        formatCurrencyAmount(value, code)
                    },
                    style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                    color = palette.secondaryText
                )
            }
            val due7Amount = expectedDueNext7DaysByCurrency[primaryCurrency] ?: 0.0
            val due7Secondary = expectedDueNext7DaysByCurrency.entries.filterNot {
                it.key.equals(primaryCurrency, ignoreCase = true)
            }
            if (activeSubscriptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (due7Amount > 0.0) {
                        buildString {
                            append("${formatCurrencyAmount(due7Amount, primaryCurrency)} due in the next 7 days")
                            if (due7Secondary.isNotEmpty()) {
                                append(" (+ ")
                                append(due7Secondary.joinToString(", ") { (code, value) -> formatCurrencyAmount(value, code) })
                                append(")")
                            }
                        }
                    } else if (due7Secondary.isNotEmpty()) {
                        due7Secondary.joinToString(", ") { (code, value) -> formatCurrencyAmount(value, code) } +
                            " due in the next 7 days"
                    } else {
                        "Nothing due in the next 7 days"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (due7Amount > 0.0 || due7Secondary.isNotEmpty()) FontWeight.SemiBold else FontWeight.Medium
                    ).withTabularNumerals(),
                    color = if (due7Amount > 0.0 || due7Secondary.isNotEmpty()) palette.primaryText else palette.secondaryText
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Expected recurring charges — not confirmed transaction history.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GradientPrimaryButton(
                    text = "Add subscription",
                    icon = Icons.Rounded.Add,
                    onClick = onAddSubscription,
                    modifier = Modifier.weight(1.35f),
                    height = 48.dp
                )
                SecondaryOutlineButton(
                    text = "Log expense",
                    onClick = onLogExpense,
                    modifier = Modifier.weight(1f),
                    height = 48.dp
                )
            }
        }

        // Upcoming Renewals Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Upcoming renewals",
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText
            )
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onNavigateToSubscriptions)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.secondaryText
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "View all subscriptions",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        if (upcoming.isEmpty()) {
            FinTrackCard(cornerRadius = 22.dp, contentPadding = PaddingValues(24.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No upcoming renewals yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Text(
                        text = "Add your recurring subscriptions and bills to see what is about to charge you and receive local reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    GradientPrimaryButton(
                        text = "Add your first subscription",
                        icon = Icons.Rounded.Add,
                        onClick = onAddSubscription,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            SubscriptionGroupedCard(
                subscriptions = upcoming,
                onSubscriptionClick = onSubscriptionClick
            )
            if (activeSubscriptions.size > upcoming.size || pausedOrCancelledCount > 0) {
                val summaryParts = buildList {
                    val more = activeSubscriptions.size - upcoming.size
                    if (more > 0) add("$more more active")
                    if (pausedOrCancelledCount > 0) add("$pausedOrCancelledCount paused or cancelled")
                }.joinToString(" · ")
                Text(
                    text = summaryParts,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onNavigateToSubscriptions)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }

        // Actual Recorded Spending Summary (clearly separated from expected renewals)
        FinTrackCard(
            cornerRadius = 22.dp,
            contentPadding = PaddingValues(18.dp),
            onClick = onNavigateToActivity
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recorded expenses · $selectedPeriodLabel",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = expensesText,
                        style = MaterialTheme.typography.titleLarge.withTabularNumerals(),
                        color = palette.primaryText,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (recentTransactions.isEmpty()) {
                            "No confirmed transactions this period"
                        } else {
                            "${recentTransactions.size} confirmed ${if (recentTransactions.size == 1) "entry" else "entries"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Activity",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
