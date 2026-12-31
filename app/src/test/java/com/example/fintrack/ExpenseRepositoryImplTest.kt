package com.example.fintrack

import com.example.fintrack.data.local.dao.BudgetDao
import com.example.fintrack.data.local.dao.CategoryDao
import com.example.fintrack.data.local.dao.CategoryTotal
import com.example.fintrack.data.local.dao.DailyTotal
import com.example.fintrack.data.local.dao.ExpenseDao
import com.example.fintrack.data.local.dao.RecurringDao
import com.example.fintrack.data.local.entity.BudgetEntity
import com.example.fintrack.data.local.entity.CategoryEntity
import com.example.fintrack.data.local.entity.ExpenseEntity
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.data.preferences.FinTrackPreferences
import com.example.fintrack.data.repository.ExpenseRepositoryImpl
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.model.TransactionCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ExpenseRepositoryImplTest {
    @Test
    fun cleanInitialStateForRealUsers() = runTest {
        val dao = FakeExpenseDao()
        val preferences = FakePreferences()
        val repository = ExpenseRepositoryImpl(dao, FakeBudgetDao(), FakeCategoryDao(), FakeRecurringDao(), preferences)

        repository.seedInitialDataIfEmpty()
        assertEquals(0, repository.allExpenses.first().size)
        assertEquals(true, preferences.isSampleDataSeeded())
    }

    @Test
    fun demoDataSeedingLoadsSampleTransactions() = runTest {
        val dao = FakeExpenseDao()
        val preferences = FakePreferences()
        val repository = ExpenseRepositoryImpl(dao, FakeBudgetDao(), FakeCategoryDao(), FakeRecurringDao(), preferences)

        repository.seedDemoData()
        assertEquals(6, repository.allExpenses.first().size)

        repository.deleteAllExpenses()
        repository.seedInitialDataIfEmpty()

        assertEquals(emptyList<Any>(), repository.allExpenses.first())
        assertEquals(true, preferences.isSampleDataSeeded())
    }

    @Test
    fun budgetWritesArePersistedAndInvalidAmountsRejected() = runTest {
        val budgets = FakeBudgetDao()
        val repository = ExpenseRepositoryImpl(FakeExpenseDao(), budgets, FakeCategoryDao(), FakeRecurringDao(), FakePreferences())

        repository.saveBudget("MONTHLY", 2500.0)
        assertEquals(2500.0, repository.budgets.first()["MONTHLY"]!!, 0.0)

        try {
            repository.saveBudget("MONTHLY", -1.0)
            throw java.lang.AssertionError("Negative budgets should be rejected.")
        } catch (_: IllegalArgumentException) {
            assertEquals(2500.0, repository.budgets.first()["MONTHLY"]!!, 0.0)
        }
    }

    @Test
    fun markSubscriptionPaidIsIdempotentAndAdvancesAnchorDate() = runTest {
        val expenseDao = FakeExpenseDao()
        val recurringDao = FakeRecurringDao()
        val repository = ExpenseRepositoryImpl(expenseDao, FakeBudgetDao(), FakeCategoryDao(), recurringDao, FakePreferences())

        val zone = ZoneId.systemDefault()
        val jan31 = LocalDate.of(2025, 1, 31)
        val jan31Millis = SubscriptionCalculations.localDateToEpochMillis(jan31, zone)
        recurringDao.insertRecurring(
            RecurringEntity(
                id = "sub_netflix",
                title = "Netflix",
                merchant = "Netflix",
                category = TransactionCategory.Subscriptions,
                amount = 15.99,
                frequency = "MONTHLY",
                nextDueDate = jan31Millis,
                dueDateIso = "2025-01-31",
                billingAnchorDay = 31,
                currencyCode = "USD",
                status = SubscriptionStatus.ACTIVE.name,
                isActive = true
            )
        )

        val firstAttempt = repository.markSubscriptionPaid("sub_netflix", expectedDueDateMillis = jan31Millis, nowMillis = 5000L)
        val staleRetry = repository.markSubscriptionPaid("sub_netflix", expectedDueDateMillis = jan31Millis, nowMillis = 6000L)

        assertTrue(firstAttempt)
        assertFalse(staleRetry)
        assertEquals(1, expenseDao.getCount())

        val updated = repository.getRecurringById("sub_netflix")!!
        assertEquals("2025-02-28", updated.dueDateIso)
        assertEquals(31, updated.billingAnchorDay)
        assertEquals(5000L, updated.lastProcessedDate)
        assertNotNull(updated.lastPaymentId)

        // Paying the next cycle advances back to March 31 (no drift!)
        val secondCycle = repository.markSubscriptionPaid("sub_netflix", nowMillis = 7000L)
        assertTrue(secondCycle)
        assertEquals(2, expenseDao.getCount())
        assertEquals("2025-03-31", repository.getRecurringById("sub_netflix")!!.dueDateIso)
    }

    @Test
    fun snoozeDoesNotChangeBillingDateAndLifecycleTransitionsWork() = runTest {
        val recurringDao = FakeRecurringDao()
        val repository = ExpenseRepositoryImpl(FakeExpenseDao(), FakeBudgetDao(), FakeCategoryDao(), recurringDao, FakePreferences())

        val due = LocalDate.of(2026, 8, 15)
        val dueMillis = SubscriptionCalculations.localDateToEpochMillis(due)
        recurringDao.insertRecurring(
            RecurringEntity(
                id = "sub_cloud",
                title = "Cloud Storage",
                merchant = "Cloud Storage",
                category = TransactionCategory.Digital,
                amount = 2.99,
                frequency = "MONTHLY",
                nextDueDate = dueMillis,
                dueDateIso = "2026-08-15",
                billingAnchorDay = 15,
                status = SubscriptionStatus.ACTIVE.name,
                isActive = true
            )
        )

        val snoozed = repository.snoozeSubscription("sub_cloud", nowMillis = 1000L)!!
        assertEquals(dueMillis, snoozed.nextDueDate)
        assertEquals("2026-08-15", snoozed.dueDateIso)
        assertTrue(snoozed.snoozedUntil > 1000L)

        val paused = repository.pauseSubscription("sub_cloud")!!
        assertEquals(SubscriptionStatus.PAUSED.name, paused.status)
        assertFalse(paused.isActive)
        assertEquals(0L, paused.snoozedUntil)
        assertFalse(repository.markSubscriptionPaid("sub_cloud"))

        val resumed = repository.resumeSubscription("sub_cloud")!!
        assertEquals(SubscriptionStatus.ACTIVE.name, resumed.status)
        assertTrue(resumed.isActive)

        val cancelled = repository.cancelSubscription("sub_cloud", nowMillis = 9999L)!!
        assertEquals(SubscriptionStatus.CANCELLED.name, cancelled.status)
        assertFalse(cancelled.isActive)
        assertEquals(9999L, cancelled.cancelledDate)
        assertFalse(repository.markSubscriptionPaid("sub_cloud"))
    }

    @Test
    fun markingFreeTrialPaidClearsTrialFlag() = runTest {
        val expenseDao = FakeExpenseDao()
        val recurringDao = FakeRecurringDao()
        val repository = ExpenseRepositoryImpl(expenseDao, FakeBudgetDao(), FakeCategoryDao(), recurringDao, FakePreferences())

        val trialEnd = LocalDate.of(2026, 9, 10)
        recurringDao.insertRecurring(
            RecurringEntity(
                id = "trial_1",
                title = "Pro App",
                merchant = "Pro App",
                category = TransactionCategory.Digital,
                amount = 9.99,
                frequency = "MONTHLY",
                nextDueDate = SubscriptionCalculations.localDateToEpochMillis(trialEnd),
                dueDateIso = "2026-09-10",
                billingAnchorDay = 10,
                status = SubscriptionStatus.ACTIVE.name,
                isActive = true,
                isFreeTrial = true,
                trialEndsIso = "2026-09-08"
            )
        )

        assertTrue(repository.markSubscriptionPaid("trial_1", nowMillis = 1234L))
        val updated = repository.getRecurringById("trial_1")!!
        assertFalse(updated.isFreeTrial)
        assertEquals("", updated.trialEndsIso)
        assertEquals("2026-10-10", updated.dueDateIso)
    }

    @Test
    fun fullJsonBackupAndRestoreRoundTripsSubscriptionsTransactionsAndPrefs() = runTest {
        val expenseDao = FakeExpenseDao()
        val budgetDao = FakeBudgetDao()
        val categoryDao = FakeCategoryDao()
        val recurringDao = FakeRecurringDao()
        val prefs = FakePreferences()
        val txRunner = object : com.example.fintrack.data.repository.TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        val manager = com.example.fintrack.data.backup.FinTrackBackupManager(
            expenseDao, budgetDao, categoryDao, recurringDao, prefs, txRunner
        )

        prefs.setCurrencyCode("INR")
        prefs.setThemeMode(com.example.fintrack.data.preferences.AppThemeMode.DARK)
        prefs.setReminderTime(18, 30)
        recurringDao.insertRecurring(
            RecurringEntity(
                id = "sub_b1",
                title = "Cloud",
                merchant = "Cloud",
                category = TransactionCategory.Digital,
                amount = 199.0,
                frequency = "MONTHLY",
                nextDueDate = 1000L,
                dueDateIso = "2026-12-15",
                currencyCode = "INR",
                isFreeTrial = true,
                trialEndsIso = "2026-12-12"
            )
        )
        expenseDao.insertExpense(
            ExpenseEntity(
                id = "exp_b1",
                title = "Coffee",
                merchant = "Cafe",
                shortDate = "Dec 1",
                fullDate = "Dec 1, 2026",
                amount = 150.0,
                category = TransactionCategory.Food,
                isIncome = false,
                timestamp = 2000L
            )
        )
        budgetDao.saveBudget(BudgetEntity("MONTHLY", 5000.0))
        categoryDao.insertCategory(CategoryEntity("cat_b1", "Pets", "#10B981", false))

        val exported = manager.exportJson()

        // Restore into a fresh empty store
        val targetExpense = FakeExpenseDao()
        val targetBudget = FakeBudgetDao()
        val targetCategory = FakeCategoryDao()
        val targetRecurring = FakeRecurringDao()
        val targetPrefs = FakePreferences()
        val restoreManager = com.example.fintrack.data.backup.FinTrackBackupManager(
            targetExpense, targetBudget, targetCategory, targetRecurring, targetPrefs, txRunner
        )

        val result = restoreManager.restoreJson(exported)
        assertEquals(1, result.subscriptionsRestored)
        assertEquals(1, result.transactionsRestored)
        assertEquals(1, result.budgetsRestored)
        assertEquals(1, result.categoriesRestored)

        val restoredSub = targetRecurring.getRecurringByIdOnce("sub_b1")!!
        assertTrue(restoredSub.isFreeTrial)
        assertEquals("2026-12-12", restoredSub.trialEndsIso)
        assertEquals("INR", targetPrefs.currencyCode.first())
        assertEquals(com.example.fintrack.data.preferences.AppThemeMode.DARK, targetPrefs.themeMode.first())
        assertEquals(18, targetPrefs.reminderHour.first())
        assertEquals(30, targetPrefs.reminderMinute.first())
    }
}

