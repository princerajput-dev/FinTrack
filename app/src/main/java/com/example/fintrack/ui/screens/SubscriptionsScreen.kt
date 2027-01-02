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
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.NotificationPermissionBanner
import com.example.fintrack.ui.components.SecondaryOutlineButton
import com.example.fintrack.ui.components.SubscriptionGroupedCard
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals

private enum class SubscriptionSort(val label: String) {
    SOONEST("Soonest"),
    HIGHEST("Highest"),
    NAME("A–Z")
}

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
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortBy by rememberSaveable { mutableStateOf(SubscriptionSort.SOONEST) }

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
    val primaryYearlyProjection = primaryMonthlyTotal * 12.0
    val secondaryTotals = expectedByCurrency.entries.filterNot { it.key.equals(primaryCurrency, ignoreCase = true) }

    // Billing cycle breakdown for active expense subscriptions
    val activeExpenseSubs = activeSubscriptions.filterNot { it.isIncome }
    val monthlyCycleCount = activeExpenseSubs.count { BillingCycle.fromString(it.frequency) == BillingCycle.MONTHLY }
    val yearlyCycleCount = activeExpenseSubs.count { BillingCycle.fromString(it.frequency) == BillingCycle.YEARLY }
    val weeklyCycleCount = activeExpenseSubs.count { BillingCycle.fromString(it.frequency) == BillingCycle.WEEKLY }
    val trialCount = activeSubscriptions.count { it.isFreeTrial }

    val primaryCycleTotals = activeExpenseSubs.filter { it.currencyCode.equals(primaryCurrency, ignoreCase = true) }
    val monthlyShare = primaryCycleTotals
        .filter { BillingCycle.fromString(it.frequency) == BillingCycle.MONTHLY }
        .sumOf { SubscriptionCalculations.monthlyEquivalent(it.amount, BillingCycle.MONTHLY) }
    val yearlyShare = primaryCycleTotals
        .filter { BillingCycle.fromString(it.frequency) == BillingCycle.YEARLY }
        .sumOf { SubscriptionCalculations.monthlyEquivalent(it.amount, BillingCycle.YEARLY) }
    val weeklyShare = primaryCycleTotals
        .filter { BillingCycle.fromString(it.frequency) == BillingCycle.WEEKLY }
        .sumOf { SubscriptionCalculations.monthlyEquivalent(it.amount, BillingCycle.WEEKLY) }
    val shareSum = (monthlyShare + yearlyShare + weeklyShare).takeIf { it > 0.0 } ?: 1.0

    val hasActiveReminder = activeSubscriptions.any {
        ReminderLeadTime.fromDays(it.reminderLeadDays) != ReminderLeadTime.OFF
    }

    val statusItems = when (selectedStatus) {
        SubscriptionStatus.ACTIVE -> activeSubscriptions
        SubscriptionStatus.PAUSED -> pausedSubscriptions
        SubscriptionStatus.CANCELLED -> cancelledSubscriptions
    }

    val filteredItems = statusItems
        .filter { item ->
            val q = searchQuery.trim()
            q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.merchant.contains(q, ignoreCase = true) ||
                item.notes.contains(q, ignoreCase = true)
        }
        .let { list ->
            when (sortBy) {
                SubscriptionSort.SOONEST -> list
                SubscriptionSort.HIGHEST -> list.sortedByDescending {
                    SubscriptionCalculations.monthlyEquivalent(it.amount, BillingCycle.fromString(it.frequency))
                }
                SubscriptionSort.NAME -> list.sortedBy { it.title.lowercase() }
            }
        }

    val showSearchAndSort = statusItems.size > 1 || searchQuery.isNotBlank()

    // Inactive monthly equivalent summary for Paused/Cancelled tabs
    val tabInactiveMonthly = statusItems
        .filter { !it.isIncome && it.currencyCode.equals(primaryCurrency, ignoreCase = true) }
        .sumOf { SubscriptionCalculations.monthlyEquivalent(it.amount, BillingCycle.fromString(it.frequency)) }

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

        // Breakdown Card (Monthly vs Yearly projection + billing cadence bar)
        FinTrackCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Monthly average",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrencyAmount(primaryMonthlyTotal, primaryCurrency),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        ).withTabularNumerals(),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .width(1.dp)
                        .height(42.dp)
                        .background(palette.border)
                )

                Column(modifier = Modifier.weight(0.95f)) {
                    Text(
                        text = "Yearly projection",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrencyAmount(primaryYearlyProjection, primaryCurrency),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        ).withTabularNumerals(),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (secondaryTotals.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Plus " + secondaryTotals.joinToString(" · ") { (code, value) ->
                        formatCurrencyAmount(value, code) + "/mo"
                    },
                    style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                    color = palette.secondaryText
                )
            }

            if (activeExpenseSubs.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                // Segmented cadence distribution bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.mutedTrack),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (monthlyShare > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight((monthlyShare / shareSum).toFloat().coerceAtLeast(0.05f))
                                .height(7.dp)
                                .background(palette.primaryText)
                        )
                    }
                    if (yearlyShare > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight((yearlyShare / shareSum).toFloat().coerceAtLeast(0.05f))
                                .height(7.dp)
                                .background(palette.accentGreen)
                        )
                    }
                    if (weeklyShare > 0.0) {
                        Box(
                            modifier = Modifier
                                .weight((weeklyShare / shareSum).toFloat().coerceAtLeast(0.05f))
                                .height(7.dp)
                                .background(palette.secondaryText)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (monthlyCycleCount > 0) {
                        CadenceLegendItem(
                            color = palette.primaryText,
                            label = "$monthlyCycleCount monthly"
                        )
                    }
                    if (yearlyCycleCount > 0) {
                        CadenceLegendItem(
                            color = palette.accentGreen,
                            label = "$yearlyCycleCount yearly"
                        )
                    }
                    if (weeklyCycleCount > 0) {
                        CadenceLegendItem(
                            color = palette.secondaryText,
                            label = "$weeklyCycleCount weekly"
                        )
                    }
                    if (trialCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accentGreenTint
                        ) {
                            Text(
                                text = "$trialCount free ${if (trialCount == 1) "trial" else "trials"}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.accentGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "0 active · excludes paused & cancelled",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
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

        // Search & sort controls (directory management tools not shown on Home)
        if (showSearchAndSort) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = {
                        Text(
                            text = "Search subscriptions or notes",
                            color = palette.secondaryText,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                        focusedBorderColor = palette.primaryText,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.primaryText,
                        unfocusedTextColor = palette.primaryText,
                        cursorColor = palette.primaryText
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sort:",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    SubscriptionSort.entries.forEach { option ->
                        val isSelected = sortBy == option
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.RadioButton) { sortBy = option },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) palette.mutedTrack else Color.Transparent,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) palette.border else Color.Transparent
                            )
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) palette.primaryText else palette.secondaryText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Contextual hint on Paused / Cancelled tabs
        if (selectedStatus != SubscriptionStatus.ACTIVE && statusItems.isNotEmpty() && tabInactiveMonthly > 0.0) {
            val actionWord = if (selectedStatus == SubscriptionStatus.PAUSED) "paused" else "cancelled"
            Text(
                text = "${formatCurrencyAmount(tabInactiveMonthly, primaryCurrency)}/mo $actionWord · excluded from monthly average",
                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                color = palette.secondaryText,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (filteredItems.isEmpty()) {
            FinTrackCard(cornerRadius = 22.dp, contentPadding = PaddingValues(24.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (searchQuery.isNotBlank()) Icons.Outlined.Search else Icons.Outlined.EventRepeat,
                        contentDescription = null,
                        tint = palette.secondaryText,
                        modifier = Modifier.size(28.dp)
                    )
                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = "No matching subscriptions",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText
                        )
                        Text(
                            text = "No ${selectedStatus.label.lowercase()} subscriptions matched \"$searchQuery\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        SecondaryOutlineButton(
                            text = "Clear search",
                            onClick = { searchQuery = "" },
                            height = 44.dp
                        )
                    } else {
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
                                SubscriptionStatus.ACTIVE -> "Track recurring bills here to compare monthly and yearly costs, sort renewals, and manage reminders."
                                SubscriptionStatus.PAUSED -> "Paused subscriptions stop sending reminders and are excluded from your expected monthly total."
                                SubscriptionStatus.CANCELLED -> "Cancelled subscriptions are kept here for your records without affecting upcoming totals."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                        if (selectedStatus == SubscriptionStatus.ACTIVE) {
                            Spacer(modifier = Modifier.height(4.dp))
                            SecondaryOutlineButton(
                                text = "Add subscription",
                                icon = Icons.Rounded.Add,
                                onClick = onAddRecurringClick,
                                height = 44.dp
                            )
                        }
                    }
                }
            }
        } else {
            SubscriptionGroupedCard(
                subscriptions = filteredItems,
                onSubscriptionClick = onSubscriptionClick
            )
        }
    }
}

@Composable
private fun CadenceLegendItem(
    color: Color,
    label: String
) {
    val palette = FinTrackTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
            color = palette.secondaryText,
            maxLines = 1
        )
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
