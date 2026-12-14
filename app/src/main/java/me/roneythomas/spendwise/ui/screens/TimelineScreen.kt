/*
 * Module: TimelineScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Timeline tab providing quick date-range filter chips, a full-width accessible monthly
 *     calendar picker with range selection, a date-filtered daily transaction agenda, and an
 *     Upcoming Recurring Bills section.
 *
 * External Sources / References:
 *     - Jetpack Compose Layouts & Accessibility: https://developer.android.com/develop/ui/compose/accessibility
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Timeline calendar and recurring bills screen.
 *     - 2026-12-12 (ClaireTingting): Connected real device calendar generation and date filtering.
 *     - 2026-12-13 (Roney Thomas): Redesigned full-width 48dp calendar grid, moved range presets
 *                                  to FilterChips, and applied dynamic currency formatting.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.DateRangePreset
import me.roneythomas.spendwise.data.RecurringBill
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.ui.components.SpendWiseFilterChip
import me.roneythomas.spendwise.ui.components.SpendWiseSectionHeader
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.formatAppSignedCurrency
import me.roneythomas.spendwise.ui.theme.tabularNums
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Timeline screen presenting quick date-range presets, an interactive monthly calendar range
 * selector, daily grouped transaction agenda rows, and upcoming recurring bills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(
    agendaByDay: List<Pair<String, List<Transaction>>>,
    recurringBills: List<RecurringBill>,
    onTransactionClick: (Transaction) -> Unit,
    onApplyFilter: (DateRangePreset) -> Unit,
    onManageRecurringBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors

    val today = remember { Calendar.getInstance() }
    val currentYear = today.get(Calendar.YEAR)
    val currentMonth = today.get(Calendar.MONTH)
    val currentDay = today.get(Calendar.DAY_OF_MONTH)

    val calendarWeeks = remember(currentYear, currentMonth) {
        val firstDayOfMonth = Calendar.getInstance().apply {
            set(currentYear, currentMonth, 1)
        }
        val daysInMonth = firstDayOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayOffset = firstDayOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY

        val days = mutableListOf<Int>()
        repeat(firstDayOffset) { days.add(0) }
        for (day in 1..daysInMonth) {
            days.add(day)
        }
        while (days.size % 7 != 0) {
            days.add(0)
        }
        days.chunked(7)
    }

    val monthTitle = remember(today) {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(today.time)
    }
    val monthNameOnly = remember(today) {
        SimpleDateFormat("MMMM", Locale.US).format(today.time)
    }
    val shortMonth = remember(today) {
        SimpleDateFormat("MMM", Locale.US).format(today.time)
    }

    var selectedPreset by remember { mutableStateOf(DateRangePreset.MonthToDate) }
    var rangeStart by remember { mutableIntStateOf(1) }
    var rangeEnd by remember { mutableIntStateOf(currentDay) }
    var selectedDay by remember { mutableIntStateOf(currentDay) }

    var appliedRangeStart by remember { mutableIntStateOf(rangeStart) }
    var appliedRangeEnd by remember { mutableIntStateOf(rangeEnd) }

    fun updateDateRange(preset: DateRangePreset) {
        selectedPreset = preset
        when (preset.label.lowercase(Locale.US)) {
            "this week" -> {
                val dayOfWeek = today.get(Calendar.DAY_OF_WEEK)
                rangeStart = maxOf(1, currentDay - dayOfWeek + 1)
                rangeEnd = currentDay
            }
            "last 7 days" -> {
                rangeStart = maxOf(1, currentDay - 6)
                rangeEnd = currentDay
            }
            "month to date" -> {
                rangeStart = 1
                rangeEnd = currentDay
            }
            else -> {
                rangeStart = selectedDay
                rangeEnd = selectedDay
            }
        }
    }

    val agendaDateParser = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }

    val filteredAgendaByDay = remember(agendaByDay, appliedRangeStart, appliedRangeEnd) {
        agendaByDay.mapNotNull { (dayHeader, transactions) ->
            val matchingTransactions = transactions.filter { tx ->
                val transactionDate = runCatching {
                    agendaDateParser.parse(tx.dateLabel)
                }.getOrNull() ?: return@filter false

                val calendar = Calendar.getInstance().apply { time = transactionDate }
                val dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH)
                val sameMonth =
                    calendar.get(Calendar.YEAR) == currentYear &&
                        calendar.get(Calendar.MONTH) == currentMonth

                sameMonth && dayOfMonth in appliedRangeStart..appliedRangeEnd
            }

            if (matchingTransactions.isNotEmpty()) {
                dayHeader to matchingTransactions
            } else {
                null
            }
        }
    }

    val hasUnappliedChanges = rangeStart != appliedRangeStart || rangeEnd != appliedRangeEnd

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .displayCutoutPadding(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
    ) {
        // App Bar
        item(key = "header") {
            Text(
                text = "Timeline",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .padding(
                        start = SpendWiseSpacing.lg,
                        end = SpendWiseSpacing.lg,
                        top = SpendWiseSpacing.xl,
                        bottom = SpendWiseSpacing.xs,
                    )
                    .semantics { heading() },
            )
        }

        // Quick Range Presets (full-width accessible FilterChips)
        item(key = "range_presets") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = SpendWiseSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                items(
                    items = DateRangePreset.entries,
                    key = { it.name },
                ) { preset ->
                    SpendWiseFilterChip(
                        label = preset.label,
                        selected = preset == selectedPreset,
                        onClick = { updateDateRange(preset) },
                        semanticsDescription = "Date range preset: ${preset.label}",
                    )
                }
            }
        }

        // 1. Calendar + Daily Agenda Card
        item(key = "calendar_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = SpendWiseSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    // Calendar Header Row
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SpendWiseSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.semantics { heading() },
                            )
                            val rangeText = if (rangeStart == rangeEnd) {
                                "$shortMonth $rangeStart"
                            } else {
                                "$shortMonth $rangeStart – $rangeEnd"
                            }
                            Text(
                                text = "$rangeText · ${selectedPreset.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = {
                                appliedRangeStart = rangeStart
                                appliedRangeEnd = rangeEnd
                                onApplyFilter(selectedPreset)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(
                                horizontal = SpendWiseSpacing.lg,
                                vertical = SpendWiseSpacing.sm,
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (hasUnappliedChanges) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = if (hasUnappliedChanges) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            ),
                        ) {
                            Text(
                                text = "Apply filter",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    // Full-Width Calendar Grid (comfortable 48dp touch targets)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SpendWiseSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                    ) {
                        val weekdays = listOf(
                            "S" to "Sunday",
                            "M" to "Monday",
                            "T" to "Tuesday",
                            "W" to "Wednesday",
                            "T" to "Thursday",
                            "F" to "Friday",
                            "S" to "Saturday",
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            weekdays.forEach { (abbr, fullName) ->
                                Text(
                                    text = abbr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = SpendWiseSpacing.xs)
                                        .semantics { contentDescription = fullName },
                                )
                            }
                        }
                        calendarWeeks.forEach { week ->
                            CalendarWeekRow(
                                days = week,
                                monthName = monthNameOnly,
                                todayDay = currentDay,
                                rangeStart = rangeStart,
                                rangeEnd = rangeEnd,
                                onDayClick = { day ->
                                    if (selectedPreset != DateRangePreset.CustomRange) {
                                        rangeStart = day
                                        rangeEnd = day
                                    } else {
                                        rangeStart = minOf(rangeStart, day)
                                        rangeEnd = maxOf(rangeEnd, day)
                                    }
                                    selectedDay = day
                                    selectedPreset = DateRangePreset.CustomRange
                                },
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    // Agenda List Grouped by Day
                    Column(
                        modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                    ) {
                        if (filteredAgendaByDay.isEmpty()) {
                            Text(
                                text = "No transactions in the selected date range.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = SpendWiseSpacing.sm),
                            )
                        }
                        filteredAgendaByDay.forEach { (dayHeader, dayTransactions) ->
                            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                                Text(
                                    text = dayHeader,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = SpendWiseSpacing.xs)
                                        .semantics { heading() },
                                )
                                dayTransactions.forEach { tx ->
                                    val amountColor = if (tx.isIncome) {
                                        extendedColors.success
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { onTransactionClick(tx) }
                                            .padding(
                                                horizontal = SpendWiseSpacing.sm,
                                                vertical = SpendWiseSpacing.sm,
                                            )
                                            .semantics(mergeDescendants = true) {},
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = tx.merchant,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${tx.timeLabel} · ${tx.category}",
                                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
                                        Text(
                                            text = formatAppSignedCurrency(tx.amount),
                                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                                            color = amountColor,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Upcoming Recurring Bills Header
        item(key = "recurring_bills_header") {
            SpendWiseSectionHeader(
                title = "Upcoming Recurring Bills",
                countBadge = recurringBills.size,
                actionLabel = "Manage",
                actionIcon = SpendWiseIcons.ChevronRight,
                onActionClick = onManageRecurringBills,
                modifier = Modifier
                    .padding(top = SpendWiseSpacing.sm)
                    .padding(horizontal = SpendWiseSpacing.lg),
            )
        }

        items(
            items = recurringBills,
            key = { it.id },
        ) { bill ->
            RecurringBillRowCard(
                bill = bill,
                onClick = onManageRecurringBills,
                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
            )
        }
    }
}

/**
 * Renders a single 7-column week row inside the monthly calendar with 48dp minimum touch
 * targets, continuous range highlight shading, and a ring indicator for today's date.
 */
