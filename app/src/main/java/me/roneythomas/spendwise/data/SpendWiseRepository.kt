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

class SpendWiseRepository(
    private val database: SpendWiseDatabase,
) {
    private val transactionDao = database.transactionDao()
    private val activityEventDao = database.activityEventDao()
    private val accountBalanceDao = database.accountBalanceDao()
    private val recurringBillDao = database.recurringBillDao()
    private val userSettingsDao = database.userSettingsDao()

    val transactions: Flow<List<Transaction>> = transactionDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val activities: Flow<List<ActivityEvent>> = activityEventDao.observeRecent().map { entities ->
        entities.map { it.toDomain() }
    }

    val accounts: Flow<List<AccountBalance>> = accountBalanceDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val recurringBills: Flow<List<RecurringBill>> = recurringBillDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    val userSettings: Flow<UserSettings> = userSettingsDao.observeSettings().map { entity ->
        entity?.toDomain() ?: UserSettings()
    }

    private suspend fun currentUserName(): String {
        return userSettingsDao.getSettings()?.userName?.takeIf { it.isNotBlank() } ?: "Jordan"
    }

    suspend fun addTransaction(
        transaction: Transaction,
        activityEvent: ActivityEvent,
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        database.withTransaction {
            transactionDao.upsert(transaction.toEntity(createdAtEpochMillis = timestampMillis))
            activityEventDao.insert(activityEvent.toEntity(createdAtEpochMillis = timestampMillis))
            accountBalanceDao.adjustBalanceByName(
                accountName = transaction.account,
                delta = transaction.amount,
            )
        }
    }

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

    suspend fun toggleFavorite(transactionId: String): Boolean? {
        return database.withTransaction {
            val existing = transactionDao.getById(transactionId) ?: return@withTransaction null
            val newFavorite = !existing.isFavorite
            transactionDao.setFavorite(transactionId, newFavorite)
            newFavorite
        }
    }

    suspend fun deleteTransaction(transactionId: String): TransactionEntity? {
        return database.withTransaction {
            val existing = transactionDao.getById(transactionId) ?: return@withTransaction null
            transactionDao.deleteById(transactionId)
            accountBalanceDao.adjustBalanceByName(existing.account, -existing.amount)
            existing
        }
    }

    suspend fun restoreTransaction(entity: TransactionEntity) {
        database.withTransaction {
            transactionDao.upsert(entity)
            accountBalanceDao.adjustBalanceByName(entity.account, entity.amount)
        }
    }

    suspend fun updateAccountBalances(
        updatedBalances: Map<String, Double>,
        timestampMillis: Long = System.currentTimeMillis(),
    ): Int {
        if (updatedBalances.isEmpty()) return 0
        return database.withTransaction {
            val changedNames = mutableListOf<String>()
            updatedBalances.forEach { (accountId, newBalance) ->
                val existing = accountBalanceDao.getById(accountId) ?: return@forEach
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
