/*
 * Module: SpendWiseModels.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Defines SpendWise domain data models, navigation route hierarchy, supported currencies,
 *     currency formatting utilities, category emoji mapping, and initial seed sample datasets.
 *
 * External Sources / References:
 *     - Java DecimalFormat API: https://developer.android.com/reference/java/text/DecimalFormat
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial domain models, routes, formatters, and sample data.
 *     - 2026-12-13 (Roney Thomas): Added ManageAccounts, ProfileSettings, SupportedCurrency, and UserSettings.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** Top-level bottom navigation tabs displayed on primary SpendWise screens. */
enum class SpendWiseTab(val label: String) {
    Feed("Feed"),
    Summary("Summary"),
    Timeline("Timeline"),
}

/** Closed set of navigation destinations managed by SpendWiseApp's in-memory back stack. */
sealed interface SpendWiseRoute {
    data object Feed : SpendWiseRoute
    data object Summary : SpendWiseRoute
    data object Timeline : SpendWiseRoute
    data object AddExpense : SpendWiseRoute
    data class TransactionDetail(val transactionId: String) : SpendWiseRoute
    data class EditTransaction(val transactionId: String) : SpendWiseRoute
    data class ManageAccounts(val initialAccountId: String? = null) : SpendWiseRoute
    data object ProfileSettings : SpendWiseRoute
    data object NoTransactions : SpendWiseRoute
}

/** Quick date range presets offered in the Timeline calendar filter. */
enum class DateRangePreset(val label: String, val startDay: Int, val endDay: Int) {
    ThisWeek("This week", 6, 12),
    Last7Days("Last 7 days", 1, 7),
    MonthToDate("Month to date", 1, 6),
    CustomRange("Custom range", 3, 9),
}

/**
 * Domain model representing a single expense (negative [amount]) or income (positive [amount]).
 */
data class Transaction(
    val id: String,
    val merchant: String,
    val emoji: String,
    val category: String,
    val amount: Double, // negative for expense, positive for income
    val dateLabel: String,
    val shortDateLabel: String,
    val dayGroupLabel: String,
    val timeLabel: String,
    val account: String,
    val status: String = "Cleared",
    val splitInfo: String = "None",
    val reference: String = "POS-98421",
    val receiptLabel: String = "Attached (JPEG)",
    val notes: String = "",
    val isFavorite: Boolean = false,
) {
    val isIncome: Boolean get() = amount > 0
}

/** Domain model representing a linked financial account and its current signed [balance]. */
data class AccountBalance(
    val id: String,
    val name: String,
    val emoji: String,
    val subtitle: String,
    val balance: Double,
)

/** Domain model representing an upcoming scheduled recurring payment or subscription. */
data class RecurringBill(
    val id: String,
    val name: String,
    val emoji: String,
    val subtitle: String,
    val amount: Double,
    val frequency: String = "Monthly",
)

/** Domain model representing a chronological entry in the Summary screen's activity timeline. */
data class ActivityEvent(
    val id: String,
    val description: String,
    val timeAgo: String,
    val dotTone: ActivityDotTone,
)

/** Material 3 color tone assigned to an [ActivityEvent] timeline indicator dot. */
enum class ActivityDotTone {
    Primary,
    Secondary,
    Tertiary,
}

/** Aggregated monthly expense category breakdown rendered in the Summary cash flow chart. */
data class CashFlowBar(
    val label: String,
    val amount: Double,
    val isSuccessValue: Boolean = false,
    val checkingFraction: Float = 0f,
    val creditCardFraction: Float = 0f,
    val savingsFraction: Float = 0f,
)

/**
 * Currencies selectable in Profile & Settings, encapsulating ISO code, display symbol,
 * human-readable name, and decimal precision.
 */
enum class SupportedCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val fractionDigits: Int = 2,
) {
    USD("USD", "$", "US Dollar", 2),
    EUR("EUR", "€", "Euro", 2),
    GBP("GBP", "£", "British Pound", 2),
    CAD("CAD", "CA$", "Canadian Dollar", 2),
    AUD("AUD", "A$", "Australian Dollar", 2),
    INR("INR", "₹", "Indian Rupee", 2),
    JPY("JPY", "¥", "Japanese Yen", 0),
    ;

    companion object {
        /** Resolves a [SupportedCurrency] by ISO [code], defaulting to [USD] if unrecognized. */
        fun fromCode(code: String?): SupportedCurrency {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
        }
    }
}

