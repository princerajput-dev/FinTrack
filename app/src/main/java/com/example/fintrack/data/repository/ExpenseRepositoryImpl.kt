package com.example.fintrack.data.repository

import com.example.fintrack.data.local.dao.BudgetDao
import com.example.fintrack.data.local.dao.CategoryDao
import com.example.fintrack.data.local.dao.ExpenseDao
import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.local.entity.BudgetEntity
import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.ExpenseEntity
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.model.FinTrackSampleData
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatTimestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepositoryImpl @Inject constructor(
    private val expenseDao: ExpenseDao,
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao,
    private val recurringDao: RecurringDao,
    private val preferences: FinTrackPreferences,
    private val transactionRunner: TransactionRunner = object : TransactionRunner {
        override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
    }
) : ExpenseRepository {

    override val allExpenses: Flow<List<TransactionItem>> =
        expenseDao.getAllExpenses().map { entities ->
            entities.map { it.toTransactionItem() }
        }

    override fun getExpenseById(id: String): Flow<TransactionItem?> =
        expenseDao.getExpenseById(id).map { entity ->
            entity?.toTransactionItem()
        }

    override val totalIncome: Flow<Double> = expenseDao.getTotalIncome()

    override val totalExpenses: Flow<Double> = expenseDao.getTotalExpenses()

    override val budgets: Flow<Map<String, Double>> =
        budgetDao.getBudgets().map { items -> items.associate { it.categoryKey to it.amount } }

    override val customCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()

    override val recurringExpenses: Flow<List<RecurringEntity>> = recurringDao.getAllRecurring()

    override suspend fun insertExpense(item: TransactionItem) {
        expenseDao.insertExpense(item.toExpenseEntity())
    }

    override suspend fun updateExpense(item: TransactionItem) {
        expenseDao.updateExpense(item.toExpenseEntity())
    }

    override suspend fun deleteExpense(id: String) {
        expenseDao.deleteExpenseById(id)
    }

    override suspend fun importExpenses(items: List<TransactionItem>) {
        if (items.isNotEmpty()) {
            expenseDao.insertExpenses(items.map { it.toExpenseEntity() })
        }
    }

    override suspend fun insertCategory(category: CategoryEntity) {
        categoryDao.insertCategory(category)
    }

    override suspend fun insertRecurring(recurring: RecurringEntity) {
        recurringDao.insertRecurring(recurring)
    }

    override suspend fun updateRecurring(recurring: RecurringEntity) {
        recurringDao.updateRecurring(recurring)
    }

    override suspend fun deleteRecurring(id: String) {
        recurringDao.deleteRecurringById(id)
    }

    override suspend fun getRecurringById(id: String): RecurringEntity? =
        recurringDao.getRecurringByIdOnce(id)

    override suspend fun getAllRecurringOnce(): List<RecurringEntity> =
        recurringDao.getAllRecurringOnce()

    override suspend fun markSubscriptionPaid(
        id: String,
        expectedDueDateMillis: Long?,
        nowMillis: Long
    ): Boolean = transactionRunner.runInTransaction {
        val current = recurringDao.getRecurringByIdOnce(id) ?: return@runInTransaction false
        if (SubscriptionStatus.fromString(current.status) != SubscriptionStatus.ACTIVE) {
            return@runInTransaction false
        }
        // Guard against stale notification taps or duplicate clicks after already advancing.
        if (expectedDueDateMillis != null && current.nextDueDate != expectedDueDateMillis) {
            return@runInTransaction false
        }

        val zoneId = ZoneId.systemDefault()
        val currentDueDate = SubscriptionCalculations.dueDateOf(current, zoneId)
        // Once a cycle is paid, don't let reopening the dialog record the next cycle early.
        if (current.lastPaymentId != null && currentDueDate.isAfter(Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate())) {
            return@runInTransaction false
        }
        val currentDueIso = SubscriptionCalculations.localDateToIso(currentDueDate)
        val paymentId = SubscriptionCalculations.paymentTransactionId(
            subscriptionId = current.id,
            dueDateIso = currentDueIso,
            dueDateMillis = current.nextDueDate
        )

        if (current.lastPaymentId == paymentId) {
            return@runInTransaction false
        }

        val paymentNote = buildString {
            append("Paid subscription (${current.currencyCode})")
            if (current.notes.isNotBlank()) {
                append(" · ")
                append(current.notes.trim())
            }
        }
        val shortDate = formatTimestamp(nowMillis, "MMM d")
        val fullDate = formatTimestamp(nowMillis, "EEEE, MMMM d, yyyy")
        val logged = ExpenseEntity(
            id = paymentId,
            title = current.title,
            merchant = current.merchant,
            shortDate = shortDate,
            fullDate = fullDate,
            amount = current.amount,
            category = current.category,
            isIncome = current.isIncome,
            paymentMethod = current.paymentMethod,
            note = paymentNote,
            timestamp = nowMillis
        )

        val insertResult = expenseDao.insertExpenseIgnore(logged)
        if (insertResult == -1L) {
            // Already recorded for this billing cycle. Ensure we don't double-insert.
            return@runInTransaction false
        }

        val cycle = BillingCycle.fromString(current.frequency)
        val anchorDay = SubscriptionCalculations.effectiveAnchorDay(current, zoneId)
        val nextDate = SubscriptionCalculations.advanceDueDate(currentDueDate, cycle, anchorDay)
        val nextDueMillis = SubscriptionCalculations.localDateToEpochMillis(nextDate, zoneId)
        val nextDueIso = SubscriptionCalculations.localDateToIso(nextDate)

        recurringDao.updateRecurring(
            current.copy(
                nextDueDate = nextDueMillis,
                dueDateIso = nextDueIso,
                billingAnchorDay = anchorDay,
                lastProcessedDate = nowMillis,
                lastPaymentId = paymentId,
                lastNotifiedDueDate = 0L,
                snoozedUntil = 0L,
                isFreeTrial = false,
                trialEndsIso = ""
            )
        )
        true
    }

    override suspend fun snoozeSubscription(id: String, nowMillis: Long): RecurringEntity? =
        transactionRunner.runInTransaction {
            val current = recurringDao.getRecurringByIdOnce(id) ?: return@runInTransaction null
            if (SubscriptionStatus.fromString(current.status) != SubscriptionStatus.ACTIVE) {
                return@runInTransaction null
            }
            val zoneId = ZoneId.systemDefault()
            val dueDate = SubscriptionCalculations.reminderReferenceDate(current, zoneId)
            val hour = preferences.reminderHour.first()
            val minute = preferences.reminderMinute.first()
            val snoozeUntil = SubscriptionCalculations.calculateSnoozeUntil(
                dueDate = dueDate,
                now = Instant.ofEpochMilli(nowMillis),
                zoneId = zoneId,
                hourOfDay = hour,
                minute = minute
            ).toEpochMilli()
            val updated = current.copy(snoozedUntil = snoozeUntil)
            recurringDao.updateRecurring(updated)
            updated
        }

    override suspend fun pauseSubscription(id: String): RecurringEntity? =
        transactionRunner.runInTransaction {
            val current = recurringDao.getRecurringByIdOnce(id) ?: return@runInTransaction null
            if (SubscriptionStatus.fromString(current.status) == SubscriptionStatus.CANCELLED) {
                return@runInTransaction null
            }
            val updated = current.copy(
                isActive = false,
                status = SubscriptionStatus.PAUSED.name,
                snoozedUntil = 0L
            )
            recurringDao.updateRecurring(updated)
            updated
        }

    override suspend fun resumeSubscription(id: String): RecurringEntity? =
        transactionRunner.runInTransaction {
            val current = recurringDao.getRecurringByIdOnce(id) ?: return@runInTransaction null
            val updated = current.copy(
                isActive = true,
                status = SubscriptionStatus.ACTIVE.name,
                cancelledDate = null,
                snoozedUntil = 0L,
                lastNotifiedDueDate = 0L
            )
            recurringDao.updateRecurring(updated)
            updated
        }

    override suspend fun cancelSubscription(id: String, nowMillis: Long): RecurringEntity? =
        transactionRunner.runInTransaction {
            val current = recurringDao.getRecurringByIdOnce(id) ?: return@runInTransaction null
            val updated = current.copy(
                isActive = false,
                status = SubscriptionStatus.CANCELLED.name,
                cancelledDate = nowMillis,
                snoozedUntil = 0L
            )
            recurringDao.updateRecurring(updated)
            updated
        }

    override suspend fun seedInitialDataIfEmpty() {
        if (!preferences.isSampleDataSeeded()) {
            preferences.markSampleDataSeeded()
        }
    }

    override suspend fun seedDemoData() {
        val initialEntities = FinTrackSampleData.transactions.mapIndexed { index, item ->
            item.copy(timestamp = item.timestamp - (index * 60000L)).toExpenseEntity()
        }
        expenseDao.insertExpenses(initialEntities)
        preferences.markSampleDataSeeded()
    }

    override suspend fun saveBudget(categoryKey: String, amount: Double) {
        require(amount >= 0.0 && amount.isFinite()) { "Budget must be a finite, non-negative amount." }
        budgetDao.saveBudget(BudgetEntity(categoryKey, amount))
    }

    override suspend fun deleteAllExpenses() {
        expenseDao.deleteAll()
        budgetDao.clearBudgets()
    }

    private fun ExpenseEntity.toTransactionItem(): TransactionItem {
        return TransactionItem(
            id = id,
            title = title,
            merchant = merchant,
            category = category,
            amount = amount,
            isIncome = isIncome,
            paymentMethod = paymentMethod,
            note = note,
            timestamp = timestamp
        )
    }

    private fun TransactionItem.toExpenseEntity(): ExpenseEntity {
        return ExpenseEntity(
            id = id,
            title = title,
            merchant = merchant,
            shortDate = shortDate,
            fullDate = fullDate,
            amount = amount,
            category = category,
            isIncome = isIncome,
            paymentMethod = paymentMethod,
            note = note,
            timestamp = timestamp
        )
    }
}
