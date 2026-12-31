package com.example.fintrack.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory

@Entity(tableName = "recurring_expenses")
data class RecurringEntity(
    @PrimaryKey val id: String,
    val title: String,
    val merchant: String,
    val category: TransactionCategory,
    val amount: Double,
    val isIncome: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.CreditCard,
    val frequency: String = "MONTHLY",
    val nextDueDate: Long,
    val lastProcessedDate: Long = 0L,
    val isActive: Boolean = true,
    @ColumnInfo(defaultValue = "USD")
    val currencyCode: String = "USD",
    val reminderLeadDays: Int? = 1,
    @ColumnInfo(defaultValue = "ACTIVE")
    val status: String = if (isActive) "ACTIVE" else "PAUSED",
    @ColumnInfo(defaultValue = "")
    val notes: String = "",
    @ColumnInfo(defaultValue = "1")
    val billingAnchorDay: Int = 1,
    @ColumnInfo(defaultValue = "")
    val dueDateIso: String = "",
    val lastPaymentId: String? = null,
    @ColumnInfo(defaultValue = "0")
    val lastNotifiedDueDate: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val snoozedUntil: Long = 0L,
    val cancelledDate: Long? = null,
    @ColumnInfo(defaultValue = "0")
    val isFreeTrial: Boolean = false,
    @ColumnInfo(defaultValue = "")
    val trialEndsIso: String = ""
)