/** Domain model for persisted user display name and selected currency code. */
data class UserSettings(
    val userName: String = "Jordan",
    val currencyCode: String = SupportedCurrency.USD.code,
) {
    /** Resolved [SupportedCurrency] corresponding to [currencyCode]. */
    val currency: SupportedCurrency
        get() = SupportedCurrency.fromCode(currencyCode)
}

/**
 * Formats the absolute magnitude of [amount] using [currency]'s symbol and decimal precision.
 */
fun formatCurrency(
    amount: Double,
    currency: SupportedCurrency = SupportedCurrency.USD,
): String {
    val pattern = if (currency.fractionDigits == 0) "#,##0" else "#,##0.00"
    val formatter = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US))
    return "${currency.symbol}${formatter.format(abs(amount))}"
}

/**
 * Formats a signed [amount] with a leading `-` for negative values and an optional `+` for
 * positive values using [currency].
 */
fun formatSignedCurrency(
    amount: Double,
    showPlusForPositive: Boolean = true,
    currency: SupportedCurrency = SupportedCurrency.USD,
): String {
    val formatted = formatCurrency(amount, currency)
    return when {
        amount < 0 -> "-$formatted"
        amount > 0 && showPlusForPositive -> "+$formatted"
        else -> formatted
    }
}

/** Maps a transaction [category] name to its representative display emoji badge. */
fun categoryEmoji(category: String): String = when (category) {
    "Groceries" -> "\uD83D\uDED2"
    "Transport" -> "\u26FD"
    "Income" -> "\uD83D\uDCB0"
    "Entertainment", "Subscriptions" -> "\uD83D\uDCFA"
    "Dining Out", "Dining" -> "\u2615"
    "Bills & Utilities", "Utilities" -> "\u26A1"
    else -> "\uD83D\uDECD\uFE0F"
}

/**
 * Static configuration constants and initial starter records used to seed Room on first launch
 * and populate Compose `@Preview` functions.
 */
object SpendWiseSampleData {
    const val MONTHLY_BUDGET = 4500.00
    const val BASE_MONTHLY_SPEND = 3420.50

    val categories = listOf(
        "Groceries",
        "Transport",
        "Dining Out",
        "Bills & Utilities",
        "Entertainment",
        "Income",
    )

    val paymentMethods = listOf(
        "Credit Card",
        "Checking",
        "Savings",
        "Cash",
    )

    val feedFilterChips = listOf("All", "Groceries", "Income", "Subscriptions")
    val summaryFilterChips = listOf("All", "Groceries", "Utilities", "Dining")

    val initialTransactions = listOf(
        Transaction(
            id = "tx-1",
            merchant = "Whole Foods Market",
            emoji = "\uD83D\uDED2",
            category = "Groceries",
            amount = -142.50,
            dateLabel = "Dec 6, 2026",
            shortDateLabel = "Dec 6",
            dayGroupLabel = "Sun · Dec 6",
            timeLabel = "08:30 AM",
            account = "Credit Card",
            status = "Cleared",
            splitInfo = "Groceries (80%), Household (20%)",
            reference = "POS-98421",
            receiptLabel = "Attached (JPEG)",
            notes = "Whole Foods Market weekly haul",
        ),
        Transaction(
            id = "tx-2",
            merchant = "Shell Oil",
            emoji = "\u26FD",
            category = "Transport",
            amount = -45.00,
            dateLabel = "Dec 5, 2026",
            shortDateLabel = "Dec 5",
            dayGroupLabel = "Sun · Dec 6",
            timeLabel = "11:15 AM",
            account = "Checking",
            status = "Cleared",
            splitInfo = "None",
            reference = "POS-98312",
            receiptLabel = "Not attached",
        ),
        Transaction(
            id = "tx-3",
            merchant = "Salary Deposit",
            emoji = "\uD83D\uDCB0",
            category = "Income",
            amount = 3250.00,
            dateLabel = "Dec 4, 2026",
            shortDateLabel = "Dec 4",
            dayGroupLabel = "Fri · Dec 4",
            timeLabel = "09:00 AM",
            account = "Checking",
            status = "Cleared",
            splitInfo = "None",
            reference = "ACH-44210",
            receiptLabel = "Paystub (PDF)",
        ),
        Transaction(
            id = "tx-4",
            merchant = "Netflix Subscription",
            emoji = "\uD83D\uDCFA",
            category = "Entertainment",
            amount = -15.49,
            dateLabel = "Dec 3, 2026",
            shortDateLabel = "Dec 3",
            dayGroupLabel = "Sat · Dec 5",
            timeLabel = "07:00 AM",
            account = "Credit Card",
            status = "Cleared",
            splitInfo = "None",
            reference = "SUB-10294",
            receiptLabel = "Email receipt",
        ),
        Transaction(
            id = "tx-5",
            merchant = "Trader Joe's",
            emoji = "\uD83D\uDECD\uFE0F",
            category = "Groceries",
            amount = -88.20,
            dateLabel = "Dec 2, 2026",
            shortDateLabel = "Dec 2",
            dayGroupLabel = "Sat · Dec 5",
            timeLabel = "06:20 PM",
            account = "Credit Card",
            status = "Cleared",
            splitInfo = "None",
            reference = "POS-97991",
            receiptLabel = "Attached (JPEG)",
        ),
    )

