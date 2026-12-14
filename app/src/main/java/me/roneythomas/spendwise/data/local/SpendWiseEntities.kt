package me.roneythomas.spendwise.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.RecurringBill
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.UserSettings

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

@Entity(tableName = "activities")
data class ActivityEventEntity(
    @PrimaryKey
    val id: String,
    val description: String,
    val timeAgo: String,
    val dotTone: String,
    val createdAtEpochMillis: Long,
)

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

fun ActivityEventEntity.toDomain(): ActivityEvent = ActivityEvent(
    id = id,
    description = description,
    timeAgo = timeAgo,
    dotTone = runCatching { ActivityDotTone.valueOf(dotTone) }.getOrDefault(ActivityDotTone.Primary),
)

fun ActivityEvent.toEntity(createdAtEpochMillis: Long): ActivityEventEntity = ActivityEventEntity(
    id = id,
    description = description,
    timeAgo = timeAgo,
    dotTone = dotTone.name,
    createdAtEpochMillis = createdAtEpochMillis,
)

fun AccountBalanceEntity.toDomain(): AccountBalance = AccountBalance(
    id = id,
    name = name,
    emoji = emoji,
    subtitle = subtitle,
    balance = balance,
)

fun RecurringBillEntity.toDomain(): RecurringBill = RecurringBill(
    id = id,
    name = name,
    emoji = emoji,
    subtitle = subtitle,
    amount = amount,
    frequency = frequency,
)

fun UserSettingsEntity.toDomain(): UserSettings = UserSettings(
    userName = userName,
    currencyCode = currencyCode,
)

fun UserSettings.toEntity(): UserSettingsEntity = UserSettingsEntity(
    id = UserSettingsEntity.DEFAULT_ID,
    userName = userName,
    currencyCode = currencyCode,
)
