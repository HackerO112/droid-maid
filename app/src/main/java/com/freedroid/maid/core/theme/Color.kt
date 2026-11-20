package com.freedroid.maid.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Obsidian & Cyber Dark Theme Palette
val ObsidianVoid = Color(0xFF070B12)
val ObsidianBase = Color(0xFF0C111D)
val ObsidianSurface = Color(0xFF101726)
val ObsidianCard = Color(0xFF151F33)
val ObsidianCardHover = Color(0xFF1C2840)
val ObsidianBorder = Color(0xFF202E47)
val ObsidianBorderLight = Color(0xFF2C3E5E)

// Neon & Cyber Accents
val CyanNeon = Color(0xFF00F0FF)
val TealAccent = Color(0xFF00D2B4)
val MintNeon = Color(0xFF10B981)
val BlueElectric = Color(0xFF3B82F6)
val PurpleCyber = Color(0xFF8B5CF6)
val CoralGlow = Color(0xFFFF4D4D)
val AmberGlow = Color(0xFFFFB800)

// Slate & Typography Colors
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

// Aliases for seamless design consistency
val Slate950 = ObsidianVoid
val Slate900 = ObsidianBase
val Slate850 = ObsidianCard
val Slate800 = ObsidianSurface
val Slate700 = ObsidianBorder
val Slate600 = ObsidianBorderLight
val Slate400 = TextSecondary
val Slate300 = TextPrimary
val Slate100 = Color(0xFFFFFFFF)

val CyanAccent = CyanNeon
val MintAccent = MintNeon
val CoralError = CoralGlow
val AmberWarning = AmberGlow
val GreenSuccess = MintNeon
val BlueInfo = BlueElectric

val SurfaceGlass = Color(0x99151F33)
val CardBorder = ObsidianBorder

// Gradients
val PremiumCyanTealGradient = Brush.horizontalGradient(
    colors = listOf(CyanNeon, TealAccent)
)

val CardGradiant = Brush.verticalGradient(
    colors = listOf(ObsidianCard, ObsidianSurface)
)

val MeterGradient = Brush.sweepGradient(
    colors = listOf(TealAccent, CyanNeon, BlueElectric, PurpleCyber, TealAccent)
)

val GlowGradient = Brush.radialGradient(
    colors = listOf(CyanNeon.copy(alpha = 0.25f), Color.Transparent)
)