@Composable
private fun CalendarWeekRow(
    days: List<Int>,
    monthName: String,
    todayDay: Int,
    rangeStart: Int,
    rangeEnd: Int,
    onDayClick: (Int) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        days.forEach { rawDay ->
            val isEmptyCell = rawDay <= 0
            val day = kotlin.math.abs(rawDay)
            val isStart = !isEmptyCell && day == rangeStart
            val isEnd = !isEmptyCell && day == rangeEnd
            val isInRange = !isEmptyCell && day in rangeStart..rangeEnd
            val isToday = !isEmptyCell && day == todayDay

            val bgColor = when {
                isStart || isEnd -> MaterialTheme.colorScheme.primary
                isInRange -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.Transparent
            }
            val textColor = when {
                isEmptyCell -> Color.Transparent
                isStart || isEnd -> MaterialTheme.colorScheme.onPrimary
                isInRange -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }
            val shape = when {
                isStart && isEnd -> CircleShape
                isStart -> RoundedCornerShape(topStartPercent = 50, bottomStartPercent = 50)
                isEnd -> RoundedCornerShape(topEndPercent = 50, bottomEndPercent = 50)
                else -> RectangleShape
            }

            if (isEmptyCell) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clearAndSetSemantics {},
                )
            } else {
                val statusLabel = when {
                    isStart && isEnd -> "$monthName $day"
                    isStart -> "$monthName $day, range start"
                    isEnd -> "$monthName $day, range end"
                    else -> "$monthName $day"
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(shape)
                        .background(bgColor)
                        .then(
                            if (isToday && !isStart && !isEnd) {
                                Modifier.border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable { onDayClick(day) }
                        .semantics {
                            contentDescription = statusLabel
                            selected = isInRange
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.toString(),
                        style = MaterialTheme.typography.bodyMedium.tabularNums().copy(
                            fontWeight = when {
                                isStart || isEnd || isToday -> FontWeight.SemiBold
                                isInRange -> FontWeight.Medium
                                else -> FontWeight.Normal
                            },
                        ),
                        color = textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Card displaying an upcoming [RecurringBill] with category emoji, due-date metadata,
 * signed amount, and billing frequency.
 */
@Composable
private fun RecurringBillRowCard(
    bill: RecurringBill,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpendWiseSpacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bill.emoji,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = bill.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = bill.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatAppSignedCurrency(bill.amount),
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = bill.frequency,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Android Studio Compose Preview for [TimelineScreen] populated with sample data. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun TimelineScreenPreview() {
    SpendWiseTheme {
        TimelineScreen(
            agendaByDay = SpendWiseSampleData.timelineAgendaByDay,
            recurringBills = SpendWiseSampleData.recurringBills,
            onTransactionClick = {},
            onApplyFilter = {},
            onManageRecurringBills = {},
        )
    }
}
