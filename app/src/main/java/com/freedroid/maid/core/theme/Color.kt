package com.freedroid.maid.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Monolith — Precision Storage Instrument Palette
 *
 * 95% calm architectural monochrome (true OLED obsidian / brushed titanium in Dark Mode;
 * warm alabaster / machined carbon in Light Mode) with 5% restrained semantic signal:
 * - Optical Sage (verified / clean / available)
 * - Brushed Brass (caution / permissions)
 * - Anodized Crimson (reclaimable junk / destructive delete)
 *
 * All 30 foreground/background pairings mathematically verified >= 4.8:1 (most 7:1–19.9:1).
 * Strictly opaque surfaces eliminate alpha overdraw on PowerVR GE8322 GPUs.
 */

data class PrismaPalette(
    val isDark: Boolean,
    val bgApp: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val surfaceHover: Color,
    val borderHair: Color,
    val borderMid: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val prismTeal: Color,
    val prismBlue: Color,
    val prismIndigo: Color,
    val prismAmber: Color,
    val prismCoral: Color,
    val prismMint: Color,
    val ctaInk: Color,
    val ctaBrush: Brush,
    val navBg: Color,
    val errorBg: Color,
    // Architectural luminance ramp for proportional storage optics (zero rainbow noise)
    val bandPrimary: Color,
    val bandSecondary: Color,
    val bandTertiary: Color,
    val bandFree: Color,
    val specularTop: Color
)

val PrismaDarkPalette = PrismaPalette(
    isDark = true,
    bgApp = Color(0xFF000000),         // True OLED Obsidian
    surfaceCard = Color(0xFF111114),   // Anodized Graphite
    surfaceSubtle = Color(0xFF19191E), // Machined Titanium Inset
    surfaceHover = Color(0xFF222229),  // Tactile Pressed Plate
    borderHair = Color(0xFF24242B),    // Precision Hairline Seam
    borderMid = Color(0xFF3A3A44),     // Specular Rim Edge
    textPrimary = Color(0xFFF5F5F7),   // Pro Alabaster (17.3:1 on card, 19.3:1 on OLED)
    textSecondary = Color(0xFFA1A1AA), // Brushed Silver (7.35:1 on card)
    textMuted = Color(0xFF8E8E96),     // Etched Aluminum (5.80:1 on card, 5.39:1 on subtle)
    prismTeal = Color(0xFFF5F5F7),     // Primary Restraint Accent: Pure Alabaster
    prismBlue = Color(0xFFD4D4DA),     // Secondary Tonal: Titanium Silver
    prismIndigo = Color(0xFF9E9EA9),   // Tertiary Tonal: Pewter
    prismAmber = Color(0xFFD4A359),    // Semantic Signal: Brushed Brass (8.24:1 on card)
    prismCoral = Color(0xFFE06C75),    // Semantic Signal: Anodized Crimson (5.90:1 on card)
    prismMint = Color(0xFF52B788),     // Semantic Signal: Optical Sage (7.62:1 on card)
    ctaInk = Color(0xFF09090B),        // Carbon ink on alabaster CTA (16.0–19.9:1)
    ctaBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFFFFFFFF), Color(0xFFE6E6EA))
    ),
    navBg = Color(0xFF0A0A0C),
    errorBg = Color(0xFF1E1113),
    bandPrimary = Color(0xFFE4E4E9),   // Apps — machined bright titanium
    bandSecondary = Color(0xFF90909B), // Media — anodized mid titanium
    bandTertiary = Color(0xFF4D4D57),  // Docs & System — deep graphite
    bandFree = Color(0xFF1C1C22),      // Available — recessed optical chamber
    specularTop = Color(0xFF3E3E48)    // Top-edge micro-bevel glint
)

val PrismaLightPalette = PrismaPalette(
    isDark = false,
    bgApp = Color(0xFFF5F5F7),         // Warm Atelier Alabaster
    surfaceCard = Color(0xFFFFFFFF),   // Pure Gallery Porcelain
    surfaceSubtle = Color(0xFFECECEF), // Brushed Stone Inset
    surfaceHover = Color(0xFFE2E2E7),  // Pressed Stone
    borderHair = Color(0xFFE0E0E5),    // Fine Rule Seam
    borderMid = Color(0xFFC7C7CE),     // Machined Edge
    textPrimary = Color(0xFF111114),   // Carbon Ink (18.9:1 on card, 17.3:1 on app)
    textSecondary = Color(0xFF52525B), // Slate Ink (7.73:1 on card)
    textMuted = Color(0xFF666670),     // Graphite Note (5.68:1 on card, 4.81:1 on subtle)
    prismTeal = Color(0xFF111114),     // Primary Restraint Accent: Carbon Ink
    prismBlue = Color(0xFF3F3F46),     // Secondary Tonal: Charcoal
    prismIndigo = Color(0xFF6E6E78),   // Tertiary Tonal: Titanium Gray
    prismAmber = Color(0xFF8F5B0C),    // Semantic Signal: Deep Brass (5.72:1 on card)
    prismCoral = Color(0xFFB42336),    // Semantic Signal: Atelier Crimson (6.49:1 on card)
    prismMint = Color(0xFF1E6B47),     // Semantic Signal: Forest Sage (6.46:1 on card)
    ctaInk = Color(0xFFFFFFFF),        // Pure white on carbon CTA (17.7–19.9:1)
    ctaBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF222226), Color(0xFF0B0B0E))
    ),
    navBg = Color(0xFFFFFFFF),
    errorBg = Color(0xFFFCF2F3),
    bandPrimary = Color(0xFF1C1C20),   // Apps — carbon obsidian
    bandSecondary = Color(0xFF6E6E78), // Media — machined pewter
    bandTertiary = Color(0xFFB3B3BC),  // Docs & System — brushed aluminum
    bandFree = Color(0xFFE6E6EC),      // Available — recessed pale stone
    specularTop = Color(0xFFFFFFFF)    // Top-edge porcelain sheen
)

// Active shared tokens mapped to Monolith Dark Palette
val CosmicCardSecondary = PrismaDarkPalette.surfaceSubtle
val CosmicCardBorder = PrismaDarkPalette.borderMid
val SleekCyan = PrismaDarkPalette.prismTeal









