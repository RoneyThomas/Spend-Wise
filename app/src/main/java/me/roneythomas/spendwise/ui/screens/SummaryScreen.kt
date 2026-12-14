/*
 * Module: SummaryScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Analytics Summary tab presenting category filter chips, monthly budget health cards,
 *     a segmented Canvas Monthly Cash Flow breakdown by payment account, filtered recent
 *     transactions, and a chronological Recent Activity timeline.
 *
 * External Sources / References:
 *     - Jetpack Compose Canvas Graphics: https://developer.android.com/develop/ui/compose/graphics/draw/overview
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Summary screen implementation.
 *     - 2026-12-12 (ClaireTingting): Wired live transactions and dynamic cash flow grouping.
 *     - 2026-12-13 (Roney Thomas): Rebuilt cash flow bars with Canvas, unified budget cards,
 *                                  and applied dynamic app currency formatting.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.CashFlowBar
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.ui.components.BudgetHeroCard
import me.roneythomas.spendwise.ui.components.BudgetMetricCard
import me.roneythomas.spendwise.ui.components.SpendWiseFilterChip
import me.roneythomas.spendwise.ui.components.SpendWiseSectionHeader
import me.roneythomas.spendwise.ui.components.TransactionRowCard
import me.roneythomas.spendwise.ui.components.budgetRemainingSemanticColor
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.formatAppCurrency
import me.roneythomas.spendwise.ui.theme.tabularNums
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Summary tab composable visualizing monthly spending health, payment-method cash flow breakdown,
 * filtered transactions, and recent user activity events.
 */
@Composable
fun SummaryScreen(
    monthlySpend: Double,
    remainingBudget: Double,
    groceriesSpend: Double,
    cashFlowBars: List<CashFlowBar>,
    recentTransactions: List<Transaction>,
    recentActivities: List<ActivityEvent>,
    onTransactionClick: (Transaction) -> Unit,
    onSeeAllTransactions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf("All") }

    val budgetUsedPercent =
        (monthlySpend / SpendWiseSampleData.MONTHLY_BUDGET * 100.0).coerceAtLeast(0.0)

    val budgetRemainingPercent =
        (remainingBudget / SpendWiseSampleData.MONTHLY_BUDGET * 100.0).coerceIn(0.0, 100.0)

    val groceriesPercent = if (monthlySpend > 0) {
        (groceriesSpend / monthlySpend * 100.0).coerceIn(0.0, 100.0)
    } else {
        0.0
    }

    val filteredTransactions = remember(recentTransactions, selectedFilter) {
        if (selectedFilter == "All") {
            recentTransactions
        } else {
            recentTransactions.filter { tx ->
                when (selectedFilter) {
                    "Utilities" -> tx.category.contains("Bill", ignoreCase = true) ||
                        tx.category.contains("Utilit", ignoreCase = true)
                    "Dining" -> tx.category.contains("Dining", ignoreCase = true)
                    else -> tx.category.equals(selectedFilter, ignoreCase = true)
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .displayCutoutPadding(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
    ) {
        // App Bar: Large bold page title at top left
        item(key = "header") {
            Text(
                text = "Summary",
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

        // 1. Filter Chips
        item(key = "filter_chips") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = SpendWiseSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                items(
                    items = SpendWiseSampleData.summaryFilterChips,
                    key = { it },
                ) { chip ->
                    SpendWiseFilterChip(
                        label = chip,
                        selected = selectedFilter == chip,
                        onClick = { selectedFilter = chip },
                        semanticsDescription = "Filter summary by $chip",
                    )
                }
            }
        }

        // 2. Stat Tiles (consistent semantic colors & truthful progress)
        item(key = "stat_tiles") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                BudgetHeroCard(
                    title = "Total Spend",
                    amount = monthlySpend,
                    budget = SpendWiseSampleData.MONTHLY_BUDGET,
                    usedPercent = budgetUsedPercent,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    BudgetMetricCard(
                        title = "Remaining",
                        value = formatAppCurrency(remainingBudget),
                        percentText = "%.0f%%".format(budgetRemainingPercent),
                        percentColor = budgetRemainingSemanticColor(budgetRemainingPercent),
                        subtitle = "of budget left",
                        accentProgress = (budgetRemainingPercent / 100.0).toFloat(),
                        modifier = Modifier.weight(1f),
                    )
                    BudgetMetricCard(
                        title = "Groceries",
                        value = formatAppCurrency(groceriesSpend),
                        percentText = "%.0f%%".format(groceriesPercent),
                        percentColor = MaterialTheme.colorScheme.primary,
                        subtitle = "of monthly spend",
                        accentProgress = (groceriesPercent / 100.0).toFloat(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 3. Chart: Monthly Cash Flow
        item(key = "cash_flow") {
            MonthlyCashFlowCard(
                bars = cashFlowBars,
                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
            )
        }

        // 4. List: Recent Transactions Header
        item(key = "recent_transactions_header") {
            SpendWiseSectionHeader(
                title = "Recent Transactions",
                countBadge = filteredTransactions.size,
                actionLabel = "See all",
                actionIcon = SpendWiseIcons.ChevronRight,
                onActionClick = onSeeAllTransactions,
                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
            )
        }

        if (filteredTransactions.isEmpty()) {
            item(key = "empty_summary_transactions") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SpendWiseSpacing.lg),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = "No transactions in $selectedFilter yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SpendWiseSpacing.xl),
                    )
                }
            }
        } else {
            items(
                items = filteredTransactions,
                key = { it.id },
            ) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    subtitle = "${tx.category} · ${tx.account} · ${tx.dateLabel}",
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
                )
            }
        }

        // 5. Activity Timeline
        item(key = "recent_activity") {
            RecentActivityCard(
                activities = recentActivities,
                modifier = Modifier
                    .padding(top = SpendWiseSpacing.sm)
                    .padding(horizontal = SpendWiseSpacing.lg),
            )
        }
    }
}

