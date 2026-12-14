/*
 * Module: ManageAccountsScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Account management screen enabling users to view live Total Net Worth (Assets vs. Debt),
 *     edit and save balances for all linked financial accounts with Balance (+)/Owed (-) toggles,
 *     and add new accounts persisted in Room.
 *
 * External Sources / References:
 *     - Material 3 Segmented Buttons & TextFields: https://developer.android.com/develop/ui/compose/components
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Created ManageAccountsScreen with inline editors, Net Worth
 *                                  summary, AddAccountDialog, and dynamic currency support.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.AccountBalance
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.formatAppCurrency
import me.roneythomas.spendwise.ui.theme.formatAppSignedCurrency
import me.roneythomas.spendwise.ui.theme.tabularNums
import java.util.Locale
import kotlin.math.abs

/**
 * Local form draft tracking the unsigned input text and positive/owed sign flag for an account.
 */
private data class AccountBalanceDraft(
    val amountText: String,
    val isLiability: Boolean,
) {
    /** Parses this draft into a signed [Double] balance, or `null` if the text is invalid. */
    fun toSignedBalance(): Double? {
        val parsed = amountText.replace(",", "").trim().toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed < 0.0) return null
        return if (isLiability && parsed > 0.0) -parsed else parsed
    }
}

