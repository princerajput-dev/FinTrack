package com.example.fintrack.ui.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.fintrack.ui.theme.FinTrackColors
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class SupportedCurrency(
    val code: String,
    val symbol: String,
    val currencyName: String
) {
    INR("INR", "₹", "Indian Rupee"),
    USD("USD", "$", "US Dollar"),
    EUR("EUR", "€", "Euro"),
    GBP("GBP", "£", "British Pound"),
    JPY("JPY", "¥", "Japanese Yen"),
    CAD("CAD", "C$", "Canadian Dollar"),
    AUD("AUD", "A$", "Australian Dollar"),
    AED("AED", "AED ", "UAE Dirham"),
    SAR("SAR", "SAR ", "Saudi Riyal"),
    SGD("SGD", "S$", "Singapore Dollar"),
    BRL("BRL", "R$", "Brazilian Real"),
    CNY("CNY", "¥", "Chinese Yuan");

    companion object {
        fun fromCode(code: String): SupportedCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
    }
}

enum class PaymentMethod(val label: String) {
    Cash("Cash"),
    CreditCard("Credit Card"),
    DebitCard("Debit Card"),
    BankTransfer("Bank Transfer"),
    DigitalWallet("Digital Wallet")
}

enum class TransactionCategory(
    val label: String,
    val tint: Color
) {
    Food("Food", FinTrackColors.InkBlack),
    Transportation("Transportation", FinTrackColors.InkBlack),
    Shopping("Shopping", FinTrackColors.InkBlack),
    Bills("Bills & Utilities", FinTrackColors.InkBlack),
    Housing("Housing", FinTrackColors.InkBlack),
    Health("Health", FinTrackColors.InkBlack),
    Entertainment("Entertainment", FinTrackColors.InkBlack),
    Subscriptions("Subscriptions", FinTrackColors.InkBlack),
    Digital("Digital Services", FinTrackColors.InkBlack),
    Retail("Retail", FinTrackColors.InkBlack),
    Education("Education", FinTrackColors.InkBlack),
    Personal("Personal Care", FinTrackColors.InkBlack),
    Others("Others", FinTrackColors.InkBlack),
    Income("Income", FinTrackColors.PositiveGreen)
}

@Immutable
data class TransactionItem(
    val id: String,
    val title: String,
    val merchant: String,
    val category: TransactionCategory,
    val amount: Double,
    val isIncome: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.Cash,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val currencyCode: String = "USD"
) {
    val shortDate: String get() = formatTimestamp(timestamp, "MMM d")
    val fullDate: String get() = formatTimestamp(timestamp, "EEEE, MMMM d, yyyy")

    val formattedSignedAmount: String
        get() {
            val formatted = formatCurrencyAmount(amount, currencyCode)
            return if (isIncome) "+$formatted" else "-$formatted"
        }

    val formattedPlainAmount: String
        get() = formatCurrencyAmount(amount, currencyCode)
}

fun formatCurrencyAmount(amount: Double, currencyCode: String): String {
    val currency = SupportedCurrency.fromCode(currencyCode)
    val formatter = java.text.NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = if (currency == SupportedCurrency.JPY) 0 else 2
        maximumFractionDigits = if (currency == SupportedCurrency.JPY) 0 else 2
    }
    return "${currency.symbol}${formatter.format(amount)}"
}

fun formatTimestamp(timestamp: Long, pattern: String, locale: Locale = Locale.getDefault()): String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(pattern, locale))

@Immutable
data class BudgetCategoryItem(
    val name: String,
    val category: TransactionCategory,
    val amountText: String,
    val progress: Float,
    val targetText: String = "",
    val spentAmount: Double = 0.0,
    val targetAmount: Double = 0.0
)

object FinTrackSampleData {
    val transactions = listOf(
        TransactionItem(
            id = "gym",
            title = "Gym Membership",
            merchant = "Gym Membership",
            category = TransactionCategory.Health,
            amount = 29.50,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = sampleTimestamp(24)
        ),
        TransactionItem(
            id = "starbucks",
            title = "Starbucks Coffee",
            merchant = "Starbucks Coffee",
            category = TransactionCategory.Food,
            amount = 12.50,
            paymentMethod = PaymentMethod.DigitalWallet,
            timestamp = sampleTimestamp(23)
        ),
        TransactionItem(
            id = "playstore",
            title = "Play Store",
            merchant = "Play Store",
            category = TransactionCategory.Digital,
            amount = 18.90,
            paymentMethod = PaymentMethod.CreditCard,
            timestamp = sampleTimestamp(22)
        ),
        TransactionItem(
            id = "shopping",
            title = "Shopping",
            merchant = "Shopping",
            category = TransactionCategory.Retail,
            amount = 84.00,
            paymentMethod = PaymentMethod.DebitCard,
            timestamp = sampleTimestamp(21)
        ),
        TransactionItem(
            id = "metro",
            title = "Metro pass",
            merchant = "Metro pass",
            category = TransactionCategory.Transportation,
            amount = 24.00,
            paymentMethod = PaymentMethod.Cash,
            timestamp = sampleTimestamp(20)
        ),
        TransactionItem(
            id = "salary",
            title = "Monthly salary",
            merchant = "Employer Payroll",
            category = TransactionCategory.Income,
            amount = 5250.00,
            isIncome = true,
            paymentMethod = PaymentMethod.BankTransfer,
            timestamp = sampleTimestamp(17)
        )
    )

    private fun sampleTimestamp(day: Int): Long {
        val currentMonth = java.time.LocalDate.now()
        return currentMonth.withDayOfMonth(day.coerceAtMost(currentMonth.lengthOfMonth()))
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}
