package com.example.fintrack.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.model.BudgetCategoryItem
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

data class ExpensePeriod(
    val start: LocalDate,
    val endInclusive: LocalDate
) {
    val startTimestamp: Long
        get() = start.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val endTimestamp: Long
        get() = endInclusive.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
    val label: String
        get() = if (start.year == endInclusive.year && start.month == endInclusive.month) {
            start.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))
        } else {
            "${start.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}–" +
                endInclusive.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
        }

    val dayCount: Long
        get() = maxOf(1L, ChronoUnit.DAYS.between(start, endInclusive) + 1)

    companion object {
        fun currentMonth(): ExpensePeriod {
            val now = LocalDate.now()
            return ExpensePeriod(now.withDayOfMonth(1), now.withDayOfMonth(now.lengthOfMonth()))
        }
    }
}

@Immutable
data class ExpenseUiState(
    val allTransactions: List<TransactionItem> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val periodTransactions: List<TransactionItem> = emptyList(),
    val totalIncome: Double = 0.0,
    val totalExpenses: Double = 0.0,
    val period: ExpensePeriod = ExpensePeriod.currentMonth(),
    val monthlyBudget: Double = 0.0,
    val categoryBreakdown: List<BudgetCategoryItem> = emptyList(),
    val spendingTrendPoints: List<Float> = emptyList(),
    val spendingTrendLabels: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: TransactionCategory? = null,
    val selectedIsIncome: Boolean? = null,
    val selectedPaymentMethod: PaymentMethod? = null,
    val selectedRecurringOnly: Boolean = false,
    val recurringTransactionIds: Set<String> = emptySet(),
    val currencyCode: String = "USD",
    val subscriptions: List<RecurringEntity> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val activeSubscriptions: List<RecurringEntity>
        get() = subscriptions
            .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.ACTIVE }
            .sortedBy { SubscriptionCalculations.dueDateOf(it) }

    val pausedSubscriptions: List<RecurringEntity>
        get() = subscriptions
            .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.PAUSED }
            .sortedBy { SubscriptionCalculations.dueDateOf(it) }

    val cancelledSubscriptions: List<RecurringEntity>
        get() = subscriptions
            .filter { SubscriptionStatus.fromString(it.status) == SubscriptionStatus.CANCELLED }
            .sortedByDescending { it.cancelledDate ?: it.nextDueDate }

    val expectedMonthlySpendByCurrency: Map<String, Double>
        get() = SubscriptionCalculations.expectedMonthlySpendByCurrency(subscriptions)

    val expectedDueNext7DaysByCurrency: Map<String, Double>
        get() = SubscriptionCalculations.expectedDueWithinDaysByCurrency(subscriptions, days = 7L)

    val netCashFlow: Double
        get() = totalIncome - totalExpenses

    val formattedNetCashFlow: String
        get() = (if (netCashFlow >= 0) "+" else "-") + formatCurrency(abs(netCashFlow))

    val formattedPlainNetCashFlow: String
        get() = formatCurrency(netCashFlow)

    val formattedTotalIncome: String
        get() = com.example.fintrack.ui.model.formatCurrencyAmount(totalIncome, currencyCode)

    val formattedTotalExpenses: String
        get() = com.example.fintrack.ui.model.formatCurrencyAmount(totalExpenses, currencyCode)

    val isBudgetSet: Boolean
        get() = monthlyBudget > 0.0

    val budgetSpent: Double
        get() = periodTransactions.filterNot { it.isIncome }.sumOf { it.amount }

    val budgetRemaining: Double
        get() = (monthlyBudget - budgetSpent).coerceAtLeast(0.0)

    val overBudgetAmount: Double
        get() = if (isOverBudget) (budgetSpent - monthlyBudget).coerceAtLeast(0.0) else 0.0

    val budgetProgress: Float
        get() = if (monthlyBudget > 0) (budgetSpent / monthlyBudget).toFloat() else 0f

    val isOverBudget: Boolean
        get() = monthlyBudget > 0 && budgetSpent > monthlyBudget

    val isNearBudgetLimit: Boolean
        get() = monthlyBudget > 0 && budgetProgress >= 0.8f && !isOverBudget

    val dailyAverageSpend: Double
        get() = totalExpenses / period.dayCount

    val savingsRate: Float
        get() = if (totalIncome > 0) ((netCashFlow / totalIncome) * 100).toFloat().coerceIn(-100f, 100f) else 0f

    val topSpendingCategory: BudgetCategoryItem?
        get() = categoryBreakdown.maxByOrNull { it.spentAmount }

    val highestExpense: TransactionItem?
        get() = periodTransactions.filterNot { it.isIncome }.maxByOrNull { it.amount }

    val formattedBudgetSpent: String get() = com.example.fintrack.ui.model.formatCurrencyAmount(budgetSpent, currencyCode)
    val formattedBudget: String get() = com.example.fintrack.ui.model.formatCurrencyAmount(monthlyBudget, currencyCode)
    val formattedBudgetRemaining: String get() = com.example.fintrack.ui.model.formatCurrencyAmount(budgetRemaining, currencyCode)
    val formattedOverBudgetAmount: String get() = com.example.fintrack.ui.model.formatCurrencyAmount(overBudgetAmount, currencyCode)
    val formattedDailyAverage: String get() = com.example.fintrack.ui.model.formatCurrencyAmount(dailyAverageSpend, currencyCode)
    val formattedHighestExpense: String get() = highestExpense?.let { com.example.fintrack.ui.model.formatCurrencyAmount(it.amount, currencyCode) } ?: com.example.fintrack.ui.model.formatCurrencyAmount(0.0, currencyCode)

    private fun formatCurrency(amount: Double): String {
        return com.example.fintrack.ui.model.formatCurrencyAmount(amount, currencyCode)
    }
}
