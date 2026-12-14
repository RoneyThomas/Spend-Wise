/*
 * Module: SpendWiseEntityMappingTest.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Local JVM unit tests verifying Room entity-to-domain round-trip mappings, invalid enum
 *     fallbacks, and multi-currency formatting helpers.
 *
 * External Sources / References:
 *     - JUnit 4 Testing Framework: https://junit.org/junit4/
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Added entity mapping and currency formatting unit tests.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data.local

import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.SupportedCurrency
import me.roneythomas.spendwise.data.UserSettings
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.data.formatSignedCurrency
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests validating deterministic conversions between Room entity classes and UI domain models.
 */
class SpendWiseEntityMappingTest {

    /** Verifies all fields of a Transaction survive entity conversion without data loss. */
    @Test
    fun transactionRoundTripMappingPreservesAllFields() {
        val original = SpendWiseSampleData.initialTransactions.first().copy(isFavorite = true)
        val entity = original.toEntity(createdAtEpochMillis = 1_700_000_000_000L)
        val roundTripped = entity.toDomain()

        assertEquals(original, roundTripped)
        assertEquals(1_700_000_000_000L, entity.createdAtEpochMillis)
    }

    /** Verifies [ActivityEvent] preserves its [ActivityDotTone] enum across entity mapping. */
    @Test
    fun activityEventRoundTripMappingPreservesTone() {
        val original = ActivityEvent(
            id = "act-42",
            description = "Jordan logged expense · Target",
            timeAgo = "Just now",
            dotTone = ActivityDotTone.Tertiary,
        )
        val entity = original.toEntity(createdAtEpochMillis = 1_700_000_000_000L)
        assertEquals(original, entity.toDomain())
    }

    /** Verifies unknown persisted tone strings safely default to [ActivityDotTone.Primary]. */
    @Test
    fun invalidActivityToneFallsBackToPrimary() {
        val entity = ActivityEventEntity(
            id = "act-unknown",
            description = "Unknown tone",
            timeAgo = "Now",
            dotTone = "NonExistentTone",
            createdAtEpochMillis = 0L,
        )
        assertEquals(ActivityDotTone.Primary, entity.toDomain().dotTone)
    }

    /** Verifies [UserSettings] mapping and symbol/precision formatting across supported currencies. */
    @Test
    fun userSettingsRoundTripAndCurrencyFormattingWork() {
        val settings = UserSettings(userName = "Alex", currencyCode = SupportedCurrency.EUR.code)
        assertEquals(settings, settings.toEntity().toDomain())

        assertEquals("€1,250.50", formatCurrency(1250.50, SupportedCurrency.EUR))
        assertEquals("-£42.00", formatSignedCurrency(-42.00, currency = SupportedCurrency.GBP))
        assertEquals("¥1,250", formatCurrency(1250.0, SupportedCurrency.JPY))
        assertEquals(SupportedCurrency.USD, SupportedCurrency.fromCode("UNKNOWN"))
    }
}
