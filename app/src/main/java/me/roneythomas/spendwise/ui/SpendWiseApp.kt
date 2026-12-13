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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.SpendWiseRoute
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.SpendWiseTab
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.categoryEmoji
import me.roneythomas.spendwise.ui.components.SpendWiseBottomNavBar
import me.roneythomas.spendwise.ui.components.SpendWiseFab
import me.roneythomas.spendwise.ui.screens.AddExpenseScreen
import me.roneythomas.spendwise.ui.screens.EditTransactionScreen
import me.roneythomas.spendwise.ui.screens.FeedScreen
import me.roneythomas.spendwise.ui.screens.NoTransactionsScreen
import me.roneythomas.spendwise.ui.screens.SummaryScreen
import me.roneythomas.spendwise.ui.screens.TimelineScreen
import me.roneythomas.spendwise.ui.screens.TransactionDetailScreen
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import kotlin.math.abs
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date
import me.roneythomas.spendwise.data.CashFlowBar

private val SurfaceEnterEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun SpendWiseApp(
    initialRoute: SpendWiseRoute = SpendWiseRoute.Feed,
) {
    val transactions = remember {
        mutableStateListOf<Transaction>().apply { addAll(SpendWiseSampleData.initialTransactions) }
    }
    val activities = remember {
        mutableStateListOf<ActivityEvent>().apply { addAll(SpendWiseSampleData.recentActivities) }
    }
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

    // Group transactions by their actual transaction dates.
    val timelineAgendaByDay = transactions
        .sortedByDescending { transaction ->
            SimpleDateFormat("MMM d, yyyy", Locale.US)
                .parse(transaction.dateLabel)?.time ?: 0L
        }
        .groupBy { transaction ->
            transaction.dateLabel
        }
        .map { (date, dailyTransactions) ->
            date to dailyTransactions
        }

    // Get expense transactions for the current month.
    val cashFlowMonthFormatter = SimpleDateFormat("yyyy-MM", Locale.US)
    val cashFlowDateFormatter = SimpleDateFormat("MMM d, yyyy", Locale.US)

    val currentMonthExpenses = transactions.filter { tx ->

        val transactionDate = runCatching {
            cashFlowDateFormatter.parse(tx.dateLabel)
        }.getOrNull()

        tx.amount < 0 &&
                transactionDate != null &&
                cashFlowMonthFormatter.format(transactionDate) ==
                cashFlowMonthFormatter.format(Date())
    }

    // Calculate dashboard statistics from actual transactions.
    val monthlySpend = currentMonthExpenses.sumOf {
        abs(it.amount)
    }

    val groceriesSpend = currentMonthExpenses
        .filter { it.category.equals("Groceries", ignoreCase = true) }
        .sumOf { abs(it.amount) }

    // Group expenses by cash flow category.
    val cashFlowGroups = currentMonthExpenses.groupBy { tx ->
        when (tx.category) {
            "Groceries", "Dining Out", "Dining" ->
                "Groceries & Dining"

            "Housing", "Bills & Utilities", "Utilities" ->
                "Housing & Utilities"

            "Transport" ->
                "Transport"

            else ->
                "Other Expenses"
        }
    }

    val dynamicCashFlowBars = cashFlowGroups.map { (label, items) ->

        val total = items.sumOf { abs(it.amount) }

        val checking = items
            .filter { it.account == "Checking" }
            .sumOf { abs(it.amount) }

        val creditCard = items
            .filter { it.account == "Credit Card" }
            .sumOf { abs(it.amount) }

        val savings = items
            .filter { it.account == "Savings" }
            .sumOf { abs(it.amount) }

        CashFlowBar(
            label = label,
            amount = total,
            checkingFraction = (checking / total).toFloat(),
            creditCardFraction = (creditCard / total).toFloat(),
            savingsFraction = (savings / total).toFloat(),
        )
    }

    val remainingBudget = (SpendWiseSampleData.MONTHLY_BUDGET - monthlySpend).coerceAtLeast(0.0)
    val showFab = currentRoute is SpendWiseRoute.Feed ||
            currentRoute is SpendWiseRoute.Summary ||
            currentRoute is SpendWiseRoute.Timeline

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
            SpendWiseBottomNavBar(
                selectedTab = activeTab,
                onSelectTab = ::selectTab,
            )
        },
        floatingActionButton = {
            if (showFab) {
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
                            transactions = transactions,
                            accounts = SpendWiseSampleData.accountBalances,
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            groceriesSpend = groceriesSpend,
                            searchQuery = searchQuery,
                            selectedFilter = feedFilter,
                            onSearchQueryChange = { searchQuery = it },
                            onSelectFilter = { feedFilter = it },
                            onTransactionClick = { tx ->
                                navigateTo(SpendWiseRoute.TransactionDetail(tx.id))
                            },
                            onSeeAllTransactions = { selectTab(SpendWiseTab.Timeline) },
                            onManageAccounts = { showMessage("All 5 linked accounts are synced") },
                            onOpenEmptyState = { navigateTo(SpendWiseRoute.NoTransactions) },
                        )
                    }

                    is SpendWiseRoute.Summary -> {
                        SummaryScreen(
                            monthlySpend = monthlySpend,
                            remainingBudget = remainingBudget,
                            groceriesSpend = groceriesSpend,
                            cashFlowBars = dynamicCashFlowBars,
                            recentTransactions = transactions.toList(),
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
                            recurringBills = SpendWiseSampleData.recurringBills,
                            onTransactionClick = { tx ->
                                navigateTo(SpendWiseRoute.TransactionDetail(tx.id))
                            },
                            onApplyFilter = { preset ->
                                showMessage("Applied filter: ${preset.label}")
                            },
                            onManageRecurringBills = {
                                showMessage("4 recurring bills active for December 2026")
                            },
                        )
                    }

                    is SpendWiseRoute.AddExpense -> {
                        AddExpenseScreen(
                            onClose = ::navigateBack,
                            onSave = { amount, category, date, notes, receiptLabel, merchant ->
                                val isIncome = category.equals("Income", ignoreCase = true)
                                val signedAmount = if (isIncome) amount else -amount
                                val merchantName = merchant.ifBlank {
                                    notes.ifBlank { category }
                                }
                                val transactionDate = SimpleDateFormat(
                                    "MM/dd/yyyy",
                                    Locale.US
                                ).apply {
                                    isLenient = false
                                }.parse(date) ?: return@AddExpenseScreen
                                val newTx = Transaction(
                                    id = "tx-${System.currentTimeMillis()}",
                                    merchant = merchantName,
                                    emoji = categoryEmoji(category),
                                    category = category,
                                    amount = signedAmount,
                                    dateLabel = SimpleDateFormat(
                                        "MMM d, yyyy",
                                        Locale.US
                                    ).format(transactionDate),

                                    shortDateLabel = SimpleDateFormat(
                                        "MMM d",
                                        Locale.US
                                    ).format(transactionDate),

                                    dayGroupLabel = SimpleDateFormat(
                                        "EEE · MMM d",
                                        Locale.US
                                    ).format(transactionDate),
                                    timeLabel = "Just now",
                                    account = if (isIncome) "Checking" else "Credit Card",
                                    status = "Cleared",
                                    splitInfo = "None",
                                    reference = "POS-${(10000..99999).random()}",
                                    receiptLabel = receiptLabel,
                                    notes = notes,
                                )
                                transactions.add(0, newTx)
                                activities.add(
                                    0,
                                    ActivityEvent(
                                        id = "act-${System.currentTimeMillis()}",
                                        description = "Jordan logged ${if (isIncome) "income" else "expense"} · $merchantName",
                                        timeAgo = "Just now",
                                        dotTone = ActivityDotTone.Primary,
                                    ),
                                )
                                navigateBack()
                                showMessage("Saved $merchantName ($date)")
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
                                val index = transactions.indexOfFirst { it.id == tx.id }
                                if (index >= 0) {
                                    val updated =
                                        transactions[index].copy(isFavorite = !transactions[index].isFavorite)
                                    transactions[index] = updated
                                    showMessage(
                                        if (updated.isFavorite) "Saved to favorites" else "Removed from favorites",
                                    )
                                } else {
                                    showMessage("Saved to favorites")
                                }
                            },
                            onShare = { showMessage("Shared ${tx.merchant} receipt summary") },
                            onReceiptClick = { showMessage("Receipt: ${tx.receiptLabel}") },
                            onEditClick = { navigateTo(SpendWiseRoute.EditTransaction(tx.id)) },
                            onDeleteClick = {
                                val index = transactions.indexOfFirst { it.id == tx.id }
                                if (index >= 0) {
                                    transactions.removeAt(index)
                                }
                                if (transactions.isEmpty()) {
                                    backStack.clear()
                                    backStack.add(SpendWiseRoute.NoTransactions)
                                } else {
                                    navigateBack()
                                }
                                showMessage("Deleted ${tx.merchant}")
                            },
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
                                val index = transactions.indexOfFirst { it.id == tx.id }
                                if (index >= 0) {
                                    transactions.removeAt(index)
                                }
                                backStack.clear()
                                backStack.add(
                                    if (transactions.isEmpty()) SpendWiseRoute.NoTransactions else SpendWiseRoute.Feed,
                                )
                                activeTab = SpendWiseTab.Feed
                                showMessage("Deleted ${tx.merchant}")
                            },
                            onSave = { merchant, amount, category, paymentMethod ->
                                val index = transactions.indexOfFirst { it.id == tx.id }
                                if (index >= 0) {
                                    val old = transactions[index]
                                    val newSigned =
                                        if (category.equals("Income", ignoreCase = true)) {
                                            amount
                                        } else {
                                            -amount
                                        }

                                    transactions[index] = old.copy(
                                        merchant = merchant,
                                        amount = newSigned,
                                        category = category,
                                        emoji = categoryEmoji(category),
                                        account = paymentMethod,
                                    )
                                }
                                navigateBack()
                                showMessage("Updated $merchant")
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

@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun SpendWiseAppPreview() {
    SpendWiseTheme {
        SpendWiseApp()
    }
}
