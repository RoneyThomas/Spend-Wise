/*
 * Module: Theme.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Defines SpendWiseTheme, Material 3 color scheme, shape tokens, spacing constants,
 *     and CompositionLocals for extended semantic colors and active display currency.
 *
 * External Sources / References:
 *     - Material Design 3 Theming in Compose: https://developer.android.com/develop/ui/compose/designsystems/material3
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Created Material 3 dark theme, shapes, and spacing tokens.
 *     - 2026-12-13 (Roney Thomas): Added LocalSpendWiseCurrency and currency-formatting helpers.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import me.roneythomas.spendwise.data.SupportedCurrency
import me.roneythomas.spendwise.data.formatCurrency
import me.roneythomas.spendwise.data.formatSignedCurrency

/**
 * Material 3 dark [androidx.compose.material3.ColorScheme] tailored for SpendWise surfaces.
 */
val SpendWiseDarkColorScheme = darkColorScheme(
    primary = SpendWisePrimary,
    onPrimary = SpendWiseOnPrimary,
    primaryContainer = SpendWisePrimaryContainer,
    onPrimaryContainer = SpendWiseOnPrimaryContainer,
    secondary = SpendWiseSecondary,
    onSecondary = SpendWiseOnSecondary,
    secondaryContainer = SpendWiseSecondaryContainer,
    onSecondaryContainer = SpendWiseOnSecondaryContainer,
    tertiary = SpendWiseTertiary,
    onTertiary = SpendWiseOnTertiary,
    tertiaryContainer = SpendWiseTertiaryContainer,
    onTertiaryContainer = SpendWiseOnTertiaryContainer,
    error = SpendWiseError,
    onError = SpendWiseOnError,
    errorContainer = SpendWiseErrorContainer,
    onErrorContainer = SpendWiseOnErrorContainer,
    background = SpendWiseSurface,
    onBackground = SpendWiseOnSurface,
    surface = SpendWiseSurface,
    onSurface = SpendWiseOnSurface,
    surfaceVariant = SpendWiseSurfaceContainerHighest,
    onSurfaceVariant = SpendWiseOnSurfaceVariant,
    surfaceContainerLowest = SpendWiseSurfaceContainerLowest,
    surfaceContainerLow = SpendWiseSurfaceContainerLow,
    surfaceContainer = SpendWiseSurfaceContainer,
    surfaceContainerHigh = SpendWiseSurfaceContainerHigh,
    surfaceContainerHighest = SpendWiseSurfaceContainerHighest,
    outline = SpendWiseOutline,
    outlineVariant = SpendWiseOutlineVariant,
)

/**
 * Shared Material 3 corner radius scale used across cards, inputs, chips, and sheets.
 */
val SpendWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Standardized layout spacing scale (4dp grid) used consistently across all SpendWise screens.
 */
object SpendWiseSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** CompositionLocal providing SpendWise's extended financial semantic colors. */
val LocalSpendWiseColors = staticCompositionLocalOf { SpendWiseExtendedColors() }

/** CompositionLocal providing the user's active [SupportedCurrency] across the UI tree. */
val LocalSpendWiseCurrency = compositionLocalOf { SupportedCurrency.USD }

/**
 * Convenience accessor for SpendWise custom theme tokens inside composable functions.
 */
object SpendWiseThemeTokens {
    /** Extended success and warning semantic colors for the current composition. */
    val extendedColors: SpendWiseExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSpendWiseColors.current

    /** Currently selected display currency from [LocalSpendWiseCurrency]. */
    val currency: SupportedCurrency
        @Composable
        @ReadOnlyComposable
        get() = LocalSpendWiseCurrency.current
}

/**
 * Formats an unsigned monetary [amount] using the active currency from [LocalSpendWiseCurrency].
 *
 * @param amount The monetary value to format.
 * @return A localized currency string prefixed with the active currency symbol.
 */
@Composable
@ReadOnlyComposable
fun formatAppCurrency(amount: Double): String {
    return formatCurrency(amount, LocalSpendWiseCurrency.current)
}

/**
 * Formats a signed monetary [amount] using the active currency from [LocalSpendWiseCurrency].
 *
 * @param amount Signed monetary value (negative for expenses/debt, positive for income/assets).
 * @param showPlusForPositive Whether positive values should include a leading `+` sign.
 * @return A signed currency string using the active currency symbol.
 */
@Composable
@ReadOnlyComposable
fun formatAppSignedCurrency(
    amount: Double,
    showPlusForPositive: Boolean = true,
): String {
    return formatSignedCurrency(
        amount = amount,
        showPlusForPositive = showPlusForPositive,
        currency = LocalSpendWiseCurrency.current,
    )
}

/**
 * Root theme wrapper that supplies [SpendWiseExtendedColors] and applies the Material 3
 * dark color scheme, typography, and shapes to [content].
 *
 * @param content Composable UI tree rendered within the SpendWise theme.
 */
@Composable
fun SpendWiseTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSpendWiseColors provides SpendWiseExtendedColors(),
    ) {
        MaterialTheme(
            colorScheme = SpendWiseDarkColorScheme,
            typography = SpendWiseTypography,
            shapes = SpendWiseShapes,
            content = content,
        )
    }
}
