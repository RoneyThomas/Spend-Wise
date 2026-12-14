/*
 * Module: SpendWiseDatabaseTest.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Instrumented Android tests exercising SpendWiseDatabase and SpendWiseRepository against
 *     an in-memory Room database to verify initial seeding, atomic transaction CRUD, Undo
 *     restoration, account balance updates, account creation, and user settings persistence.
 *
 * External Sources / References:
 *     - Testing AndroidX Room Databases: https://developer.android.com/training/data-storage/room/testing-db
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Added instrumented Room persistence tests for all tables.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.SpendWiseRepository
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented Room persistence test suite verifying end-to-end SQLite storage semantics.
 */
@RunWith(AndroidJUnit4::class)
class SpendWiseDatabaseTest {

    private lateinit var database: SpendWiseDatabase
    private lateinit var repository: SpendWiseRepository

    /** Creates a fresh in-memory [SpendWiseDatabase] seeded with initial sample data before each test. */
    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            SpendWiseDatabase::class.java,
        )
            .addCallback(SpendWiseDatabase.InitialSeedCallback)
            .build()
        repository = SpendWiseRepository(database)
    }

    /** Closes the in-memory database after each test case to release SQLite resources. */
    @After
    fun tearDown() {
        database.close()
    }

    /** Verifies first-launch seeding populates all initial tables with expected record counts. */
    @Test
    fun initialSeedPopulatesAllTables() = runBlocking {
        val transactions = repository.transactions.first()
        val activities = repository.activities.first()
        val accounts = repository.accounts.first()
        val bills = repository.recurringBills.first()

        assertEquals(SpendWiseSampleData.initialTransactions.size, transactions.size)
        assertEquals(SpendWiseSampleData.recentActivities.size, activities.size)
        assertEquals(SpendWiseSampleData.accountBalances.size, accounts.size)
        assertEquals(SpendWiseSampleData.recurringBills.size, bills.size)
    }

    /** Verifies add, favorite toggle, edit with account transfer, delete, and Undo restore persist atomically. */
    @Test
    fun addEditFavoriteDeleteAndRestorePersistAtomically() = runBlocking {
        val initialCreditCardBalance = repository.accounts.first()
            .first { it.name == "Credit Card" }.balance

        val newTx = Transaction(
            id = "tx-test-1",
            merchant = "Blue Bottle Coffee",
            emoji = "\u2615",
            category = "Dining Out",
            amount = -12.50,
            dateLabel = "Dec 13, 2026",
            shortDateLabel = "Dec 13",
            dayGroupLabel = "Sun · Dec 13",
            timeLabel = "Just now",
            account = "Credit Card",
        )
        val newActivity = ActivityEvent(
            id = "act-test-1",
            description = "Jordan logged expense · Blue Bottle Coffee",
            timeAgo = "Just now",
            dotTone = ActivityDotTone.Primary,
        )

        repository.addTransaction(newTx, newActivity, timestampMillis = System.currentTimeMillis() + 10_000L)

        // Verify transaction, activity, and balance update persisted
        val afterAdd = repository.transactions.first()
        assertEquals("tx-test-1", afterAdd.first().id)
        val afterAddCardBalance = repository.accounts.first()
            .first { it.name == "Credit Card" }.balance
        assertEquals(initialCreditCardBalance - 12.50, afterAddCardBalance, 0.001)

        // Toggle favorite
        val favState = repository.toggleFavorite("tx-test-1")
        assertEquals(true, favState)
        assertTrue(repository.transactions.first().first { it.id == "tx-test-1" }.isFavorite)

        // Update transaction amount and switch account to Checking
        val initialCheckingBalance = repository.accounts.first()
            .first { it.name == "Checking" }.balance
        repository.updateTransaction(
            transactionId = "tx-test-1",
            merchant = "Blue Bottle Roasters",
            amount = 20.00,
            category = "Dining Out",
            paymentMethod = "Checking",
        )
        val updatedTx = repository.transactions.first().first { it.id == "tx-test-1" }
        assertEquals("Blue Bottle Roasters", updatedTx.merchant)
        assertEquals(-20.00, updatedTx.amount, 0.001)
        assertEquals("Checking", updatedTx.account)
        assertEquals(
            initialCreditCardBalance,
            repository.accounts.first().first { it.name == "Credit Card" }.balance,
            0.001,
        )
        assertEquals(
            initialCheckingBalance - 20.00,
            repository.accounts.first().first { it.name == "Checking" }.balance,
            0.001,
        )

        // Delete and verify undo restore
        val snapshot = repository.deleteTransaction("tx-test-1")
        assertNotNull(snapshot)
        assertFalse(repository.transactions.first().any { it.id == "tx-test-1" })
        assertEquals(
            initialCheckingBalance,
            repository.accounts.first().first { it.name == "Checking" }.balance,
            0.001,
        )

        repository.restoreTransaction(snapshot!!)
        assertTrue(repository.transactions.first().any { it.id == "tx-test-1" })
        assertEquals(
            initialCheckingBalance - 20.00,
            repository.accounts.first().first { it.name == "Checking" }.balance,
            0.001,
        )
    }

    /** Verifies direct balance updates and adding new accounts persist across Room queries. */
    @Test
    fun updateAccountBalancesAndAddAccountPersist() = runBlocking {
        val changedCount = repository.updateAccountBalances(
            mapOf(
                "acc-1" to 5000.00,
                "acc-2" to -250.75,
            ),
            timestampMillis = System.currentTimeMillis() + 20_000L,
        )
        assertEquals(2, changedCount)

        val updatedAccounts = repository.accounts.first()
        assertEquals(5000.00, updatedAccounts.first { it.id == "acc-1" }.balance, 0.001)
        assertEquals(-250.75, updatedAccounts.first { it.id == "acc-2" }.balance, 0.001)

        repository.addAccount(
            name = "High-Yield Savings",
            subtitle = "Ally Bank · •••• 3410",
            emoji = "\uD83C\uDFE6",
            initialBalance = 8500.00,
            timestampMillis = System.currentTimeMillis() + 30_000L,
        )
        val afterAdd = repository.accounts.first()
        assertEquals(SpendWiseSampleData.accountBalances.size + 1, afterAdd.size)
        val added = afterAdd.first { it.name == "High-Yield Savings" }
        assertEquals(8500.00, added.balance, 0.001)
    }

    /** Verifies updating display name and currency code persists in `user_settings`. */
    @Test
    fun updateUserSettingsPersistsNameAndCurrency() = runBlocking {
        val initialSettings = repository.userSettings.first()
        assertEquals("Jordan", initialSettings.userName)
        assertEquals("USD", initialSettings.currencyCode)

        repository.updateUserSettings(
            userName = "Roney",
            currencyCode = "EUR",
            timestampMillis = System.currentTimeMillis() + 40_000L,
        )

        val updated = repository.userSettings.first()
        assertEquals("Roney", updated.userName)
        assertEquals("EUR", updated.currencyCode)
    }
}
