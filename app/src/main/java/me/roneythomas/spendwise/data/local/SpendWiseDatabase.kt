package me.roneythomas.spendwise.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import me.roneythomas.spendwise.data.SpendWiseSampleData

@Database(
    entities = [
        TransactionEntity::class,
        ActivityEventEntity::class,
        AccountBalanceEntity::class,
        RecurringBillEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class SpendWiseDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun activityEventDao(): ActivityEventDao
    abstract fun accountBalanceDao(): AccountBalanceDao
    abstract fun recurringBillDao(): RecurringBillDao

    companion object {
        private const val DATABASE_NAME = "spendwise.db"

        @Volatile
        private var instance: SpendWiseDatabase? = null

        fun getInstance(context: Context): SpendWiseDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appContext: Context): SpendWiseDatabase {
            return Room.databaseBuilder(
                appContext,
                SpendWiseDatabase::class.java,
                DATABASE_NAME,
            )
                .addCallback(InitialSeedCallback)
                .build()
        }

        internal val InitialSeedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedInitialData(db)
            }
        }

        internal fun seedInitialData(db: SupportSQLiteDatabase) {
            val baseTime = System.currentTimeMillis()
            db.beginTransaction()
            try {
                // Seed initial transactions in display order (newest first)
                val initialTxs = SpendWiseSampleData.initialTransactions
                initialTxs.forEachIndexed { index, tx ->
                    val createdAt = baseTime - index * 60_000L
                    val values = ContentValues().apply {
                        put("id", tx.id)
                        put("merchant", tx.merchant)
                        put("emoji", tx.emoji)
                        put("category", tx.category)
                        put("amount", tx.amount)
                        put("dateLabel", tx.dateLabel)
                        put("shortDateLabel", tx.shortDateLabel)
                        put("dayGroupLabel", tx.dayGroupLabel)
                        put("timeLabel", tx.timeLabel)
                        put("account", tx.account)
                        put("status", tx.status)
                        put("splitInfo", tx.splitInfo)
                        put("reference", tx.reference)
                        put("receiptLabel", tx.receiptLabel)
                        put("notes", tx.notes)
                        put("isFavorite", if (tx.isFavorite) 1 else 0)
                        put("createdAtEpochMillis", createdAt)
                    }
                    db.insert("transactions", SQLiteDatabase.CONFLICT_REPLACE, values)
                }

                // Seed recent activities
                SpendWiseSampleData.recentActivities.forEachIndexed { index, activity ->
                    val createdAt = baseTime - index * 60_000L
                    val values = ContentValues().apply {
                        put("id", activity.id)
                        put("description", activity.description)
                        put("timeAgo", activity.timeAgo)
                        put("dotTone", activity.dotTone.name)
                        put("createdAtEpochMillis", createdAt)
                    }
                    db.insert("activities", SQLiteDatabase.CONFLICT_REPLACE, values)
                }

                // Seed account balances
                SpendWiseSampleData.accountBalances.forEachIndexed { index, account ->
                    val values = ContentValues().apply {
                        put("id", account.id)
                        put("name", account.name)
                        put("emoji", account.emoji)
                        put("subtitle", account.subtitle)
                        put("balance", account.balance)
                        put("sortOrder", index)
                    }
                    db.insert("account_balances", SQLiteDatabase.CONFLICT_REPLACE, values)
                }

                // Seed recurring bills
                SpendWiseSampleData.recurringBills.forEachIndexed { index, bill ->
                    val values = ContentValues().apply {
                        put("id", bill.id)
                        put("name", bill.name)
                        put("emoji", bill.emoji)
                        put("subtitle", bill.subtitle)
                        put("amount", bill.amount)
                        put("frequency", bill.frequency)
                        put("sortOrder", index)
                    }
                    db.insert("recurring_bills", SQLiteDatabase.CONFLICT_REPLACE, values)
                }

                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}
