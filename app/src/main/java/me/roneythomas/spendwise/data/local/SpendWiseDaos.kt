/*
 * Module: SpendWiseDaos.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Declares Room Data Access Objects (DAOs) for reactive Flow observation and suspend CRUD
 *     operations across transactions, recent activities, account balances, recurring bills,
 *     and user profile/currency settings.
 *
 * External Sources / References:
 *     - AndroidX Room DAOs: https://developer.android.com/training/data-storage/room/accessing-data
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Created initial DAOs for Room persistence; added account
 *                                  balance update queries and UserSettingsDao for DB v2.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Room DAO providing reactive queries and write operations for the `transactions` table.
 */
@Dao
interface TransactionDao {
    /** Observes all stored transactions ordered from newest to oldest. */
    @Query("SELECT * FROM transactions ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    /** Fetches a single transaction by its primary key [id], or `null` if not found. */
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    /** Inserts or replaces a single transaction row. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    /** Inserts or replaces multiple transaction rows in one batch. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TransactionEntity>)

    /** Updates the favorite bookmark flag for transaction [id]. */
    @Query("UPDATE transactions SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    /** Deletes the transaction matching [id]. */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}

/**
 * Room DAO for logging and observing recent user activity events in the `activities` table.
 */
@Dao
interface ActivityEventDao {
    /** Observes the 20 most recent activity events ordered newest first. */
    @Query("SELECT * FROM activities ORDER BY createdAtEpochMillis DESC LIMIT 20")
    fun observeRecent(): Flow<List<ActivityEventEntity>>

    /** Inserts or replaces an activity event record. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ActivityEventEntity)
}

/**
 * Room DAO managing persisted account balances in the `account_balances` table.
 */
@Dao
interface AccountBalanceDao {
    /** Observes all accounts ordered by their configured display [AccountBalanceEntity.sortOrder]. */
    @Query("SELECT * FROM account_balances ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<AccountBalanceEntity>>

    /** Retrieves a single account by primary key [id], or `null` if missing. */
    @Query("SELECT * FROM account_balances WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountBalanceEntity?

    /** Directly sets the signed [balance] for account [id]. */
    @Query("UPDATE account_balances SET balance = :balance WHERE id = :id")
    suspend fun setBalanceById(id: String, balance: Double)

    /** Atomically increments or decrements an account's balance by [delta] matching [accountName]. */
    @Query("UPDATE account_balances SET balance = balance + :delta WHERE name = :accountName")
    suspend fun adjustBalanceByName(accountName: String, delta: Double)

    /** Returns the highest current sort order (or `-1` if no accounts exist) for appending new accounts. */
    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM account_balances")
    suspend fun getMaxSortOrder(): Int

    /** Inserts or replaces an account balance record. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountBalanceEntity)
}

/**
 * Room DAO providing read access to upcoming recurring bills in the `recurring_bills` table.
 */
@Dao
interface RecurringBillDao {
    /** Observes all recurring bills ordered by [RecurringBillEntity.sortOrder]. */
    @Query("SELECT * FROM recurring_bills ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<RecurringBillEntity>>
}

/**
 * Room DAO storing the singleton user profile name and currency preference in `user_settings`.
 */
@Dao
interface UserSettingsDao {
    /** Observes the default user settings row, emitting `null` if not yet seeded. */
    @Query("SELECT * FROM user_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    /** Fetches the current default user settings synchronously inside a coroutine. */
    @Query("SELECT * FROM user_settings WHERE id = 'default' LIMIT 1")
    suspend fun getSettings(): UserSettingsEntity?

    /** Inserts or replaces the default user settings row. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserSettingsEntity)
}
