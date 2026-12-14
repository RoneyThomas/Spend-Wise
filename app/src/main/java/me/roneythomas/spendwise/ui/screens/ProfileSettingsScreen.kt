/*
 * Module: ProfileSettingsScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Profile and settings screen allowing users to customize their display name and choose
 *     the active display currency across SpendWise, with a live greeting/amount preview card
 *     and Room persistence.
 *
 * External Sources / References:
 *     - Material 3 RadioButton & OutlinedTextField: https://developer.android.com/develop/ui/compose/components
 *
 * Revision History:
 *     - 2026-12-13 (Roney Thomas): Created ProfileSettingsScreen with display name editor and
 *                                  multi-currency radio selector.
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SupportedCurrency
import me.roneythomas.spendwise.data.UserSettings
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.ui.components.SpendWiseAvatar
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.tabularNums

/**
 * Settings screen for updating the user's display name and active [SupportedCurrency],
 * featuring a live preview card and sticky Reset / Save Settings action bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
    userSettings: UserSettings,
    onBack: () -> Unit,
    onSave: (userName: String, currencyCode: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var nameInput by remember(userSettings.userName) { mutableStateOf(userSettings.userName) }
    var selectedCurrency by remember(userSettings.currencyCode) {
        mutableStateOf(userSettings.currency)
    }
    var nameError by remember { mutableStateOf(false) }

    val trimmedName = nameInput.trim()
    val hasChanges = trimmedName != userSettings.userName ||
        selectedCurrency.code != userSettings.currencyCode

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
                    text = "Profile & Settings",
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
            // 1. Live Profile Preview Card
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpendWiseSpacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SpendWiseSpacing.md),
                ) {
                    SpendWiseAvatar(size = 56.dp)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Good morning, ${trimmedName.ifBlank { "Friend" }}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Sample amount: ${formatCurrency(1250.00, selectedCurrency)} (${selectedCurrency.code})",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 2. Display Name Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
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
                    Text(
                        text = "Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            if (it.length <= 40) {
                                nameInput = it
                                nameError = false
                            }
                        },
                        singleLine = true,
                        isError = nameError,
                        label = { Text("User Name") },
                        placeholder = { Text("Enter your name") },
                        supportingText = {
                            Text(
                                text = if (nameError) {
                                    "Please enter your name"
                                } else {
                                    "Shown in your home greeting and activity log"
                                },
                            )
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            // 3. Currency Selection Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = SpendWiseSpacing.lg,
                                end = SpendWiseSpacing.lg,
                                top = SpendWiseSpacing.lg,
                                bottom = SpendWiseSpacing.sm,
                            ),
                        verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.xs),
                    ) {
                        Text(
                            text = "Currency",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Applies across transactions, budgets, and account balances",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    SupportedCurrency.entries.forEachIndexed { index, currency ->
                        val isSelected = currency == selectedCurrency
                        CurrencyOptionRow(
                            currency = currency,
                            selected = isSelected,
                            onSelect = { selectedCurrency = currency },
                        )
                        if (index < SupportedCurrency.entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = SpendWiseSpacing.lg),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }

        // 4. Sticky Bottom Action Bar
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
                        onClick = {
                            nameInput = userSettings.userName
                            selectedCurrency = userSettings.currency
                            nameError = false
                        },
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
                            val cleanName = nameInput.trim()
                            if (cleanName.isEmpty()) {
                                nameError = true
                            } else {
                                onSave(cleanName, selectedCurrency.code)
                            }
                        },
                        enabled = hasChanges,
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
                            text = "Save Settings",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Accessible radio-selectable row representing a single [SupportedCurrency] option with
 * symbol badge and formatted preview amount.
 */
@Composable
private fun CurrencyOptionRow(
    currency: SupportedCurrency,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(
                role = Role.RadioButton,
                onClick = onSelect,
            )
            .padding(horizontal = SpendWiseSpacing.lg, vertical = SpendWiseSpacing.sm)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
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
                    .background(
                        if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    )
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = currency.symbol,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${currency.displayName} (${currency.code})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Preview: ${formatCurrency(1250.00, currency)}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Spacer(modifier = Modifier.width(SpendWiseSpacing.sm))
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.primary,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

/** Android Studio Compose Preview for [ProfileSettingsScreen]. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun ProfileSettingsScreenPreview() {
    SpendWiseTheme {
        ProfileSettingsScreen(
            userSettings = UserSettings(userName = "Jordan", currencyCode = "USD"),
            onBack = {},
            onSave = { _, _ -> },
        )
    }
}
