package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.ActivityDotTone
import me.roneythomas.spendwise.data.ActivityEvent
import me.roneythomas.spendwise.data.CashFlowBar
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.ui.components.SparklineCanvas
import me.roneythomas.spendwise.ui.components.SpendWiseFilterChip
import me.roneythomas.spendwise.ui.components.SpendWiseSectionHeader
import me.roneythomas.spendwise.ui.components.TransactionRowCard
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.tabularNums
import kotlin.compareTo
import kotlin.div
import kotlin.times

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
    val extendedColors = SpendWiseThemeTokens.extendedColors

    // Calculate dashboard percentages.
    val budgetUsedPercent =
        monthlySpend / SpendWiseSampleData.MONTHLY_BUDGET * 100

    val budgetRemainingPercent =
        remainingBudget / SpendWiseSampleData.MONTHLY_BUDGET * 100

    val groceriesPercent = if (monthlySpend > 0) {
        groceriesSpend / monthlySpend * 100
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
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
    ) {
        // App Bar: Large bold page title at top left
        item(key = "header") {
            Text(
                text = "Summary",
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

        // 1. Filter Chips
        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = SpendWiseSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                SpendWiseSampleData.summaryFilterChips.forEach { chip ->
                    SpendWiseFilterChip(
                        label = chip,
                        selected = selectedFilter == chip,
                        onClick = { selectedFilter = chip },
                    )
                }
            }
        }

        // 2. Stat Tiles
        item(key = "stat_tiles") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                // Total Spend
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shadowElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SpendWiseSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                        ) {
                            Text(
                                text = "Total Spend",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = formatCurrency(monthlySpend),
                                style = MaterialTheme.typography.headlineSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                            ) {
                                Text(
                                    text = "%.1f%%".format(budgetUsedPercent),
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = extendedColors.success,
                                )
                                Text(
                                    text = "of budget used",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
                        SparklineCanvas(
                            points = listOf(
                                2f to 8f,
                                18f to 12f,
                                34f to 10f,
                                50f to 18f,
                                70f to 24f,
                            ),
                            viewBoxWidth = 72f,
                            viewBoxHeight = 32f,
                            lineColor = extendedColors.success,
                            modifier = Modifier.size(width = 72.dp, height = 32.dp),
                        )
                    }
                }

                // Remaining & Groceries 2-column grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    // Remaining
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shadowElevation = 1.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(SpendWiseSpacing.md),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Remaining",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "%.1f%%".format(budgetRemainingPercent),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = extendedColors.success,
                                    )
                                }
                                Text(
                                    text = formatCurrency(remainingBudget),
                                    style = MaterialTheme.typography.titleLarge.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "of budget remaining",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(SpendWiseSpacing.sm))
                            SparklineCanvas(
                                points = listOf(
                                    2f to 16f,
                                    32f to 14f,
                                    64f to 10f,
                                    92f to 8f,
                                    118f to 4f,
                                ),
                                viewBoxWidth = 120f,
                                viewBoxHeight = 20f,
                                lineColor = extendedColors.success,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp),
                            )
                        }
                    }

                    // Groceries
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shadowElevation = 1.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(SpendWiseSpacing.md),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Groceries",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "%.1f%%".format(groceriesPercent),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = extendedColors.warning,
                                    )
                                }
                                Text(
                                    text = formatCurrency(groceriesSpend),
                                    style = MaterialTheme.typography.titleLarge.tabularNums(),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "of monthly spending",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(SpendWiseSpacing.sm))
                            SparklineCanvas(
                                points = listOf(
                                    2f to 15f,
                                    30f to 12f,
                                    60f to 14f,
                                    90f to 7f,
                                    118f to 5f,
                                ),
                                viewBoxWidth = 120f,
                                viewBoxHeight = 20f,
                                lineColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp),
                            )
                        }
                    }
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

        // 4. List: Recent Transactions
        item(key = "recent_transactions") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                SpendWiseSectionHeader(
                    title = "Recent Transactions",
                    countBadge = filteredTransactions.size,
                    actionLabel = "See all",
                    actionIcon = SpendWiseIcons.ChevronRight,
                    onActionClick = onSeeAllTransactions,
                )
                Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                    filteredTransactions.forEach { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            subtitle = "${tx.category} · ${tx.account} · ${tx.dateLabel}",
                            onClick = { onTransactionClick(tx) },
                        )
                    }
                }
            }
        }

        // 5. Activity Timeline
        item(key = "recent_activity") {
            RecentActivityCard(
                activities = recentActivities,
                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
            )
        }
    }
}

@Composable
private fun MonthlyCashFlowCard(
    bars: List<CashFlowBar>,
    modifier: Modifier = Modifier,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpendWiseSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "Monthly Cash Flow",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "December 2026",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot("Checking", MaterialTheme.colorScheme.primary)
                    LegendDot("Credit Card", MaterialTheme.colorScheme.tertiary)
                    LegendDot("Savings", extendedColors.success)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md)) {
                bars.forEach { bar ->
                    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = bar.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = formatCurrency(bar.amount),
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = if (bar.isSuccessValue) {
                                    extendedColors.success
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        ) {
                            if (bar.checkingFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(bar.checkingFraction)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                            if (bar.creditCardFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(bar.creditCardFraction)
                                        .background(MaterialTheme.colorScheme.tertiary),
                                )
                            }
                            if (bar.savingsFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .weight(bar.savingsFraction)
                                        .background(extendedColors.success),
                                )
                            }
                            val remaining = (1f - bar.checkingFraction - bar.creditCardFraction - bar.savingsFraction)
                                .coerceAtLeast(0f)
                            if (remaining > 0.001f) {
                                Spacer(modifier = Modifier.weight(remaining))
                            }
                        }
                    }
                }
            }
        }
    }
}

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
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RecentActivityCard(
    activities: List<ActivityEvent>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SpendWiseSpacing.xs)
                    .drawBehind {
                        val lineX = 5.dp.toPx()
                        drawLine(
                            color = lineColor,
                            start = Offset(lineX, 6.dp.toPx()),
                            end = Offset(lineX, size.height - 6.dp.toPx()),
                            strokeWidth = 1.dp.toPx(),
                        )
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Column(modifier = Modifier.weight(1f)) {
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
