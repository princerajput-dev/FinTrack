package com.example.fintrack

import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.data.repository.ExpenseRepository
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.reminders.SubscriptionReminderScheduler
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.viewmodel.ExpensePeriod
import com.example.fintrack.ui.viewmodel.ExpenseViewModel
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @Before
    fun setMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun periodAndSearchFiltersDriveTotals() = runTest(dispatcher) {
        val repository = FakeExpenseRepository()
        val viewModel = ExpenseViewModel(repository, ViewModelTestPreferences())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val now = LocalDate.now()
        val insidePeriod = now.withDayOfMonth(10).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        val outsidePeriod = now.minusMonths(1).atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
        repository.setTransactions(
            listOf(
                TransactionItem("coffee", "Coffee", "Cafe", TransactionCategory.Food, 8.5, paymentMethod = PaymentMethod.Cash, timestamp = insidePeriod),
                TransactionItem("salary", "Salary", "Payroll", TransactionCategory.Income, 1200.0, isIncome = true, paymentMethod = PaymentMethod.BankTransfer, timestamp = insidePeriod),
                TransactionItem("old", "Old purchase", "Store", TransactionCategory.Retail, 50.0, paymentMethod = PaymentMethod.DebitCard, timestamp = outsidePeriod)
            )
        )
        viewModel.setPeriod(ExpensePeriod.currentMonth())
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.periodTransactions.size)
        assertEquals(1200.0, viewModel.uiState.value.totalIncome, 0.0)
        assertEquals(8.5, viewModel.uiState.value.totalExpenses, 0.0)
        viewModel.setSearchQuery("cafe")
        advanceUntilIdle()
        assertEquals(listOf("coffee"), viewModel.uiState.value.transactions.map { it.id })
        assertTrue(viewModel.uiState.value.error == null)
    }

    @Test
    fun paymentMethodFilterWorks() = runTest(dispatcher) {
        val repository = FakeExpenseRepository()
        val viewModel = ExpenseViewModel(repository, ViewModelTestPreferences())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val now = LocalDate.now()
        val timestamp = now.withDayOfMonth(5).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.setTransactions(
            listOf(
                TransactionItem("t1", "Groceries", "Supermarket", TransactionCategory.Food, 45.0, paymentMethod = PaymentMethod.CreditCard, timestamp = timestamp),
                TransactionItem("t2", "Bus", "Transit", TransactionCategory.Transportation, 3.0, paymentMethod = PaymentMethod.Cash, timestamp = timestamp)
            )
        )
        viewModel.setPeriod(ExpensePeriod.currentMonth())
        advanceUntilIdle()

        viewModel.setPaymentMethodFilter(PaymentMethod.CreditCard)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.transactions.size)
        assertEquals("t1", viewModel.uiState.value.transactions.first().id)
    }

    @Test
    fun csvExportAndImport() = runTest(dispatcher) {
        val repository = FakeExpenseRepository()
        val viewModel = ExpenseViewModel(repository, ViewModelTestPreferences())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val csvInput = """
            id,title,merchant,category,amount,type,paymentMethod,date,note
            "csv_1","Gas Station","Shell","Transportation","35.0","expense","CreditCard","2026-03-01T10:00:00Z","Fuel"
        """.trimIndent()

        viewModel.importCsv(csvInput)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.allTransactions.size)
        val imported = viewModel.uiState.value.allTransactions.first()
        assertEquals("csv_1", imported.id)
        assertEquals(35.0, imported.amount, 0.0)
        assertEquals(PaymentMethod.CreditCard, imported.paymentMethod)
    }

    @Test
    fun subscriptionLifecycleReconcilesRemindersWithoutSilentExpenses() = runTest(dispatcher) {
        val repository = FakeExpenseRepository()
        val scheduler = FakeReminderScheduler()
        val viewModel = ExpenseViewModel(repository, ViewModelTestPreferences(), scheduler)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals(1, scheduler.reconcileCalls)

        viewModel.saveSubscription(
            title = "Spotify",
            amount = 11.99,
            currencyCode = "USD",
            billingCycle = BillingCycle.MONTHLY,
            nextDueDate = LocalDate.of(2026, 7, 10),
            reminderLeadTime = ReminderLeadTime.THREE_DAYS
        )
        advanceUntilIdle()

        val saved = viewModel.uiState.value.activeSubscriptions.single()
        assertEquals("Spotify", saved.title)
        assertEquals(listOf(saved.id), scheduler.scheduledIds)

        viewModel.pauseSubscription(saved.id)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.activeSubscriptions.isEmpty())
        assertEquals(1, viewModel.uiState.value.pausedSubscriptions.size)
        assertEquals(listOf(saved.id), scheduler.cancelledIds)

        viewModel.resumeSubscription(saved.id)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.activeSubscriptions.size)
        assertEquals(2, scheduler.scheduledIds.size)

        viewModel.cancelSubscription(saved.id)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.cancelledSubscriptions.size)
        assertEquals(2, scheduler.cancelledIds.size)

        viewModel.deleteRecurring(saved.id)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.subscriptions.isEmpty())
        assertEquals(3, scheduler.cancelledIds.size)
        assertTrue(viewModel.uiState.value.allTransactions.isEmpty())
    }

    @Test
    fun themeModeUpdatesAndPersists() = runTest(dispatcher) {
        val prefs = ViewModelTestPreferences()
        val viewModel = ExpenseViewModel(FakeExpenseRepository(), prefs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.themeMode.collect {}
        }
        advanceUntilIdle()

        assertEquals(com.example.fintrack.data.preferences.AppThemeMode.SYSTEM, viewModel.themeMode.value)
        viewModel.setThemeMode(com.example.fintrack.data.preferences.AppThemeMode.DARK)
        advanceUntilIdle()
        assertEquals(com.example.fintrack.data.preferences.AppThemeMode.DARK, viewModel.themeMode.value)
        viewModel.setThemeMode(com.example.fintrack.data.preferences.AppThemeMode.LIGHT)
        advanceUntilIdle()
        assertEquals(com.example.fintrack.data.preferences.AppThemeMode.LIGHT, viewModel.themeMode.value)
    }

    @Test
    fun budgetCalculationsAndOverBudgetStateWorkCorrectly() = runTest(dispatcher) {
        val repository = FakeExpenseRepository()
        val viewModel = ExpenseViewModel(repository, ViewModelTestPreferences())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val now = LocalDate.now()
        val insidePeriod = now.withDayOfMonth(5).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        repository.setTransactions(
            listOf(
                TransactionItem("t1", "Groceries", "Store", TransactionCategory.Food, 350.0, timestamp = insidePeriod),
                TransactionItem("t2", "Rent", "Landlord", TransactionCategory.Housing, 300.0, timestamp = insidePeriod)
            )
        )
        viewModel.setPeriod(ExpensePeriod.currentMonth())
        advanceUntilIdle()

        // 1. Initial state without monthly budget set
        var state = viewModel.uiState.value
        assertEquals(650.0, state.totalExpenses, 0.0)
        assertEquals(0.0, state.monthlyBudget, 0.0)
        assertEquals(false, state.isBudgetSet)
        assertEquals(0f, state.budgetProgress, 0.0f)
        assertEquals(false, state.isOverBudget)
        assertEquals(0.0, state.overBudgetAmount, 0.0)

        // 2. Set monthly budget to 500 (spent 650 -> over budget by 150)
        viewModel.saveBudget("MONTHLY", 500.0)
        advanceUntilIdle()

        state = viewModel.uiState.value
        assertEquals(500.0, state.monthlyBudget, 0.0)
        assertEquals(true, state.isBudgetSet)
        assertEquals(true, state.isOverBudget)
        assertEquals(150.0, state.overBudgetAmount, 0.0)
        assertEquals(0.0, state.budgetRemaining, 0.0)
        assertTrue(state.budgetProgress > 1.0f)

        // 3. Increase monthly budget to 1000 (spent 650 -> 350 remaining)
        viewModel.saveBudget("MONTHLY", 1000.0)
        advanceUntilIdle()

        state = viewModel.uiState.value
        assertEquals(1000.0, state.monthlyBudget, 0.0)
        assertEquals(false, state.isOverBudget)
        assertEquals(0.0, state.overBudgetAmount, 0.0)
        assertEquals(350.0, state.budgetRemaining, 0.0)
        assertEquals(0.65f, state.budgetProgress, 0.01f)

        // 4. Set category budget for Food = 200 (spent 350 -> food is over target)
        viewModel.saveBudget(TransactionCategory.Food.name, 200.0)
        advanceUntilIdle()

        state = viewModel.uiState.value
        val foodItem = state.categoryBreakdown.first { it.category == TransactionCategory.Food }
        assertEquals(350.0, foodItem.spentAmount, 0.0)
        assertEquals(200.0, foodItem.targetAmount, 0.0)
        assertTrue(foodItem.spentAmount > foodItem.targetAmount)
    }

    @Test
    fun reminderTimeUpdatesAndReconciles() = runTest(dispatcher) {
        val prefs = ViewModelTestPreferences()
        val scheduler = FakeReminderScheduler()
        val viewModel = ExpenseViewModel(FakeExpenseRepository(), prefs, scheduler)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.reminderHour.collect {}
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.reminderMinute.collect {}
        }
        advanceUntilIdle()

        val initialReconciles = scheduler.reconcileCalls
        viewModel.setReminderTime(20, 15)
        advanceUntilIdle()

        assertEquals(20, viewModel.reminderHour.value)
        assertEquals(15, viewModel.reminderMinute.value)
        assertEquals(initialReconciles + 1, scheduler.reconcileCalls)
    }
}

