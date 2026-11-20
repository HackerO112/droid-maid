package com.freedroid.maid.core.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = PureBlack,
    primaryContainer = CardCharcoal,
    onPrimaryContainer = EmeraldAccent,
    secondary = EmeraldAccent,
    onSecondary = PureBlack,
    secondaryContainer = CardCharcoal,
    onSecondaryContainer = EmeraldAccent,
    tertiary = EmeraldGlow,
    onTertiary = PureBlack,
    background = PureBlack,
    onBackground = TextPrimary,
    surface = CardCharcoal,
    onSurface = TextPrimary,
    surfaceVariant = CardSecondary,
    onSurfaceVariant = TextSecondary,
    outline = DividerDark,
    outlineVariant = BorderSubtle,
    error = CoralError,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF008966),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6FAF3),
    onPrimaryContainer = Color(0xFF003827),
    secondary = Color(0xFF008966),
    onSecondary = Color.White,
    background = Color(0xFF0A0A0A),
    onBackground = Color.White,
    surface = CardCharcoal,
    onSurface = Color.White,
    surfaceVariant = CardSecondary,
    onSurfaceVariant = TextSecondary,
    outline = DividerDark,
    error = CoralError,
    onError = Color.White
)

@Composable
fun DroidMaidTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // We prioritize the dark master theme to maintain the pure black signature visual identity
    val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = PureBlack.toArgb()
                window.navigationBarColor = PureBlack.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
