package me.roneythomas.spendwise.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.roneythomas.spendwise.data.local.SpendWiseDatabase
import me.roneythomas.spendwise.data.local.TransactionEntity
import me.roneythomas.spendwise.data.local.toDomain
import me.roneythomas.spendwise.data.local.toEntity

class SpendWiseRepository(
    private val database: SpendWiseDatabase,
) {
    private val transactionDao = database.transactionDao()
    private val activityEventDao = database.activityEventDao()
    private val accountBalanceDao = database.accountBalanceDao()
    private val recurringBillDao = database.recurringBillDao()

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
}