private class FakeReminderScheduler : SubscriptionReminderScheduler {
    val scheduledIds = mutableListOf<String>()
    val cancelledIds = mutableListOf<String>()
    var reconcileCalls = 0

    override suspend fun schedule(subscription: RecurringEntity) {
        scheduledIds.add(subscription.id)
    }

    override fun cancel(subscriptionId: String) {
        cancelledIds.add(subscriptionId)
    }

    override suspend fun reconcileAll() {
        reconcileCalls++
    }

    override fun enqueueReconcileAll() = Unit
    override fun ensurePeriodicReconciliation() = Unit
}

private class FakeExpenseRepository : ExpenseRepository {
    private val entries = MutableStateFlow<List<TransactionItem>>(emptyList())
    private val subs = MutableStateFlow<List<RecurringEntity>>(emptyList())
    private val budgetsMap = MutableStateFlow<Map<String, Double>>(emptyMap())
    override val allExpenses: Flow<List<TransactionItem>> = entries.asStateFlow()
    override val budgets: Flow<Map<String, Double>> = budgetsMap.asStateFlow()
    override val customCategories: Flow<List<CategoryEntity>> = MutableStateFlow(emptyList())
    override val recurringExpenses: Flow<List<RecurringEntity>> = subs.asStateFlow()
    override val totalIncome: Flow<Double> = MutableStateFlow(0.0)
    override val totalExpenses: Flow<Double> = MutableStateFlow(0.0)

