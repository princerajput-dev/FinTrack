package com.example.fintrack.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.NotificationPermissionBanner
import com.example.fintrack.ui.components.SubscriptionGroupedCard
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals

@Composable
fun SubscriptionsScreen(
    recurringList: List<RecurringEntity>,
    currencyCode: String = "USD",
    notificationsEnabled: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onAddRecurringClick: () -> Unit = {},
    onSubscriptionClick: (RecurringEntity) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues()
) {
    val palette = FinTrackTheme.palette
    var selectedStatus by rememberSaveable { mutableStateOf(SubscriptionStatus.ACTIVE) }

    val activeSubscriptions = recurringList
        .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.ACTIVE }
        .sortedBy { SubscriptionCalculations.dueDateOf(it) }
    val pausedSubscriptions = recurringList
        .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.PAUSED }
        .sortedBy { SubscriptionCalculations.dueDateOf(it) }
    val cancelledSubscriptions = recurringList
        .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.CANCELLED }
        .sortedByDescending { it.cancelledDate ?: it.nextDueDate }

    val expectedByCurrency = SubscriptionCalculations.expectedMonthlySpendByCurrency(recurringList)
    val primaryCurrency = if (expectedByCurrency.containsKey(currencyCode.uppercase()) || expectedByCurrency.isEmpty()) {
        currencyCode.uppercase()
    } else {
        expectedByCurrency.keys.first()
    }
    val primaryMonthlyTotal = expectedByCurrency[primaryCurrency] ?: 0.0
    val secondaryTotals = expectedByCurrency.entries.filterNot { it.key.equals(primaryCurrency, ignoreCase = true) }

    val hasActiveReminder = activeSubscriptions.any {
        ReminderLeadTime.fromDays(it.reminderLeadDays) != ReminderLeadTime.OFF
    }

    val displayedItems = when (selectedStatus) {
        SubscriptionStatus.ACTIVE -> activeSubscriptions
        SubscriptionStatus.PAUSED -> pausedSubscriptions
        SubscriptionStatus.CANCELLED -> cancelledSubscriptions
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
        FinTrackTopHeader(title = "Subscriptions") {
            GradientPrimaryButton(
                text = "Add",
                icon = Icons.Rounded.Add,
                onClick = onAddRecurringClick,
                height = 40.dp
            )
        }

        if (!notificationsEnabled && hasActiveReminder) {
            NotificationPermissionBanner(onEnableClick = onRequestNotificationPermission)
        }

        // Expected Monthly Total Card (Active only)
        FinTrackCard(cornerRadius = 22.dp, contentPadding = PaddingValues(20.dp)) {
            Text(
                text = "Expected monthly spend",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatCurrencyAmount(primaryMonthlyTotal, primaryCurrency),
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
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${activeSubscriptions.size} active · excludes paused & cancelled",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
        }

        // Status filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusFilterPill(
                label = "Active (${activeSubscriptions.size})",
                selected = selectedStatus == SubscriptionStatus.ACTIVE,
                onClick = { selectedStatus = SubscriptionStatus.ACTIVE }
            )
            StatusFilterPill(
                label = "Paused (${pausedSubscriptions.size})",
                selected = selectedStatus == SubscriptionStatus.PAUSED,
                onClick = { selectedStatus = SubscriptionStatus.PAUSED }
            )
            StatusFilterPill(
                label = "Cancelled (${cancelledSubscriptions.size})",
                selected = selectedStatus == SubscriptionStatus.CANCELLED,
                onClick = { selectedStatus = SubscriptionStatus.CANCELLED }
            )
        }

        if (displayedItems.isEmpty()) {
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
                        text = when (selectedStatus) {
                            SubscriptionStatus.ACTIVE -> "No active subscriptions"
                            SubscriptionStatus.PAUSED -> "No paused subscriptions"
                            SubscriptionStatus.CANCELLED -> "No cancelled subscriptions"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Text(
                        text = when (selectedStatus) {
                            SubscriptionStatus.ACTIVE -> "Add a recurring bill or subscription to track upcoming dates and get reminders before it renews."
                            SubscriptionStatus.PAUSED -> "Paused subscriptions stop sending reminders and are excluded from your expected monthly total."
                            SubscriptionStatus.CANCELLED -> "Cancelled subscriptions are kept here for your records without affecting upcoming totals."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )
                    if (selectedStatus == SubscriptionStatus.ACTIVE) {
                        Spacer(modifier = Modifier.height(4.dp))
                        GradientPrimaryButton(
                            text = "Add your first subscription",
                            icon = Icons.Rounded.Add,
                            onClick = onAddRecurringClick
                        )
                    }
                }
            }
        } else {
            SubscriptionGroupedCard(
                subscriptions = displayedItems,
                onSubscriptionClick = onSubscriptionClick
            )
        }
    }
}

@Composable
private fun StatusFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(50)
    Surface(
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .clickable(role = Role.Tab, onClick = onClick),
        shape = shape,
        color = if (selected) palette.primaryText else palette.surface,
        border = BorderStroke(1.dp, if (selected) palette.primaryText else palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ).withTabularNumerals(),
                color = if (selected) palette.onPrimaryCta else palette.secondaryText,
                maxLines = 1
            )
        }
    }
}
