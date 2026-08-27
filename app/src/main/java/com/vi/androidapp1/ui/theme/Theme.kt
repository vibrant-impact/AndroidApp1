package com.vi.androidapp1.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * High-contrast arcade dark color scheme tailored for the BrainSprint UI.
 * Maps custom neon accents and dark background tokens to Material 3 semantic slots.
 */
private val ArcadeDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPink,
    tertiary = NeonYellow,
    background = BackgroundDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceCard,
    outline = BorderHighlight,
    onPrimary = SurfaceDark,
    onSecondary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextMuted
)

/**
 * Root theme wrapper for the application.
 *
 * Configures the Material 3 theme palette, custom monospace/sans-serif typography,
 * and sets the system status/navigation bar icons to light mode to ensure contrast
 * against the dark background.
 *
 * @param content The composable UI content to render within this theme.
 */
@Composable
fun AndroidApp1Theme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current

    // Synchronize system window insets and bar icon colors when not in IDE preview mode
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)

            // Set false so system icons (time, battery, nav) render in white/light colors
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = ArcadeDarkColorScheme,
        typography = Typography,
        content = content
    )
}