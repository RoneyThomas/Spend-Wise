/*
 * Module: SpendWiseEntities.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Defines Room @Entity table schemas for transactions, recent activities, account balances,
 *     recurring bills, and user profile/currency settings, along with bidirectional mapper
 *     functions between Room entities and UI domain models.
 *
 * External Sources / References:
 *     - AndroidX Room Entities: https://developer.android.com/training/data-storage/room/defining-data
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Added Room entities and mappers for v1 and v2 schemas.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.RecurringBill
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.UserSettings

/**
 * Room entity representing a persisted income or expense row in the `transactions` table.
 * Stores [createdAtEpochMillis] to preserve deterministic newest-first ordering across restarts.
 */
@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey
    val id: String,
    val merchant: String,
    val emoji: String,
    val category: String,
    val amount: Double,
    val dateLabel: String,
    val shortDateLabel: String,
    val dayGroupLabel: String,
    val timeLabel: String,
    val account: String,
    val status: String,
    val splitInfo: String,
    val reference: String,
    val receiptLabel: String,
    val notes: String,
    val isFavorite: Boolean,
    val createdAtEpochMillis: Long,
)

/**
 * Room entity representing an audit/activity feed entry in the `activities` table.
 */
@Entity(tableName = "activities")
data class ActivityEventEntity(
    @PrimaryKey
    val id: String,
    val description: String,
    val timeAgo: String,
    val dotTone: String,
    val createdAtEpochMillis: Long,
)

/**
 * Room entity storing a linked financial account and its signed balance in `account_balances`.
 */
@Entity(tableName = "account_balances")
data class AccountBalanceEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val emoji: String,
    val subtitle: String,
    val balance: Double,
    val sortOrder: Int,
)

/**
 * Room entity storing a scheduled upcoming bill in the `recurring_bills` table.
 */
@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val emoji: String,
    val subtitle: String,
    val amount: Double,
    val frequency: String,
    val sortOrder: Int,
)

/**
 * Singleton Room entity storing the user's display name and ISO currency code in `user_settings`.
 */
@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: String = DEFAULT_ID,
    val userName: String,
    val currencyCode: String,
) {
    companion object {
        const val DEFAULT_ID = "default"
    }
}

/** Converts this [TransactionEntity] row into a UI-layer [Transaction] domain model. */
fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    merchant = merchant,
    emoji = emoji,
    category = category,
    amount = amount,
    dateLabel = dateLabel,
    shortDateLabel = shortDateLabel,
    dayGroupLabel = dayGroupLabel,
    timeLabel = timeLabel,
    account = account,
    status = status,
    splitInfo = splitInfo,
    reference = reference,
    receiptLabel = receiptLabel,
    notes = notes,
    isFavorite = isFavorite,
)

/** Converts this [Transaction] domain model into a persistable [TransactionEntity]. */
fun Transaction.toEntity(createdAtEpochMillis: Long): TransactionEntity = TransactionEntity(
    id = id,
    merchant = merchant,
    emoji = emoji,
    category = category,
    amount = amount,
    dateLabel = dateLabel,
    shortDateLabel = shortDateLabel,
    dayGroupLabel = dayGroupLabel,
    timeLabel = timeLabel,
    account = account,
    status = status,
    splitInfo = splitInfo,
    reference = reference,
    receiptLabel = receiptLabel,
    notes = notes,
    isFavorite = isFavorite,
    createdAtEpochMillis = createdAtEpochMillis,
)

/**
 * Converts this [ActivityEventEntity] row into an [ActivityEvent] domain model,
 * safely falling back to [ActivityDotTone.Primary] if an unrecognized tone string is stored.
 */
fun ActivityEventEntity.toDomain(): ActivityEvent = ActivityEvent(
    id = id,
    description = description,
    timeAgo = timeAgo,
    dotTone = runCatching { ActivityDotTone.valueOf(dotTone) }.getOrDefault(ActivityDotTone.Primary),
)

/** Converts this [ActivityEvent] domain model into a persistable [ActivityEventEntity]. */
fun ActivityEvent.toEntity(createdAtEpochMillis: Long): ActivityEventEntity = ActivityEventEntity(
    id = id,
    description = description,
    timeAgo = timeAgo,
    dotTone = dotTone.name,
    createdAtEpochMillis = createdAtEpochMillis,
)

/** Converts this [AccountBalanceEntity] row into an [AccountBalance] domain model. */
fun AccountBalanceEntity.toDomain(): AccountBalance = AccountBalance(
    id = id,
    name = name,
    emoji = emoji,
    subtitle = subtitle,
    balance = balance,
)

/** Converts this [RecurringBillEntity] row into a [RecurringBill] domain model. */
fun RecurringBillEntity.toDomain(): RecurringBill = RecurringBill(
    id = id,
    name = name,
    emoji = emoji,
    subtitle = subtitle,
    amount = amount,
    frequency = frequency,
)

/** Converts this [UserSettingsEntity] row into a [UserSettings] domain model. */
fun UserSettingsEntity.toDomain(): UserSettings = UserSettings(
    userName = userName,
    currencyCode = currencyCode,
)

/** Converts this [UserSettings] domain model into the singleton [UserSettingsEntity]. */
fun UserSettings.toEntity(): UserSettingsEntity = UserSettingsEntity(
    id = UserSettingsEntity.DEFAULT_ID,
    userName = userName,
    currencyCode = currencyCode,
)