    val summaryRecentTransactions = listOf(
        Transaction(
            id = "tx-1",
            merchant = "Whole Foods Market",
            emoji = "\uD83D\uDED2",
            category = "Groceries",
            amount = -142.50,
            dateLabel = "Today",
            shortDateLabel = "Dec 6",
            dayGroupLabel = "Sun · Dec 6",
            timeLabel = "08:30 AM",
            account = "Checking",
            splitInfo = "Groceries (80%), Household (20%)",
            reference = "POS-98421",
            receiptLabel = "Attached (JPEG)",
        ),
        Transaction(
            id = "tx-2",
            merchant = "Shell Gas Station",
            emoji = "\u26FD",
            category = "Transport",
            amount = -48.00,
            dateLabel = "Yesterday",
            shortDateLabel = "Dec 5",
            dayGroupLabel = "Sun · Dec 6",
            timeLabel = "11:15 AM",
            account = "Credit Card",
            reference = "POS-98312",
            receiptLabel = "Not attached",
        ),
        Transaction(
            id = "tx-elec",
            merchant = "Electric Utility",
            emoji = "\u26A1",
            category = "Bills",
            amount = -115.20,
            dateLabel = "Dec 4",
            shortDateLabel = "Dec 4",
            dayGroupLabel = "Sat · Dec 5",
            timeLabel = "07:30 PM",
            account = "Checking",
            reference = "UTL-60219",
            receiptLabel = "Statement (PDF)",
        ),
    )

    val timelineAgendaByDay: List<Pair<String, List<Transaction>>> = listOf(
        "Sun · Dec 6" to listOf(
            Transaction(
                id = "tx-1",
                merchant = "Whole Foods Market",
                emoji = "\uD83D\uDED2",
                category = "Groceries",
                amount = -142.50,
                dateLabel = "Dec 6, 2026",
                shortDateLabel = "Dec 6",
                dayGroupLabel = "Sun · Dec 6",
                timeLabel = "08:30 AM",
                account = "Checking",
                splitInfo = "Groceries (80%), Household (20%)",
                reference = "POS-98421",
                receiptLabel = "Attached (JPEG)",
            ),
            Transaction(
                id = "tx-2",
                merchant = "Shell Gas Station",
                emoji = "\u26FD",
                category = "Transport",
                amount = -48.00,
                dateLabel = "Dec 6, 2026",
                shortDateLabel = "Dec 6",
                dayGroupLabel = "Sun · Dec 6",
                timeLabel = "11:15 AM",
                account = "Credit Card",
            ),
            Transaction(
                id = "tx-sbux",
                merchant = "Starbucks",
                emoji = "\u2615",
                category = "Dining Out",
                amount = -6.75,
                dateLabel = "Dec 6, 2026",
                shortDateLabel = "Dec 6",
                dayGroupLabel = "Sun · Dec 6",
                timeLabel = "01:45 PM",
                account = "Credit Card",
            ),
        ),
        "Sat · Dec 5" to listOf(
            Transaction(
                id = "tx-5",
                merchant = "Trader Joe's",
                emoji = "\uD83D\uDECD\uFE0F",
                category = "Groceries",
                amount = -89.20,
                dateLabel = "Dec 5, 2026",
                shortDateLabel = "Dec 5",
                dayGroupLabel = "Sat · Dec 5",
                timeLabel = "06:20 PM",
                account = "Credit Card",
            ),
            Transaction(
                id = "tx-elec",
                merchant = "Electric Utility Bill",
                emoji = "\u26A1",
                category = "Bills & Utilities",
                amount = -114.30,
                dateLabel = "Dec 5, 2026",
                shortDateLabel = "Dec 5",
                dayGroupLabel = "Sat · Dec 5",
                timeLabel = "07:30 PM",
                account = "Checking",
            ),
        ),
        "Fri · Dec 4" to listOf(
            Transaction(
                id = "tx-chip",
                merchant = "Chipotle Mexican Grill",
                emoji = "\uD83C\uDF2F",
                category = "Dining Out",
                amount = -18.40,
                dateLabel = "Dec 4, 2026",
                shortDateLabel = "Dec 4",
                dayGroupLabel = "Fri · Dec 4",
                timeLabel = "12:00 PM",
                account = "Credit Card",
            ),
        ),
    )

