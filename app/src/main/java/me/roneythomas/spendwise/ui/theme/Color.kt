/*
 * Module: Color.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Defines the SpendWise Material Design 3 dark color tokens and extended semantic
 *     financial color roles (success and warning palettes) for consistent visual contrast.
 *
 * External Sources / References:
 *     - Material Design 3 Color System: https://m3.material.io/styles/color/system/overview
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial Material 3 dark baseline palette.
 *     - 2026-12-13 (Roney Thomas): Lifted SpendWiseOnSurfaceVariant contrast for accessibility.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// SpendWise Material Design 3 (Dark) Baseline Palette (#6750A4 source)
val SpendWisePrimary = Color(0xFFD0BCFF)
val SpendWiseOnPrimary = Color(0xFF381E72)
val SpendWisePrimaryContainer = Color(0xFF4F378B)
val SpendWiseOnPrimaryContainer = Color(0xFFEADDFF)

val SpendWiseSecondary = Color(0xFFCCC2DC)
val SpendWiseOnSecondary = Color(0xFF332D41)
val SpendWiseSecondaryContainer = Color(0xFF4A4458)
val SpendWiseOnSecondaryContainer = Color(0xFFE8DEF8)

val SpendWiseTertiary = Color(0xFFEFB8C8)
val SpendWiseOnTertiary = Color(0xFF492532)
val SpendWiseTertiaryContainer = Color(0xFF633B48)
val SpendWiseOnTertiaryContainer = Color(0xFFFFD8E4)

val SpendWiseError = Color(0xFFF2B8B5)
val SpendWiseOnError = Color(0xFF601410)
val SpendWiseErrorContainer = Color(0xFF8C1D18)
val SpendWiseOnErrorContainer = Color(0xFFF9DEDC)

val SpendWiseSurface = Color(0xFF141218)
val SpendWiseOnSurface = Color(0xFFE6E0E9)
val SpendWiseOnSurfaceVariant = Color(0xFFD5CFE0)

val SpendWiseSurfaceContainerLowest = Color(0xFF0F0D13)
val SpendWiseSurfaceContainerLow = Color(0xFF1D1B20)
val SpendWiseSurfaceContainer = Color(0xFF211F26)
val SpendWiseSurfaceContainerHigh = Color(0xFF2B2930)
val SpendWiseSurfaceContainerHighest = Color(0xFF36343B)

val SpendWiseOutline = Color(0xFF938F99)
val SpendWiseOutlineVariant = Color(0xFF49454F)

// Semantic financial roles
val SpendWiseSuccess = Color(0xFF8DD8A1)
val SpendWiseOnSuccess = Color(0xFF00391B)
val SpendWiseSuccessContainer = Color(0xFF00522B)
val SpendWiseOnSuccessContainer = Color(0xFFA8F5BA)

val SpendWiseWarning = Color(0xFFF5BF48)
val SpendWiseOnWarning = Color(0xFF3F2E00)
val SpendWiseWarningContainer = Color(0xFF5C4200)
val SpendWiseOnWarningContainer = Color(0xFFFFE08E)

/**
 * Immutable container holding semantic financial colors not included in standard Material 3
 * [androidx.compose.material3.ColorScheme], such as positive income/savings (success) and
 * budget caution (warning) roles.
 */
@Immutable
data class SpendWiseExtendedColors(
    val success: Color = SpendWiseSuccess,
    val onSuccess: Color = SpendWiseOnSuccess,
    val successContainer: Color = SpendWiseSuccessContainer,
    val onSuccessContainer: Color = SpendWiseOnSuccessContainer,
    val warning: Color = SpendWiseWarning,
    val onWarning: Color = SpendWiseOnWarning,
    val warningContainer: Color = SpendWiseWarningContainer,
    val onWarningContainer: Color = SpendWiseOnWarningContainer,
)
