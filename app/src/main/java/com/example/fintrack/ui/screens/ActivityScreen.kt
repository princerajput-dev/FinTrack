package com.example.fintrack.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.MerchantIconTile
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private data class ActivityDateGroup(
    val date: LocalDate,
    val headerLabel: String,
    val netAmount: Double,
    val items: List<TransactionItem>
)

private enum class ActivityFilterTab(val label: String) {
    All("All"),
    Expenses("Expenses"),
    Income("Income"),
    Recurring("Recurring")
}

@Composable
fun ActivityScreen(
    transactions: List<TransactionItem>,
    onLogExpense: () -> Unit,
    onOpenDateRange: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    totalPeriodCount: Int = transactions.size,
    totalExpensesText: String = "$0",
    totalIncomeText: String = "$0",
    searchQuery: String = "",
    selectedCategory: TransactionCategory? = null,
    selectedIsIncome: Boolean? = null,
    selectedPaymentMethod: PaymentMethod? = null,
    selectedRecurringOnly: Boolean = false,
    recurringTransactionIds: Set<String> = emptySet(),
    selectedPeriodLabel: String = "This month",
    currencyCode: String = "USD",
    onSearchQueryChange: (String) -> Unit = {},
    onCategorySelected: (TransactionCategory?) -> Unit = {},
    onIncomeTypeSelected: (Boolean?) -> Unit = {},
    onPaymentMethodSelected: (PaymentMethod?) -> Unit = {},
    onRecurringFilterSelected: (Boolean) -> Unit = {},
    onActivityTabSelected: ((isIncome: Boolean?, recurringOnly: Boolean) -> Unit)? = null,
    onOpenCurrencySelection: () -> Unit = {}
) {
    val palette = FinTrackTheme.palette
    val resolvedCurrency = remember(transactions, currencyCode) {
        transactions.firstOrNull()?.currencyCode ?: currencyCode
    }
    val activeTab = when {
        selectedRecurringOnly -> ActivityFilterTab.Recurring
        selectedIsIncome == false -> ActivityFilterTab.Expenses
        selectedIsIncome == true -> ActivityFilterTab.Income
        else -> ActivityFilterTab.All
    }
    val dateGroups = remember(transactions) {
        groupTransactionsByDate(transactions)
    }
    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedCategory != null ||
        selectedIsIncome != null ||
        selectedPaymentMethod != null ||
        selectedRecurringOnly

    val selectTab: (ActivityFilterTab) -> Unit = { tab ->
        val (isIncome, recurringOnly) = when (tab) {
            ActivityFilterTab.All -> null to false
            ActivityFilterTab.Expenses -> false to false
            ActivityFilterTab.Income -> true to false
            ActivityFilterTab.Recurring -> null to true
        }
        if (onActivityTabSelected != null) {
            onActivityTabSelected(isIncome, recurringOnly)
        } else {
            onIncomeTypeSelected(isIncome)
            onRecurringFilterSelected(recurringOnly)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 18.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        )
    ) {
        // Minimal header matching inspiration: title on left, "X of Y" count on right
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Activity",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = palette.primaryText
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${transactions.size} of ${maxOf(totalPeriodCount, transactions.size)}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ).withTabularNumerals(),
                        color = if (palette.isDark) palette.secondaryText else androidx.compose.ui.graphics.Color(0xFF5A626D),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onOpenDateRange)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Clean pill search bar
        item(key = "search") {
            ActivitySearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Single-row filter pills: All / Expenses / Income / Recurring (+ optional removable extra filters)
        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActivityFilterTab.entries.forEach { tab ->
                    ActivityFilterPill(
                        label = tab.label,
                        selected = activeTab == tab,
                        onClick = { selectTab(tab) }
                    )
                }

                if (selectedCategory != null) {
                    RemovableFilterPill(
                        label = selectedCategory.label,
                        onRemove = { onCategorySelected(null) }
                    )
                }

                if (selectedPaymentMethod != null) {
                    RemovableFilterPill(
                        label = selectedPaymentMethod.label,
                        onRemove = { onPaymentMethodSelected(null) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        if (dateGroups.isEmpty()) {
            item(key = "empty") {
                FinTrackCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (hasActiveFilters) {
                                "No transactions match these filters."
                            } else {
                                "No transactions in this period yet."
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            color = palette.primaryText
                        )
                        Text(
                            text = if (hasActiveFilters) {
                                "Try clearing your search or switching back to All."
                            } else {
                                "Log your first expense or income to see it grouped here."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                        if (!hasActiveFilters) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(palette.primaryText)
                                    .clickable(role = Role.Button, onClick = onLogExpense)
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Log transaction",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = palette.onPrimaryCta
                                )
                            }
                        }
                    }
                }
            }
        } else {
            dateGroups.forEachIndexed { groupIndex, group ->
                item(key = "header_${group.date}") {
                    if (groupIndex > 0) {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    ActivityDateSectionHeader(
                        label = group.headerLabel,
                        netAmount = group.netAmount,
                        currencyCode = resolvedCurrency
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                items(
                    items = group.items,
                    key = { it.id }
                ) { item ->
                    val isRecurring = item.id in recurringTransactionIds ||
                        item.category == TransactionCategory.Subscriptions
                    ActivityTransactionCard(
                        item = item,
                        isRecurring = isRecurring,
                        onClick = { onTransactionClick(item) }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun ActivitySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(24.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
        shape = shape,
        color = palette.surface,
        border = androidx.compose.foundation.BorderStroke(0.75.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = if (query.isNotEmpty()) 4.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.secondaryText,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search merchants, notes, amounts",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = palette.primaryText
                    ),
                    cursorBrush = SolidColor(palette.primaryText),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear search",
                        tint = palette.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val shape = CircleShape
    val bgColor by animateColorAsState(
        targetValue = if (selected) palette.primaryText else palette.surface,
        animationSpec = tween(durationMillis = 160),
        label = "filterPillBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) palette.onPrimaryCta else palette.primaryText,
        animationSpec = tween(durationMillis = 160),
        label = "filterPillText"
    )
    val borderColor = if (selected) palette.primaryText else palette.border

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(0.75.dp, borderColor, shape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun RemovableFilterPill(
    label: String,
    onRemove: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = CircleShape
    Row(
        modifier = Modifier
            .clip(shape)
            .background(palette.mutedTrack)
            .border(0.75.dp, palette.border, shape)
            .clickable(onClick = onRemove)
            .padding(start = 12.dp, end = 9.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = palette.primaryText,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = "Remove $label filter",
            tint = palette.secondaryText,
            modifier = Modifier.size(13.dp)
        )
    }
}

@Composable
private fun ActivityDateSectionHeader(
    label: String,
    netAmount: Double,
    currencyCode: String
) {
    val palette = FinTrackTheme.palette
    val formattedNet = remember(netAmount, currencyCode) {
        val absFormatted = formatCurrencyAmount(abs(netAmount), currencyCode)
        when {
            netAmount > 0.0 -> "+$absFormatted"
            netAmount < 0.0 -> "-$absFormatted"
            else -> absFormatted
        }
    }
    val headerMutedColor = if (palette.isDark) palette.secondaryText else androidx.compose.ui.graphics.Color(0xFF5A626D)
    val amountColor = if (netAmount > 0.0) palette.accentGreen else headerMutedColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp
            ),
            color = headerMutedColor
        )
        Text(
            text = formattedNet,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            ).withTabularNumerals(),
            color = amountColor
        )
    }
}

@Composable
private fun ActivityTransactionCard(
    item: TransactionItem,
    isRecurring: Boolean,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(18.dp)
    val subtitle = remember(item.category, item.paymentMethod) {
        "${item.category.shortLabel()} · ${item.paymentMethod.label}"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = palette.surface,
        border = androidx.compose.foundation.BorderStroke(0.75.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MerchantIconTile(
                title = item.title,
                merchant = item.merchant,
                category = item.category,
                isIncome = item.isIncome,
                size = 44.dp,
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isRecurring) {
                        RepeatsBadge()
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = item.formattedSignedAmount,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.2).sp
                ).withTabularNumerals(),
                color = if (item.isIncome) palette.accentGreen else palette.primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RepeatsBadge() {
    val palette = FinTrackTheme.palette
    val shape = CircleShape
    Box(
        modifier = Modifier
            .clip(shape)
            .background(palette.mutedTrack)
            .border(0.75.dp, palette.border, shape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "REPEATS",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.45.sp
            ),
            color = if (palette.isDark) palette.secondaryText else androidx.compose.ui.graphics.Color(0xFF5A626D),
            maxLines = 1
        )
    }
}

private fun TransactionCategory.shortLabel(): String = when (this) {
    TransactionCategory.Transportation -> "Transport"
    TransactionCategory.Bills -> "Bills"
    TransactionCategory.Digital -> "Digital"
    TransactionCategory.Personal -> "Personal"
    TransactionCategory.Food -> "Dining"
    else -> label
}

private fun groupTransactionsByDate(transactions: List<TransactionItem>): List<ActivityDateGroup> {
    if (transactions.isEmpty()) return emptyList()
    val zoneId = ZoneId.systemDefault()
    val today = LocalDate.now(zoneId)
    val yesterday = today.minusDays(1)
    val currentYearFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    val otherYearFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault())

    return transactions
        .sortedByDescending { it.timestamp }
        .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zoneId).toLocalDate() }
        .entries
        .sortedByDescending { it.key }
        .map { (date, items) ->
            val label = when (date) {
                today -> "TODAY"
                yesterday -> "YESTERDAY"
                else -> {
                    val formatter = if (date.year == today.year) currentYearFormatter else otherYearFormatter
                    date.format(formatter).uppercase(Locale.getDefault())
                }
            }
            val net = items.sumOf { if (it.isIncome) it.amount else -it.amount }
            ActivityDateGroup(
                date = date,
                headerLabel = label,
                netAmount = net,
                items = items
            )
        }
}

private fun previewTransactions(): List<TransactionItem> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    fun millis(daysAgo: Long, hour: Int): Long =
        today.minusDays(daysAgo).atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    return listOf(
        TransactionItem(
            id = "p1",
            title = "Blue Bottle Coffee",
            merchant = "Blue Bottle Coffee",
            category = TransactionCategory.Food,
            amount = 6.75,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(0, 14)
        ),
        TransactionItem(
            id = "p2",
            title = "Muni Transit",
            merchant = "Muni Transit",
            category = TransactionCategory.Transportation,
            amount = 35.00,
            paymentMethod = PaymentMethod.DebitCard,
            timestamp = millis(0, 11)
        ),
        TransactionItem(
            id = "p3",
            title = "Sweetgreen",
            merchant = "Sweetgreen",
            category = TransactionCategory.Food,
            amount = 18.40,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(0, 9)
        ),
        TransactionItem(
            id = "p4",
            title = "Whole Foods Market",
            merchant = "Whole Foods Market",
            category = TransactionCategory.Food,
            amount = 84.22,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(1, 18)
        ),
        TransactionItem(
            id = "p5",
            title = "Figma",
            merchant = "Figma",
            category = TransactionCategory.Subscriptions,
            amount = 15.00,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(1, 13)
        ),
        TransactionItem(
            id = "p6",
            title = "Lyft",
            merchant = "Lyft",
            category = TransactionCategory.Transportation,
            amount = 21.60,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(1, 10)
        ),
        TransactionItem(
            id = "p7",
            title = "Payroll-Northlight",
            merchant = "Payroll-Northlight",
            category = TransactionCategory.Income,
            amount = 3120.00,
            isIncome = true,
            paymentMethod = PaymentMethod.BankTransfer,
            timestamp = millis(3, 9)
        ),
        TransactionItem(
            id = "p8",
            title = "Spotify",
            merchant = "Spotify",
            category = TransactionCategory.Subscriptions,
            amount = 10.99,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(3, 8)
        ),
        TransactionItem(
            id = "p9",
            title = "Netflix",
            merchant = "Netflix",
            category = TransactionCategory.Subscriptions,
            amount = 15.49,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = millis(3, 7)
        )
    )
}

@Preview(name = "Activity Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ActivityScreenLightPreview() {
    FinTrackTheme(darkTheme = false) {
        ActivityScreen(
            transactions = previewTransactions(),
            totalPeriodCount = 9,
            recurringTransactionIds = setOf("p2", "p5", "p7", "p8", "p9"),
            onLogExpense = {},
            onOpenDateRange = {},
            onTransactionClick = {}
        )
    }
}

@Preview(name = "Activity Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ActivityScreenDarkPreview() {
    FinTrackTheme(darkTheme = true) {
        ActivityScreen(
            transactions = previewTransactions(),
            totalPeriodCount = 9,
            recurringTransactionIds = setOf("p2", "p5", "p7", "p8", "p9"),
            onLogExpense = {},
            onOpenDateRange = {},
            onTransactionClick = {}
        )
    }
}
