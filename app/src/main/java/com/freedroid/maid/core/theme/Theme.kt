package com.freedroid.maid.core.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalPrismaColors = staticCompositionLocalOf { PrismaDarkPalette }

object PrismaTheme {
    val colors: PrismaPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalPrismaColors.current
}

private val MonolithDarkColorScheme = darkColorScheme(
    primary = PrismaDarkPalette.prismTeal,
    onPrimary = PrismaDarkPalette.ctaInk,
    primaryContainer = PrismaDarkPalette.surfaceSubtle,
    onPrimaryContainer = PrismaDarkPalette.textPrimary,
    secondary = PrismaDarkPalette.prismBlue,
    onSecondary = PrismaDarkPalette.ctaInk,
    secondaryContainer = PrismaDarkPalette.surfaceSubtle,
    onSecondaryContainer = PrismaDarkPalette.textPrimary,
    tertiary = PrismaDarkPalette.prismMint,
    onTertiary = PrismaDarkPalette.ctaInk,
    background = PrismaDarkPalette.bgApp,
    onBackground = PrismaDarkPalette.textPrimary,
    surface = PrismaDarkPalette.surfaceCard,
    onSurface = PrismaDarkPalette.textPrimary,
    surfaceVariant = PrismaDarkPalette.surfaceSubtle,
    onSurfaceVariant = PrismaDarkPalette.textSecondary,
    outline = PrismaDarkPalette.borderMid,
    outlineVariant = PrismaDarkPalette.borderHair,
    error = PrismaDarkPalette.prismCoral,
    onError = PrismaDarkPalette.ctaInk
)

private val MonolithLightColorScheme = lightColorScheme(
    primary = PrismaLightPalette.prismTeal,
    onPrimary = PrismaLightPalette.ctaInk,
    primaryContainer = PrismaLightPalette.surfaceSubtle,
    onPrimaryContainer = PrismaLightPalette.textPrimary,
    secondary = PrismaLightPalette.prismBlue,
    onSecondary = PrismaLightPalette.ctaInk,
    secondaryContainer = PrismaLightPalette.surfaceSubtle,
    onSecondaryContainer = PrismaLightPalette.textPrimary,
    tertiary = PrismaLightPalette.prismMint,
    onTertiary = PrismaLightPalette.ctaInk,
    background = PrismaLightPalette.bgApp,
    onBackground = PrismaLightPalette.textPrimary,
    surface = PrismaLightPalette.surfaceCard,
    onSurface = PrismaLightPalette.textPrimary,
    surfaceVariant = PrismaLightPalette.surfaceSubtle,
    onSurfaceVariant = PrismaLightPalette.textSecondary,
    outline = PrismaLightPalette.borderMid,
    outlineVariant = PrismaLightPalette.borderHair,
    error = PrismaLightPalette.prismCoral,
    onError = PrismaLightPalette.ctaInk
)

private val AppShapes = Shapes(
    extraSmall = DesignTokens.Radius.cardShape,
    small = DesignTokens.Radius.cardShape,
    medium = DesignTokens.Radius.cardShape,
    large = DesignTokens.Radius.cardShape,
    extraLarge = DesignTokens.Radius.bottomSheetShape
)

@Composable
fun DroidMaidTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) PrismaDarkPalette else PrismaLightPalette
    val colorScheme = if (darkTheme) MonolithDarkColorScheme else MonolithLightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = Color.Transparent.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = Color.Transparent.toArgb()
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalPrismaColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
