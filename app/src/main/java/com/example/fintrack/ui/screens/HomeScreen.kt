package com.example.fintrack.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.ui.components.CurrencyPill
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.NotificationPermissionBanner
import com.example.fintrack.ui.components.SecondaryOutlineButton
import com.example.fintrack.ui.components.SubscriptionInitialAvatar
import com.example.fintrack.ui.components.TransactionRow
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    activeSubscriptions: List<RecurringEntity>,
    pausedOrCancelledCount: Int = 0,
    expectedMonthlySpendByCurrency: Map<String, Double> = emptyMap(),
    expectedDueNext7DaysByCurrency: Map<String, Double> = emptyMap(),
    recentTransactions: List<TransactionItem> = emptyList(),
    selectedPeriodLabel: String = "This month",
    expensesText: String = "$0.00",
    monthlyBudget: Double = 0.0,
    budgetProgress: Float = 0f,
    isOverBudget: Boolean = false,
    currencyCode: String = "USD",
    notificationsEnabled: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenCurrencySelection: () -> Unit = {},
    onAddSubscription: () -> Unit = {},
    onLogExpense: () -> Unit = {},
    onSubscriptionClick: (RecurringEntity) -> Unit = {},
    onNavigateToSubscriptions: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues()
) {
    val palette = FinTrackTheme.palette
    val today = LocalDate.now()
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

    val due7Amount = expectedDueNext7DaysByCurrency[primaryCurrency] ?: 0.0
    val due7Secondary = expectedDueNext7DaysByCurrency.entries.filterNot {
        it.key.equals(primaryCurrency, ignoreCase = true)
    }
    val due7Label = when {
        due7Amount > 0.0 -> "Due 7d · ${formatCurrencyAmount(due7Amount, primaryCurrency)}"
        due7Secondary.isNotEmpty() -> "Due 7d · ${formatCurrencyAmount(due7Secondary.first().value, due7Secondary.first().key)}"
        activeSubscriptions.isNotEmpty() -> "All clear 7d"
        else -> null
    }

    val hasActiveReminder = activeSubscriptions.any {
        ReminderLeadTime.fromDays(it.reminderLeadDays) != ReminderLeadTime.OFF
    }

    val previewTransactions = recentTransactions.take(3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 14.dp, bottom = contentPadding.calculateBottomPadding() + 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        FinTrackTopHeader(
            title = "FinTrack",
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            CurrencyPill(currencyCode = currencyCode, onClick = onOpenCurrencySelection)
        }

        if (!notificationsEnabled && hasActiveReminder) {
            NotificationPermissionBanner(
                onEnableClick = onRequestNotificationPermission,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // High-contrast Dashboard Overview Card (distinct from Subscriptions breakdown view)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = palette.primaryText,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Expected monthly spend",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onPrimaryCta.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (due7Label != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.onPrimaryCta.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = due7Label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.sp
                                ).withTabularNumerals(),
                                color = palette.onPrimaryCta,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatCurrencyAmount(primaryTotal, primaryCurrency),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.0).sp
                    ).withTabularNumerals(),
                    color = palette.onPrimaryCta,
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
                        color = palette.onPrimaryCta.copy(alpha = 0.72f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.onPrimaryCta.copy(alpha = 0.14f)
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = if (monthlyBudget > 0.0) onNavigateToAnalytics else onNavigateToActivity)
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = if (monthlyBudget > 0.0) {
                                if (isOverBudget) "Over budget (${(budgetProgress * 100).toInt()}%)" else "${(budgetProgress * 100).toInt()}% of budget"
                            } else {
                                "Recorded · $selectedPeriodLabel"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOverBudget) palette.accentRed else palette.onPrimaryCta.copy(alpha = 0.68f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = expensesText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ).withTabularNumerals(),
                            color = palette.onPrimaryCta,
                            maxLines = 1
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(palette.onPrimaryCta.copy(alpha = 0.14f))
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.85f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onNavigateToSubscriptions)
                            .padding(vertical = 2.dp)
                    ) {
                        Text(
                            text = "Renewals",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onPrimaryCta.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${activeSubscriptions.size} active",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold
                            ).withTabularNumerals(),
                            color = palette.onPrimaryCta,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onLogExpense),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.onPrimaryCta,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = palette.primaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Log expense",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.primaryText,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Upcoming Renewals Section (horizontal glanceable cards instead of duplicating Subscriptions list)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeaderRow(
                title = "Upcoming renewals",
                actionLabel = "See all",
                actionDescription = "View all subscriptions",
                onActionClick = onNavigateToSubscriptions,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            if (upcoming.isEmpty()) {
                FinTrackCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    upcoming.forEach { item ->
                        UpcomingRenewalCard(
                            subscription = item,
                            today = today,
                            onClick = { onSubscriptionClick(item) }
                        )
                    }
                    if (activeSubscriptions.size > upcoming.size || pausedOrCancelledCount > 0) {
                        ViewAllRenewalsCard(
                            remainingActive = (activeSubscriptions.size - upcoming.size).coerceAtLeast(0),
                            pausedOrCancelledCount = pausedOrCancelledCount,
                            onClick = onNavigateToSubscriptions
                        )
                    }
                }
            }
        }

        // Recent Confirmed Activity Preview (gives Home a true overview of real spending)
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeaderRow(
                title = "Recent activity",
                actionLabel = "See all",
                actionDescription = "Open Activity",
                onActionClick = onNavigateToActivity
            )

            if (previewTransactions.isEmpty()) {
                FinTrackCard(cornerRadius = 22.dp, contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.mutedTrack),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = palette.secondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No entries in $selectedPeriodLabel",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = palette.primaryText
                            )
                            Text(
                                text = "Confirmed expenses and income will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    SecondaryOutlineButton(
                        text = "Log first expense",
                        onClick = onLogExpense,
                        modifier = Modifier.fillMaxWidth(),
                        height = 44.dp
                    )
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Column {
                        previewTransactions.forEachIndexed { index, item ->
                            TransactionRow(
                                item = item,
                                onClick = onNavigateToActivity
                            )
                            if (index < previewTransactions.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    thickness = 1.dp,
                                    color = palette.border
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    actionDescription: String,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = palette.primaryText
        )
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onActionClick)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.secondaryText
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = actionDescription,
                tint = palette.secondaryText,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun UpcomingRenewalCard(
    subscription: RecurringEntity,
    today: LocalDate,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val dueDate = SubscriptionCalculations.dueDateOf(subscription)
    val daysUntil = SubscriptionCalculations.daysUntilDue(dueDate, today)
    val trialEndDate = SubscriptionCalculations.trialEndDateOf(subscription)
    val cycle = BillingCycle.fromString(subscription.frequency)
    val isTrialActive = subscription.isFreeTrial && trialEndDate != null
    val trialDaysLeft = trialEndDate?.let { SubscriptionCalculations.daysUntilDue(it, today) } ?: daysUntil
    val isUrgent = if (isTrialActive) {
        SubscriptionCalculations.isTrialUrgent(trialDaysLeft)
    } else {
        SubscriptionCalculations.isUrgent(daysUntil)
    }
    val referenceDate = if (isTrialActive && trialEndDate != null) trialEndDate else dueDate
    val formattedDueDate = referenceDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))
    val timingText = if (isTrialActive) {
        SubscriptionCalculations.trialTimingLabel(trialDaysLeft)
    } else {
        SubscriptionCalculations.renewalTimingLabel(daysUntil)
    }
    val amountText = formatCurrencyAmount(subscription.amount, subscription.currencyCode)
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .width(164.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = "${subscription.title}, $amountText ${cycle.label.lowercase(Locale.getDefault())}, $timingText"
            },
        shape = shape,
        color = palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isUrgent) palette.accentRed.copy(alpha = 0.35f) else palette.border
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubscriptionInitialAvatar(
                    name = subscription.title,
                    isActive = true,
                    isUrgent = isUrgent,
                    size = 36.dp
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isUrgent) palette.accentRed else palette.accentGreen)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = subscription.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$timingText · $formattedDueDate",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (isUrgent) FontWeight.SemiBold else FontWeight.Normal
                    ).withTabularNumerals(),
                    color = if (isUrgent) palette.accentRed else palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = amountText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    ).withTabularNumerals(),
                    color = palette.primaryText,
                    maxLines = 1
                )
                Text(
                    text = cycle.shortInterval,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ViewAllRenewalsCard(
    remainingActive: Int,
    pausedOrCancelledCount: Int,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(20.dp)
    val subtitle = buildList {
        if (remainingActive > 0) add("+$remainingActive active")
        if (pausedOrCancelledCount > 0) add("$pausedOrCancelledCount inactive")
    }.joinToString("\n")

    Surface(
        modifier = Modifier
            .width(124.dp)
            .height(142.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = palette.mutedTrack,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.primaryText,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Manage all",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = palette.primaryText,
                maxLines = 1
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                    color = palette.secondaryText,
                    maxLines = 2
                )
            }
        }
    }
}
