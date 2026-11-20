package com.freedroid.maid.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Strict Master Reference Palette
val PureBlack = Color(0xFF000000)
val CardCharcoal = Color(0xFF171717)
val CardSecondary = Color(0xFF202020)
val CardTertiary = Color(0xFF262626)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFF999999)
val TextMuted = Color(0xFF666666)

// Emerald Signature Accent & Glow
val EmeraldAccent = Color(0xFF00D6A0)
val EmeraldGlow = Color(0xFF00FFB2)
val EmeraldDeep = Color(0xFF004D38)
val EmeraldDark = Color(0xFF002E22)

// Borders & Dividers
val DividerDark = Color(0xFF222222)
val BorderSubtle = Color(0xFF1F1F1F)

// Functional Status Colors
val CoralError = Color(0xFFFF4D4D)
val AmberWarning = Color(0xFFFFB800)
val GreenSuccess = Color(0xFF00D6A0)
val BlueInfo = Color(0xFF3B82F6)

// Aliases for seamless backward compatibility across all modules
val ObsidianVoid = PureBlack
val ObsidianBase = PureBlack
val ObsidianSurface = CardCharcoal
val ObsidianCard = CardCharcoal
val ObsidianCardHover = CardSecondary
val ObsidianBorder = DividerDark
val ObsidianBorderLight = BorderSubtle

val CyanNeon = EmeraldAccent
val TealAccent = EmeraldAccent
val MintNeon = EmeraldAccent
val MintAccent = EmeraldAccent
val CyanAccent = EmeraldAccent
val BlueElectric = BlueInfo
val PurpleCyber = Color(0xFF8B5CF6)
val CoralGlow = CoralError
val AmberGlow = AmberWarning

val Slate950 = PureBlack
val Slate900 = PureBlack
val Slate850 = CardCharcoal
val Slate800 = CardCharcoal
val Slate700 = DividerDark
val Slate600 = BorderSubtle
val Slate400 = TextSecondary
val Slate300 = TextPrimary
val Slate100 = Color.White

val SurfaceGlass = Color(0xE6171717)
val CardBorder = DividerDark

// High-End Gradients
val EmeraldGradient = Brush.horizontalGradient(
    colors = listOf(EmeraldAccent, EmeraldGlow)
)

val CardGradiant = Brush.verticalGradient(
    colors = listOf(CardCharcoal, CardSecondary)
)

val GlowGradient = Brush.radialGradient(
    colors = listOf(EmeraldAccent.copy(alpha = 0.25f), Color.Transparent)
)

val SphereGlowGradient = Brush.radialGradient(
    colors = listOf(
        EmeraldAccent.copy(alpha = 0.35f),
        EmeraldDeep.copy(alpha = 0.15f),
        Color.Transparent
    )
)
