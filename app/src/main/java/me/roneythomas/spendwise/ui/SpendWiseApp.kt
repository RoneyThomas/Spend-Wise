/*
 * Module: SpendWiseApp.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Root Jetpack Compose application container managing top-level tab navigation,
 *     back-stack routing across all SpendWise screens, Material 3 Scaffold chrome visibility,
 *     dynamic monthly spending analytics, snackbar feedback with Undo delete support, and
 *     CompositionLocal currency propagation.
 *
 * External Sources / References:
 *     - Jetpack Compose Scaffold & Navigation: https://developer.android.com/develop/ui/compose/components/scaffold
 *     - Lifecycle Compose (collectAsStateWithLifecycle): https://developer.android.com/topic/libraries/architecture/compose
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial root app composable and navigation back stack.
 *     - 2026-12-12 (ClaireTingting): Integrated dynamic monthly spend & cash flow calculations.
 *     - 2026-12-13 (Roney Thomas): Wired Room-backed SpendWiseViewModel, Undo delete snackbar,
 *                                  ManageAccounts, ProfileSettings, and LocalSpendWiseCurrency.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.CashFlowBar
import me.roneythomas.spendwise.data.RecurringBill
import me.roneythomas.spendwise.data.SpendWiseRoute
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.SpendWiseTab
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.UserSettings
import me.roneythomas.spendwise.ui.components.SpendWiseBottomNavBar
import me.roneythomas.spendwise.ui.components.SpendWiseFab
import me.roneythomas.spendwise.ui.screens.AddExpenseScreen
import me.roneythomas.spendwise.ui.screens.EditTransactionScreen
import me.roneythomas.spendwise.ui.screens.FeedScreen
import me.roneythomas.spendwise.ui.screens.ManageAccountsScreen
import me.roneythomas.spendwise.ui.screens.NoTransactionsScreen
import me.roneythomas.spendwise.ui.screens.ProfileSettingsScreen
import me.roneythomas.spendwise.ui.screens.SummaryScreen
import me.roneythomas.spendwise.ui.screens.TimelineScreen
import me.roneythomas.spendwise.ui.screens.TransactionDetailScreen
import me.roneythomas.spendwise.ui.theme.LocalSpendWiseCurrency
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val SurfaceEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/**
 * Root SpendWise composable entry point. Uses sample data in Android Studio Compose Preview
 * (`LocalInspectionMode`) and connects to the Room-backed [SpendWiseViewModel] at runtime.
 *
 * @param initialRoute Starting navigation route when the app launches.
 */
