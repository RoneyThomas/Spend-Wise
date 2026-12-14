/*
 * Module: TransactionDetailScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Displays comprehensive details for a single selected transaction, including budget context
 *     metrics, quick Material 3 AssistChip actions (Edit, Receipt, Split, Delete with confirmation),
 *     favorite/share top-bar controls, and a structured property breakdown card.
 *
 * External Sources / References:
 *     - Material 3 TopAppBar & AssistChip: https://developer.android.com/develop/ui/compose/components/chip
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Transaction Detail screen.
 *     - 2026-12-13 (Roney Thomas): Added M3 TopAppBar with Edit action, delete confirmation
 *                                  dialog, AssistChips, and dynamic currency formatting.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.ui.components.SpendWiseDeleteConfirmationDialog
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.formatAppCurrency
import me.roneythomas.spendwise.ui.theme.formatAppSignedCurrency
import me.roneythomas.spendwise.ui.theme.tabularNums

/**
 * Detail view for inspecting a single [Transaction], toggling favorites, sharing, editing,
 * or deleting it with confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionDetailScreen(
    transaction: Transaction,
    monthlySpend: Double,
    remainingBudget: Double,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShare: () -> Unit,
    onReceiptClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors
    var showDeleteDialog by remember { mutableStateOf(false) }

    val amountColor = if (transaction.isIncome) {
        extendedColors.success
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    if (showDeleteDialog) {
        SpendWiseDeleteConfirmationDialog(
            merchantName = transaction.merchant,
            formattedAmount = formatAppSignedCurrency(transaction.amount),
            onConfirm = {
                showDeleteDialog = false
                onDeleteClick()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .displayCutoutPadding()
            .navigationBarsPadding(),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Transaction Detail",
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
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.Edit,
                    contentDescription = "Edit transaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onEditClick,
                )
                SpendWiseIconActionButton(
                    icon = if (transaction.isFavorite) {
                        SpendWiseIcons.FavoriteFilled
                    } else {
                        SpendWiseIcons.FavoriteBorder
                    },
                    contentDescription = if (transaction.isFavorite) {
                        "Remove from favorites"
                    } else {
                        "Add to favorites"
                    },
                    tint = if (transaction.isFavorite) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    onClick = onToggleFavorite,
                )
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.Share,
                    contentDescription = "Share transaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onShare,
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
            // 1. Detail Header Card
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
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                        Text(
                            text = transaction.category,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = transaction.merchant,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = formatAppSignedCurrency(transaction.amount),
                            style = MaterialTheme.typography.headlineMedium.tabularNums(),
                            color = amountColor,
                        )
                    }

                    // 3 Counts: Spent, Remaining, Date
                    Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md)) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        ) {
                            DetailMetricColumn(
                                value = formatAppCurrency(monthlySpend),
                                label = "Monthly Spent",
                                modifier = Modifier.weight(1f),
                            )
                            DetailMetricColumn(
                                value = formatAppCurrency(remainingBudget),
                                label = "Remaining",
                                modifier = Modifier.weight(1f),
                            )
                            DetailMetricColumn(
                                value = transaction.shortDateLabel,
                                label = "Date",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Action Chips (48dp M3 AssistChips, wraps gracefully on large fonts)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                    ) {
                        DetailActionChip(
                            label = "Edit",
                            icon = SpendWiseIcons.Edit,
                            iconTint = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            onClick = onEditClick,
                        )
                        DetailActionChip(
                            label = "Receipt",
                            icon = SpendWiseIcons.ReceiptLong,
                            iconTint = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            onClick = onReceiptClick,
                        )
                        DetailActionChip(
                            label = "Split",
                            icon = SpendWiseIcons.CallSplit,
                            iconTint = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            onClick = onEditClick,
                        )
                        DetailActionChip(
                            label = "Delete",
                            icon = SpendWiseIcons.Delete,
                            iconTint = MaterialTheme.colorScheme.error,
                            labelColor = MaterialTheme.colorScheme.error,
                            borderColor = MaterialTheme.colorScheme.error,
                            onClick = { showDeleteDialog = true },
                        )
                    }
                }
            }

            // 2. Property List: Transaction Information
            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm)) {
                Text(
                    text = "Transaction Information",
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
                        DetailPropertyRow(
                            label = "Date",
                            value = transaction.dateLabel,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailPropertyRow(
                            label = "Account",
                            value = transaction.account,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailPropertyRow(
                            label = "Status",
                            value = transaction.status,
                            valueColor = extendedColors.success,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailPropertyRow(
                            label = "Split",
                            value = transaction.splitInfo,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailPropertyRow(
                            label = "Reference",
                            value = transaction.reference,
                            valueColor = MaterialTheme.colorScheme.onSurface,
                            tabularNums = true,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailPropertyRow(
                            label = "Receipt",
                            value = transaction.receiptLabel,
                            valueColor = MaterialTheme.colorScheme.primary,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DetailPropertyRow(
                            label = "Notes",
                            value = transaction.notes.ifBlank { "No notes" },
                            valueColor = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

/** Compact metric column displaying a primary tabular [value] above a descriptive [label]. */
@Composable
private fun DetailMetricColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabularNums(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Styled Material 3 [AssistChip] button used for quick transaction actions. */
@Composable
private fun DetailActionChip(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    labelColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = labelColor,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        shape = MaterialTheme.shapes.small,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = labelColor,
            leadingIconContentColor = iconTint,
        ),
        border = BorderStroke(1.dp, borderColor),
    )
}

/** Key-value row rendering a single metadata attribute inside the Transaction Information card. */
@Composable
private fun DetailPropertyRow(
    label: String,
    value: String,
    valueColor: Color,
    tabularNums: Boolean = false,
) {
    val valueStyle = if (tabularNums) {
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
            modifier = Modifier.weight(1f),
        )
    }
}

/** Android Studio Compose Preview for [TransactionDetailScreen]. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun TransactionDetailScreenPreview() {
    SpendWiseTheme {
        TransactionDetailScreen(
            transaction = SpendWiseSampleData.initialTransactions.first()
                .copy(account = "Checking"),
            monthlySpend = SpendWiseSampleData.BASE_MONTHLY_SPEND,
            remainingBudget = SpendWiseSampleData.MONTHLY_BUDGET - SpendWiseSampleData.BASE_MONTHLY_SPEND,
            onBack = {},
            onToggleFavorite = {},
            onShare = {},
            onReceiptClick = {},
            onEditClick = {},
            onDeleteClick = {},
        )
    }
}