private class FakeExpenseDao : ExpenseDao {
    private val rows = MutableStateFlow<List<ExpenseEntity>>(emptyList())
    override suspend fun insertExpense(expense: ExpenseEntity) {
        rows.value = rows.value.filterNot { it.id == expense.id } + expense
    }
    override suspend fun insertExpenseIgnore(expense: ExpenseEntity): Long {
        if (rows.value.any { it.id == expense.id }) return -1L
        rows.value = rows.value + expense
        return rows.value.size.toLong()
    }
    override suspend fun insertExpenses(expenses: List<ExpenseEntity>) {
        expenses.forEach { insertExpense(it) }
    }
    override suspend fun updateExpense(expense: ExpenseEntity) = insertExpense(expense)
    override suspend fun deleteExpenseById(id: String) {
        rows.value = rows.value.filterNot { it.id == id }
    }
    override suspend fun deleteExpense(expense: ExpenseEntity) = deleteExpenseById(expense.id)
    override fun getAllExpenses(): Flow<List<ExpenseEntity>> = rows
    override fun getExpenseById(id: String): Flow<ExpenseEntity?> = rows.map { it.firstOrNull { row -> row.id == id } }
    override fun getExpensesBetween(startTimestamp: Long, endTimestamp: Long): Flow<List<ExpenseEntity>> =
        rows.map { it.filter { row -> row.timestamp in startTimestamp..endTimestamp } }
    override fun searchExpenses(
        query: String,
        category: String?,
        isIncome: Boolean?,
        startTimestamp: Long,
        endTimestamp: Long
    ): Flow<List<ExpenseEntity>> = getExpensesBetween(startTimestamp, endTimestamp)
    override fun getCategoryTotals(startTimestamp: Long, endTimestamp: Long): Flow<List<CategoryTotal>> =
        MutableStateFlow(emptyList())
    override fun getDailyTotals(startTimestamp: Long, endTimestamp: Long): Flow<List<DailyTotal>> =
        MutableStateFlow(emptyList())
    override fun getTotalIncome(): Flow<Double> = rows.map { values -> values.filter { it.isIncome }.sumOf { it.amount } }
    override fun getTotalExpenses(): Flow<Double> = rows.map { values -> values.filterNot { it.isIncome }.sumOf { it.amount } }
    override suspend fun getCount(): Int = rows.value.size
    override suspend fun deleteAll() {
        rows.value = emptyList()
    }
}

