/*
 * Module: MainActivity.kt
 * Author: Roney Thomas
 * Last Modified By: Roney Thomas
 * Date Last Modified: 2026-12-14
 * Program Description:
 *     Main Android activity entry point for SpendWise. Configures edge-to-edge dark system bars
 *     and hosts the root Jetpack Compose hierarchy wrapped in SpendWiseTheme.
 *
 * External Sources / References:
 *     - AndroidX Activity Compose (enableEdgeToEdge): https://developer.android.com/develop/ui/views/layout/edge-to-edge
 *     - Jetpack Compose: https://developer.android.com/develop/ui/compose
 *
 * Revision History:
 *     - 2026-12-08 (Roney Thomas): Initial activity setup with edge-to-edge Compose hosting.
 *     - 2026-12-14 (Roney Thomas): Added standardized internal documentation headers and comments.
 */
package me.roneythomas.spendwise

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import me.roneythomas.spendwise.ui.SpendWiseApp
import me.roneythomas.spendwise.ui.theme.SpendWiseTheme

/**
 * Single-activity host for the SpendWise Jetpack Compose application.
 */
class MainActivity : ComponentActivity() {
    /**
     * Initializes the activity, enables transparent dark-styled edge-to-edge system bars,
     * and sets the root [SpendWiseApp] composable content.
     *
     * @param savedInstanceState Previously saved activity instance state, if any.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind transparent status and navigation bars with light icons for the dark theme.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SpendWiseTheme {
                SpendWiseApp()
            }
        }
    }
}