    val accountBalances = listOf(
        AccountBalance(
            id = "acc-1",
            name = "Checking",
            emoji = "\uD83C\uDFE6",
            subtitle = "Primary Account · •••• 4092 · Chase",
            balance = 4280.15,
        ),
        AccountBalance(
            id = "acc-2",
            name = "Credit Card",
            emoji = "\uD83D\uDCBB",
            subtitle = "Primary Account · •••• 8814 · Amex",
            balance = -1145.80,
        ),
        AccountBalance(
            id = "acc-3",
            name = "Savings",
            emoji = "\uD83D\uDCB3",
            subtitle = "Emergency Fund · •••• 1120 · Marcus",
            balance = 12500.00,
        ),
        AccountBalance(
            id = "acc-4",
            name = "Investment",
            emoji = "\uD83D\uDCC8",
            subtitle = "Brokerage · •••• 9931 · Vanguard",
            balance = 34210.50,
        ),
        AccountBalance(
            id = "acc-5",
            name = "Cash",
            emoji = "\uD83D\uDC5B",
            subtitle = "Physical Wallet · On hand · Jordan",
            balance = 65.00,
        ),
    )

    val recurringBills = listOf(
        RecurringBill(
            id = "bill-1",
            name = "Netflix Subscription",
            emoji = "\uD83C\uDFAC",
            subtitle = "Entertainment · Credit Card · Dec 8 · Auto-pay",
            amount = -15.99,
        ),
        RecurringBill(
            id = "bill-2",
            name = "Comcast Xfinity Internet",
            emoji = "\uD83C\uDF10",
            subtitle = "Bills & Utilities · Checking · Dec 10 · Auto-pay",
            amount = -85.00,
        ),
        RecurringBill(
            id = "bill-3",
            name = "Planet Fitness",
            emoji = "\uD83D\uDCAA",
            subtitle = "Health & Fitness · Credit Card · Dec 15 · Auto-pay",
            amount = -24.99,
        ),
        RecurringBill(
            id = "bill-4",
            name = "State Farm Auto Insurance",
            emoji = "\uD83D\uDE97",
            subtitle = "Insurance · Checking · Dec 22 · Manual",
            amount = -135.50,
        ),
        RecurringBill(
            id = "bill-5",
            name = "Apartment Rent",
            emoji = "\uD83C\uDFE0",
            subtitle = "Housing · Checking · Jan 1 · Manual",
            amount = -1850.00,
        ),
    )

    val cashFlowBars = listOf(
        CashFlowBar(
            label = "Groceries & Dining",
            amount = 1285.40,
            checkingFraction = 0.35f,
            creditCardFraction = 0.55f,
        ),
        CashFlowBar(
            label = "Housing & Utilities",
            amount = 1540.00,
            checkingFraction = 0.82f,
            creditCardFraction = 0.10f,
        ),
        CashFlowBar(
            label = "Savings Transfer",
            amount = 595.10,
            isSuccessValue = true,
            savingsFraction = 0.48f,
        ),
    )

    val recentActivities = listOf(
        ActivityEvent(
            id = "act-1",
            description = "Jordan logged expense · Whole Foods Market",
            timeAgo = "12m ago",
            dotTone = ActivityDotTone.Primary,
        ),
        ActivityEvent(
            id = "act-2",
            description = "Jordan split bill · Blue Bottle Coffee",
            timeAgo = "3h ago",
            dotTone = ActivityDotTone.Secondary,
        ),
        ActivityEvent(
            id = "act-3",
            description = "Jordan updated budget · Dining Out",
            timeAgo = "1d ago",
            dotTone = ActivityDotTone.Tertiary,
        ),
    )
}
