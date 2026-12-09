package me.roneythomas.spendwise.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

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

val SpendWiseShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object SpendWiseSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

val LocalSpendWiseColors = staticCompositionLocalOf { SpendWiseExtendedColors() }

object SpendWiseThemeTokens {
    val extendedColors: SpendWiseExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSpendWiseColors.current
}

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
