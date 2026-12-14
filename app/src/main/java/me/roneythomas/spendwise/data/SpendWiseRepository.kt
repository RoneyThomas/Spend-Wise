/*
 * Module: SpendWiseRepository.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Repository layer coordinating Room database DAOs and atomic multi-table transactions
 *     so transaction mutations, account balance updates, activity logs, and user preferences
 *     remain consistent across the application.
 *
 * External Sources / References:
 *     - Android App Architecture (Data Layer): https://developer.android.com/topic/architecture/data-layer
 *     - Room withTransaction: https://developer.android.com/training/data-storage/room
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Implemented repository for Room CRUD, account balances, and user settings.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.roneythomas.spendwise.data.local.AccountBalanceEntity
import me.roneythomas.spendwise.data.local.SpendWiseDatabase
import me.roneythomas.spendwise.data.local.TransactionEntity
import me.roneythomas.spendwise.data.local.toDomain
import me.roneythomas.spendwise.data.local.toEntity
import kotlin.math.abs

/**
 * Single source of truth mediating between [SpendWiseDatabase] DAOs and the UI ViewModel layer.
 *
 * @property database The backing [SpendWiseDatabase] used for DAO access and atomic transactions.
 */
class SpendWiseRepository(
    private val database: SpendWiseDatabase,
) {
    private val transactionDao = database.transactionDao()
    private val activityEventDao = database.activityEventDao()
    private val accountBalanceDao = database.accountBalanceDao()
    private val recurringBillDao = database.recurringBillDao()
    private val userSettingsDao = database.userSettingsDao()

    /** Reactive stream of all persisted transactions mapped to domain models. */
    val transactions: Flow<List<Transaction>> = transactionDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    /** Reactive stream of the 20 most recent activity events. */
    val activities: Flow<List<ActivityEvent>> = activityEventDao.observeRecent().map { entities ->
        entities.map { it.toDomain() }
    }

    /** Reactive stream of linked account balances ordered by display sort order. */
    val accounts: Flow<List<AccountBalance>> = accountBalanceDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    /** Reactive stream of upcoming recurring bills. */
    val recurringBills: Flow<List<RecurringBill>> = recurringBillDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    /** Reactive stream of the user's persisted profile name and currency preference. */
    val userSettings: Flow<UserSettings> = userSettingsDao.observeSettings().map { entity ->
        entity?.toDomain() ?: UserSettings()
    }

    /** Reads the active display name for activity log attribution, defaulting to `"Jordan"`. */
    private suspend fun currentUserName(): String {
        return userSettingsDao.getSettings()?.userName?.takeIf { it.isNotBlank() } ?: "Jordan"
    }

    /**
     * Atomically inserts a new [transaction], records its [activityEvent], and updates the
     * linked account's balance in a single Room transaction.
     */
    suspend fun addTransaction(
        transaction: Transaction,
        activityEvent: ActivityEvent,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        database.withTransaction {
            transactionDao.upsert(transaction.toEntity(createdAtEpochMillis = timestampMillis))
            activityEventDao.insert(activityEvent.toEntity(createdAtEpochMillis = timestampMillis))
            // Expenses carry negative amounts and income carries positive amounts, so adding applies the exact delta.
            accountBalanceDao.adjustBalanceByName(
                accountName = transaction.account,
                delta = transaction.amount,
            )
        }
    }

    /**
     * Updates an existing transaction's editable fields while preserving its original creation
     * timestamp and reconciling balance deltas on the old and new payment accounts.
     */
    suspend fun updateTransaction(
        transactionId: String,
        merchant: String,
        amount: Double,
        category: String,
        paymentMethod: String,
    ) {
        database.withTransaction {
            val existing = transactionDao.getById(transactionId) ?: return@withTransaction
            val signedAmount = if (category.equals("Income", ignoreCase = true)) {
                amount
            } else {
                -amount
            }
            val updated = existing.copy(
                merchant = merchant,
                amount = signedAmount,
                category = category,
                emoji = categoryEmoji(category),
                account = paymentMethod,
            )
            transactionDao.upsert(updated)

            // Reconcile linked account balances whether the payment method stayed the same or changed.
            if (existing.account == updated.account) {
                val delta = updated.amount - existing.amount
                if (delta != 0.0) {
                    accountBalanceDao.adjustBalanceByName(updated.account, delta)
                }
            } else {
                accountBalanceDao.adjustBalanceByName(existing.account, -existing.amount)
                accountBalanceDao.adjustBalanceByName(updated.account, updated.amount)
            }
        }
    }

    /**
     * Toggles the favorite flag of transaction [transactionId] and returns the new state,
     * or `null` if the transaction does not exist.
     */
    suspend fun toggleFavorite(transactionId: String): Boolean? {
        return database.withTransaction {
            val existing = transactionDao.getById(transactionId) ?: return@withTransaction null
            val newFavorite = !existing.isFavorite
            transactionDao.setFavorite(transactionId, newFavorite)
            newFavorite
        }
    }

    /**
     * Deletes transaction [transactionId], reverses its impact on the linked account balance,
     * and returns the deleted [TransactionEntity] snapshot to support Undo restoration.
     */
    suspend fun deleteTransaction(transactionId: String): TransactionEntity? {
        return database.withTransaction {
            val existing = transactionDao.getById(transactionId) ?: return@withTransaction null
            transactionDao.deleteById(transactionId)
            accountBalanceDao.adjustBalanceByName(existing.account, -existing.amount)
            existing
        }
    }

    /**
     * Restores a previously deleted [TransactionEntity] snapshot (preserving its original
     * timestamp) and reapplies its amount to the linked account balance.
     */
    suspend fun restoreTransaction(entity: TransactionEntity) {
        database.withTransaction {
            transactionDao.upsert(entity)
            accountBalanceDao.adjustBalanceByName(entity.account, entity.amount)
        }
    }

    /**
     * Persists a map of edited account IDs to their new signed balances atomically and logs
     * a summary activity event when one or more balances changed.
     *
     * @return Number of accounts whose balance actually changed.
     */
    suspend fun updateAccountBalances(
        updatedBalances: Map<String, Double>,
        timestampMillis: Long = System.currentTimeMillis(),
    ): Int {
        if (updatedBalances.isEmpty()) return 0
        return database.withTransaction {
            val changedNames = mutableListOf<String>()
            updatedBalances.forEach { (accountId, newBalance) ->
                val existing = accountBalanceDao.getById(accountId) ?: return@forEach
                // Ignore floating-point noise below a fraction of a cent.
                if (abs(existing.balance - newBalance) > 0.0001) {
                    accountBalanceDao.setBalanceById(accountId, newBalance)
                    changedNames.add(existing.name)
                }
            }
            if (changedNames.isNotEmpty()) {
                val userName = currentUserName()
                val description = if (changedNames.size == 1) {
                    "$userName updated balance · ${changedNames.first()}"
                } else {
                    "$userName updated ${changedNames.size} account balances"
                }
                activityEventDao.insert(
                    ActivityEvent(
                        id = "act-$timestampMillis",
                        description = description,
                        timeAgo = "Just now",
                        dotTone = ActivityDotTone.Secondary,
                    ).toEntity(createdAtEpochMillis = timestampMillis),
                )
            }
            changedNames.size
        }
    }

    /**
     * Appends a new user-defined account to `account_balances` and logs an activity event.
     */
    suspend fun addAccount(
        name: String,
        subtitle: String,
        emoji: String,
        initialBalance: Double,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        database.withTransaction {
            val userName = currentUserName()
            val nextSortOrder = accountBalanceDao.getMaxSortOrder() + 1
            accountBalanceDao.upsert(
                AccountBalanceEntity(
                    id = "acc-$timestampMillis",
                    name = name,
                    emoji = emoji,
                    subtitle = subtitle,
                    balance = initialBalance,
                    sortOrder = nextSortOrder,
                ),
            )
            activityEventDao.insert(
                ActivityEvent(
                    id = "act-$timestampMillis",
                    description = "$userName added account · $name",
                    timeAgo = "Just now",
                    dotTone = ActivityDotTone.Primary,
                ).toEntity(createdAtEpochMillis = timestampMillis),
            )
        }
    }

    /**
     * Persists the user's updated display [userName] and ISO [currencyCode] and records an
     * activity event if either setting changed.
     */
    suspend fun updateUserSettings(
        userName: String,
        currencyCode: String,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        val sanitizedName = userName.trim().ifBlank { "Jordan" }
        val normalizedCurrency = SupportedCurrency.fromCode(currencyCode)
        database.withTransaction {
            val existing = userSettingsDao.getSettings()?.toDomain() ?: UserSettings()
            userSettingsDao.upsert(
                UserSettings(
                    userName = sanitizedName,
                    currencyCode = normalizedCurrency.code,
                ).toEntity(),
            )
            if (existing.userName != sanitizedName || existing.currencyCode != normalizedCurrency.code) {
                activityEventDao.insert(
                    ActivityEvent(
                        id = "act-$timestampMillis",
                        description = "$sanitizedName updated profile settings (${normalizedCurrency.code})",
                        timeAgo = "Just now",
                        dotTone = ActivityDotTone.Tertiary,
                    ).toEntity(createdAtEpochMillis = timestampMillis),
                )
            }
        }
    }
}
