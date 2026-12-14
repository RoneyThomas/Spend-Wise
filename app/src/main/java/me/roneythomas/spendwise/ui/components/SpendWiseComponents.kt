/*
 * Module: SpendWiseComponents.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Reusable Material Design 3 UI component library for SpendWise, including the bottom
 *     NavigationBar, FloatingActionButton, FilterChip, section headers, semantic budget cards,
 *     transaction rows, avatar canvas, ExposedDropdownMenuBox field, accessible icon buttons,
 *     and delete confirmation AlertDialog.
 *
 * External Sources / References:
 *     - Material 3 Compose Components: https://developer.android.com/develop/ui/compose/components
 *     - Compose Accessibility Guidelines: https://developer.android.com/develop/ui/compose/accessibility
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial shared UI components.
 *     - 2026-12-13 (Roney Thomas): Upgraded to genuine M3 NavigationBar, FilterChip, IconButton,
 *                                  ExposedDropdownMenuBox, BudgetHeroCard, and dynamic currency.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SpendWiseTab
import me.roneythomas.spendwise.data.Transaction
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseExtendedColors
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseThemeTokens
import me.roneythomas.spendwise.ui.theme.formatAppCurrency
import me.roneythomas.spendwise.ui.theme.formatAppSignedCurrency
import me.roneythomas.spendwise.ui.theme.tabularNums

/**
 * Material 3 bottom [NavigationBar] switching between top-level tabs (`Feed`, `Summary`, `Timeline`).
 */
@Composable
fun SpendWiseBottomNavBar(
    selectedTab: SpendWiseTab,
    onSelectTab: (SpendWiseTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
        ) {
            SpendWiseTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val icon = when (tab) {
                    SpendWiseTab.Feed -> if (isSelected) SpendWiseIcons.ReceiptLongFilled else SpendWiseIcons.ReceiptLong
                    SpendWiseTab.Summary -> SpendWiseIcons.DonutSmall
                    SpendWiseTab.Timeline -> SpendWiseIcons.CalendarMonth
                }
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

/**
 * Primary [FloatingActionButton] displayed on top-level tabs to open the Add Expense workflow.
 */
@Composable
fun SpendWiseFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 8.dp,
        ),
    ) {
        Icon(
            imageVector = SpendWiseIcons.Add,
            contentDescription = "Add expense",
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Styled Material 3 [FilterChip] with an animated selection checkmark and optional TalkBack description.
 */
@Composable
fun SpendWiseFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    semanticsDescription: String? = null,
) {
    val chipModifier = if (semanticsDescription != null) {
        modifier.semantics { contentDescription = semanticsDescription }
    } else {
        modifier
    }

    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = chipModifier,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = SpendWiseIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        } else {
            null
        },
        shape = MaterialTheme.shapes.small,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = Color.Transparent,
        ),
    )
}

/**
 * Accessible section header row with semantic `heading()` title, optional count pill, and
 * 48dp minimum touch-target trailing action button.
 */