    fun setTransactions(items: List<TransactionItem>) {
        entries.value = items
    }

    fun setBudgets(map: Map<String, Double>) {
        budgetsMap.value = map
    }

    override fun getExpenseById(id: String): Flow<TransactionItem?> =
        entries.map { items -> items.firstOrNull { it.id == id } }

    override suspend fun insertExpense(item: TransactionItem) {
        entries.value += item
    }

    override suspend fun updateExpense(item: TransactionItem) {
        entries.value = entries.value.map { if (it.id == item.id) item else it }
    }

    override suspend fun deleteExpense(id: String) {
        entries.value = entries.value.filterNot { it.id == id }
    }

    override suspend fun importExpenses(items: List<TransactionItem>) {
        entries.value += items
    }

    override suspend fun insertCategory(category: CategoryEntity) = Unit
    override suspend fun insertRecurring(recurring: RecurringEntity) {
        subs.value = subs.value.filterNot { it.id == recurring.id } + recurring
    }

    override suspend fun updateRecurring(recurring: RecurringEntity) {
        subs.value = subs.value.filterNot { it.id == recurring.id } + recurring
    }

    override suspend fun deleteRecurring(id: String) {
        subs.value = subs.value.filterNot { it.id == id }
    }

    override suspend fun getRecurringById(id: String): RecurringEntity? =
        subs.value.firstOrNull { it.id == id }

