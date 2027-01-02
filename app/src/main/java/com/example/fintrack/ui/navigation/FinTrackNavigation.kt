package com.example.fintrack.ui.navigation

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.example.fintrack.ui.components.FinTrackBottomNavBar
import com.example.fintrack.ui.components.FinTrackTab
import com.example.fintrack.ui.overlays.AddCategoryOverlay
import com.example.fintrack.ui.overlays.CurrencySelectionOverlay
import com.example.fintrack.ui.overlays.DateRangeOverlay
import com.example.fintrack.ui.overlays.DeleteExpenseOverlay
import com.example.fintrack.ui.overlays.DeleteSubscriptionDialog
import com.example.fintrack.ui.overlays.EditExpenseOverlay
import com.example.fintrack.ui.overlays.LogExpenseOverlay
import com.example.fintrack.ui.overlays.SubscriptionDetailsDialog
import com.example.fintrack.ui.overlays.SubscriptionEditorDialog
import com.example.fintrack.data.preferences.AppThemeMode
import com.example.fintrack.ui.screens.ActivityScreen
import com.example.fintrack.ui.screens.AnalyticsScreen
import com.example.fintrack.ui.screens.ExpenseDetailsScreen
import com.example.fintrack.ui.screens.GoalsScreen
import com.example.fintrack.ui.screens.HomeScreen
import com.example.fintrack.ui.screens.SettingsScreen
import com.example.fintrack.ui.screens.SplashFlowScreen
import com.example.fintrack.ui.screens.SubscriptionsScreen
import com.example.fintrack.ui.theme.FinTrackBackground
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.viewmodel.ExpenseViewModel
import kotlinx.coroutines.delay

sealed interface FinTrackRoute : NavKey
data object SplashRoute : FinTrackRoute
data object HomeRoute : FinTrackRoute
data object SubscriptionsRoute : FinTrackRoute
data object ActivityRoute : FinTrackRoute
data object AnalyticsRoute : FinTrackRoute
data object SettingsRoute : FinTrackRoute
data object GoalsRoute : FinTrackRoute
data class ExpenseDetailsRoute(val transactionId: String) : FinTrackRoute
data object DateRangeOverlayRoute : FinTrackRoute
data object LogExpenseOverlayRoute : FinTrackRoute
data class EditExpenseOverlayRoute(val transactionId: String) : FinTrackRoute
data class DeleteExpenseOverlayRoute(val transactionId: String) : FinTrackRoute
data object CurrencySelectionOverlayRoute : FinTrackRoute
data object AddCategoryOverlayRoute : FinTrackRoute
data class SubscriptionEditorRoute(val subscriptionId: String? = null) : FinTrackRoute
data class SubscriptionDetailsRoute(val subscriptionId: String) : FinTrackRoute
data class DeleteSubscriptionRoute(val subscriptionId: String) : FinTrackRoute

class FinTrackTopLevelBackStack(startKey: FinTrackRoute) {
    private val topLevelStacks: LinkedHashMap<FinTrackRoute, SnapshotStateList<FinTrackRoute>> =
        linkedMapOf(startKey to mutableStateListOf(startKey))

    var topLevelKey by mutableStateOf(startKey)
        private set

    val backStack = mutableStateListOf(startKey)

    private fun updateBackStack() {
        backStack.apply {
            clear()
            addAll(topLevelStacks.flatMap { it.value })
        }
    }

    fun replaceRoot(newRoot: FinTrackRoute) {
        topLevelStacks.clear()
        topLevelStacks[newRoot] = mutableStateListOf(newRoot)
        topLevelKey = newRoot
        updateBackStack()
    }

    fun switchTopLevel(key: FinTrackRoute) {
        val existing = topLevelStacks[key]
        if (existing == null) {
            topLevelStacks[key] = mutableStateListOf(key)
        } else {
            topLevelStacks.remove(key)
            topLevelStacks[key] = existing
        }
        topLevelKey = key
        updateBackStack()
    }

