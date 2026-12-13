package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.DateRangePreset
import me.roneythomas.spendwise.data.RecurringBill
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.formatSignedCurrency
import me.roneythomas.spendwise.ui.components.SpendWiseSectionHeader
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.tabularNums
import java.util.Calendar
import java.util.Locale
import java.text.SimpleDateFormat

@Composable
fun TimelineScreen(
    agendaByDay: List<Pair<String, List<Transaction>>>,
    recurringBills: List<RecurringBill>,
    onTransactionClick: (Transaction) -> Unit,
    onApplyFilter: (DateRangePreset) -> Unit,
    onManageRecurringBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Get the current date from the device.
    val today = Calendar.getInstance()
    val currentYear = today.get(Calendar.YEAR)
    val currentMonth = today.get(Calendar.MONTH)
    val currentDay = today.get(Calendar.DAY_OF_MONTH)

    // Generate the calendar days for the current month.
    val firstDayOfMonth = Calendar.getInstance().apply {
        set(currentYear, currentMonth, 1)
    }

    val daysInMonth = firstDayOfMonth.getActualMaximum(
        Calendar.DAY_OF_MONTH
    )

    val firstDayOffset = firstDayOfMonth.get(
        Calendar.DAY_OF_WEEK
    ) - Calendar.SUNDAY

    val calendarDays = mutableListOf<Int>()

// Add empty cells before the first day.
    repeat(firstDayOffset) {
        calendarDays.add(0)
    }

// Add all days of the current month.
    for (day in 1..daysInMonth) {
        calendarDays.add(day)
    }

// Complete the last calendar row.
    while (calendarDays.size % 7 != 0) {
        calendarDays.add(0)
    }

    val calendarWeeks = calendarDays.chunked(7)

    // Format the calendar title and month name.
    val monthTitle = SimpleDateFormat(
        "MMMM yyyy", Locale.US
    ).format(today.time)

    val shortMonth = SimpleDateFormat(
        "MMM", Locale.US
    ).format(today.time)

    // Initialize the calendar selection.
    var selectedPreset by remember {
        mutableStateOf(DateRangePreset.MonthToDate)
    }

    var rangeStart by remember { mutableIntStateOf(1) }
    var rangeEnd by remember { mutableIntStateOf(currentDay) }
    var selectedDay by remember { mutableIntStateOf(currentDay) }

    // Calculate the date range for the selected preset.
    fun updateDateRange(preset: DateRangePreset) {

        selectedPreset = preset

        when (preset.label.lowercase(Locale.US)) {

            "this week" -> {
                val dayOfWeek = today.get(Calendar.DAY_OF_WEEK)

                rangeStart = maxOf(
                    1, currentDay - dayOfWeek + 1
                )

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
                // Preserve the manually selected date range.
            }
        }

        selectedDay = rangeEnd
    }

    // Store the applied date range.
    var appliedRangeStart by remember {
        mutableIntStateOf(1)
    }

    var appliedRangeEnd by remember {
        mutableIntStateOf(currentDay)
    }

// Filter transactions by the applied date range.
    val dateFormatter = SimpleDateFormat(
        "MMM d, yyyy", Locale.US
    ).apply {
        isLenient = false
    }

    val filteredAgendaByDay = agendaByDay.mapNotNull { (dayHeader, dayTransactions) ->

        val filteredTransactions = dayTransactions.filter { tx ->

            val transactionDate = runCatching {
                dateFormatter.parse(tx.dateLabel)
            }.getOrNull()

            if (transactionDate == null) {
                false
            } else {
                val transactionCalendar = Calendar.getInstance().apply {
                    time = transactionDate
                }

                transactionCalendar.get(Calendar.YEAR) == currentYear &&
                        transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                        transactionCalendar.get(Calendar.DAY_OF_MONTH) in
                        appliedRangeStart..appliedRangeEnd
            }
        }

        if (filteredTransactions.isNotEmpty()) {
            dayHeader to filteredTransactions
        } else {
            null
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
    ) {
        // App Bar: Large bold page title at top left
        item(key = "header") {
            Text(
                text = "Timeline",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    start = SpendWiseSpacing.lg,
                    end = SpendWiseSpacing.lg,
                    top = SpendWiseSpacing.xl,
                    bottom = SpendWiseSpacing.xs,
                ),
            )
        }

        // 1. Calendar & Quick Range Presets + Agenda List
        item(key = "calendar_agenda_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpendWiseSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    // Month header + Apply filter button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Selected: $shortMonth $selectedDay · ${selectedPreset.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(SpendWiseSpacing.sm))
                        Button(
                            onClick = {
                                appliedRangeStart = rangeStart
                                appliedRangeEnd = rangeEnd
                                onApplyFilter(selectedPreset)
                            },
                            modifier = Modifier.height(32.dp),
                            shape = CircleShape,
                            contentPadding = PaddingValues(
                                horizontal = SpendWiseSpacing.md,
                                vertical = 0.dp
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = "Apply filter",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }

                    // Calendar Grid (8/12) + Quick Ranges (4/12)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        // Calendar Grid
                        Column(
                            modifier = Modifier.weight(2f),
                            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                        ) {
                            val weekdays = listOf("S", "M", "T", "W", "T", "F", "S")
                            Row(modifier = Modifier.fillMaxWidth()) {
                                weekdays.forEach { day ->
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            calendarWeeks.forEach { week ->

                                CalendarWeekRow(
                                    days = week,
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

                        // Quick Range Presets Column
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                        ) {
                            DateRangePreset.entries.forEach { preset ->
                                val isSelected = preset == selectedPreset
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.small)
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                        )
                                        .clickable {
                                            updateDateRange(preset)
                                        }
                                        .padding(
                                            horizontal = SpendWiseSpacing.sm,
                                            vertical = SpendWiseSpacing.xs,
                                        ),
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )

                    // Agenda List Grouped by Day
                    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md)) {
                        if (filteredAgendaByDay.isEmpty()) {
                            Text(
                                text = "No transactions in the selected date range.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        filteredAgendaByDay.forEach { (dayHeader, dayTransactions) ->
                            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                                Text(
                                    text = dayHeader,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                dayTransactions.forEach { tx ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .clickable { onTransactionClick(tx) }
                                            .padding(vertical = SpendWiseSpacing.xs),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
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
                                            text = formatSignedCurrency(tx.amount),
                                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Upcoming Recurring Bills
        item(key = "recurring_bills") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                SpendWiseSectionHeader(
                    title = "Upcoming Recurring Bills",
                    countBadge = recurringBills.size,
                    actionLabel = "Manage",
                    actionIcon = SpendWiseIcons.ChevronRight,
                    onActionClick = onManageRecurringBills,
                )
                Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                    recurringBills.forEach { bill ->
                        RecurringBillRowCard(
                            bill = bill,
                            onClick = onManageRecurringBills,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarWeekRow(
    days: List<Int>,
    rangeStart: Int,
    rangeEnd: Int,
    onDayClick: (Int) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        days.forEach { rawDay ->
            val isPrevMonth = rawDay <= 0
            val day = kotlin.math.abs(rawDay)
            val isStart = !isPrevMonth && day == rangeStart
            val isEnd = !isPrevMonth && day == rangeEnd
            val isInRange = !isPrevMonth && day in rangeStart..rangeEnd

            val bgColor = when {
                isStart || isEnd -> MaterialTheme.colorScheme.primary
                isInRange -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.Transparent
            }
            val textColor = when {
                isPrevMonth -> MaterialTheme.colorScheme.outline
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(bgColor)
                    .then(
                        if (!isPrevMonth) {
                            Modifier.clickable { onDayClick(day) }
                        } else {
                            Modifier
                        },
                    )
                    .padding(vertical = SpendWiseSpacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (rawDay == 0) "" else day.toString(),
                    style = MaterialTheme.typography.bodySmall.tabularNums().copy(
                        fontWeight = if (isStart || isEnd) FontWeight.Medium else FontWeight.Normal,
                    ),
                    color = textColor,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun RecurringBillRowCard(
    bill: RecurringBill,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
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
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bill.emoji,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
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
                    text = formatSignedCurrency(bill.amount),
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