@Composable
fun SpendWiseSectionHeader(
    title: String,
    countBadge: Int? = null,
    actionLabel: String? = null,
    actionIcon: ImageVector? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .semantics { heading() },
            )
            if (countBadge != null) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = SpendWiseSpacing.sm, vertical = 2.dp),
                ) {
                    Text(
                        text = countBadge.toString(),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.heightIn(min = 48.dp),
                contentPadding = PaddingValues(
                    horizontal = SpendWiseSpacing.sm,
                    vertical = SpendWiseSpacing.xs,
                ),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (actionIcon != null) {
                    Spacer(modifier = Modifier.width(SpendWiseSpacing.xs))
                    Icon(
                        imageVector = actionIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/**
 * Returns the semantic status color (success, warning, or error) for a given percentage of
 * monthly budget consumed.
 */
@Composable
fun budgetUsedSemanticColor(
    usedPercent: Double,
    extendedColors: SpendWiseExtendedColors = SpendWiseThemeTokens.extendedColors,
): Color = when {
    usedPercent >= 90.0 -> MaterialTheme.colorScheme.error
    usedPercent >= 70.0 -> extendedColors.warning
    else -> extendedColors.success
}

/**
 * Returns the semantic status color (success, warning, or error) for a given percentage of
 * monthly budget remaining.
 */
@Composable
fun budgetRemainingSemanticColor(
    remainingPercent: Double,
    extendedColors: SpendWiseExtendedColors = SpendWiseThemeTokens.extendedColors,
): Color = when {
    remainingPercent <= 10.0 -> MaterialTheme.colorScheme.error
    remainingPercent <= 30.0 -> extendedColors.warning
    else -> extendedColors.success
}

/**
 * Primary dashboard card presenting monthly spend against total budget with a truthful Material 3
 * [LinearProgressIndicator] colored by dynamic budget health.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetHeroCard(
    title: String,
    amount: Double,
    budget: Double,
    usedPercent: Double,
    modifier: Modifier = Modifier,
) {
    val statusColor = budgetUsedSemanticColor(usedPercent)
    val clampedProgress = (usedPercent / 100.0).toFloat().coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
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
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "of ${formatAppCurrency(budget)} budget",
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                text = formatAppCurrency(amount),
                style = MaterialTheme.typography.headlineMedium.tabularNums(),
                color = MaterialTheme.colorScheme.onSurface,
            )

            Column(verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs)) {
                LinearProgressIndicator(
                    progress = { clampedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "%.1f%%".format(usedPercent),
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = statusColor,
                    )
                    Text(
                        text = "of monthly budget used",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * Secondary two-column dashboard metric card displaying a category or remaining-budget amount,
 * percentage badge, subtitle, and thin progress bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetMetricCard(
    title: String,
    value: String,
    percentText: String,
    percentColor: Color,
    subtitle: String,
    accentProgress: Float,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SpendWiseSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = percentText,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = percentColor,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.tabularNums(),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            LinearProgressIndicator(
                progress = { accentProgress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = percentColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

/**
 * Lightweight decorative [Canvas] line chart scaled from a normalized coordinate viewBox.
 */
@Composable
fun SparklineCanvas(
    points: List<Pair<Float, Float>>,
    viewBoxWidth: Float,
    viewBoxHeight: Float,
    lineColor: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(modifier = modifier.clearAndSetSemantics {}) {
        if (points.size < 2) return@Canvas
        val scaleX = size.width / viewBoxWidth
        val scaleY = size.height / viewBoxHeight
        val path = Path().apply {
            moveTo(points.first().first * scaleX, points.first().second * scaleY)
            for (i in 1 until points.size) {
                lineTo(points[i].first * scaleX, points[i].second * scaleY)
            }
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

/**
 * Interactive card displaying a single [Transaction] with category emoji badge, merchant,
 * metadata subtitle, and tabular signed amount formatted in the active app currency.
 */
@Composable
fun TransactionRowCard(
    transaction: Transaction,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extendedColors = SpendWiseThemeTokens.extendedColors
    val badgeBg = if (transaction.isIncome) {
        extendedColors.successContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val amountColor = if (transaction.isIncome) {
        extendedColors.success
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
                .padding(horizontal = SpendWiseSpacing.md, vertical = SpendWiseSpacing.md),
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
                        .background(badgeBg)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = transaction.emoji,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = transaction.merchant,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(SpendWiseSpacing.md))
            Text(
                text = formatAppSignedCurrency(transaction.amount),
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                color = amountColor,
                maxLines = 1,
            )
        }
    }
}

/**
 * Decorative circular user profile avatar drawn with Material 3 primary and secondary tones.
 */
@Composable
fun SpendWiseAvatar(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
    val onPrimaryContainer = MaterialTheme.colorScheme.onPrimaryContainer
    val primary = MaterialTheme.colorScheme.primary
    val outlineVariant = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, outlineVariant, CircleShape)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(primaryContainer, secondaryContainer),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height),
                ),
            )
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            drawCircle(
                color = onPrimaryContainer.copy(alpha = 0.9f),
                radius = this.size.minDimension * 0.17f,
                center = Offset(cx, cy - this.size.minDimension * 0.10f),
            )
            drawCircle(
                color = primary.copy(alpha = 0.85f),
                radius = this.size.minDimension * 0.34f,
                center = Offset(cx, this.size.height + this.size.minDimension * 0.02f),
            )
        }
    }
}

/**
 * Accessible Material 3 [ExposedDropdownMenuBox] wrapping a read-only [OutlinedTextField] for
 * selecting from a predefined list of [options] (such as categories or payment methods).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendWiseDropdownField(
    label: String,
    value: String,
    options: List<String>,
    helperText: String,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            supportingText = { Text(helperText) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (option == value) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

/**
 * Standardized 48dp × 48dp Material 3 [IconButton] wrapper ensuring Android touch-target compliance.
 */
@Composable
fun SpendWiseIconActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    border: BorderStroke? = null,
) {
    val buttonModifier = if (border != null) {
        modifier
            .size(48.dp)
            .border(border, CircleShape)
    } else {
        modifier.size(48.dp)
    }
    IconButton(
        onClick = onClick,
        modifier = buttonModifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}

/**
 * Destructive-action confirmation [AlertDialog] shown before permanently deleting a transaction.
 */
@Composable
fun SpendWiseDeleteConfirmationDialog(
    merchantName: String,
    formattedAmount: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Delete transaction?",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = "This will remove $merchantName ($formattedAmount) from your transaction history. You can undo right after deleting.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