/**
 * Screen for viewing live net worth, editing linked account balances in place, and adding
 * new accounts to Room persistence.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageAccountsScreen(
    accounts: List<AccountBalance>,
    initialAccountId: String? = null,
    onBack: () -> Unit,
    onSaveBalances: (Map<String, Double>) -> Unit,
    onAddAccount: (name: String, subtitle: String, emoji: String, initialBalance: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors
    val listState = rememberLazyListState()
    var showAddDialog by remember { mutableStateOf(false) }

    val drafts = remember { mutableStateMapOf<String, AccountBalanceDraft>() }

    // Seed drafts for any newly loaded or newly added accounts without clobbering unsaved edits.
    LaunchedEffect(accounts) {
        accounts.forEach { account ->
            if (account.id !in drafts) {
                drafts[account.id] = AccountBalanceDraft(
                    amountText = String.format(Locale.US, "%.2f", abs(account.balance)),
                    isLiability = account.balance < 0.0,
                )
            }
        }
    }

    // Scroll to the tapped account card if the user opened Manage Accounts from a specific row.
    LaunchedEffect(initialAccountId, accounts.size) {
        if (initialAccountId != null) {
            val idx = accounts.indexOfFirst { it.id == initialAccountId }
            if (idx >= 0) {
                // +1 accounts for the Net Worth summary card at index 0
                listState.animateScrollToItem(idx + 1)
            }
        }
    }

    fun resetAllDrafts() {
        accounts.forEach { account ->
            drafts[account.id] = AccountBalanceDraft(
                amountText = String.format(Locale.US, "%.2f", abs(account.balance)),
                isLiability = account.balance < 0.0,
            )
        }
    }

    // Compute live projected Net Worth, Assets, Liabilities, validation, and dirty state
    val resolvedBalances: Map<String, Double?> = accounts.associate { account ->
        val draft = drafts[account.id]
        account.id to if (draft != null) draft.toSignedBalance() else account.balance
    }
    val hasErrors = resolvedBalances.values.any { it == null }
    val modifiedBalances: Map<String, Double> = buildMap {
        accounts.forEach { account ->
            val candidate = resolvedBalances[account.id] ?: return@forEach
            if (abs(candidate - account.balance) > 0.0001) {
                put(account.id, candidate)
            }
        }
    }
    val hasChanges = modifiedBalances.isNotEmpty()

    val effectiveValues = accounts.map { account ->
        resolvedBalances[account.id] ?: account.balance
    }
    val totalAssets = effectiveValues.filter { it > 0.0 }.sum()
    val totalDebt = effectiveValues.filter { it < 0.0 }.sumOf { abs(it) }
    val netWorth = totalAssets - totalDebt

    if (showAddDialog) {
        AddAccountDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, subtitle, emoji, initialBalance ->
                showAddDialog = false
                onAddAccount(name, subtitle, emoji, initialBalance)
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .displayCutoutPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Manage Accounts",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.ArrowBack,
                    contentDescription = "Navigate back",
                    onClick = onBack,
                )
            },
            actions = {
                TextButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .padding(end = SpendWiseSpacing.sm)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = SpendWiseIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = SpendWiseSpacing.lg,
                end = SpendWiseSpacing.lg,
                top = SpendWiseSpacing.sm,
                bottom = SpendWiseSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            // 1. Live Net Worth Summary Card
            item(key = "net_worth_summary") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {},
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SpendWiseSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                        ) {
                            Text(
                                text = "Total Net Worth",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.semantics { heading() },
                            )
                            if (hasChanges) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondaryContainer)
                                        .padding(horizontal = SpendWiseSpacing.sm, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "${modifiedBalances.size} unsaved",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }

                        Text(
                            text = formatAppSignedCurrency(netWorth, showPlusForPositive = false),
                            style = MaterialTheme.typography.headlineMedium.tabularNums(),
                            color = if (netWorth < 0.0) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Assets",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = formatAppCurrency(totalAssets),
                                    style = MaterialTheme.typography.titleMedium.tabularNums(),
                                    color = extendedColors.success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Debt / Owed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = if (totalDebt > 0.0) "-${formatAppCurrency(totalDebt)}" else formatAppCurrency(
                                        0.0
                                    ),
                                    style = MaterialTheme.typography.titleMedium.tabularNums(),
                                    color = if (totalDebt > 0.0) {
                                        MaterialTheme.colorScheme.error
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
            }

            // 2. Editable Account Cards
            itemsIndexed(
                items = accounts,
                key = { _, account -> account.id },
            ) { index, account ->
                val draft = drafts[account.id] ?: AccountBalanceDraft(
                    amountText = String.format(Locale.US, "%.2f", abs(account.balance)),
                    isLiability = account.balance < 0.0,
                )
                val parsedSigned = draft.toSignedBalance()
                val isError = parsedSigned == null
                val delta = if (parsedSigned != null) parsedSigned - account.balance else 0.0
                val isModified = abs(delta) > 0.0001
                val isHighlighted = account.id == initialAccountId

                EditableAccountBalanceCard(
                    account = account,
                    amountText = draft.amountText,
                    isLiability = draft.isLiability,
                    isError = isError,
                    delta = if (isModified) delta else null,
                    isHighlighted = isHighlighted,
                    isLastItem = index == accounts.lastIndex,
                    onAmountChange = { input ->
                        if (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' }) {
                            drafts[account.id] = draft.copy(amountText = input)
                        }
                    },
                    onLiabilityChange = { liability ->
                        drafts[account.id] = draft.copy(isLiability = liability)
                    },
                )
            }
        }

        // 3. Sticky Bottom Action Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SpendWiseSpacing.lg, vertical = SpendWiseSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = ::resetAllDrafts,
                        enabled = hasChanges,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (hasChanges) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            },
                        ),
                        contentPadding = PaddingValues(
                            horizontal = SpendWiseSpacing.md,
                            vertical = SpendWiseSpacing.sm,
                        ),
                    ) {
                        Text(
                            text = "Reset",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Button(
                        onClick = {
                            if (!hasErrors && modifiedBalances.isNotEmpty()) {
                                onSaveBalances(modifiedBalances)
                            }
                        },
                        enabled = hasChanges && !hasErrors,
                        modifier = Modifier
                            .weight(1.5f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(
                            horizontal = SpendWiseSpacing.lg,
                            vertical = SpendWiseSpacing.sm,
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            text = "Save Balances",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Editable card for a single [AccountBalance] featuring an amount [OutlinedTextField],
 * live change delta badge, and a Material 3 [SingleChoiceSegmentedButtonRow] sign toggle.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditableAccountBalanceCard(
    account: AccountBalance,
    amountText: String,
    isLiability: Boolean,
    isError: Boolean,
    delta: Double?,
    isHighlighted: Boolean,
    isLastItem: Boolean,
    onAmountChange: (String) -> Unit,
    onLiabilityChange: (Boolean) -> Unit,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors
    val borderColor = when {
        isError -> MaterialTheme.colorScheme.error
        isHighlighted || delta != null -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (isHighlighted || delta != null) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpendWiseSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            style = MaterialTheme.typography.titleMedium,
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

                if (delta != null) {
                    Spacer(modifier = Modifier.width(SpendWiseSpacing.sm))
                    val deltaColor =
                        if (delta > 0.0) extendedColors.success else MaterialTheme.colorScheme.error
                    Text(
                        text = formatAppSignedCurrency(delta),
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = deltaColor,
                        maxLines = 1,
                    )
                }
            }

            val currencySymbol = SpendWiseThemeTokens.currency.symbol
            OutlinedTextField(
                value = amountText,
                onValueChange = onAmountChange,
                singleLine = true,
                isError = isError,
                label = { Text("Current Balance") },
                prefix = {
                    Text(
                        text = if (isLiability) "-$currencySymbol" else currencySymbol,
                        style = MaterialTheme.typography.bodyLarge.tabularNums(),
                        color = if (isLiability) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                supportingText = {
                    Text(
                        text = if (isError) {
                            "Enter a valid amount (e.g., 1250.00)"
                        } else {
                            "Saved: ${
                                formatAppSignedCurrency(
                                    account.balance,
                                    showPlusForPositive = false
                                )
                            }"
                        },
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.tabularNums(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = if (isLastItem) ImeAction.Done else ImeAction.Next,
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isLiability,
                    onClick = { onLiabilityChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Text(
                        text = "Balance (+)",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = isLiability,
                    onClick = { onLiabilityChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.errorContainer,
                        activeContentColor = MaterialTheme.colorScheme.onErrorContainer,
                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) {
                    Text(
                        text = "Owed (-)",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Modal [AlertDialog] allowing the user to define and persist a new financial account.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, subtitle: String, emoji: String, initialBalance: Double) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("0.00") }
    var isLiability by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Add Account",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    singleLine = true,
                    isError = nameError,
                    label = { Text("Account Name *") },
                    placeholder = { Text("e.g., High-Yield Savings") },
                    supportingText = if (nameError) {
                        { Text("Enter an account name") }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    singleLine = true,
                    label = { Text("Institution / Notes") },
                    placeholder = { Text("e.g., Ally Bank · •••• 3410") },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (input.count { it == '.' } <= 1 && input.all { it.isDigit() || it == '.' }) {
                            amountText = input
                            amountError = false
                        }
                    },
                    singleLine = true,
                    isError = amountError,
                    label = { Text("Starting Balance *") },
                    prefix = {
                        val symbol = SpendWiseThemeTokens.currency.symbol
                        Text(
                            text = if (isLiability) "-$symbol" else symbol,
                            style = MaterialTheme.typography.bodyLarge.tabularNums(),
                        )
                    },
                    supportingText = if (amountError) {
                        { Text("Enter a valid number") }
                    } else {
                        null
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.tabularNums(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isLiability,
                        onClick = { isLiability = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    ) {
                        Text("Balance (+)", maxLines = 1)
                    }
                    SegmentedButton(
                        selected = isLiability,
                        onClick = { isLiability = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    ) {
                        Text("Owed (-)", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    val parsed = amountText.trim().toDoubleOrNull()
                    nameError = trimmedName.isEmpty()
                    amountError = parsed == null || !parsed.isFinite() || parsed < 0.0
                    if (!nameError && !amountError && parsed != null) {
                        val signedBalance = if (isLiability && parsed > 0.0) -parsed else parsed
                        val emoji = if (isLiability) "\uD83D\uDCB3" else "\uD83C\uDFE6"
                        onConfirm(
                            trimmedName,
                            subtitle.trim()
                                .ifBlank { if (isLiability) "Credit Account" else "Cash & Bank" },
                            emoji,
                            signedBalance,
                        )
                    }
                },
            ) {
                Text("Add Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/** Android Studio Compose Preview for [ManageAccountsScreen] highlighting Credit Card. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun ManageAccountsScreenPreview() {
    SpendWiseTheme {
        ManageAccountsScreen(
            accounts = SpendWiseSampleData.accountBalances,
            initialAccountId = "acc-2",
            onBack = {},
            onSaveBalances = {},
            onAddAccount = { _, _, _, _ -> },
        )
    }
}
