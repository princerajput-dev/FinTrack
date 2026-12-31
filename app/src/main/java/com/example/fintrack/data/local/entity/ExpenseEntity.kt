package com.example.fintrack.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val merchant: String,
    val shortDate: String,
    val fullDate: String,
    val amount: Double,
    val category: TransactionCategory,
    val isIncome: Boolean,
    val paymentMethod: PaymentMethod = PaymentMethod.Cash,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
