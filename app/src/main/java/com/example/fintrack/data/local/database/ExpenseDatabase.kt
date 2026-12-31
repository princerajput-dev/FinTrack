package com.example.fintrack.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.fintrack.data.local.dao.ExpenseDao
import com.example.fintrack.data.local.dao.BudgetDao
import com.example.fintrack.data.local.dao.CategoryDao
import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.local.entity.BudgetEntity
import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.ExpenseEntity
import com.example.fintrack.data.local.entity.RecurringEntity

@Database(
    entities = [ExpenseEntity::class, BudgetEntity::class, CategoryEntity::class, RecurringEntity::class],
    version = 7,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun categoryDao(): CategoryDao
    abstract fun recurringDao(): RecurringDao
}
