package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.tabularNums
import me.roneythomas.spendwise.data.formatSignedCurrency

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
                contentDescription = "Back to Feed",
                onClick = onBack,
            )
            Text(
                text = "Transaction Detail",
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
            // 1. Detail Header (no image; icon buttons only; 3 counts)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onEditClick),
                        ) {
                            Text(
                                text = transaction.merchant,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            // Display the actual transaction amount.
                            Text(
                                text = formatSignedCurrency(transaction.amount),
                                style = MaterialTheme.typography.headlineMedium.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = transaction.category,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SpendWiseIconActionButton(
                                icon = if (transaction.isFavorite) {
                                    SpendWiseIcons.FavoriteFilled
                                } else {
                                    SpendWiseIcons.FavoriteBorder
                                },
                                contentDescription = "Save transaction",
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
                        }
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
                                value = formatCurrency(monthlySpend),
                                label = "Spent",
                                modifier = Modifier.weight(1f),
                            )
                            DetailMetricColumn(
                                value = formatCurrency(remainingBudget),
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

                    // Action Icon Chips: receipt · split · delete
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DetailActionChip(
                            label = "Receipt",
                            icon = SpendWiseIcons.ReceiptLong,
                            iconTint = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            onClick = onReceiptClick,
                        )
                        DetailActionChip(
                            label = "Split",
                            icon = SpendWiseIcons.CallSplit,
                            iconTint = MaterialTheme.colorScheme.primary,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            onClick = onEditClick,
                        )
                        DetailActionChip(
                            label = "Delete",
                            icon = SpendWiseIcons.Delete,
                            iconTint = MaterialTheme.colorScheme.error,
                            labelColor = MaterialTheme.colorScheme.error,
                            borderColor = MaterialTheme.colorScheme.error,
                            onClick = onDeleteClick,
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
                )
                Surface(
                    onClick = onEditClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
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

@Composable
private fun DetailMetricColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabularNums(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DetailActionChip(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    labelColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.height(32.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SpendWiseSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
            )
        }
    }
}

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
            .padding(horizontal = SpendWiseSpacing.lg, vertical = SpendWiseSpacing.md),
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
