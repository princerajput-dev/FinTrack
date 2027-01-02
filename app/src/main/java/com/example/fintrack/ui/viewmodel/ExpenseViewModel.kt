package com.example.fintrack.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fintrack.data.backup.BackupRestoreResult
import com.example.fintrack.data.backup.BackupService
import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.data.preferences.AppPreferences
import com.example.fintrack.data.preferences.AppThemeMode
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.data.repository.ExpenseRepository
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.reminders.SubscriptionReminderScheduler
import com.example.fintrack.ui.model.BudgetCategoryItem
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

object NoOpReminderScheduler : SubscriptionReminderScheduler {
    override suspend fun schedule(subscription: RecurringEntity) = Unit
    override fun cancel(subscriptionId: String) = Unit
    override suspend fun reconcileAll() = Unit
    override fun enqueueReconcileAll() = Unit
    override fun ensurePeriodicReconciliation() = Unit
}

object NoOpBackupService : BackupService {
    override suspend fun exportJson(): String = "{}"
    override suspend fun restoreJson(rawJson: String): BackupRestoreResult =
        BackupRestoreResult(0, 0, 0, 0)
}

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModel @Inject constructor(
    private val repository: ExpenseRepository,
    private val preferences: FinTrackPreferences,
    private val reminderScheduler: SubscriptionReminderScheduler = NoOpReminderScheduler,
    private val backupService: BackupService = NoOpBackupService
) : ViewModel() {
    private val period = MutableStateFlow(ExpensePeriod.currentMonth())
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<TransactionCategory?>(null)
    private val selectedIsIncome = MutableStateFlow<Boolean?>(null)
    private val selectedPaymentMethod = MutableStateFlow<PaymentMethod?>(null)
    private val selectedRecurringOnly = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val loading = MutableStateFlow(true)
    private val retryToken = MutableStateFlow(0)
    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val onboardingCompleted: StateFlow<Boolean?> = preferences.onboardingCompleted.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null
    )
    val currencyCode: StateFlow<String> = preferences.currencyCode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        "USD"
    )
    val themeMode: StateFlow<AppThemeMode> = preferences.themeMode.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppThemeMode.SYSTEM
    )
    val reminderHour: StateFlow<Int> = preferences.reminderHour.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AppPreferences.DEFAULT_REMINDER_HOUR
    )
    val reminderMinute: StateFlow<Int> = preferences.reminderMinute.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        0
    )
    val customCategories: StateFlow<List<CategoryEntity>> = repository.customCategories.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val recurringExpenses: StateFlow<List<RecurringEntity>> = repository.recurringExpenses.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )

    init {
        viewModelScope.launch { seedInitialData() }
    }

    private val transactionFlow = retryToken.flatMapLatest {
        repository.allExpenses.catch { exception ->
            error.value = exception.message ?: "Could not load transactions."
            loading.value = false
            emit(emptyList())
        }
    }
    private val budgetFlow = retryToken.flatMapLatest {
        repository.budgets.catch { exception ->
            error.value = exception.message ?: "Could not load budgets."
            emit(emptyMap())
        }
    }
    private val subscriptionsFlow = retryToken.flatMapLatest {
        repository.recurringExpenses.catch { exception ->
            error.value = exception.message ?: "Could not load subscriptions."
            emit(emptyList())
        }
    }

    val uiState: StateFlow<ExpenseUiState> = combine(
        transactionFlow,
        budgetFlow,
        subscriptionsFlow,
        period,
        searchQuery,
        selectedCategory,
        selectedIsIncome,
        selectedPaymentMethod,
        selectedRecurringOnly,
        error,
        loading,
        currencyCode
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allTransactions = values[0] as List<TransactionItem>
        @Suppress("UNCHECKED_CAST")
        val budgets = values[1] as Map<String, Double>
        @Suppress("UNCHECKED_CAST")
        val subscriptions = values[2] as List<RecurringEntity>
        val activePeriod = values[3] as ExpensePeriod
        val query = values[4] as String
        val category = values[5] as TransactionCategory?
        val isIncome = values[6] as Boolean?
        val paymentMethod = values[7] as PaymentMethod?
        val recurringOnly = values[8] as Boolean
        val stateError = values[9] as String?
        val isLoading = values[10] as Boolean
        val currency = values[11] as String

        val periodTransactions = allTransactions.filter {
            it.timestamp in activePeriod.startTimestamp..activePeriod.endTimestamp
        }
        val linkedPaymentIds = subscriptions.mapNotNull { it.lastPaymentId }.toSet()
        val activeRecurringNames = subscriptions
            .filter { SubscriptionStatus.fromString(it.status) != SubscriptionStatus.CANCELLED }
            .flatMap { listOf(it.title.trim().lowercase(), it.merchant.trim().lowercase()) }
            .filter { it.isNotBlank() }
            .toSet()
        val recurringTransactionIds = periodTransactions.asSequence()
            .filter { item ->
                item.id in linkedPaymentIds ||
                    item.category == TransactionCategory.Subscriptions ||
                    item.title.trim().lowercase() in activeRecurringNames ||
                    item.merchant.trim().lowercase() in activeRecurringNames
            }
            .map { it.id }
            .toSet()

        val filtered = periodTransactions.filter { item ->
            val trimmedQuery = query.trim()
            val matchesQuery = trimmedQuery.isBlank() ||
                item.title.contains(trimmedQuery, ignoreCase = true) ||
                item.merchant.contains(trimmedQuery, ignoreCase = true) ||
                item.note.contains(trimmedQuery, ignoreCase = true) ||
                item.category.label.contains(trimmedQuery, ignoreCase = true) ||
                item.paymentMethod.label.contains(trimmedQuery, ignoreCase = true) ||
                item.amount.toString().contains(trimmedQuery, ignoreCase = true) ||
                com.example.fintrack.ui.model.formatCurrencyAmount(item.amount, currency)
                    .contains(trimmedQuery, ignoreCase = true)
            matchesQuery &&
                (category == null || item.category == category) &&
                (isIncome == null || item.isIncome == isIncome) &&
                (paymentMethod == null || item.paymentMethod == paymentMethod) &&
                (!recurringOnly || item.id in recurringTransactionIds)
        }
        val spentByCategory = periodTransactions.asSequence()
            .filterNot { it.isIncome }
            .groupBy { it.category }
            .mapValues { (_, entries) -> entries.sumOf { it.amount } }
        val categoryBreakdown = TransactionCategory.entries
            .filter { it != TransactionCategory.Income }
            .map { itemCategory ->
                val spent = spentByCategory[itemCategory] ?: 0.0
                val target = budgets[itemCategory.name] ?: 0.0
                BudgetCategoryItem(
                    name = itemCategory.label,
                    category = itemCategory,
                    amountText = com.example.fintrack.ui.model.formatCurrencyAmount(spent, currency),
                    progress = if (target > 0) (spent / target).toFloat() else 0f,
                    targetText = com.example.fintrack.ui.model.formatCurrencyAmount(target, currency),
                    spentAmount = spent,
                    targetAmount = target
                )
            }.sortedWith(
                compareByDescending<BudgetCategoryItem> { it.spentAmount }
                    .thenByDescending { it.progress }
            )
        val trendEnd = minOf(activePeriod.endInclusive, LocalDate.now())
        val recentDays = (6 downTo 0).map { trendEnd.minusDays(it.toLong()) }
        val dailySpend = periodTransactions.asSequence()
            .filterNot { it.isIncome }
            .groupBy { Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
        val trendAmounts = recentDays.map { dailySpend[it] ?: 0.0 }
        val maxDaily = trendAmounts.maxOrNull() ?: 0.0

        ExpenseUiState(
            allTransactions = allTransactions.map { it.copy(currencyCode = currency) },
            transactions = filtered.map { it.copy(currencyCode = currency) },
            periodTransactions = periodTransactions.map { it.copy(currencyCode = currency) },
            totalIncome = periodTransactions.filter { it.isIncome }.sumOf { it.amount },
            totalExpenses = periodTransactions.filterNot { it.isIncome }.sumOf { it.amount },
            period = activePeriod,
            monthlyBudget = budgets["MONTHLY"] ?: 0.0,
            categoryBreakdown = categoryBreakdown,
            spendingTrendPoints = trendAmounts.map { amount ->
                if (maxDaily > 0) (amount / maxDaily).toFloat() else 0f
            },
            spendingTrendLabels = recentDays.map {
                it.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            },
            searchQuery = query,
            selectedCategory = category,
            selectedIsIncome = isIncome,
            selectedPaymentMethod = paymentMethod,
            selectedRecurringOnly = recurringOnly,
            recurringTransactionIds = recurringTransactionIds,
            currencyCode = currency,
            subscriptions = subscriptions,
            isLoading = isLoading,
            error = stateError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseUiState(isLoading = true)
    )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun addExpense(item: TransactionItem) = perform("Could not save transaction.") {
        require(item.amount > 0.0 && item.amount.isFinite()) { "Enter an amount greater than zero." }
        repository.insertExpense(item)
    }

    fun updateExpense(item: TransactionItem) = perform("Could not update transaction.") {
        require(item.amount > 0.0 && item.amount.isFinite()) { "Enter an amount greater than zero." }
        repository.updateExpense(item)
    }

    fun deleteExpense(id: String) = perform("Could not delete transaction.") {
        repository.deleteExpense(id)
    }

    fun deleteAllExpenses() = perform("Could not clear transactions.") {
        repository.deleteAllExpenses()
    }

    fun loadDemoData() = perform("Could not load demo data.") {
        repository.seedDemoData()
    }

    fun saveBudget(categoryKey: String, amount: Double) = perform("Could not save budget.") {
        repository.saveBudget(categoryKey, amount)
    }

    fun setPeriod(value: ExpensePeriod) {
        period.value = value
    }

    fun setSearchQuery(value: String) {
        searchQuery.value = value
    }

    fun setCategoryFilter(value: TransactionCategory?) {
        selectedCategory.value = value
    }

    fun setIncomeFilter(value: Boolean?) {
        selectedIsIncome.value = value
    }

    fun setPaymentMethodFilter(value: PaymentMethod?) {
        selectedPaymentMethod.value = value
    }

    fun setRecurringFilter(value: Boolean) {
        selectedRecurringOnly.value = value
    }

    fun selectActivityTab(isIncome: Boolean?, recurringOnly: Boolean) {
        selectedIsIncome.value = isIncome
        selectedRecurringOnly.value = recurringOnly
    }

    fun addCategory(name: String, colorHex: String, isIncome: Boolean) =
        perform("Could not create custom category.") {
            require(name.isNotBlank()) { "Category name cannot be blank." }
            val id = "cat_${System.currentTimeMillis()}"
            repository.insertCategory(CategoryEntity(id, name.trim(), colorHex, isIncome))
        }

    fun saveSubscription(
        id: String? = null,
        title: String,
        amount: Double,
        currencyCode: String,
        billingCycle: BillingCycle,
        nextDueDate: LocalDate,
        category: TransactionCategory = TransactionCategory.Subscriptions,
        paymentMethod: PaymentMethod = PaymentMethod.CreditCard,
        reminderLeadTime: ReminderLeadTime = ReminderLeadTime.ONE_DAY,
        notes: String = "",
        isFreeTrial: Boolean = false,
        trialEndDate: LocalDate? = null
    ) = perform("Could not save subscription.") {
        require(title.isNotBlank()) { "Enter a subscription name." }
        require(amount > 0.0 && amount.isFinite()) { "Enter an amount greater than zero." }

        val zoneId = ZoneId.systemDefault()
        val dueMillis = SubscriptionCalculations.localDateToEpochMillis(nextDueDate, zoneId)
        val dueIso = SubscriptionCalculations.localDateToIso(nextDueDate)
        val resolvedTrialIso = if (isFreeTrial) {
            SubscriptionCalculations.localDateToIso(trialEndDate ?: nextDueDate)
        } else {
            ""
        }
        val existing = id?.let { repository.getRecurringById(it) }

        val entity = if (existing != null) {
            val scheduleChanged = existing.dueDateIso != dueIso ||
                existing.nextDueDate != dueMillis ||
                existing.reminderLeadDays != reminderLeadTime.daysBefore ||
                existing.isFreeTrial != isFreeTrial ||
                existing.trialEndsIso != resolvedTrialIso
            existing.copy(
                title = title.trim(),
                merchant = title.trim(),
                category = category,
                amount = amount,
                currencyCode = currencyCode.uppercase(),
                paymentMethod = paymentMethod,
                frequency = billingCycle.name,
                nextDueDate = dueMillis,
                dueDateIso = dueIso,
                billingAnchorDay = nextDueDate.dayOfMonth,
                reminderLeadDays = reminderLeadTime.daysBefore,
                notes = notes.trim(),
                isFreeTrial = isFreeTrial,
                trialEndsIso = resolvedTrialIso,
                lastNotifiedDueDate = if (scheduleChanged) 0L else existing.lastNotifiedDueDate,
                snoozedUntil = if (scheduleChanged) 0L else existing.snoozedUntil
            )
        } else {
            RecurringEntity(
                id = "sub_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}",
                title = title.trim(),
                merchant = title.trim(),
                category = category,
                amount = amount,
                isIncome = false,
                paymentMethod = paymentMethod,
                frequency = billingCycle.name,
                nextDueDate = dueMillis,
                lastProcessedDate = 0L,
                isActive = true,
                currencyCode = currencyCode.uppercase(),
                reminderLeadDays = reminderLeadTime.daysBefore,
                status = SubscriptionStatus.ACTIVE.name,
                notes = notes.trim(),
                billingAnchorDay = nextDueDate.dayOfMonth,
                dueDateIso = dueIso,
                isFreeTrial = isFreeTrial,
                trialEndsIso = resolvedTrialIso
            )
        }

        if (existing != null) {
            repository.updateRecurring(entity)
            _statusMessage.value = "${entity.title} updated"
        } else {
            repository.insertRecurring(entity)
            _statusMessage.value = "${entity.title} added"
        }
        reminderScheduler.schedule(entity)
        reminderScheduler.reconcileAll()
    }

    fun markSubscriptionPaid(id: String, expectedDueDateMillis: Long? = null) = perform("Could not record payment.") {
        val recorded = repository.markSubscriptionPaid(id, expectedDueDateMillis)
        if (recorded) {
            val updated = repository.getRecurringById(id)
            if (updated != null) {
                reminderScheduler.schedule(updated)
                reminderScheduler.reconcileAll()
                _statusMessage.value = "Recorded payment for ${updated.title}"
            }
        } else {
            _statusMessage.value = "Payment already recorded for this cycle"
        }
    }

    fun snoozeSubscription(id: String) = perform("Could not snooze reminder.") {
        val updated = repository.snoozeSubscription(id)
        if (updated != null) {
            reminderScheduler.schedule(updated)
            _statusMessage.value = "Reminder snoozed for ${updated.title}"
        }
    }

    fun pauseSubscription(id: String) = perform("Could not pause reminders.") {
        val updated = repository.pauseSubscription(id)
        if (updated != null) {
            reminderScheduler.cancel(id)
            reminderScheduler.reconcileAll()
            _statusMessage.value = "Reminders paused for ${updated.title}"
        }
    }

    fun resumeSubscription(id: String) = perform("Could not resume reminders.") {
        val updated = repository.resumeSubscription(id)
        if (updated != null) {
            reminderScheduler.schedule(updated)
            reminderScheduler.reconcileAll()
            _statusMessage.value = "${updated.title} resumed"
        }
    }

    fun cancelSubscription(id: String) = perform("Could not cancel subscription.") {
        val updated = repository.cancelSubscription(id)
        if (updated != null) {
            reminderScheduler.cancel(id)
            reminderScheduler.reconcileAll()
            _statusMessage.value = "${updated.title} marked cancelled"
        }
    }

    fun toggleRecurringActive(item: RecurringEntity) {
        if (SubscriptionStatus.fromString(item.status) == SubscriptionStatus.ACTIVE) {
            pauseSubscription(item.id)
        } else {
            resumeSubscription(item.id)
        }
    }

    fun deleteRecurring(id: String) = perform("Could not delete subscription.") {
        repository.deleteRecurring(id)
        reminderScheduler.cancel(id)
        reminderScheduler.reconcileAll()
        _statusMessage.value = "Subscription deleted"
    }

    fun reconcileReminders(showFeedback: Boolean = false) {
        viewModelScope.launch {
            runCatching { reminderScheduler.reconcileAll() }
                .onSuccess {
                    if (showFeedback) {
                        _statusMessage.value = "Reminders resynced"
                    }
                }
                .onFailure { exception ->
                    if (showFeedback) {
                        error.value = exception.message ?: "Could not resync reminders."
                    }
                }
        }
    }

    fun completeOnboarding(onComplete: () -> Unit) {
        viewModelScope.launch {
            try {
                preferences.setOnboardingCompleted(true)
                error.value = null
                onComplete()
            } catch (exception: Exception) {
                error.value = exception.message ?: "Could not save onboarding status."
            }
        }
    }

    fun setCurrency(currencyCode: String) = perform("Could not save currency.") {
        preferences.setCurrencyCode(currencyCode)
        reminderScheduler.reconcileAll()
    }

    fun setThemeMode(mode: AppThemeMode) = perform("Could not save theme preference.") {
        preferences.setThemeMode(mode)
    }

    fun setReminderTime(hour: Int, minute: Int) = perform("Could not save reminder time.") {
        preferences.setReminderTime(hour, minute)
        reminderScheduler.reconcileAll()
        _statusMessage.value = "Reminder time set to ${SubscriptionCalculations.formatReminderTime(hour, minute)}"
    }

    suspend fun exportBackupJson(): String = backupService.exportJson()

    fun restoreBackupJson(rawJson: String) = perform("Could not restore backup file.") {
        val result = backupService.restoreJson(rawJson)
        reminderScheduler.reconcileAll()
        _statusMessage.value = "Restored ${result.subscriptionsRestored} subscriptions & ${result.transactionsRestored} transactions"
    }

    fun retry() {
        error.value = null
        loading.value = true
        retryToken.value += 1
        viewModelScope.launch { seedInitialData() }
    }

    fun exportCsv(): String {
        val header = "id,title,merchant,category,amount,type,paymentMethod,date,note"
        val rows = uiState.value.allTransactions.map { item ->
            listOf(
                item.id,
                item.title,
                item.merchant,
                item.category.name,
                item.amount.toString(),
                if (item.isIncome) "income" else "expense",
                item.paymentMethod.name,
                Instant.ofEpochMilli(item.timestamp).toString(),
                item.note
            ).joinToString(",") { value -> "\"${value.replace("\"", "\"\"")}\"" }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun importCsv(csvString: String) = perform("Could not import transactions CSV.") {
        val lines = csvString.lines().filter { it.isNotBlank() }
        if (lines.size <= 1) return@perform
        val parsedItems = mutableListOf<TransactionItem>()
        for (line in lines.drop(1)) {
            val tokens = line.split(",").map { it.trim().removeSurrounding("\"").replace("\"\"", "\"") }
            if (tokens.size >= 6) {
                val id = tokens.getOrNull(0)?.ifBlank { null } ?: "imp_${System.currentTimeMillis()}_${parsedItems.size}"
                val title = tokens.getOrNull(1) ?: "Imported Item"
                val merchant = tokens.getOrNull(2) ?: title
                val categoryName = tokens.getOrNull(3) ?: "Others"
                val amount = tokens.getOrNull(4)?.toDoubleOrNull() ?: 0.0
                val isIncome = tokens.getOrNull(5)?.lowercase() == "income"
                val paymentMethodName = tokens.getOrNull(6) ?: "Cash"
                val dateStr = tokens.getOrNull(7) ?: ""
                val note = tokens.getOrNull(8) ?: ""

                val category = runCatching { TransactionCategory.valueOf(categoryName) }.getOrDefault(TransactionCategory.Others)
                val paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethodName) }.getOrDefault(PaymentMethod.Cash)
                val timestamp = runCatching { Instant.parse(dateStr).toEpochMilli() }.getOrDefault(System.currentTimeMillis())

                if (amount > 0.0) {
                    parsedItems.add(
                        TransactionItem(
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
                    )
                }
            }
        }
        if (parsedItems.isNotEmpty()) {
            repository.importExpenses(parsedItems)
        }
    }

    fun reportError(message: String) {
        error.value = message
    }

    private suspend fun seedInitialData() {
        try {
            repository.seedInitialDataIfEmpty()
            // Never silently create real expenses for past-due subscriptions;
            // only reconcile scheduled local reminders.
            reminderScheduler.reconcileAll()
            loading.value = false
        } catch (exception: Exception) {
            error.value = exception.message ?: "Could not initialize local data."
            loading.value = false
        }
    }

    private fun perform(fallbackMessage: String, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                error.value = null
            } catch (exception: Exception) {
                error.value = exception.message ?: fallbackMessage
            }
        }
    }
}
