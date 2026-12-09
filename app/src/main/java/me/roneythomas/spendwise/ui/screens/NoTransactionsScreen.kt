package me.roneythomas.spendwise.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.ui.components.SpendWiseIconActionButton
import me.roneythomas.spendwise.ui.icons.SpendWiseIcons
import me.roneythomas.spendwise.ui.theme.SpendWiseSpacing
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme

@Composable
fun NoTransactionsScreen(
    monthlySpend: Double,
    remainingBudget: Double,
    onBack: () -> Unit,
    onLogFirstTransaction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .statusBarsPadding()
            .padding(bottom = 96.dp),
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
                text = "No Transactions",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Empty State
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = SpendWiseSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.lg, Alignment.CenterVertically),
        ) {
            Image(
                painter = painterResource(id = R.drawable.empty_wallet_illustration),
                contentDescription = "Empty wallet illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 224.dp, height = 176.dp)
                    .clip(MaterialTheme.shapes.medium),
            )

            Column(
                modifier = Modifier.widthIn(max = 320.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SpendWiseSpacing.sm),
            ) {
                Text(
                    text = "No Groceries or Other Expenses Logged Yet",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Get started by adding your first income or expense entry, tracking total monthly spend of ${formatCurrency(monthlySpend)} with a remaining budget of ${formatCurrency(remainingBudget)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Button(
                onClick = onLogFirstTransaction,
                modifier = Modifier.height(40.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = SpendWiseSpacing.xl, vertical = 0.dp),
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

@Preview(showBackground = true, backgroundColor = 0xFF141218, widthDp = 390, heightDp = 884)
@Composable
fun NoTransactionsScreenPreview() {
    SpendWiseTheme {
        NoTransactionsScreen(
            monthlySpend = SpendWiseSampleData.BASE_MONTHLY_SPEND,
            remainingBudget = SpendWiseSampleData.MONTHLY_BUDGET - SpendWiseSampleData.BASE_MONTHLY_SPEND,
            onBack = {},
            onLogFirstTransaction = {},
        )
    }
}
