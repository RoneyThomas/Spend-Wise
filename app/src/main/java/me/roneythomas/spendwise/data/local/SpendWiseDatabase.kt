/*
 * Module: SpendWiseDatabase.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Defines the singleton Room SQLite database (spendwise.db, version 2) for SpendWise,
 *     including first-launch sample data seeding and the non-destructive v1-to-v2 schema
 *     migration adding the user_settings table.
 *
 * External Sources / References:
 *     - AndroidX Room Database & Migrations: https://developer.android.com/training/data-storage/room/migrating-db-versions
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Created SpendWiseDatabase v1 with initial seed callback, then
 *                                  upgraded to v2 with UserSettingsEntity and MIGRATION_1_2.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.SupportedCurrency

/**
 * Primary Room [RoomDatabase] instance persisting all SpendWise financial records and preferences.
 */
@Database(
    entities = [
        TransactionEntity::class,
        ActivityEventEntity::class,
        AccountBalanceEntity::class,
        RecurringBillEntity::class,
        UserSettingsEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class SpendWiseDatabase : RoomDatabase() {
    /** Returns the [TransactionDao] for transaction queries and mutations. */
    abstract fun transactionDao(): TransactionDao

    /** Returns the [ActivityEventDao] for recent activity log operations. */
    abstract fun activityEventDao(): ActivityEventDao

    /** Returns the [AccountBalanceDao] for linked account balance operations. */
    abstract fun accountBalanceDao(): AccountBalanceDao

    /** Returns the [RecurringBillDao] for scheduled recurring bill queries. */
    abstract fun recurringBillDao(): RecurringBillDao

    /** Returns the [UserSettingsDao] for display name and currency preference storage. */
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        private const val DATABASE_NAME = "spendwise.db"

        @Volatile
        private var instance: SpendWiseDatabase? = null

        /**
         * Schema migration from database version 1 to version 2 that introduces the `user_settings`
         * table and seeds default user preferences without affecting existing user data.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_settings` (
                        `id` TEXT NOT NULL,
                        `userName` TEXT NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent(),
                )
                // Seed default profile name and USD currency if no row exists yet.
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `user_settings` (`id`, `userName`, `currencyCode`)
                    VALUES ('default', 'Jordan', 'USD')
                    """.trimIndent(),
                )
            }
        }

        /**
         * Returns the thread-safe process-wide singleton [SpendWiseDatabase] instance.
         *
         * @param context Any Android [Context]; application context is extracted internally.
         */
        fun getInstance(context: Context): SpendWiseDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        /**
         * Constructs the [SpendWiseDatabase] configured with explicit migrations and first-launch seeding.
         */
        private fun buildDatabase(appContext: Context): SpendWiseDatabase {
            return Room.databaseBuilder(
                appContext,
                SpendWiseDatabase::class.java,
                DATABASE_NAME,
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(InitialSeedCallback)
                .build()
        }

        /**
         * Room callback invoked strictly once when the SQLite database file is first created.
         */
        internal val InitialSeedCallback = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedInitialData(db)
            }
        }

        /**
         * Populates starter transactions, activities, accounts, recurring bills, and default
         * user settings inside a single SQLite transaction before the first query executes.
         *
         * @param db Newly created [SupportSQLiteDatabase] handle.
         */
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

                // Seed default user profile & currency settings
                val settingsValues = ContentValues().apply {
                    put("id", UserSettingsEntity.DEFAULT_ID)
                    put("userName", "Jordan")
                    put("currencyCode", SupportedCurrency.USD.code)
                }
                db.insert("user_settings", SQLiteDatabase.CONFLICT_REPLACE, settingsValues)

                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }
    }
}
