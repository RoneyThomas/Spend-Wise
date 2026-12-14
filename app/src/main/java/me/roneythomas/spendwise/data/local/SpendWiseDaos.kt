package me.roneythomas.spendwise.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<TransactionEntity>)

    @Query("UPDATE transactions SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: String, isFavorite: Boolean)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ActivityEventDao {
    @Query("SELECT * FROM activities ORDER BY createdAtEpochMillis DESC LIMIT 20")
    fun observeRecent(): Flow<List<ActivityEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ActivityEventEntity)
}

@Dao
interface AccountBalanceDao {
    @Query("SELECT * FROM account_balances ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<AccountBalanceEntity>>

    @Query("SELECT * FROM account_balances WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountBalanceEntity?

    @Query("UPDATE account_balances SET balance = :balance WHERE id = :id")
    suspend fun setBalanceById(id: String, balance: Double)

    @Query("UPDATE account_balances SET balance = balance + :delta WHERE name = :accountName")
    suspend fun adjustBalanceByName(accountName: String, delta: Double)

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM account_balances")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountBalanceEntity)
}

@Dao
interface RecurringBillDao {
    @Query("SELECT * FROM recurring_bills ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<RecurringBillEntity>>
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 'default' LIMIT 1")
    suspend fun getSettings(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserSettingsEntity)
}