/**
 * Card displaying stacked horizontal [Canvas] bars comparing monthly spending per category
 * across Checking, Credit Card, and Savings accounts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyCashFlowCard(
    bars: List<CashFlowBar>,
    modifier: Modifier = Modifier,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors
    val monthLabel = remember {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(Date())
    }
    val checkingColor = MaterialTheme.colorScheme.primary
    val creditCardColor = MaterialTheme.colorScheme.tertiary
    val savingsColor = extendedColors.success
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpendWiseSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                ) {
                    Text(
                        text = "Monthly Cash Flow",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = monthLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                ) {
                    LegendDot("Checking", checkingColor)
                    LegendDot("Credit Card", creditCardColor)
                    LegendDot("Savings", savingsColor)
                }
            }

            if (bars.isEmpty()) {
                Text(
                    text = "No monthly expense activity recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md)) {
                    bars.forEach { bar ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {},
                            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = bar.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = formatAppCurrency(bar.amount),
                                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                                    color = if (bar.isSuccessValue) {
                                        extendedColors.success
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .clearAndSetSemantics {},
                            ) {
                                drawRect(color = trackColor, size = size)
                                var currentX = 0f
                                val checkingW = (size.width * bar.checkingFraction.coerceIn(0f, 1f))
                                if (checkingW > 0f) {
                                    drawRect(
                                        color = checkingColor,
                                        topLeft = Offset(currentX, 0f),
                                        size = Size(checkingW, size.height),
                                    )
                                    currentX += checkingW
                                }
                                val creditW = (size.width * bar.creditCardFraction.coerceIn(0f, 1f))
                                    .coerceAtMost((size.width - currentX).coerceAtLeast(0f))
                                if (creditW > 0f) {
                                    drawRect(
                                        color = creditCardColor,
                                        topLeft = Offset(currentX, 0f),
                                        size = Size(creditW, size.height),
                                    )
                                    currentX += creditW
                                }
                                val savingsW = (size.width * bar.savingsFraction.coerceIn(0f, 1f))
                                    .coerceAtMost((size.width - currentX).coerceAtLeast(0f))
                                if (savingsW > 0f) {
                                    drawRect(
                                        color = savingsColor,
                                        topLeft = Offset(currentX, 0f),
                                        size = Size(savingsW, size.height),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Small colored circle paired with a legend label for the cash flow chart. */
@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
                .clearAndSetSemantics {},
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Vertical timeline card displaying recent [ActivityEvent] entries connected by a drawn hairline.
 */
@Composable
private fun RecentActivityCard(
    activities: List<ActivityEvent>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpendWiseSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            Text(
                text = "Recent Activity",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SpendWiseSpacing.xs)
                    .drawBehind {
                        if (activities.size > 1) {
                            val lineX = 5.dp.toPx()
                            drawLine(
                                color = lineColor,
                                start = Offset(lineX, 8.dp.toPx()),
                                end = Offset(lineX, size.height - 8.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                activities.forEach { activity ->
                    val dotColor = when (activity.dotTone) {
                        ActivityDotTone.Primary -> MaterialTheme.colorScheme.primary
                        ActivityDotTone.Secondary -> MaterialTheme.colorScheme.secondary
                        ActivityDotTone.Tertiary -> MaterialTheme.colorScheme.tertiary
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .clearAndSetSemantics {},
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = activity.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = activity.timeAgo,
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Android Studio Compose Preview for [SummaryScreen] populated with sample data. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun SummaryScreenPreview() {
    SpendWiseTheme {
        SummaryScreen(
            monthlySpend = SpendWiseSampleData.BASE_MONTHLY_SPEND,
            remainingBudget = SpendWiseSampleData.MONTHLY_BUDGET - SpendWiseSampleData.BASE_MONTHLY_SPEND,
            groceriesSpend = 842.10,
            cashFlowBars = SpendWiseSampleData.cashFlowBars,
            recentTransactions = SpendWiseSampleData.summaryRecentTransactions,
            recentActivities = SpendWiseSampleData.recentActivities,
            onTransactionClick = {},
            onSeeAllTransactions = {},
        )
    }
}
