package com.example.fintrack.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.ui.components.CurrencyPill
import com.example.fintrack.ui.components.DateRangePill
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.LogExpenseMiniPill
import com.example.fintrack.ui.components.TransactionRow
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals

@Composable
fun ActivityScreen(
    transactions: List<TransactionItem>,
    onLogExpense: () -> Unit,
    onOpenDateRange: () -> Unit,
    onTransactionClick: (TransactionItem) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    totalExpensesText: String = "$0",
    totalIncomeText: String = "$0",
    searchQuery: String = "",
    selectedCategory: TransactionCategory? = null,
    selectedIsIncome: Boolean? = null,
    selectedPaymentMethod: PaymentMethod? = null,
    selectedPeriodLabel: String = "This month",
    currencyCode: String = "USD",
    onSearchQueryChange: (String) -> Unit = {},
    onCategorySelected: (TransactionCategory?) -> Unit = {},
    onIncomeTypeSelected: (Boolean?) -> Unit = {},
    onPaymentMethodSelected: (PaymentMethod?) -> Unit = {},
    onOpenCurrencySelection: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FinTrackTopHeader(title = "Activity") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CurrencyPill(currencyCode = currencyCode, onClick = onOpenCurrencySelection)
                    LogExpenseMiniPill(onClick = onLogExpense)
                }
            }
        }

        item {
            FinTrackCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPeriodLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = FinTrackTheme.palette.secondaryText
                    )
                    DateRangePill(label = selectedPeriodLabel, onClick = onOpenDateRange)
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Expenses", style = MaterialTheme.typography.bodyMedium, color = FinTrackTheme.palette.secondaryText)
                        Text(
                            totalExpensesText,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).withTabularNumerals(),
                            color = FinTrackTheme.palette.primaryText
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Income", style = MaterialTheme.typography.bodyMedium, color = FinTrackTheme.palette.secondaryText)
                        Text(
                            totalIncomeText,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold).withTabularNumerals(),
                            color = FinTrackTheme.palette.accentGreen
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp)),
                singleLine = true,
                placeholder = { Text("Search title, merchant, or note", color = FinTrackTheme.palette.secondaryText) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = FinTrackTheme.palette.secondaryText) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = FinTrackTheme.palette.mutedTrack,
                    unfocusedContainerColor = FinTrackTheme.palette.mutedTrack,
                    disabledContainerColor = FinTrackTheme.palette.mutedTrack,
                    focusedBorderColor = FinTrackTheme.palette.accentGreen,
                    unfocusedBorderColor = FinTrackTheme.palette.border,
                    focusedTextColor = FinTrackTheme.palette.primaryText,
                    unfocusedTextColor = FinTrackTheme.palette.primaryText,
                    cursorColor = FinTrackTheme.palette.accentGreen
                ),
                shape = RoundedCornerShape(16.dp)
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomFilterChip(
                    selected = selectedCategory == null,
                    onClick = { onCategorySelected(null) },
                    label = "All Categories"
                )
                TransactionCategory.entries.filter { it != TransactionCategory.Income }.forEach { category ->
                    CustomFilterChip(
                        selected = selectedCategory == category,
                        onClick = { onCategorySelected(if (selectedCategory == category) null else category) },
                        label = category.label
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomFilterChip(
                    selected = selectedIsIncome == null,
                    onClick = { onIncomeTypeSelected(null) },
                    label = "All types"
                )
                CustomFilterChip(
                    selected = selectedIsIncome == false,
                    onClick = { onIncomeTypeSelected(if (selectedIsIncome == false) null else false) },
                    label = "Expenses"
                )
                CustomFilterChip(
                    selected = selectedIsIncome == true,
                    onClick = { onIncomeTypeSelected(if (selectedIsIncome == true) null else true) },
                    label = "Income"
                )
                PaymentMethod.entries.forEach { method ->
                    CustomFilterChip(
                        selected = selectedPaymentMethod == method,
                        onClick = { onPaymentMethodSelected(if (selectedPaymentMethod == method) null else method) },
                        label = method.label
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Transactions", style = MaterialTheme.typography.titleLarge, color = FinTrackTheme.palette.primaryText)
        }

        if (transactions.isEmpty()) {
            item {
                FinTrackCard(cornerRadius = 18.dp, contentPadding = PaddingValues(20.dp)) {
                    Text(
                        text = if (searchQuery.isNotBlank() || selectedCategory != null || selectedIsIncome != null || selectedPaymentMethod != null) {
                            "No transactions match these filters."
                        } else {
                            "No transactions in this period yet."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = FinTrackTheme.palette.secondaryText
                    )
                }
            }
        } else {
            items(transactions, key = { it.id }) { item ->
                FinTrackCard(cornerRadius = 16.dp, contentPadding = PaddingValues(0.dp)) {
                    TransactionRow(item = item, onClick = { onTransactionClick(item) }, showChevron = true)
                }
            }
        }
    }
}

@Composable
private fun CustomFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val bgColor = if (selected) FinTrackTheme.palette.accentGreenTint else FinTrackTheme.palette.mutedTrack
    val borderColor = if (selected) FinTrackTheme.palette.accentGreen else FinTrackTheme.palette.border
    val textColor = if (selected) FinTrackTheme.palette.accentGreen else FinTrackTheme.palette.secondaryText
    val fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = textColor,
            fontWeight = fontWeight
        )
    }
}
