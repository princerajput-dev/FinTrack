package com.example.fintrack.data.backup

import com.example.fintrack.data.local.dao.BudgetDao
import com.example.fintrack.data.local.dao.CategoryDao
import com.example.fintrack.data.local.dao.ExpenseDao
import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.local.entity.BudgetEntity
import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.ExpenseEntity
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.data.preferences.AppThemeMode
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.data.repository.TransactionRunner
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class FinTrackBackup(
    val version: Int = CURRENT_VERSION,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val currencyCode: String = "USD",
    val themeMode: String = AppThemeMode.SYSTEM.name,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val subscriptions: List<SubscriptionBackup> = emptyList(),
    val transactions: List<TransactionBackup> = emptyList(),
    val budgets: List<BudgetBackup> = emptyList(),
    val customCategories: List<CategoryBackup> = emptyList()
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class SubscriptionBackup(
    val id: String,
    val title: String,
    val merchant: String,
    val category: String,
    val amount: Double,
    val isIncome: Boolean = false,
    val paymentMethod: String = PaymentMethod.CreditCard.name,
    val frequency: String = "MONTHLY",
    val nextDueDate: Long,
    val lastProcessedDate: Long = 0L,
    val isActive: Boolean = true,
    val currencyCode: String = "USD",
    val reminderLeadDays: Int? = 1,
    val status: String = "ACTIVE",
    val notes: String = "",
    val billingAnchorDay: Int = 1,
    val dueDateIso: String = "",
    val lastPaymentId: String? = null,
    val lastNotifiedDueDate: Long = 0L,
    val snoozedUntil: Long = 0L,
    val cancelledDate: Long? = null,
    val isFreeTrial: Boolean = false,
    val trialEndsIso: String = ""
)

@Serializable
data class TransactionBackup(
    val id: String,
    val title: String,
    val merchant: String,
    val shortDate: String,
    val fullDate: String,
    val amount: Double,
    val category: String,
    val isIncome: Boolean,
    val paymentMethod: String = PaymentMethod.Cash.name,
    val note: String = "",
    val timestamp: Long
)

@Serializable
data class BudgetBackup(
    val categoryKey: String,
    val amount: Double
)

@Serializable
data class CategoryBackup(
    val id: String,
    val name: String,
    val colorHex: String,
    val isIncome: Boolean = false
)

data class BackupRestoreResult(
    val subscriptionsRestored: Int,
    val transactionsRestored: Int,
    val budgetsRestored: Int,
    val categoriesRestored: Int
)

interface BackupService {
    suspend fun exportJson(): String
    suspend fun restoreJson(rawJson: String): BackupRestoreResult
}

@Singleton
class FinTrackBackupManager @Inject constructor(
    private val expenseDao: ExpenseDao,
    private val budgetDao: BudgetDao,
    private val categoryDao: CategoryDao,
    private val recurringDao: RecurringDao,
    private val preferences: FinTrackPreferences,
    private val transactionRunner: TransactionRunner
) : BackupService {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun exportJson(): String {
        val backup = FinTrackBackup(
            version = FinTrackBackup.CURRENT_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            currencyCode = preferences.currencyCode.first(),
            themeMode = preferences.themeMode.first().name,
            reminderHour = preferences.reminderHour.first(),
            reminderMinute = preferences.reminderMinute.first(),
            subscriptions = recurringDao.getAllRecurringOnce().map { it.toBackup() },
            transactions = expenseDao.getAllExpenses().first().map { it.toBackup() },
            budgets = budgetDao.getBudgets().first().map { BudgetBackup(it.categoryKey, it.amount) },
            customCategories = categoryDao.getAllCategories().first().map {
                CategoryBackup(it.id, it.name, it.colorHex, it.isIncome)
            }
        )
        return json.encodeToString(backup)
    }

    override suspend fun restoreJson(rawJson: String): BackupRestoreResult {
        require(rawJson.isNotBlank()) { "Backup file is empty." }
        val backup = try {
            json.decodeFromString<FinTrackBackup>(rawJson)
        } catch (exception: Exception) {
            throw IllegalArgumentException("Invalid FinTrack backup file: ${exception.message ?: "could not parse JSON"}")
        }
        require(backup.version in 1..FinTrackBackup.CURRENT_VERSION) {
            "Unsupported backup version: ${backup.version}"
        }

        val validSubscriptions = backup.subscriptions.filter {
            it.id.isNotBlank() && it.title.isNotBlank() && it.amount.isFinite() && it.amount > 0.0
        }
        val validTransactions = backup.transactions.filter {
            it.id.isNotBlank() && it.title.isNotBlank() && it.amount.isFinite() && it.amount > 0.0
        }
        val validBudgets = backup.budgets.filter {
            it.categoryKey.isNotBlank() && it.amount.isFinite() && it.amount >= 0.0
        }
        val validCategories = backup.customCategories.filter {
            it.id.isNotBlank() && it.name.isNotBlank()
        }

        transactionRunner.runInTransaction {
            validSubscriptions.forEach { recurringDao.insertRecurring(it.toEntity()) }
            if (validTransactions.isNotEmpty()) {
                expenseDao.insertExpenses(validTransactions.map { it.toEntity() })
            }
            validBudgets.forEach { budgetDao.saveBudget(BudgetEntity(it.categoryKey, it.amount)) }
            validCategories.forEach {
                categoryDao.insertCategory(CategoryEntity(it.id, it.name, it.colorHex, it.isIncome))
            }
        }

        preferences.setCurrencyCode(backup.currencyCode.ifBlank { "USD" })
        preferences.setThemeMode(AppThemeMode.fromStored(backup.themeMode))
        preferences.setReminderTime(backup.reminderHour, backup.reminderMinute)

        return BackupRestoreResult(
            subscriptionsRestored = validSubscriptions.size,
            transactionsRestored = validTransactions.size,
            budgetsRestored = validBudgets.size,
            categoriesRestored = validCategories.size
        )
    }

    private fun RecurringEntity.toBackup() = SubscriptionBackup(
        id = id,
        title = title,
        merchant = merchant,
        category = category.name,
        amount = amount,
        isIncome = isIncome,
        paymentMethod = paymentMethod.name,
        frequency = frequency,
        nextDueDate = nextDueDate,
        lastProcessedDate = lastProcessedDate,
        isActive = isActive,
        currencyCode = currencyCode,
        reminderLeadDays = reminderLeadDays,
        status = status,
        notes = notes,
        billingAnchorDay = billingAnchorDay,
        dueDateIso = dueDateIso,
        lastPaymentId = lastPaymentId,
        lastNotifiedDueDate = lastNotifiedDueDate,
        snoozedUntil = snoozedUntil,
        cancelledDate = cancelledDate,
        isFreeTrial = isFreeTrial,
        trialEndsIso = trialEndsIso
    )

    private fun SubscriptionBackup.toEntity() = RecurringEntity(
        id = id,
        title = title,
        merchant = merchant.ifBlank { title },
        category = runCatching { TransactionCategory.valueOf(category) }.getOrDefault(TransactionCategory.Subscriptions),
        amount = amount,
        isIncome = isIncome,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CreditCard),
        frequency = frequency,
        nextDueDate = nextDueDate,
        lastProcessedDate = lastProcessedDate,
        isActive = isActive,
        currencyCode = currencyCode.ifBlank { "USD" }.uppercase(),
        reminderLeadDays = reminderLeadDays,
        status = status,
        notes = notes,
        billingAnchorDay = billingAnchorDay.coerceIn(1, 31),
        dueDateIso = dueDateIso,
        lastPaymentId = lastPaymentId,
        lastNotifiedDueDate = lastNotifiedDueDate,
        snoozedUntil = snoozedUntil,
        cancelledDate = cancelledDate,
        isFreeTrial = isFreeTrial,
        trialEndsIso = trialEndsIso
    )

    private fun ExpenseEntity.toBackup() = TransactionBackup(
        id = id,
        title = title,
        merchant = merchant,
        shortDate = shortDate,
        fullDate = fullDate,
        amount = amount,
        category = category.name,
        isIncome = isIncome,
        paymentMethod = paymentMethod.name,
        note = note,
        timestamp = timestamp
    )

    private fun TransactionBackup.toEntity() = ExpenseEntity(
        id = id,
        title = title,
        merchant = merchant.ifBlank { title },
        shortDate = shortDate,
        fullDate = fullDate,
        amount = amount,
        category = runCatching { TransactionCategory.valueOf(category) }.getOrDefault(TransactionCategory.Others),
        isIncome = isIncome,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.Cash),
        note = note,
        timestamp = timestamp
    )
}
