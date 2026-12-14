/*
 * Module: FeedScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Primary home Feed tab displaying the personalized user greeting and settings trigger,
 *     live transaction search bar, category filter chips, dynamic budget health dashboard,
 *     recent transactions list, and linked account balances.
 *
 * External Sources / References:
 *     - Jetpack Compose LazyColumn & Material 3: https://developer.android.com/develop/ui/compose/lists
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Feed screen layout and sample state.
 *     - 2026-12-12 (ClaireTingting): Connected dynamic monthly spend and budget percentages.
 *     - 2026-12-13 (Roney Thomas): Refined Material 3 search bar, budget progress cards,
 *                                  Manage Accounts navigation, dynamic userName, and currency.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.ui.components.BudgetHeroCard
import me.roneythomas.spendwise.ui.components.BudgetMetricCard
import me.roneythomas.spendwise.ui.components.SpendWiseAvatar
import me.roneythomas.spendwise.ui.components.SpendWiseFilterChip
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.components.SpendWiseSectionHeader
import me.roneythomas.spendwise.ui.components.TransactionRowCard
import me.roneythomas.spendwise.ui.components.budgetRemainingSemanticColor
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.formatAppCurrency
import me.roneythomas.spendwise.ui.theme.formatAppSignedCurrency
import me.roneythomas.spendwise.ui.theme.tabularNums

/**
 * Home Feed screen combining personalized greeting, search/filter controls, monthly budget
 * summary tiles, recent transactions, and linked account balances.
 */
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
    onResetFilters: () -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onManageAccounts: () -> Unit,
    userName: String = "Jordan",
    onAccountClick: (AccountBalance) -> Unit = { onManageAccounts() },
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val budgetUsedPercent =
        (monthlySpend / SpendWiseSampleData.MONTHLY_BUDGET * 100.0).coerceAtLeast(0.0)

    val budgetRemainingPercent =
        (remainingBudget / SpendWiseSampleData.MONTHLY_BUDGET * 100.0).coerceIn(0.0, 100.0)

    val groceriesPercent = if (monthlySpend > 0) {
        (groceriesSpend / monthlySpend * 100.0).coerceIn(0.0, 100.0)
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
            .statusBarsPadding()
            .displayCutoutPadding(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
    ) {
        // App Bar: Personal greeting beside user's avatar + settings action
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SpendWiseSpacing.lg,
                        end = SpendWiseSpacing.sm,
                        top = SpendWiseSpacing.lg,
                        bottom = SpendWiseSpacing.xs,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = onOpenSettings)
                        .padding(vertical = SpendWiseSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    SpendWiseAvatar(size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SpendWise",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Good morning, $userName",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                }
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.Settings,
                    contentDescription = "Profile and settings",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onOpenSettings,
                )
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
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = SpendWiseSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                items(
                    items = SpendWiseSampleData.feedFilterChips,
                    key = { it },
                ) { chip ->
                    SpendWiseFilterChip(
                        label = chip,
                        selected = selectedFilter == chip,
                        onClick = { onSelectFilter(chip) },
                        semanticsDescription = "Filter transactions by $chip",
                    )
                }
            }
        }

        // 3. Budget Overview Tiles
        item(key = "stat_tiles") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SpendWiseSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
            ) {
                BudgetHeroCard(
                    title = "Monthly Spend",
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
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SpendWiseSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                    ) {
                        Text(
                            text = "No matching transactions",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Try clearing your search or selecting a different category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (searchQuery.isNotBlank() || selectedFilter != "All") {
                            Button(
                                onClick = onResetFilters,
                                modifier = Modifier
                                    .padding(top = SpendWiseSpacing.xs)
                                    .heightIn(min = 48.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Text(
                                    text = "Reset filters",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            items(
                items = filteredTransactions,
                key = { it.id },
            ) { tx ->
                TransactionRowCard(
                    transaction = tx,
                    subtitle = "${tx.category} · ${tx.dateLabel} · ${tx.account}",
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
                )
            }
        }

        // 5. Account Balances Header
        item(key = "accounts_header") {
            SpendWiseSectionHeader(
                title = "Account Balances",
                countBadge = accounts.size,
                actionLabel = "Manage",
                actionIcon = SpendWiseIcons.OpenInNew,
                onActionClick = onManageAccounts,
                modifier = Modifier
                    .padding(top = SpendWiseSpacing.sm)
                    .padding(horizontal = SpendWiseSpacing.lg),
            )
        }

        items(
            items = accounts,
            key = { it.id },
        ) { account ->
            AccountBalanceRowCard(
                account = account,
                onClick = { onAccountClick(account) },
                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
            )
        }
    }
}

/**
 * Pill-shaped search input field with IME search action, focus border highlight, and a
 * 48dp trailing clear button when [query] is non-empty.
 */
@Composable
private fun FeedSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (isFocused) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = SpendWiseSpacing.lg,
                    end = if (query.isNotEmpty()) SpendWiseSpacing.xs else SpendWiseSpacing.lg,
                    top = SpendWiseSpacing.xs,
                    bottom = SpendWiseSpacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            Icon(
                imageVector = SpendWiseIcons.Search,
                contentDescription = null,
                tint = if (isFocused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp),
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search merchants, categories, or accounts",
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = { focusManager.clearFocus() },
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .semantics {
                            contentDescription = "Search merchants, categories, or accounts"
                        },
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = SpendWiseIcons.Close,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Clickable card presenting a linked [AccountBalance] row with emoji badge, institution details,
 * and color-coded signed balance.
 */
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
                        text = account.emoji,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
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
                text = formatAppSignedCurrency(account.balance, showPlusForPositive = false),
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                color = balanceColor,
                maxLines = 1,
            )
        }
    }
}

/** Android Studio Compose Preview for [FeedScreen] populated with sample data. */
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
            onResetFilters = {},
            onTransactionClick = {},
            onSeeAllTransactions = {},
            onManageAccounts = {},
        )
    }
}