    fun add(key: FinTrackRoute) {
        topLevelStacks[topLevelKey]?.add(key)
        updateBackStack()
    }

    fun removeLast() {
        val currentStack = topLevelStacks[topLevelKey] ?: return
        if (currentStack.size > 1) {
            currentStack.removeAt(currentStack.lastIndex)
        } else if (topLevelStacks.size > 1) {
            topLevelStacks.remove(topLevelKey)
            topLevelKey = topLevelStacks.keys.last()
        }
        updateBackStack()
    }

    companion object {
        val Saver = listSaver<FinTrackTopLevelBackStack, String>(
            save = { state ->
                listOf(encode(state.topLevelKey)) + state.backStack.map(::encode)
            },
            restore = { saved ->
                val active = saved.firstOrNull()?.let(::decode) ?: HomeRoute
                val stack = FinTrackTopLevelBackStack(active)
                val restored = saved.drop(1).map(::decode)
                if (restored.isNotEmpty()) {
                    stack.topLevelStacks.clear()
                    var currentTop: FinTrackRoute? = null
                    restored.forEach { route ->
                        val isTopLevel = route in listOf(
                            SplashRoute, HomeRoute, SubscriptionsRoute, ActivityRoute, AnalyticsRoute, GoalsRoute
                        )
                        if (isTopLevel) {
                            currentTop = route
                            stack.topLevelStacks[route] = mutableStateListOf(route)
                        } else if (currentTop != null) {
                            stack.topLevelStacks[currentTop!!]?.add(route)
                        }
                    }
                    if (stack.topLevelStacks.isEmpty()) {
                        stack.topLevelStacks[active] = mutableStateListOf(active)
                    }
                    stack.topLevelKey = if (active in stack.topLevelStacks) active else stack.topLevelStacks.keys.last()
                    stack.updateBackStack()
                }
                stack
            }
        )

        private fun encode(route: FinTrackRoute): String = when (route) {
            SplashRoute -> "splash"
            HomeRoute -> "home"
            SubscriptionsRoute -> "subscriptions"
            ActivityRoute -> "activity"
            AnalyticsRoute -> "analytics"
            SettingsRoute -> "settings"
            GoalsRoute -> "goals"
            is ExpenseDetailsRoute -> "details:${Uri.encode(route.transactionId)}"
            DateRangeOverlayRoute -> "date-range"
            LogExpenseOverlayRoute -> "log-expense"
            is EditExpenseOverlayRoute -> "edit:${Uri.encode(route.transactionId)}"
            is DeleteExpenseOverlayRoute -> "delete:${Uri.encode(route.transactionId)}"
            CurrencySelectionOverlayRoute -> "currency-selection"
            AddCategoryOverlayRoute -> "add-category"
            is SubscriptionEditorRoute -> "sub-edit:${route.subscriptionId?.let(Uri::encode).orEmpty()}"
            is SubscriptionDetailsRoute -> "sub-details:${Uri.encode(route.subscriptionId)}"
            is DeleteSubscriptionRoute -> "sub-delete:${Uri.encode(route.subscriptionId)}"
        }

        private fun decode(value: String): FinTrackRoute = when {
            value == "splash" -> SplashRoute
            value == "home" -> HomeRoute
            value == "subscriptions" -> SubscriptionsRoute
            value == "activity" -> ActivityRoute
            value == "analytics" -> AnalyticsRoute
            value == "settings" -> SettingsRoute
            value == "goals" -> GoalsRoute
            value == "date-range" -> DateRangeOverlayRoute
            value == "log-expense" -> LogExpenseOverlayRoute
            value == "currency-selection" -> CurrencySelectionOverlayRoute
            value == "add-category" -> AddCategoryOverlayRoute
            value.startsWith("details:") -> ExpenseDetailsRoute(Uri.decode(value.substringAfter(':')))
            value.startsWith("edit:") -> EditExpenseOverlayRoute(Uri.decode(value.substringAfter(':')))
            value.startsWith("delete:") -> DeleteExpenseOverlayRoute(Uri.decode(value.substringAfter(':')))
            value.startsWith("sub-edit:") -> {
                val id = Uri.decode(value.substringAfter(':')).ifBlank { null }
                SubscriptionEditorRoute(id)
            }
            value.startsWith("sub-details:") -> SubscriptionDetailsRoute(Uri.decode(value.substringAfter(':')))
            value.startsWith("sub-delete:") -> DeleteSubscriptionRoute(Uri.decode(value.substringAfter(':')))
            else -> HomeRoute
        }
    }
}

