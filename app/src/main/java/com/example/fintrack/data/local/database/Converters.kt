package com.example.fintrack.data.local.database

import androidx.room.TypeConverter
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory

class Converters {
    @TypeConverter
    fun fromCategory(category: TransactionCategory): String {
        return category.name
    }

    @TypeConverter
    fun toCategory(value: String): TransactionCategory {
        return try {
            TransactionCategory.valueOf(value)
        } catch (e: Exception) {
            TransactionCategory.Food
        }
    }

    @TypeConverter
    fun fromPaymentMethod(method: PaymentMethod): String {
        return method.name
    }

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod {
        return try {
            PaymentMethod.valueOf(value)
        } catch (e: Exception) {
            PaymentMethod.Cash
        }
    }
}
