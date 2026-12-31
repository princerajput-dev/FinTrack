package com.example.fintrack.data.repository

import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.ui.model.TransactionItem
import kotlinx.coroutines.flow.Flow

interface TransactionRunner {
    suspend fun <T> runInTransaction(block: suspend () -> T): T
}

interface ExpenseRepository {
    val allExpenses: Flow<List<TransactionItem>>
    val budgets: Flow<Map<String, Double>>
    val customCategories: Flow<List<CategoryEntity>>
    val recurringExpenses: Flow<List<RecurringEntity>>
    fun getExpenseById(id: String): Flow<TransactionItem?>
    val totalIncome: Flow<Double>
    val totalExpenses: Flow<Double>

    suspend fun insertExpense(item: TransactionItem)
    suspend fun updateExpense(item: TransactionItem)
    suspend fun deleteExpense(id: String)
    suspend fun importExpenses(items: List<TransactionItem>)
    suspend fun insertCategory(category: CategoryEntity)
    suspend fun insertRecurring(recurring: RecurringEntity)
    suspend fun updateRecurring(recurring: RecurringEntity)
    suspend fun deleteRecurring(id: String)
    suspend fun getRecurringById(id: String): RecurringEntity?
    suspend fun getAllRecurringOnce(): List<RecurringEntity>

    /**
     * Atomically and idempotently records one real expense transaction for the current
     * billing cycle and advances the subscription's next expected date.
     * Returns true if a payment was newly recorded, false if already paid or not active.
     */
    suspend fun markSubscriptionPaid(
        id: String,
        expectedDueDateMillis: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean

    /**
     * Snoozes the reminder for an active subscription without altering its billing due date.
     * Returns the updated subscription, or null if not found or not active.
     */
    suspend fun snoozeSubscription(
        id: String,
        nowMillis: Long = System.currentTimeMillis()
    ): RecurringEntity?

    suspend fun pauseSubscription(id: String): RecurringEntity?
    suspend fun resumeSubscription(id: String): RecurringEntity?
    suspend fun cancelSubscription(id: String, nowMillis: Long = System.currentTimeMillis()): RecurringEntity?

    suspend fun seedInitialDataIfEmpty()
    suspend fun seedDemoData()
    suspend fun saveBudget(categoryKey: String, amount: Double)
    suspend fun deleteAllExpenses()
}
