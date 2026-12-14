/*
 * Module: SpendWiseViewModel.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     AndroidX ViewModel exposing combined Room persistence streams as a single StateFlow
 *     (SpendWiseUiState) and dispatching asynchronous write operations to SpendWiseRepository.
 *
 * External Sources / References:
 *     - AndroidX ViewModel & StateFlow: https://developer.android.com/topic/libraries/architecture/viewmodel
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Created SpendWiseViewModel backed by Room repository; added
 *                                  account balance and user profile settings actions.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.RecurringBill
import me.roneythomas.spendwise.data.SpendWiseRepository
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.UserSettings
import me.roneythomas.spendwise.data.categoryEmoji
import me.roneythomas.spendwise.data.local.SpendWiseDatabase
import me.roneythomas.spendwise.data.local.TransactionEntity
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Immutable UI state snapshot emitted by [SpendWiseViewModel] combining all Room tables.
 */
data class SpendWiseUiState(
    val transactions: List<Transaction> = emptyList(),
    val activities: List<ActivityEvent> = emptyList(),
    val accounts: List<AccountBalance> = emptyList(),
    val recurringBills: List<RecurringBill> = emptyList(),
    val userSettings: UserSettings = UserSettings(),
    val isLoaded: Boolean = false,
)

/**
 * Lifecycle-aware [ViewModel] mediating between the Jetpack Compose UI and [SpendWiseRepository].
 *
 * @property repository Data repository providing reactive Room flows and atomic write methods.
 */
class SpendWiseViewModel(
    private val repository: SpendWiseRepository,
) : ViewModel() {

    /**
     * Hot [StateFlow] merging transactions, activities, accounts, recurring bills, and user settings
     * while at least one active lifecycle subscriber is collecting.
     */
    val uiState: StateFlow<SpendWiseUiState> = combine(
        repository.transactions,
        repository.activities,
        repository.accounts,
        repository.recurringBills,
        repository.userSettings,
    ) { transactions, activities, accounts, recurringBills, userSettings ->
        SpendWiseUiState(
            transactions = transactions,
            activities = activities,
            accounts = accounts,
            recurringBills = recurringBills,
            userSettings = userSettings,
            isLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SpendWiseUiState(),
    )

    /**
     * Parses form input, constructs a new [Transaction] and [ActivityEvent], persists them via
     * [SpendWiseRepository.addTransaction], and invokes [onSaved] with the resolved merchant name.
     */
    fun addExpense(
        amount: Double,
        category: String,
        date: String,
        notes: String,
        receiptLabel: String,
        merchant: String,
        onSaved: (merchantName: String) -> Unit,
    ) {
        // Strictly validate MM/DD/YYYY input before creating formatted display labels.
        val transactionDate = runCatching {
            SimpleDateFormat("MM/dd/yyyy", Locale.US).apply {
                isLenient = false
            }.parse(date)
        }.getOrNull() ?: return

        val isIncome = category.equals("Income", ignoreCase = true)
        val signedAmount = if (isIncome) amount else -amount
        val merchantName = merchant.ifBlank { notes.ifBlank { category } }
        val userName = uiState.value.userSettings.userName.ifBlank { "Jordan" }
        val now = System.currentTimeMillis()

        val newTx = Transaction(
            id = "tx-$now",
            merchant = merchantName,
            emoji = categoryEmoji(category),
            category = category,
            amount = signedAmount,
            dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(transactionDate),
            shortDateLabel = SimpleDateFormat("MMM d", Locale.US).format(transactionDate),
            dayGroupLabel = SimpleDateFormat("EEE · MMM d", Locale.US).format(transactionDate),
            timeLabel = "Just now",
            account = if (isIncome) "Checking" else "Credit Card",
            status = "Cleared",
            splitInfo = "None",
            reference = "POS-${(10000..99999).random()}",
            receiptLabel = receiptLabel,
            notes = notes,
        )
        val newActivity = ActivityEvent(
            id = "act-$now",
            description = "$userName logged ${if (isIncome) "income" else "expense"} · $merchantName",
            timeAgo = "Just now",
            dotTone = ActivityDotTone.Primary,
        )

        viewModelScope.launch {
            repository.addTransaction(
                transaction = newTx,
                activityEvent = newActivity,
                timestampMillis = now,
            )
            onSaved(merchantName)
        }
    }

    /**
     * Persists edits to an existing transaction and invokes [onUpdated] once Room commits.
     */
    fun updateTransaction(
        transactionId: String,
        merchant: String,
        amount: Double,
        category: String,
        paymentMethod: String,
        onUpdated: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.updateTransaction(
                transactionId = transactionId,
                merchant = merchant,
                amount = amount,
                category = category,
                paymentMethod = paymentMethod,
            )
            onUpdated()
        }
    }

    /**
     * Toggles the favorite flag of [transactionId] in Room and delivers the updated boolean via [onResult].
     */
    fun toggleFavorite(
        transactionId: String,
        onResult: (isFavorite: Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val updatedFavorite = repository.toggleFavorite(transactionId) ?: true
            onResult(updatedFavorite)
        }
    }

    /**
     * Deletes [transactionId] from Room and returns its [TransactionEntity] snapshot to [onDeleted]
     * so the UI snackbar can offer an Undo action.
     */
    fun deleteTransaction(
        transactionId: String,
        onDeleted: (deletedEntity: TransactionEntity?) -> Unit,
    ) {
        viewModelScope.launch {
            val deleted = repository.deleteTransaction(transactionId)
            onDeleted(deleted)
        }
    }

    /**
     * Re-inserts a previously deleted [TransactionEntity] snapshot when the user taps Undo.
     */
    fun restoreTransaction(entity: TransactionEntity) {
        viewModelScope.launch {
            repository.restoreTransaction(entity)
        }
    }

    /**
     * Persists batch account balance edits from Manage Accounts and reports the number of changed accounts to [onSaved].
     */
    fun updateAccountBalances(
        updatedBalances: Map<String, Double>,
        onSaved: (changedCount: Int) -> Unit,
    ) {
        viewModelScope.launch {
            val changedCount = repository.updateAccountBalances(updatedBalances)
            onSaved(changedCount)
        }
    }

    /**
     * Creates and persists a new financial account in Room and invokes [onAdded] on completion.
     */
    fun addAccount(
        name: String,
        subtitle: String,
        emoji: String,
        initialBalance: Double,
        onAdded: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.addAccount(
                name = name,
                subtitle = subtitle,
                emoji = emoji,
                initialBalance = initialBalance,
            )
            onAdded()
        }
    }

    /**
     * Persists the user's updated display [userName] and ISO [currencyCode] and invokes [onSaved].
     */
    fun updateUserSettings(
        userName: String,
        currencyCode: String,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            repository.updateUserSettings(
                userName = userName,
                currencyCode = currencyCode,
            )
            onSaved()
        }
    }

    /**
     * [ViewModelProvider.Factory] that constructs [SpendWiseViewModel] wired to the singleton
     * [SpendWiseDatabase] instance.
     */
    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = SpendWiseDatabase.getInstance(context.applicationContext)
            val repository = SpendWiseRepository(db)
            return SpendWiseViewModel(repository) as T
        }
    }
}
