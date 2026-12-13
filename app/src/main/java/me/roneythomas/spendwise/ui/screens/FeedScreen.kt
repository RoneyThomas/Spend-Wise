package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.data.formatSignedCurrency
import me.roneythomas.spendwise.ui.components.SparklineCanvas
import me.roneythomas.spendwise.ui.components.SpendWiseAvatar
import me.roneythomas.spendwise.ui.components.SpendWiseFilterChip
import me.roneythomas.spendwise.ui.components.SpendWiseSectionHeader
import me.roneythomas.spendwise.ui.components.TransactionRowCard
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.tabularNums

@Composable
fun FeedScreen(
    transactions: List<Transaction>,
    accounts: List<AccountBalance>,
    monthlySpend: Double,
    remainingBudget: Double,
    groceriesSpend: Double,
    searchQuery: String,
    selectedFilter: String,
    onSearchQueryChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onManageAccounts: () -> Unit,
    onOpenEmptyState: () -> Unit,
    modifier: Modifier = Modifier,
) {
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

    val filteredTransactions = remember(transactions, searchQuery, selectedFilter) {
        transactions.filter { tx ->
            val matchesFilter = when (selectedFilter) {
                "All" -> true
                "Subscriptions" -> tx.category.equals("Entertainment", ignoreCase = true) ||
                        tx.merchant.contains("Subscription", ignoreCase = true)

                else -> tx.category.equals(selectedFilter, ignoreCase = true)
            }
            val matchesQuery = searchQuery.isBlank() ||
                    tx.merchant.contains(searchQuery, ignoreCase = true) ||
                    tx.category.contains(searchQuery, ignoreCase = true) ||
                    tx.account.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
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
        // App Bar: Personal greeting beside user's avatar
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SpendWiseSpacing.lg,
                        end = SpendWiseSpacing.lg,
                        top = SpendWiseSpacing.lg,
                        bottom = SpendWiseSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                SpendWiseAvatar(size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SpendWise",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Good morning, Jordan",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 1. Search Bar
        item(key = "search_bar") {
            FeedSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
            )
        }

        // 2. Filter Chips
        item(key = "filter_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = SpendWiseSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                SpendWiseSampleData.feedFilterChips.forEach { chip ->
                    SpendWiseFilterChip(
                        label = chip,
                        selected = selectedFilter == chip,
                        onClick = { onSelectFilter(chip) },
                    )
                }
            }
        }

        // 3. Stat Tiles
        item(key = "stat_tiles") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                // Tile 1: Monthly Spend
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
                                text = "Monthly Spend",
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
                                    color = MaterialTheme.colorScheme.error,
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
                                2f to 24f,
                                16f to 20f,
                                28f to 22f,
                                42f to 14f,
                                56f to 16f,
                                70f to 6f,
                            ),
                            viewBoxWidth = 72f,
                            viewBoxHeight = 32f,
                            lineColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(width = 72.dp, height = 32.dp),
                        )
                    }
                }

                // Tiles 2 & 3: 2-column grid
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    // Tile 2: Remaining Budget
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
                                        text = "Remaining Budget",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                                    Text(
                                        text = "%.1f%%".format(budgetRemainingPercent),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = extendedColors.warning,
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
                                    2f to 4f,
                                    28f to 8f,
                                    54f to 10f,
                                    82f to 14f,
                                    118f to 17f,
                                ),
                                viewBoxWidth = 120f,
                                viewBoxHeight = 20f,
                                lineColor = extendedColors.warning,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp),
                            )
                        }
                    }

                    // Tile 3: Groceries Spend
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
                                        text = "Groceries Spend",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                                    Text(
                                        text = "%.1f%%".format(groceriesPercent),
                                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                                        color = extendedColors.success,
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
                                    2f to 16f,
                                    30f to 13f,
                                    60f to 15f,
                                    90f to 8f,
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
                }
            }
        }

        // 4. Recent Transactions Header
        item(key = "recent_header") {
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
            item(key = "empty_filter_banner") {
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
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                    ) {
                        Text(
                            text = "No matching transactions",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Try another filter or inspect the empty transactions state.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenEmptyState,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = "View Empty State",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "recent_list") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SpendWiseSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                ) {
                    filteredTransactions.forEach { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            subtitle = "${tx.category} · ${tx.dateLabel} · ${tx.account}",
                            onClick = { onTransactionClick(tx) },
                        )
                    }
                }
            }
        }

        // 5. Account Balances
        item(key = "accounts_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                SpendWiseSectionHeader(
                    title = "Account Balances",
                    countBadge = 2,
                    actionLabel = "Manage",
                    actionIcon = SpendWiseIcons.OpenInNew,
                    onActionClick = onManageAccounts,
                )
                Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                    accounts.forEach { account ->
                        AccountBalanceRowCard(
                            account = account,
                            onClick = onManageAccounts,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = CircleShape,
            )
            .padding(horizontal = SpendWiseSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
    ) {
        Icon(
            imageVector = SpendWiseIcons.Search,
            contentDescription = "Search",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Search merchants or categories",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { isFocused = it.isFocused },
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(horizontal = SpendWiseSpacing.sm, vertical = SpendWiseSpacing.xs),
        ) {
            Text(
                text = "All accounts · 1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AccountBalanceRowCard(
    account: AccountBalance,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val balanceColor = if (account.balance < 0) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }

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
                        text = account.emoji,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = account.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
            Text(
                text = formatSignedCurrency(account.balance, showPlusForPositive = false),
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                color = balanceColor,
                maxLines = 1,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun FeedScreenPreview() {
    SpendWiseTheme {
        FeedScreen(
            transactions = SpendWiseSampleData.initialTransactions,
            accounts = SpendWiseSampleData.accountBalances,
            monthlySpend = SpendWiseSampleData.BASE_MONTHLY_SPEND,
            remainingBudget = SpendWiseSampleData.MONTHLY_BUDGET - SpendWiseSampleData.BASE_MONTHLY_SPEND,
            groceriesSpend = 890.00,
            searchQuery = "",
            selectedFilter = "All",
            onSearchQueryChange = {},
            onSelectFilter = {},
            onTransactionClick = {},
            onSeeAllTransactions = {},
            onManageAccounts = {},
            onOpenEmptyState = {},
        )
    }
}