@Composable
fun SpendWiseApp(
    initialRoute: SpendWiseRoute = SpendWiseRoute.Feed,
) {
    // Render lightweight in-memory sample data inside IDE Compose Previews where SQLite is unavailable.
    if (LocalInspectionMode.current) {
        SpendWiseAppContent(
            transactions = SpendWiseSampleData.initialTransactions,
            activities = SpendWiseSampleData.recentActivities,
            accounts = SpendWiseSampleData.accountBalances,
            recurringBills = SpendWiseSampleData.recurringBills,
            userSettings = UserSettings(),
            initialRoute = initialRoute,
            onAddExpense = { _, _, _, _, _, _, onSaved -> onSaved("Sample") },
            onUpdateTransaction = { _, _, _, _, _, onUpdated -> onUpdated() },
            onToggleFavorite = { _, onResult -> onResult(true) },
            onDeleteTransaction = { _, onDeleted -> onDeleted(null) },
            onUndoDelete = {},
            onSaveAccountBalances = { _, onSaved -> onSaved(0) },
            onAddAccount = { _, _, _, _, onAdded -> onAdded() },
            onSaveUserSettings = { _, _, onSaved -> onSaved() },
        )
        return
    }

    val context = LocalContext.current
    val viewModel: SpendWiseViewModel = viewModel(
        factory = remember(context) { SpendWiseViewModel.Factory(context) },
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SpendWiseAppContent(
        transactions = uiState.transactions,
        activities = uiState.activities,
        accounts = uiState.accounts,
        recurringBills = uiState.recurringBills,
        userSettings = uiState.userSettings,
        initialRoute = initialRoute,
        onAddExpense = viewModel::addExpense,
        onUpdateTransaction = viewModel::updateTransaction,
        onToggleFavorite = viewModel::toggleFavorite,
        onDeleteTransaction = { txId, onDeleted ->
            viewModel.deleteTransaction(txId) { deleted ->
                onDeleted(deleted)
            }
        },
        onUndoDelete = { snapshot ->
            if (snapshot is me.roneythomas.spendwise.data.local.TransactionEntity) {
                viewModel.restoreTransaction(snapshot)
            }
        },
        onSaveAccountBalances = viewModel::updateAccountBalances,
        onAddAccount = viewModel::addAccount,
        onSaveUserSettings = viewModel::updateUserSettings,
    )
}

/**
 * Stateless/hoisted root UI shell hosting the Material 3 [Scaffold], [Crossfade] route transitions,
 * snackbar notifications, and derived monthly budget/cash-flow metrics.
 */
@Composable
private fun SpendWiseAppContent(
    transactions: List<Transaction>,
    activities: List<ActivityEvent>,
    accounts: List<AccountBalance>,
    recurringBills: List<RecurringBill>,
    userSettings: UserSettings,
    initialRoute: SpendWiseRoute,
    onAddExpense: (
        amount: Double,
        category: String,
        date: String,
        notes: String,
        receiptLabel: String,
        merchant: String,
        onSaved: (merchantName: String) -> Unit,
    ) -> Unit,
    onUpdateTransaction: (
        transactionId: String,
        merchant: String,
        amount: Double,
        category: String,
        paymentMethod: String,
        onUpdated: () -> Unit,
    ) -> Unit,
    onToggleFavorite: (transactionId: String, onResult: (Boolean) -> Unit) -> Unit,
    onDeleteTransaction: (transactionId: String, onDeleted: (Any?) -> Unit) -> Unit,
    onUndoDelete: (Any) -> Unit,
    onSaveAccountBalances: (Map<String, Double>, onSaved: (Int) -> Unit) -> Unit,
    onAddAccount: (name: String, subtitle: String, emoji: String, initialBalance: Double, onAdded: () -> Unit) -> Unit,
    onSaveUserSettings: (userName: String, currencyCode: String, onSaved: () -> Unit) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var feedFilter by remember { mutableStateOf("All") }

    var activeTab by remember { mutableStateOf(SpendWiseTab.Feed) }
    val backStack = remember { mutableStateListOf<SpendWiseRoute>(initialRoute) }
    val currentRoute = backStack.lastOrNull() ?: SpendWiseRoute.Feed

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTo(route: SpendWiseRoute) {
        backStack.add(route)
    }

    fun navigateBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        } else {
            val tabRoute = when (activeTab) {
                SpendWiseTab.Feed -> SpendWiseRoute.Feed
                SpendWiseTab.Summary -> SpendWiseRoute.Summary
                SpendWiseTab.Timeline -> SpendWiseRoute.Timeline
            }
            if (currentRoute != tabRoute) {
                backStack.clear()
                backStack.add(tabRoute)
            }
        }
    }

    fun selectTab(tab: SpendWiseTab) {
        activeTab = tab
        val route = when (tab) {
            SpendWiseTab.Feed -> SpendWiseRoute.Feed
            SpendWiseTab.Summary -> SpendWiseRoute.Summary
            SpendWiseTab.Timeline -> SpendWiseRoute.Timeline
        }
        backStack.clear()
        backStack.add(route)
    }

    fun handleDeleteWithUndo(
        tx: Transaction,
        navigateToFeedOnRemaining: Boolean = false,
    ) {
        val remainingCount = transactions.count { it.id != tx.id }
        onDeleteTransaction(tx.id) { deletedSnapshot ->
            if (remainingCount == 0) {
                backStack.clear()
                backStack.add(SpendWiseRoute.NoTransactions)
            } else if (navigateToFeedOnRemaining) {
                backStack.clear()
                backStack.add(SpendWiseRoute.Feed)
                activeTab = SpendWiseTab.Feed
            } else {
                navigateBack()
            }
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = "Deleted ${tx.merchant}",
                    actionLabel = if (deletedSnapshot != null) "Undo" else null,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed && deletedSnapshot != null) {
                    onUndoDelete(deletedSnapshot)
                    if (backStack.lastOrNull() is SpendWiseRoute.NoTransactions) {
                        backStack.clear()
                        backStack.add(SpendWiseRoute.Feed)
                        activeTab = SpendWiseTab.Feed
                    }
                }
            }
        }
    }

    fun findTransaction(id: String): Transaction {
        return transactions.firstOrNull { it.id == id }
            ?: SpendWiseSampleData.summaryRecentTransactions.firstOrNull { it.id == id }
            ?: SpendWiseSampleData.timelineAgendaByDay.flatMap { it.second }
                .firstOrNull { it.id == id }
            ?: SpendWiseSampleData.initialTransactions.first()
    }

    BackHandler(enabled = backStack.size > 1) {
        navigateBack()
    }

    val agendaDateParser = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val timelineAgendaByDay = remember(transactions) {
        transactions
            .sortedByDescending { transaction ->
                runCatching { agendaDateParser.parse(transaction.dateLabel)?.time }.getOrNull() ?: 0L
            }
            .groupBy { transaction -> transaction.dateLabel }
            .map { (date, dailyTransactions) -> date to dailyTransactions }
    }

    val cashFlowMonthFormatter = remember { SimpleDateFormat("yyyy-MM", Locale.US) }
    val cashFlowDateFormatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val currentMonthKey = remember { cashFlowMonthFormatter.format(Date()) }

    val currentMonthExpenses = remember(transactions, currentMonthKey) {
        transactions.filter { tx ->
            val transactionDate = runCatching {
                cashFlowDateFormatter.parse(tx.dateLabel)
            }.getOrNull()

            tx.amount < 0 &&
                transactionDate != null &&
                cashFlowMonthFormatter.format(transactionDate) == currentMonthKey
        }
    }

    val monthlySpend = remember(currentMonthExpenses) {
        currentMonthExpenses.sumOf { abs(it.amount) }
    }

    val groceriesSpend = remember(currentMonthExpenses) {
        currentMonthExpenses
            .filter { it.category.equals("Groceries", ignoreCase = true) }
            .sumOf { abs(it.amount) }
    }

    val dynamicCashFlowBars = remember(currentMonthExpenses) {
        val cashFlowGroups = currentMonthExpenses.groupBy { tx ->
            when (tx.category) {
                "Groceries", "Dining Out", "Dining" -> "Groceries & Dining"
                "Housing", "Bills & Utilities", "Utilities" -> "Housing & Utilities"
                "Transport" -> "Transport"
                else -> "Other Expenses"
            }
        }

        cashFlowGroups.map { (label, items) ->
            val total = items.sumOf { abs(it.amount) }.coerceAtLeast(0.01)
            val checking = items.filter { it.account == "Checking" }.sumOf { abs(it.amount) }
            val creditCard = items.filter { it.account == "Credit Card" }.sumOf { abs(it.amount) }
            val savings = items.filter { it.account == "Savings" }.sumOf { abs(it.amount) }

            CashFlowBar(
                label = label,
                amount = total,
                checkingFraction = (checking / total).toFloat(),
                creditCardFraction = (creditCard / total).toFloat(),
                savingsFraction = (savings / total).toFloat(),
            )
        }
    }

    val remainingBudget = (SpendWiseSampleData.MONTHLY_BUDGET - monthlySpend).coerceAtLeast(0.0)

    val showTopLevelChrome = currentRoute is SpendWiseRoute.Feed ||
        currentRoute is SpendWiseRoute.Summary ||
        currentRoute is SpendWiseRoute.Timeline

    CompositionLocalProvider(LocalSpendWiseCurrency provides userSettings.currency) {
        Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actionColor = MaterialTheme.colorScheme.primary,
                )
            }
        },
        bottomBar = {
            if (showTopLevelChrome) {
                SpendWiseBottomNavBar(
                    selectedTab = activeTab,
                    onSelectTab = ::selectTab,
                )
            }
        },
        floatingActionButton = {
            if (showTopLevelChrome) {
                SpendWiseFab(
                    onClick = { navigateTo(SpendWiseRoute.AddExpense) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            Crossfade(
                targetState = currentRoute,
                animationSpec = tween(durationMillis = 250, easing = SurfaceEnterEasing),
                label = "spendwise_screen_transition",
            ) { route ->
                when (route) {
                    is SpendWiseRoute.Feed -> {
                        FeedScreen(
                            userName = userSettings.userName,
                            transactions = transactions,
                            accounts = accounts,
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            groceriesSpend = groceriesSpend,
                            searchQuery = searchQuery,
                            selectedFilter = feedFilter,
                            onSearchQueryChange = { searchQuery = it },
                            onSelectFilter = { feedFilter = it },
                            onResetFilters = {
                                searchQuery = ""
                                feedFilter = "All"
                            },
                            onTransactionClick = { tx ->
                                navigateTo(SpendWiseRoute.TransactionDetail(tx.id))
                            },
                            onSeeAllTransactions = { selectTab(SpendWiseTab.Timeline) },
                            onManageAccounts = {
                                navigateTo(SpendWiseRoute.ManageAccounts())
                            },
                            onAccountClick = { account ->
                                navigateTo(SpendWiseRoute.ManageAccounts(initialAccountId = account.id))
                            },
                            onOpenSettings = {
                                navigateTo(SpendWiseRoute.ProfileSettings)
                            },
                        )
                    }

                    is SpendWiseRoute.Summary -> {
                        SummaryScreen(
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            groceriesSpend = groceriesSpend,
                            cashFlowBars = dynamicCashFlowBars,
                            recentTransactions = transactions,
                            recentActivities = activities,
                            onTransactionClick = { tx ->
                                navigateTo(SpendWiseRoute.TransactionDetail(tx.id))
                            },
                            onSeeAllTransactions = { selectTab(SpendWiseTab.Feed) },
                        )
                    }

                    is SpendWiseRoute.Timeline -> {
                        TimelineScreen(
                            agendaByDay = timelineAgendaByDay,
                            recurringBills = recurringBills,
                            onTransactionClick = { tx ->
                                navigateTo(SpendWiseRoute.TransactionDetail(tx.id))
                            },
                            onApplyFilter = { preset ->
                                showMessage("Applied filter: ${preset.label}")
                            },
                            onManageRecurringBills = {
                                showMessage("${recurringBills.size} recurring bills active")
                            },
                        )
                    }

                    is SpendWiseRoute.AddExpense -> {
                        AddExpenseScreen(
                            onClose = ::navigateBack,
                            onSave = { amount, category, date, notes, receiptLabel, merchant ->
                                onAddExpense(
                                    amount,
                                    category,
                                    date,
                                    notes,
                                    receiptLabel,
                                    merchant,
                                ) { merchantName ->
                                    navigateBack()
                                    showMessage("Saved $merchantName ($date)")
                                }
                            },
                        )
                    }

                    is SpendWiseRoute.TransactionDetail -> {
                        val tx = findTransaction(route.transactionId)
                        TransactionDetailScreen(
                            transaction = tx,
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            onBack = ::navigateBack,
                            onToggleFavorite = {
                                onToggleFavorite(tx.id) { isFavorite ->
                                    showMessage(
                                        if (isFavorite) "Saved to favorites" else "Removed from favorites",
                                    )
                                }
                            },
                            onShare = { showMessage("Shared ${tx.merchant} receipt summary") },
                            onReceiptClick = { showMessage("Receipt: ${tx.receiptLabel}") },
                            onEditClick = { navigateTo(SpendWiseRoute.EditTransaction(tx.id)) },
                            onDeleteClick = { handleDeleteWithUndo(tx) },
                        )
                    }

                    is SpendWiseRoute.EditTransaction -> {
                        val tx = findTransaction(route.transactionId)
                        EditTransactionScreen(
                            transaction = tx,
                            monthlyBudget = SpendWiseSampleData.MONTHLY_BUDGET,
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            onBack = ::navigateBack,
                            onDelete = {
                                handleDeleteWithUndo(tx, navigateToFeedOnRemaining = true)
                            },
                            onSave = { merchant, amount, category, paymentMethod ->
                                onUpdateTransaction(
                                    tx.id,
                                    merchant,
                                    amount,
                                    category,
                                    paymentMethod,
                                ) {
                                    navigateBack()
                                    showMessage("Updated $merchant")
                                }
                            },
                        )
                    }

                    is SpendWiseRoute.ManageAccounts -> {
                        ManageAccountsScreen(
                            accounts = accounts,
                            initialAccountId = route.initialAccountId,
                            onBack = ::navigateBack,
                            onSaveBalances = { updatedBalances ->
                                onSaveAccountBalances(updatedBalances) { changedCount ->
                                    navigateBack()
                                    if (changedCount > 0) {
                                        val label = if (changedCount == 1) {
                                            "Updated 1 account balance"
                                        } else {
                                            "Updated $changedCount account balances"
                                        }
                                        showMessage(label)
                                    }
                                }
                            },
                            onAddAccount = { name, subtitle, emoji, initialBalance ->
                                onAddAccount(name, subtitle, emoji, initialBalance) {
                                    showMessage("Added $name")
                                }
                            },
                        )
                    }

                    is SpendWiseRoute.ProfileSettings -> {
                        ProfileSettingsScreen(
                            userSettings = userSettings,
                            onBack = ::navigateBack,
                            onSave = { name, currencyCode ->
                                onSaveUserSettings(name, currencyCode) {
                                    navigateBack()
                                    showMessage("Updated profile & currency ($currencyCode)")
                                }
                            },
                        )
                    }

                    is SpendWiseRoute.NoTransactions -> {
                        NoTransactionsScreen(
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            onBack = { selectTab(SpendWiseTab.Feed) },
                            onLogFirstTransaction = { navigateTo(SpendWiseRoute.AddExpense) },
                        )
                    }
                }
            }
        }
    }
    }
}

/** Android Studio Compose Preview for the default [SpendWiseApp] Feed experience. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun SpendWiseAppPreview() {
    SpendWiseTheme {
        SpendWiseApp()
    }
}
