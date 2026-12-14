/*
 * Module: NoTransactionsScreen.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Scrollable empty-state screen displayed when all transactions have been removed,
 *     presenting a framed empty-wallet illustration, budget context copy, and a primary
 *     call-to-action button to log the first transaction.
 *
 * External Sources / References:
 *     - Material 3 Empty States & Buttons: https://developer.android.com/develop/ui/compose/components/button
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial empty transactions screen.
 *     - 2026-12-13 (Roney Thomas): Added M3 TopAppBar, scrollable layout, framed illustration,
 *                                  320dp button width cap, and dynamic currency formatting.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.R
import me.roneythomas.spendwise.data.SpendWiseSampleData
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme
import me.roneythomas.spendwise.ui.theme.formatAppCurrency

/**
 * Scrollable empty state shown when no transactions exist, guiding the user to log their
 * first income or expense entry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoTransactionsScreen(
    monthlySpend: Double,
    remainingBudget: Double,
    onBack: () -> Unit,
    onLogFirstTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalBudget = monthlySpend + remainingBudget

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
                    text = "Transactions",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            navigationIcon = {
                SpendWiseIconActionButton(
                    icon = SpendWiseIcons.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpendWiseSpacing.xl, vertical = SpendWiseSpacing.xl),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    ),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.empty_wallet_illustration),
                        contentDescription = "Empty wallet illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 224.dp, height = 176.dp)
                            .clip(RoundedCornerShape(24.dp)),
                    )
                }

                Column(
                    modifier = Modifier.widthIn(max = 320.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
                ) {
                    Text(
                        text = "No Transactions Yet",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Add your first expense or income entry to start tracking against your ${formatAppCurrency(totalBudget)} monthly budget.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Button(
                    onClick = onLogFirstTransaction,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .heightIn(min = 48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(
                        horizontal = SpendWiseSpacing.xl,
                        vertical = SpendWiseSpacing.md,
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(
                        imageVector = SpendWiseIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(SpendWiseSpacing.sm))
                    Text(
                        text = "Log First Transaction",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/** Android Studio Compose Preview for [NoTransactionsScreen]. */
@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun NoTransactionsScreenPreview() {
    SpendWiseTheme {
        NoTransactionsScreen(
            monthlySpend = 0.0,
            remainingBudget = SpendWiseSampleData.MONTHLY_BUDGET,
            onBack = {},
            onLogFirstTransaction = {},
        )
    }
}