    override suspend fun getAllRecurringOnce(): List<RecurringEntity> = subs.value

    override suspend fun markSubscriptionPaid(id: String, expectedDueDateMillis: Long?, nowMillis: Long): Boolean {
        val current = getRecurringById(id) ?: return false
        val due = SubscriptionCalculations.dueDateOf(current)
        val next = SubscriptionCalculations.advanceDueDate(due, BillingCycle.fromString(current.frequency), current.billingAnchorDay)
        insertExpense(
            TransactionItem(
                id = SubscriptionCalculations.paymentTransactionId(id, current.dueDateIso, current.nextDueDate),
                title = current.title,
                merchant = current.merchant,
                category = current.category,
                amount = current.amount,
                timestamp = nowMillis
            )
        )
        updateRecurring(current.copy(dueDateIso = SubscriptionCalculations.localDateToIso(next), lastProcessedDate = nowMillis))
        return true
    }

    override suspend fun snoozeSubscription(id: String, nowMillis: Long): RecurringEntity? =
        getRecurringById(id)?.copy(snoozedUntil = nowMillis + 3600_000L)?.also { updateRecurring(it) }

    override suspend fun pauseSubscription(id: String): RecurringEntity? =
        getRecurringById(id)?.copy(isActive = false, status = SubscriptionStatus.PAUSED.name)?.also { updateRecurring(it) }

    override suspend fun resumeSubscription(id: String): RecurringEntity? =
        getRecurringById(id)?.copy(isActive = true, status = SubscriptionStatus.ACTIVE.name)?.also { updateRecurring(it) }

    override suspend fun cancelSubscription(id: String, nowMillis: Long): RecurringEntity? =
        getRecurringById(id)?.copy(isActive = false, status = SubscriptionStatus.CANCELLED.name, cancelledDate = nowMillis)
            ?.also { updateRecurring(it) }

    override suspend fun seedInitialDataIfEmpty() = Unit
    override suspend fun seedDemoData() = Unit
    override suspend fun saveBudget(categoryKey: String, amount: Double) {
        budgetsMap.value = budgetsMap.value + (categoryKey to amount)
    }
    override suspend fun deleteAllExpenses() {
        entries.value = emptyList()
    }
}

private class ViewModelTestPreferences : FinTrackPreferences {
    private val completed = MutableStateFlow(false)
    private val currency = MutableStateFlow("USD")
    private val theme = MutableStateFlow(com.example.fintrack.data.preferences.AppThemeMode.SYSTEM)
    private val hour = MutableStateFlow(9)
    private val minute = MutableStateFlow(0)
    private var seeded = false
    override val onboardingCompleted: Flow<Boolean> = completed
    override val currencyCode: Flow<String> = currency
    override val themeMode: Flow<com.example.fintrack.data.preferences.AppThemeMode> = theme
    override val reminderHour: Flow<Int> = hour
    override val reminderMinute: Flow<Int> = minute
    override suspend fun isSampleDataSeeded(): Boolean = seeded
    override suspend fun markSampleDataSeeded() {
        seeded = true
    }
    override suspend fun setOnboardingCompleted(completed: Boolean) {
        this.completed.value = completed
    }
    override suspend fun setCurrencyCode(currencyCode: String) {
        currency.value = currencyCode
    }
    override suspend fun setThemeMode(mode: com.example.fintrack.data.preferences.AppThemeMode) {
        theme.value = mode
    }
    override suspend fun setReminderTime(hour: Int, minute: Int) {
        this.hour.value = hour
        this.minute.value = minute
    }
}
