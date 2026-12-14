/*
 * Module: EditTransactionScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Transaction editing screen presenting validated Material 3 form inputs first, a live
 *     Monthly Budget Impact preview card below, and a sticky Delete/Save Changes bottom bar
 *     with destructive confirmation dialog protection.
 *
 * External Sources / References:
 *     - Material 3 OutlinedTextField & Dialogs: https://developer.android.com/develop/ui/compose/components
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Edit Transaction screen.
 *     - 2026-12-13 (Roney Thomas): Reordered form-first layout, added live budget impact preview,
 *                                  sticky action bar, delete dialog, and dynamic app currency.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.ui.components.SpendWiseDeleteConfirmationDialog
import me.roneythomas.spendwise.ui.components.SpendWiseDropdownField
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.components.budgetRemainingSemanticColor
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
 * Form screen for modifying an existing [Transaction]'s merchant, amount, category, or
 * payment method while previewing its real-time impact on the monthly budget.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditTransactionScreen(
    transaction: Transaction,
    monthlyBudget: Double,
    monthlySpend: Double,
    remainingBudget: Double,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onSave: (merchant: String, amount: Double, category: String, paymentMethod: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var merchant by remember(transaction.id) { mutableStateOf(transaction.merchant) }
    var merchantError by remember(transaction.id) { mutableStateOf(false) }

    var amountText by remember(transaction.id) {
        mutableStateOf(String.format(Locale.US, "%.2f", abs(transaction.amount)))
    }
    var amountError by remember(transaction.id) { mutableStateOf(false) }

    var category by remember(transaction.id) {
        mutableStateOf(
            if (transaction.category in SpendWiseSampleData.categories) {
                transaction.category
            } else {
                "Groceries"
            },
        )
    }
    var paymentMethod by remember(transaction.id) {
        mutableStateOf(
            if (transaction.account in SpendWiseSampleData.paymentMethods) {
                transaction.account
            } else {
                "Credit Card"
            },
        )
    }

    var showDeleteDialog by remember { mutableStateOf(false) }

    // Live projected budget impact based on edited values
    val parsedAmount = amountText.toDoubleOrNull()
    val oldExpenseContribution = if (transaction.amount < 0) abs(transaction.amount) else 0.0
    val newExpenseContribution = if (category.equals("Income", ignoreCase = true)) {
        0.0
    } else {
        parsedAmount ?: oldExpenseContribution
    }
    val projectedSpend = (monthlySpend - oldExpenseContribution + newExpenseContribution).coerceAtLeast(0.0)
    val projectedRemaining = if (parsedAmount == null && category == transaction.category) {
        remainingBudget
    } else {
        (monthlyBudget - projectedSpend).coerceAtLeast(0.0)
    }
    val projectedRemainingPercent = if (monthlyBudget > 0) {
        (projectedRemaining / monthlyBudget * 100.0).coerceIn(0.0, 100.0)
    } else {
        0.0
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    )

    if (showDeleteDialog) {
        SpendWiseDeleteConfirmationDialog(
            merchantName = transaction.merchant,
            formattedAmount = formatAppSignedCurrency(transaction.amount),
            onConfirm = {
                showDeleteDialog = false
                onDelete()
            },
            onDismiss = { showDeleteDialog = false },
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
                    text = "Edit Transaction",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            navigationIcon = {
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.ArrowBack,
                    contentDescription = "Navigate back",
                    onClick = onBack,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpendWiseSpacing.lg)
                .padding(top = SpendWiseSpacing.sm, bottom = SpendWiseSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
        ) {
            // 1. Primary Task First: Edit Transaction Form
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                        text = "Transaction Details",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )

                    OutlinedTextField(
                        value = merchant,
                        onValueChange = {
                            merchant = it
                            merchantError = false
                        },
                        singleLine = true,
                        isError = merchantError,
                        label = { Text("Merchant") },
                        supportingText = {
                            Text(
                                text = if (merchantError) {
                                    "Enter a merchant name"
                                } else {
                                    "Where money was spent or received"
                                },
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        colors = fieldColors,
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
                        label = { Text("Amount") },
                        prefix = {
                            Text(
                                text = SpendWiseThemeTokens.currency.symbol,
                                style = MaterialTheme.typography.bodyLarge.tabularNums(),
                            )
                        },
                        supportingText = {
                            Text(
                                text = if (amountError) {
                                    "Enter a valid amount greater than 0"
                                } else {
                                    "Transaction total"
                                },
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.tabularNums(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done,
                        ),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    SpendWiseDropdownField(
                        label = "Category",
                        value = category,
                        options = SpendWiseSampleData.categories,
                        helperText = "Categorize for monthly limits",
                        onOptionSelected = { category = it },
                    )

                    SpendWiseDropdownField(
                        label = "Payment Method",
                        value = paymentMethod,
                        options = SpendWiseSampleData.paymentMethods,
                        helperText = "Source account",
                        onOptionSelected = { paymentMethod = it },
                    )
                }
            }

            // 2. Secondary Context: Live Budget Impact
            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                Text(
                    text = "Monthly Budget Impact",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        BudgetSummaryRow("Monthly Budget", formatAppCurrency(monthlyBudget), tabular = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BudgetSummaryRow("Projected Spent", formatAppCurrency(projectedSpend), tabular = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BudgetSummaryRow(
                            label = "Projected Remaining",
                            value = formatAppCurrency(projectedRemaining),
                            valueColor = budgetRemainingSemanticColor(projectedRemainingPercent),
                            tabular = true,
                        )
                    }
                }
            }
        }

        // 3. Clean Sticky Bottom Action Bar (no duplicate Back button)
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
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(
                            horizontal = SpendWiseSpacing.md,
                            vertical = SpendWiseSpacing.sm,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Button(
                        onClick = {
                            val trimmedMerchant = merchant.trim()
                            val parsed = amountText.toDoubleOrNull()
                            merchantError = trimmedMerchant.isEmpty()
                            amountError = parsed == null || !parsed.isFinite() || parsed <= 0.0
                            if (!merchantError && !amountError && parsed != null) {
                                onSave(
                                    trimmedMerchant,
                                    parsed,
                                    category,
                                    paymentMethod,
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1.4f)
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
                            text = "Save Changes",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

/** Label-value row displayed inside the Monthly Budget Impact summary card. */
@Composable
private fun BudgetSummaryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    tabular: Boolean = false,
) {
    val valueStyle = if (tabular) {
        MaterialTheme.typography.titleSmall.tabularNums()
    } else {
        MaterialTheme.typography.titleSmall
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SpendWiseSpacing.lg, vertical = SpendWiseSpacing.md)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
        Text(
            text = value,
            style = valueStyle,
            color = valueColor,
            textAlign = TextAlign.End,
        )
    }
}

/** Android Studio Compose Preview for [EditTransactionScreen]. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun EditTransactionScreenPreview() {
    SpendWiseTheme {
        EditTransactionScreen(
            transaction = SpendWiseSampleData.initialTransactions.first().copy(merchant = "Trader Joes"),
            monthlyBudget = SpendWiseSampleData.MONTHLY_BUDGET,
            monthlySpend = SpendWiseSampleData.BASE_MONTHLY_SPEND,
            remainingBudget = SpendWiseSampleData.MONTHLY_BUDGET - SpendWiseSampleData.BASE_MONTHLY_SPEND,
            onBack = {},
            onDelete = {},
            onSave = { _, _, _, _ -> },
        )
    }
}