private class FakeBudgetDao : BudgetDao {
    private val rows = MutableStateFlow<List<BudgetEntity>>(emptyList())
    override fun getBudgets(): Flow<List<BudgetEntity>> = rows
    override suspend fun saveBudget(budget: BudgetEntity) {
        rows.value = rows.value.filterNot { it.categoryKey == budget.categoryKey } + budget
    }
    override suspend fun clearBudgets() {
        rows.value = emptyList()
    }
}

private class FakeCategoryDao : CategoryDao {
    private val rows = MutableStateFlow<List<CategoryEntity>>(emptyList())
    override fun getAllCategories(): Flow<List<CategoryEntity>> = rows
    override suspend fun insertCategory(category: CategoryEntity) {
        rows.value = rows.value.filterNot { it.id == category.id } + category
    }
    override suspend fun deleteCategoryById(id: String) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

private class FakeRecurringDao : RecurringDao {
    private val rows = MutableStateFlow<List<RecurringEntity>>(emptyList())
    override fun getAllRecurring(): Flow<List<RecurringEntity>> = rows
    override suspend fun getAllRecurringOnce(): List<RecurringEntity> = rows.value
    override suspend fun getRecurringByIdOnce(id: String): RecurringEntity? = rows.value.firstOrNull { it.id == id }
    override suspend fun getActiveRecurringOnce(): List<RecurringEntity> =
        rows.value.filter { it.status == SubscriptionStatus.ACTIVE.name }
    override suspend fun getDueRecurring(currentTimestamp: Long): List<RecurringEntity> =
        rows.value.filter { it.isActive && it.status == SubscriptionStatus.ACTIVE.name && it.nextDueDate <= currentTimestamp }
    override suspend fun insertRecurring(recurring: RecurringEntity) {
        rows.value = rows.value.filterNot { it.id == recurring.id } + recurring
    }
    override suspend fun updateRecurring(recurring: RecurringEntity) {
        rows.value = rows.value.filterNot { it.id == recurring.id } + recurring
    }
    override suspend fun deleteRecurringById(id: String) {
        rows.value = rows.value.filterNot { it.id == id }
    }
    override suspend fun markNotified(id: String, dueDate: Long) {
        rows.value = rows.value.map {
            if (it.id == id) it.copy(lastNotifiedDueDate = dueDate, snoozedUntil = 0L) else it
        }
    }
}

private class FakePreferences : FinTrackPreferences {
    private val onboarding = MutableStateFlow(false)
    private val currency = MutableStateFlow("USD")
    private val theme = MutableStateFlow(com.example.fintrack.data.preferences.AppThemeMode.SYSTEM)
    private val hour = MutableStateFlow(9)
    private val minute = MutableStateFlow(0)
    private var seeded = false
    override val onboardingCompleted: Flow<Boolean> = onboarding
    override val currencyCode: Flow<String> = currency
    override val themeMode: Flow<com.example.fintrack.data.preferences.AppThemeMode> = theme
    override val reminderHour: Flow<Int> = hour
    override val reminderMinute: Flow<Int> = minute
    override suspend fun isSampleDataSeeded(): Boolean = seeded
    override suspend fun markSampleDataSeeded() {
        seeded = true
    }
    override suspend fun setOnboardingCompleted(completed: Boolean) {
        this.onboarding.value = completed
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
