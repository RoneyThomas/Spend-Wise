package me.roneythomas.spendwise.data.local

import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.SpendWiseSampleData
import org.junit.Assert.assertEquals
import org.junit.Test

class SpendWiseEntityMappingTest {

    @Test
    fun transactionRoundTripMappingPreservesAllFields() {
        val original = SpendWiseSampleData.initialTransactions.first().copy(isFavorite = true)
        val entity = original.toEntity(createdAtEpochMillis = 1_700_000_000_000L)
        val roundTripped = entity.toDomain()

        assertEquals(original, roundTripped)
        assertEquals(1_700_000_000_000L, entity.createdAtEpochMillis)
    }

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
}
