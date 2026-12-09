package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.ui.components.SpendWiseDropdownField
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.tabularNums
import java.util.Locale
import kotlin.math.abs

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
    var amountText by remember(transaction.id) {
        mutableStateOf(String.format(Locale.US, "%.2f", abs(transaction.amount)))
    }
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

    val extendedColors = SpendWiseThemeTokens.extendedColors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 104.dp),
    ) {
        // App Bar: No trailing controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = SpendWiseSpacing.lg,
                    end = SpendWiseSpacing.lg,
                    top = SpendWiseSpacing.lg,
                    bottom = SpendWiseSpacing.md,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
        ) {
            SpendWiseIconActionButton(
                icon = SpendWiseIcons.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
            )
            Text(
                text = "Edit Transaction",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SpendWiseSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
        ) {
            // 1. Property List: Monthly Budget Summary
            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                Text(
                    text = "Monthly Budget Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        BudgetSummaryRow("Monthly Budget", formatCurrency(monthlyBudget), tabular = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BudgetSummaryRow("Total Spent", formatCurrency(monthlySpend), tabular = true)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BudgetSummaryRow(
                            label = "Remaining Budget",
                            value = formatCurrency(remainingBudget),
                            valueColor = extendedColors.success,
                            tabular = true,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BudgetSummaryRow("Top Spending Category", "Groceries")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        BudgetSummaryRow("Primary Account", "Credit Card")
                    }
                }
            }

            // 2. Form: Edit Transaction
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpendWiseSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
                ) {
                    Text(
                        text = "Edit Transaction",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    EditOutlinedInputField(
                        label = "Merchant",
                        value = merchant,
                        onValueChange = { merchant = it },
                        helperText = "Specify where money was spent",
                    )

                    EditOutlinedInputField(
                        label = "Amount",
                        value = amountText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() || it == '.' }) {
                                amountText = input
                            }
                        },
                        helperText = "Adjust total spent",
                        leadingPrefix = "$",
                        keyboardType = KeyboardType.Decimal,
                        tabularNums = true,
                    )

                    SpendWiseDropdownField(
                        label = "Category",
                        value = category,
                        options = SpendWiseSampleData.categories.filterNot { it == "Income" },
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

            // 3. Action Bar: sits in the flow, buttons sized to content, right aligned
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = SpendWiseSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                ) {
                    SpendWiseIconActionButton(
                        icon = SpendWiseIcons.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = onBack,
                    )
                    Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                    Text(
                        text = formatCurrency(monthlySpend),
                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onDelete,
                        modifier = Modifier.height(40.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = SpendWiseSpacing.md, vertical = 0.dp),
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
                            val parsed = amountText.toDoubleOrNull() ?: abs(transaction.amount)
                            onSave(
                                merchant.ifBlank { transaction.merchant },
                                parsed,
                                category,
                                paymentMethod,
                            )
                        },
                        modifier = Modifier.height(40.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = SpendWiseSpacing.lg, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            text = "Save Transaction",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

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
            .padding(horizontal = SpendWiseSpacing.lg, vertical = SpendWiseSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = valueStyle,
            color = valueColor,
        )
    }
}

@Composable
private fun EditOutlinedInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    helperText: String,
    leadingPrefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    tabularNums: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val textStyle = if (tabularNums) {
        MaterialTheme.typography.bodyLarge.tabularNums()
    } else {
        MaterialTheme.typography.bodyLarge
    }

    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = if (focused) 1.5.dp else 1.dp,
                    color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = MaterialTheme.shapes.extraSmall,
                )
                .padding(horizontal = SpendWiseSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
        ) {
            if (leadingPrefix != null) {
                Text(
                    text = leadingPrefix,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        Text(
            text = helperText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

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