private fun areNotificationsPermitted(context: android.content.Context): Boolean {
    val enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
    if (!enabled) return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

@Composable
fun FinTrackApp(
    viewModel: ExpenseViewModel = hiltViewModel(),
    pendingOpenSubscriptionId: String? = null,
    onConsumeOpenSubscription: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val currencyCode by viewModel.currencyCode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val reminderHour by viewModel.reminderHour.collectAsStateWithLifecycle()
    val reminderMinute by viewModel.reminderMinute.collectAsStateWithLifecycle()
    val recurringList by viewModel.recurringExpenses.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val useDarkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !useDarkTheme
        controller.isAppearanceLightNavigationBars = !useDarkTheme
    }

    var notificationsEnabled by remember { mutableStateOf(areNotificationsPermitted(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted && areNotificationsPermitted(context)
        if (notificationsEnabled) {
            viewModel.reconcileReminders()
        }
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            runCatching { context.startActivity(intent) }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = areNotificationsPermitted(context)
                viewModel.reconcileReminders()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2500)
            viewModel.clearStatusMessage()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("Unable to open the selected export file.")
                output.bufferedWriter().use { it.write(viewModel.exportCsv()) }
            } catch (exception: Exception) {
                viewModel.reportError(exception.message ?: "Could not export transactions.")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    viewModel.importCsv(content)
                }
            } catch (exception: Exception) {
                viewModel.reportError(exception.message ?: "Could not read CSV file.")
            }
        }
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                try {
                    val jsonPayload = viewModel.exportBackupJson()
                    val output = context.contentResolver.openOutputStream(uri)
                        ?: error("Unable to open the selected backup file.")
                    output.bufferedWriter().use { it.write(jsonPayload) }
                } catch (exception: Exception) {
                    viewModel.reportError(exception.message ?: "Could not export backup file.")
                }
            }
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    viewModel.restoreBackupJson(content)
                }
            } catch (exception: Exception) {
                viewModel.reportError(exception.message ?: "Could not read backup file.")
            }
        }
    }

    val navState = rememberSaveable(saver = FinTrackTopLevelBackStack.Saver) {
        FinTrackTopLevelBackStack(SplashRoute)
    }
    LaunchedEffect(onboardingCompleted) {
        if (onboardingCompleted == true && navState.topLevelKey == SplashRoute) {
            navState.replaceRoot(HomeRoute)
        }
    }
    LaunchedEffect(pendingOpenSubscriptionId, onboardingCompleted) {
        if (pendingOpenSubscriptionId != null && onboardingCompleted == true) {
            navState.switchTopLevel(SubscriptionsRoute)
            if (pendingOpenSubscriptionId.isNotBlank()) {
                navState.add(SubscriptionDetailsRoute(pendingOpenSubscriptionId))
            }
            onConsumeOpenSubscription()
        }
    }

    val dialogStrategy = remember { DialogSceneStrategy<FinTrackRoute>() }

    val currentTopKey = navState.backStack.lastOrNull()
    val showBottomBar = when (currentTopKey) {
        HomeRoute, SubscriptionsRoute, ActivityRoute, AnalyticsRoute, GoalsRoute,
        DateRangeOverlayRoute, LogExpenseOverlayRoute,
        is SubscriptionEditorRoute, is SubscriptionDetailsRoute, is DeleteSubscriptionRoute ->
            navState.topLevelKey in listOf(HomeRoute, SubscriptionsRoute, ActivityRoute, AnalyticsRoute, GoalsRoute) &&
                navState.backStack.none { it is ExpenseDetailsRoute || it == SettingsRoute }

        else -> false
    }

    val selectedTab = when (navState.topLevelKey) {
        SubscriptionsRoute -> FinTrackTab.Subscriptions
        ActivityRoute -> FinTrackTab.Activity
        AnalyticsRoute -> FinTrackTab.Analytics
        else -> FinTrackTab.Home
    }

    FinTrackTheme(darkTheme = useDarkTheme) {
        val palette = FinTrackTheme.palette
        FinTrackBackground {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showBottomBar) {
                        FinTrackBottomNavBar(
                            selectedTab = selectedTab,
                            onSelectTab = { tab ->
                                val target = when (tab) {
                                    FinTrackTab.Home -> HomeRoute
                                    FinTrackTab.Subscriptions -> SubscriptionsRoute
                                    FinTrackTab.Activity -> ActivityRoute
                                    FinTrackTab.Analytics -> AnalyticsRoute
                                }
                                navState.switchTopLevel(target)
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(Modifier.fillMaxSize()) {
                    NavDisplay(
                        backStack = navState.backStack,
                        onBack = { navState.removeLast() },
                        sceneStrategies = listOf(dialogStrategy),
                        transitionSpec = {
                            fadeIn(animationSpec = tween(110)) togetherWith
                                fadeOut(animationSpec = tween(90))
                        },
                        popTransitionSpec = {
                            fadeIn(animationSpec = tween(110)) togetherWith
                                fadeOut(animationSpec = tween(90))
                        },
                        entryProvider = entryProvider {
                            entry<SplashRoute> {
                                SplashFlowScreen(
                                    onFinished = {
                                        viewModel.completeOnboarding {
                                            navState.replaceRoot(HomeRoute)
                                        }
                                    }
                                )
                            }

                            entry<HomeRoute> {
                                HomeScreen(
                                    activeSubscriptions = uiState.activeSubscriptions,
                                    pausedOrCancelledCount = uiState.pausedSubscriptions.size + uiState.cancelledSubscriptions.size,
                                    expectedMonthlySpendByCurrency = uiState.expectedMonthlySpendByCurrency,
                                    expectedDueNext7DaysByCurrency = uiState.expectedDueNext7DaysByCurrency,
                                    recentTransactions = uiState.periodTransactions,
                                    selectedPeriodLabel = uiState.period.label,
                                    expensesText = uiState.formattedTotalExpenses,
                                    monthlyBudget = uiState.monthlyBudget,
                                    budgetProgress = uiState.budgetProgress,
                                    isOverBudget = uiState.isOverBudget,
                                    currencyCode = currencyCode,
                                    notificationsEnabled = notificationsEnabled,
                                    onRequestNotificationPermission = requestNotifications,
                                    onOpenCurrencySelection = { navState.add(CurrencySelectionOverlayRoute) },
                                    onAddSubscription = { navState.add(SubscriptionEditorRoute()) },
                                    onLogExpense = { navState.add(LogExpenseOverlayRoute) },
                                    onSubscriptionClick = { item ->
                                        navState.add(SubscriptionDetailsRoute(item.id))
                                    },
                                    onNavigateToSubscriptions = { navState.switchTopLevel(SubscriptionsRoute) },
                                    onNavigateToActivity = { navState.switchTopLevel(ActivityRoute) },
                                    onNavigateToAnalytics = { navState.switchTopLevel(AnalyticsRoute) },
                                    contentPadding = innerPadding
                                )
                            }

                            entry<SubscriptionsRoute> {
                                SubscriptionsScreen(
                                    recurringList = recurringList,
                                    currencyCode = currencyCode,
                                    notificationsEnabled = notificationsEnabled,
                                    onRequestNotificationPermission = requestNotifications,
                                    onAddRecurringClick = { navState.add(SubscriptionEditorRoute()) },
                                    onSubscriptionClick = { item ->
                                        navState.add(SubscriptionDetailsRoute(item.id))
                                    },
                                    contentPadding = innerPadding
                                )
                            }

                            entry<ActivityRoute> {
                                ActivityScreen(
                                    transactions = uiState.transactions,
                                    totalPeriodCount = uiState.periodTransactions.size,
                                    searchQuery = uiState.searchQuery,
                                    selectedCategory = uiState.selectedCategory,
                                    selectedIsIncome = uiState.selectedIsIncome,
                                    selectedPaymentMethod = uiState.selectedPaymentMethod,
                                    selectedRecurringOnly = uiState.selectedRecurringOnly,
                                    recurringTransactionIds = uiState.recurringTransactionIds,
                                    selectedPeriodLabel = uiState.period.label,
                                    currencyCode = currencyCode,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onCategorySelected = viewModel::setCategoryFilter,
                                    onIncomeTypeSelected = viewModel::setIncomeFilter,
                                    onPaymentMethodSelected = viewModel::setPaymentMethodFilter,
                                    onRecurringFilterSelected = viewModel::setRecurringFilter,
                                    onActivityTabSelected = viewModel::selectActivityTab,
                                    totalExpensesText = uiState.formattedTotalExpenses,
                                    totalIncomeText = uiState.formattedTotalIncome,
                                    onLogExpense = { navState.add(LogExpenseOverlayRoute) },
                                    onOpenCurrencySelection = { navState.add(CurrencySelectionOverlayRoute) },
                                    onOpenDateRange = { navState.add(DateRangeOverlayRoute) },
                                    onTransactionClick = { item ->
                                        navState.add(ExpenseDetailsRoute(item.id))
                                    },
                                    contentPadding = innerPadding
                                )
                            }

                            entry<AnalyticsRoute> {
                                AnalyticsScreen(
                                    selectedPeriodLabel = uiState.period.label,
                                    incomeText = uiState.formattedTotalIncome,
                                    expensesText = uiState.formattedTotalExpenses,
                                    spentText = uiState.formattedBudgetSpent,
                                    budgetText = uiState.formattedBudget,
                                    remainingText = uiState.formattedBudgetRemaining,
                                    overBudgetAmountText = uiState.formattedOverBudgetAmount,
                                    dailyAverageText = uiState.formattedDailyAverage,
                                    savingsRateText = "${uiState.savingsRate.toInt()}%",
                                    topCategoryText = uiState.topSpendingCategory?.name ?: "None",
                                    budgetProgress = uiState.budgetProgress,
                                    isOverBudget = uiState.isOverBudget,
                                    isNearBudgetLimit = uiState.isNearBudgetLimit,
                                    isBudgetSet = uiState.isBudgetSet,
                                    categoryBreakdown = uiState.categoryBreakdown,
                                    trendPoints = uiState.spendingTrendPoints,
                                    trendLabels = uiState.spendingTrendLabels,
                                    trendPeriodLabel = uiState.period.label,
                                    onSaveMonthlyBudget = { viewModel.saveBudget("MONTHLY", it) },
                                    onSaveCategoryBudget = { key, amount ->
                                        viewModel.saveBudget(key, amount)
                                    },
                                    currencyCode = currencyCode,
                                    onOpenCurrencySelection = { navState.add(CurrencySelectionOverlayRoute) },
                                    onOpenSettings = { navState.add(SettingsRoute) },
                                    onOpenDateRange = { navState.add(DateRangeOverlayRoute) },
                                    contentPadding = innerPadding
                                )
                            }

                            entry<SettingsRoute> {
                                SettingsScreen(
                                    themeMode = themeMode,
                                    currencyCode = currencyCode,
                                    notificationsEnabled = notificationsEnabled,
                                    activeSubscriptionsCount = uiState.activeSubscriptions.size,
                                    reminderHour = reminderHour,
                                    reminderMinute = reminderMinute,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onSelectReminderTime = viewModel::setReminderTime,
                                    onManageNotifications = requestNotifications,
                                    onReconcileReminders = { viewModel.reconcileReminders(showFeedback = true) },
                                    onOpenCurrencySelection = { navState.add(CurrencySelectionOverlayRoute) },
                                    onOpenSubscriptions = { navState.switchTopLevel(SubscriptionsRoute) },
                                    onOpenAddCategory = { navState.add(AddCategoryOverlayRoute) },
                                    onExportFullBackup = { exportBackupLauncher.launch("fintrack-backup.json") },
                                    onRestoreFullBackup = { restoreBackupLauncher.launch("*/*") },
                                    onExportCsv = { exportLauncher.launch("fintrack-transactions.csv") },
                                    onImportCsv = { importLauncher.launch("*/*") },
                                    onBack = { navState.removeLast() }
                                )
                            }

                            entry<GoalsRoute> {
                                GoalsScreen(
                                    currencyCode = currencyCode,
                                    onOpenCurrencySelection = { navState.add(CurrencySelectionOverlayRoute) },
                                    contentPadding = innerPadding
                                )
                            }

                            entry<ExpenseDetailsRoute> { key ->
                                val item = uiState.allTransactions.firstOrNull { it.id == key.transactionId }
                                if (item != null) {
                                    ExpenseDetailsScreen(
                                        transaction = item,
                                        onBack = { navState.removeLast() },
                                        onDeleteClick = { navState.add(DeleteExpenseOverlayRoute(item.id)) },
                                        onEditClick = { navState.add(EditExpenseOverlayRoute(item.id)) }
                                    )
                                } else {
                                    Text(
                                        "Transaction not found",
                                        modifier = Modifier
                                            .clickable { navState.removeLast() }
                                            .padding(24.dp),
                                        color = palette.primaryText
                                    )
                                }
                            }

                            entry<SubscriptionEditorRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) { key ->
                                val existing = key.subscriptionId?.let { id ->
                                    recurringList.firstOrNull { it.id == id }
                                }
                                SubscriptionEditorDialog(
                                    existing = existing,
                                    defaultCurrencyCode = currencyCode,
                                    onSave = { id, title, amount, currency, cycle, dueDate, category, paymentMethod, leadTime, notes, isFreeTrial, trialEndDate ->
                                        viewModel.saveSubscription(
                                            id = id,
                                            title = title,
                                            amount = amount,
                                            currencyCode = currency,
                                            billingCycle = cycle,
                                            nextDueDate = dueDate,
                                            category = category,
                                            paymentMethod = paymentMethod,
                                            reminderLeadTime = leadTime,
                                            notes = notes,
                                            isFreeTrial = isFreeTrial,
                                            trialEndDate = trialEndDate
                                        )
                                        navState.removeLast()
                                    },
                                    onDismiss = { navState.removeLast() }
                                )
                            }

                            entry<SubscriptionDetailsRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) { key ->
                                val item = recurringList.firstOrNull { it.id == key.subscriptionId }
                                if (item != null) {
                                    SubscriptionDetailsDialog(
                                        subscription = item,
                                        onMarkPaid = {
                                            viewModel.markSubscriptionPaid(item.id)
                                            navState.removeLast()
                                        },
                                        onSnooze = {
                                            viewModel.snoozeSubscription(item.id)
                                            navState.removeLast()
                                        },
                                        onEdit = {
                                            navState.removeLast()
                                            navState.add(SubscriptionEditorRoute(item.id))
                                        },
                                        onPause = {
                                            viewModel.pauseSubscription(item.id)
                                            navState.removeLast()
                                        },
                                        onResume = {
                                            viewModel.resumeSubscription(item.id)
                                            navState.removeLast()
                                        },
                                        onMarkCancelled = {
                                            viewModel.cancelSubscription(item.id)
                                            navState.removeLast()
                                        },
                                        onRequestDelete = {
                                            navState.add(DeleteSubscriptionRoute(item.id))
                                        },
                                        onDismiss = { navState.removeLast() }
                                    )
                                }
                            }

                            entry<DeleteSubscriptionRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) { key ->
                                val item = recurringList.firstOrNull { it.id == key.subscriptionId }
                                if (item != null) {
                                    DeleteSubscriptionDialog(
                                        subscription = item,
                                        onKeep = { navState.removeLast() },
                                        onConfirmDelete = {
                                            viewModel.deleteRecurring(item.id)
                                            navState.removeLast() // delete dialog
                                            navState.removeLast() // details dialog
                                        }
                                    )
                                }
                            }

                            entry<DateRangeOverlayRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) {
                                DateRangeOverlay(
                                    selectedPeriod = uiState.period,
                                    onSelectPeriod = viewModel::setPeriod,
                                    onDismiss = { navState.removeLast() }
                                )
                            }

                            entry<CurrencySelectionOverlayRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) {
                                CurrencySelectionOverlay(
                                    selectedCurrencyCode = currencyCode,
                                    onSelectCurrency = viewModel::setCurrency,
                                    onDismiss = { navState.removeLast() }
                                )
                            }

                            entry<AddCategoryOverlayRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) {
                                AddCategoryOverlay(
                                    onSave = { name, colorHex, isIncome ->
                                        viewModel.addCategory(name, colorHex, isIncome)
                                        navState.removeLast()
                                    },
                                    onCancel = { navState.removeLast() }
                                )
                            }

                            entry<LogExpenseOverlayRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) {
                                LogExpenseOverlay(
                                    onSave = { newItem ->
                                        viewModel.addExpense(newItem)
                                        navState.removeLast()
                                    },
                                    onCancel = { navState.removeLast() }
                                )
                            }

                            entry<EditExpenseOverlayRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) { key ->
                                val item = uiState.allTransactions.firstOrNull { it.id == key.transactionId }
                                if (item != null) {
                                    EditExpenseOverlay(
                                        transaction = item,
                                        onSaveChanges = { updated ->
                                            viewModel.updateExpense(updated)
                                            navState.removeLast()
                                        },
                                        onCancel = { navState.removeLast() }
                                    )
                                }
                            }

                            entry<DeleteExpenseOverlayRoute>(
                                metadata = DialogSceneStrategy.dialog(
                                    DialogProperties(usePlatformDefaultWidth = true)
                                )
                            ) { key ->
                                val item = uiState.allTransactions.firstOrNull { it.id == key.transactionId }
                                if (item != null) {
                                    DeleteExpenseOverlay(
                                        transaction = item,
                                        onKeep = { navState.removeLast() },
                                        onConfirmDelete = {
                                            viewModel.deleteExpense(item.id)
                                            navState.removeLast()
                                            navState.removeLast()
                                        }
                                    )
                                }
                            }
                        }
                    )

                    statusMessage?.let { message ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = if (showBottomBar) 88.dp else 20.dp, start = 20.dp, end = 20.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.primaryText,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.onPrimaryCta,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }

                    uiState.error?.let { message ->
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 48.dp, start = 20.dp, end = 20.dp)
                                .clickable(onClick = viewModel::retry),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.accentRedTint
                        ) {
                            Text(
                                text = "$message · Tap to retry",
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                color = palette.accentRed,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (uiState.isLoading && uiState.allTransactions.isEmpty() && recurringList.isEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = palette.primaryText
                        )
                    }
                }
            }
        }
    }
}
