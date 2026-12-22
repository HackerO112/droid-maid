package com.freedroid.maid.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.theme.CosmicCardBorder
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.core.theme.SleekCyan
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Editorial tracked uppercase section eyebrow (strictly 13.sp label token).
 */
@Composable
fun MonolithSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null
) {
    val c = PrismaTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            color = c.textMuted,
            fontSize = DesignTokens.Type.label,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                color = c.textMuted,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Subtle single-pixel architectural divider.
 */
@Composable
fun MonolithDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = PrismaTheme.colors.borderHair
    )
}

/**
 * Sculpted top-edge titanium specular glint drawn cleanly across machined surfaces.
 */
private fun Modifier.specularBevel(
    peakColor: Color,
    insetDp: Dp = 14.dp,
    strokeDp: Dp = 1.dp
): Modifier = drawWithContent {
    drawContent()
    val inset = insetDp.toPx()
    if (size.width > inset * 2f) {
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, peakColor, Color.Transparent),
                startX = inset,
                endX = size.width - inset
            ),
            start = Offset(inset, 1f),
            end = Offset(size.width - inset, 1f),
            strokeWidth = strokeDp.toPx()
        )
    }
}

/**
 * Monolith Machined Aperture Emblem (0% idle CPU, zero GL overhead).
 * Sculpted metallic isometric cube with subtle top sheen and center optical jewel dot.
 */
@Composable
fun IsometricCubeLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    interactive: Boolean = false
) {
    val c = PrismaTheme.colors
    val shape = DesignTokens.Radius.cardShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(c.ctaBrush)
            .border(
                1.dp,
                if (c.isDark) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.14f),
                shape
            )
            .specularBevel(
                peakColor = if (c.isDark) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.28f),
                insetDp = 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height
            val ink = c.ctaInk
            val strokeW = (size.value * 0.048f).coerceAtLeast(1.4f).dp.toPx()

            val hex = Path().apply {
                moveTo(w * 0.50f, h * 0.06f)
                lineTo(w * 0.90f, h * 0.29f)
                lineTo(w * 0.90f, h * 0.71f)
                lineTo(w * 0.50f, h * 0.94f)
                lineTo(w * 0.10f, h * 0.71f)
                lineTo(w * 0.10f, h * 0.29f)
                close()
            }
            val topFacet = Path().apply {
                moveTo(w * 0.50f, h * 0.06f)
                lineTo(w * 0.90f, h * 0.29f)
                lineTo(w * 0.50f, h * 0.50f)
                lineTo(w * 0.10f, h * 0.29f)
                close()
            }
            drawPath(topFacet, color = ink.copy(alpha = 0.14f))
            drawPath(
                hex,
                color = ink,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawLine(ink, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.50f, h * 0.94f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(ink, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.90f, h * 0.29f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawLine(ink, Offset(w * 0.50f, h * 0.50f), Offset(w * 0.10f, h * 0.29f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawCircle(color = ink, radius = strokeW * 1.15f, center = Offset(w * 0.50f, h * 0.50f))
        }
    }
}

/**
 * Recessed Machined Icon Well — calm monochrome plate with hairline bevel rim.
 */
@Composable
fun PrismaJewelWell(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    circle: Boolean = false
) {
    val c = PrismaTheme.colors
    val shape = if (circle) CircleShape else DesignTokens.Radius.cardShape
    val wellBrush = remember(c.isDark) {
        if (c.isDark) {
            Brush.verticalGradient(colors = listOf(Color(0xFF1F1F26), Color(0xFF151519)))
        } else {
            Brush.verticalGradient(colors = listOf(Color(0xFFF3F3F6), Color(0xFFE7E7EC)))
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(wellBrush)
            .border(1.dp, c.borderHair, shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Micro-Aperture Circular Free-Space Ringlet for the Hero Plate.
 * Pure monochrome with subtle semantic indicator arc — zero neon overload.
 */
@Composable
private fun MonolithHealthRinglet(
    freeFraction: Float,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val animatedFree by animateFloatAsState(
        targetValue = freeFraction.coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "free_ring"
    )
    val arcColor = when {
        animatedFree < 0.12f -> c.prismCoral
        animatedFree < 0.25f -> c.prismAmber
        else -> c.prismMint
    }
    val pct = (animatedFree * 100f).toInt()

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(if (c.isDark) Color(0xFF0A0A0D) else c.surfaceSubtle)
            .border(1.dp, c.borderHair, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val stroke = 3.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = c.borderMid.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = animatedFree * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$pct%",
            color = c.textPrimary,
            fontSize = DesignTokens.Type.label,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false
        )
    }
}

data class StorageStratumUi(
    val id: String,
    val label: String,
    val sizeText: String,
    val detail: String,
    val weight: Float,
    val color: Color,
    val isFree: Boolean = false,
    val isJunk: Boolean = false,
    val onOpen: () -> Unit
)

/**
 * Signature Monolith Pro — Sculpted Optical Storage Caliper Hero Plate.
 *
 * Features:
 * - Satin anodized titanium gradient surface with specular top-edge bevel fade
 * - Split editorial hero readout: monumental 28.sp free storage + micro-aperture % free ringlet
 * - Tactile recessed caliper bar with brushed-metal segment sheen & hatched crimson junk marker
 * - Spring-animated Vernier pointer caret gliding smoothly beneath the selected stratum
 * - AnimatedContent detail strip & sculpted hardware primary action button
 */
@Composable
fun PrismaStorageStrataCard(
    freeStorageText: String,
    usedSummaryText: String,
    junkBadgeText: String,
    strata: List<StorageStratumUi>,
    selectedId: String,
    onSelectStratum: (String) -> Unit,
    onPrimaryScanClick: () -> Unit,
    freeFraction: Float = 0.45f,
    hasReclaimableJunk: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val active = strata.firstOrNull { it.id == selectedId } ?: strata.first()
    val statusDotColor = if (hasReclaimableJunk) c.prismCoral else c.prismMint

    val totalWeight = strata.sumOf { it.weight.coerceAtLeast(0.07f).toDouble() }.toFloat().coerceAtLeast(0.01f)
    var running = 0f
    var targetPointerFraction = 0.5f
    strata.forEach { item ->
        val w = item.weight.coerceAtLeast(0.07f)
        if (item.id == active.id) {
            targetPointerFraction = (running + w * 0.5f) / totalWeight
        }
        running += w
    }
    val pointerFraction by animateFloatAsState(
        targetValue = targetPointerFraction.coerceIn(0.04f, 0.96f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "vernier_pointer"
    )

    val heroPlateBrush = remember(c.isDark) {
        if (c.isDark) {
            Brush.verticalGradient(
                colors = listOf(Color(0xFF1D1D23), Color(0xFF121216), Color(0xFF0C0C0F))
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xFFFFFFFF), Color(0xFFFAFAFC), Color(0xFFF1F1F5))
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignTokens.Radius.cardShape)
            .background(heroPlateBrush)
            .border(1.dp, c.borderMid, DesignTokens.Radius.cardShape)
            .specularBevel(
                peakColor = if (c.isDark) Color(0xFF6B6B7B) else Color.White,
                insetDp = 16.dp,
                strokeDp = 1.dp
            )
            .padding(DesignTokens.Spacing.s16),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s16)
    ) {
        // Split Editorial Hero Header with Free-Space Micro-Aperture Ringlet
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "AVAILABLE STORAGE",
                    color = c.textMuted,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                Text(
                    text = freeStorageText,
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.hero,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.5).sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                Text(
                    text = usedSummaryText,
                    color = c.textSecondary,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))

            MonolithHealthRinglet(freeFraction = freeFraction)
        }

        // Precision Optical Status Strip (quiet metadata pill)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(DesignTokens.Radius.chipShape)
                    .background(if (c.isDark) Color(0xFF0A0A0D) else c.surfaceSubtle)
                    .border(1.dp, c.borderHair, DesignTokens.Radius.chipShape)
                    .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s4),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                AnimatedContent(
                    targetState = junkBadgeText,
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 3 }) togetherWith
                            (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 3 })
                    },
                    label = "status_pill"
                ) { badgeText ->
                    Text(
                        text = badgeText,
                        color = c.textPrimary,
                        fontSize = DesignTokens.Type.label,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Text(
                text = "TAP STRATA",
                color = c.textMuted,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp
            )
        }

        // Sculpted Optical Storage Caliper + Gliding Vernier Pointer
        Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(DesignTokens.Radius.cardShape)
                    .background(if (c.isDark) Color(0xFF060608) else c.surfaceSubtle)
                    .border(1.dp, c.borderHair, DesignTokens.Radius.cardShape)
                    .padding(DesignTokens.Spacing.s4),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)
            ) {
                strata.forEach { item ->
                    val isSelected = item.id == active.id
                    val segInteraction = remember(item.id) { MutableInteractionSource() }
                    val segPressed by segInteraction.collectIsPressedAsState()
                    val segScale by animateFloatAsState(
                        targetValue = if (segPressed) 0.94f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "seg_scale_${item.id}"
                    )
                    val segShape = RoundedCornerShape(8.dp)
                    val segBorderColor = when {
                        isSelected -> c.textPrimary
                        item.isJunk -> c.prismCoral.copy(alpha = 0.70f)
                        item.isFree -> c.borderHair
                        else -> Color.Transparent
                    }

                    Box(
                        modifier = Modifier
                            .weight(item.weight.coerceAtLeast(0.07f))
                            .fillMaxHeight()
                            .scale(segScale)
                            .clip(segShape)
                            .background(item.color)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = segBorderColor,
                                shape = segShape
                            )
                            .clickable(
                                interactionSource = segInteraction,
                                indication = null,
                                onClick = { onSelectStratum(item.id) }
                            )
                    ) {
                        if (item.isJunk) {
                            val hatchColor = c.prismCoral.copy(alpha = if (c.isDark) 0.76f else 0.80f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val step = 7.dp.toPx()
                                val h = size.height
                                var x = -h
                                while (x < size.width + h) {
                                    drawLine(
                                        color = hatchColor,
                                        start = Offset(x, h),
                                        end = Offset(x + h, 0f),
                                        strokeWidth = 1.4.dp.toPx()
                                    )
                                    x += step
                                }
                                drawLine(
                                    color = c.prismCoral,
                                    start = Offset(0f, h - 1.dp.toPx()),
                                    end = Offset(size.width, h - 1.dp.toPx()),
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                        } else if (item.isFree) {
                            val tickColor = c.borderMid.copy(alpha = 0.50f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val step = 9.dp.toPx()
                                var x = step
                                while (x < size.width - 2.dp.toPx()) {
                                    drawLine(
                                        color = tickColor,
                                        start = Offset(x, size.height * 0.62f),
                                        end = Offset(x, size.height * 0.86f),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    x += step
                                }
                            }
                        } else {
                            // Brushed metallic vertical sheen across solid anodized titanium blocks
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (c.isDark) 0.22f else 0.16f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = if (c.isDark) 0.20f else 0.12f)
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Swiss Vernier Hairline Calibration Ruler + Gliding Spring Caret Pointer
            val minorTick = c.borderMid.copy(alpha = 0.55f)
            val majorTick = c.textMuted
            val pointerColor = if (active.isJunk) c.prismCoral else c.textPrimary
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .padding(horizontal = DesignTokens.Spacing.s4)
            ) {
                val subdivisions = 20
                for (i in 0..subdivisions) {
                    val x = (size.width * i) / subdivisions
                    val isMajor = i % 5 == 0
                    drawLine(
                        color = if (isMajor) majorTick else minorTick,
                        start = Offset(x, 0f),
                        end = Offset(x, if (isMajor) 8.dp.toPx() else 4.dp.toPx()),
                        strokeWidth = (if (isMajor) 1.2.dp else 0.9.dp).toPx(),
                        cap = StrokeCap.Round
                    )
                }
                // Gliding machined Vernier indicator triangle pointing to live detail bar
                val px = size.width * pointerFraction
                val tipY = size.height
                val baseY = size.height - 5.5.dp.toPx()
                val halfBase = 4.5.dp.toPx()
                val caret = Path().apply {
                    moveTo(px, baseY)
                    lineTo(px - halfBase, tipY)
                    lineTo(px + halfBase, tipY)
                    close()
                }
                drawPath(caret, color = pointerColor)
            }

            // Live Stratum Detail Bar with smooth AnimatedContent transition
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = DesignTokens.TouchTarget.minSize)
                    .clip(DesignTokens.Radius.cardShape)
                    .background(if (c.isDark) Color(0xFF0A0A0D) else c.surfaceSubtle)
                    .border(1.dp, if (active.isJunk) c.prismCoral.copy(alpha = 0.45f) else c.borderHair, DesignTokens.Radius.cardShape)
                    .clickable(onClick = active.onOpen)
                    .padding(horizontal = DesignTokens.Spacing.s12, vertical = DesignTokens.Spacing.s12),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = active,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 4 }) togetherWith
                            (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 4 })
                    },
                    label = "stratum_detail"
                ) { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (item.isJunk) c.prismCoral.copy(alpha = 0.24f) else item.color)
                                .border(
                                    1.dp,
                                    if (item.isJunk) c.prismCoral else c.borderMid,
                                    RoundedCornerShape(4.dp)
                                )
                        ) {
                            if (item.isJunk) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        color = c.prismCoral,
                                        start = Offset(0f, size.height),
                                        end = Offset(size.width, 0f),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                }
                            }
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
                            ) {
                                Text(
                                    text = item.label,
                                    color = c.textPrimary,
                                    fontSize = DesignTokens.Type.body,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = item.sizeText,
                                    color = if (item.isJunk) c.prismCoral else c.textPrimary,
                                    fontSize = DesignTokens.Type.label,
                                    fontWeight = FontWeight.Medium,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = item.detail,
                                color = c.textSecondary,
                                fontSize = DesignTokens.Type.label,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open ${active.label}",
                    tint = c.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Tactile Hardware Primary Action
        SleekPrimaryButton(
            text = "Smart Scan",
            icon = Icons.Default.Radar,
            onClick = onPrimaryScanClick
        )
    }
}

/**
 * Precision Optical Gyro Aperture Scan Stage (Monolith Pro Smart Scan Centerpiece).
 * Zero idle CPU: sweep arc rotation runs strictly while isScanning == true.
 */
@Composable
fun PrismaBeamScanStage(
    isScanning: Boolean,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val angle = if (isScanning) {
        val transition = rememberInfiniteTransition(label = "aperture_sweep")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "sweep_deg"
        )
        value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(184.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(164.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 4.dp.toPx()
            val midR = outerR * 0.78f
            val innerR = outerR * 0.56f

            // Subtle photographic vignette halo behind aperture
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (isScanning) c.textPrimary.copy(alpha = 0.08f) else c.prismMint.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerR * 1.05f
                ),
                radius = outerR * 1.05f,
                center = center
            )

            // Outer bezel ring
            drawCircle(
                color = c.borderHair,
                radius = outerR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // 36 horological bezel degree ticks (major ticks at cardinal 90° angles)
            for (i in 0 until 36) {
                val rad = (i * 10.0) * PI / 180.0
                val isCardinal = i % 9 == 0
                val isMajor = i % 3 == 0
                val r0 = when {
                    isCardinal -> outerR - 12.dp.toPx()
                    isMajor -> outerR - 7.dp.toPx()
                    else -> outerR - 4.dp.toPx()
                }
                val sx = center.x + (cos(rad) * r0).toFloat()
                val sy = center.y + (sin(rad) * r0).toFloat()
                val ex = center.x + (cos(rad) * outerR).toFloat()
                val ey = center.y + (sin(rad) * outerR).toFloat()
                drawLine(
                    color = when {
                        isCardinal -> c.textPrimary
                        isMajor -> c.textMuted
                        else -> c.borderMid.copy(alpha = 0.65f)
                    },
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = (if (isCardinal) 1.8.dp else 1.dp).toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Middle aperture ring
            drawCircle(
                color = c.borderMid.copy(alpha = 0.8f),
                radius = midR,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            if (isScanning) {
                rotate(degrees = angle, pivot = center) {
                    // Luminous sweep wedge gradient tail
                    drawArc(
                        brush = Brush.sweepGradient(
                            0.0f to Color.Transparent,
                            0.74f to Color.Transparent,
                            0.94f to c.textPrimary.copy(alpha = 0.24f),
                            1.0f to c.textPrimary.copy(alpha = 0.92f),
                            center = center
                        ),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(center.x - midR, center.y - midR),
                        size = Size(midR * 2f, midR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                // Counter-rotating inner precision caliper arc
                rotate(degrees = -angle * 0.6f, pivot = center) {
                    drawArc(
                        color = c.textMuted.copy(alpha = 0.65f),
                        startAngle = -35f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(center.x - innerR, center.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = c.textMuted.copy(alpha = 0.35f),
                        startAngle = 145f,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(center.x - innerR, center.y - innerR),
                        size = Size(innerR * 2f, innerR * 2f),
                        style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            } else {
                drawCircle(
                    color = c.prismMint.copy(alpha = 0.72f),
                    radius = midR,
                    center = center,
                    style = Stroke(width = 1.8.dp.toPx())
                )
            }
        }

        // Core machined medallion
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (isScanning) Modifier.background(c.ctaBrush)
                    else Modifier.background(c.surfaceSubtle)
                )
                .border(
                    width = 1.dp,
                    color = when {
                        !isScanning -> c.prismMint.copy(alpha = 0.75f)
                        c.isDark -> Color.White.copy(alpha = 0.30f)
                        else -> Color.Black.copy(alpha = 0.14f)
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                .specularBevel(
                    peakColor = if (isScanning && c.isDark) Color.White.copy(alpha = 0.6f) else c.specularTop,
                    insetDp = 8.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isScanning) Icons.Default.Radar else Icons.Default.Check,
                contentDescription = null,
                tint = if (isScanning) c.ctaInk else c.prismMint,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * Braun / Teenage Engineering Monochrome Acoustic Hairline Equalizer.
 * Static whisper-calm ticks when idle (0% idle CPU).
 */
@Composable
fun FrequencyWaveformVisualizer(
    isAnimating: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val phase = if (isAnimating) {
        val transition = rememberInfiniteTransition(label = "waveform")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "phase"
        )
        value
    } else {
        0f
    }

    val barsCount = 29
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
    ) {
        val step = size.width / (barsCount + 1)
        val midY = size.height / 2f
        val barWidth = 2.dp.toPx()

        for (i in 0 until barsCount) {
            val x = step * (i + 1)
            val centerFactor = 1f - abs((i - (barsCount - 1) / 2f) / (barsCount / 2f))
            val amplitude = if (isAnimating) {
                (0.22f + 0.78f * abs(sin(phase + i * 0.42f))) * (0.35f + 0.65f * centerFactor)
            } else {
                0.18f + 0.14f * centerFactor
            }
            val halfLen = (amplitude * midY).coerceAtLeast(2.dp.toPx())
            drawLine(
                color = if (isAnimating) c.textPrimary.copy(alpha = 0.35f + 0.65f * centerFactor) else c.borderMid,
                start = Offset(x, midY - halfLen),
                end = Offset(x, midY + halfLen),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Bezel-Ticked Graduated Titanium Precision Ring Chart (Storage Analyzer).
 * Crisp outer horological tick marks, hairline segment dividers & recessed core plate.
 */
@Composable
fun SleekDonutChart(
    appsBytes: Long,
    mediaBytes: Long,
    docsBytes: Long,
    otherBytes: Long,
    totalFormatted: String,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val total = (appsBytes + mediaBytes + docsBytes + otherBytes).coerceAtLeast(1L).toFloat()
    val appsSweep = (appsBytes / total) * 360f
    val mediaSweep = (mediaBytes / total) * 360f
    val docsSweep = (docsBytes / total) * 360f
    val otherSweep = (otherBytes / total) * 360f

    Box(modifier = modifier.size(144.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(140.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val bezelR = size.minDimension / 2f - 1.dp.toPx()

            // Outer 24 watch-bezel micro ticks
            for (i in 0 until 24) {
                val rad = (i * 15.0) * PI / 180.0
                val major = i % 6 == 0
                val r0 = bezelR - (if (major) 4.dp else 2.dp).toPx()
                drawLine(
                    color = if (major) c.textMuted else c.borderMid.copy(alpha = 0.55f),
                    start = Offset(center.x + (cos(rad) * r0).toFloat(), center.y + (sin(rad) * r0).toFloat()),
                    end = Offset(center.x + (cos(rad) * bezelR).toFloat(), center.y + (sin(rad) * bezelR).toFloat()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val stroke = 12.dp.toPx()
            val ringD = size.minDimension - stroke - 16.dp.toPx()
            val topLeft = Offset((size.width - ringD) / 2f, (size.height - ringD) / 2f)
            val arcSize = Size(ringD, ringD)

            // Recessed track
            drawCircle(
                color = c.surfaceSubtle,
                radius = ringD / 2f,
                center = center,
                style = Stroke(width = stroke)
            )

            var currentAngle = -90f
            val segments = listOf(
                appsSweep to c.bandPrimary,
                mediaSweep to c.bandSecondary,
                docsSweep to c.bandTertiary,
                otherSweep to c.borderMid
            )
            segments.forEach { (sweep, color) ->
                if (sweep > 3f) {
                    drawArc(
                        color = color,
                        startAngle = currentAngle + 1.5f,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )
                }
                currentAngle += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                totalFormatted,
                color = c.textPrimary,
                fontSize = DesignTokens.Type.title,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.25).sp,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                "INDEXED",
                color = c.textMuted,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp
            )
        }
    }
}

/**
 * Tactile Anodized Titanium Plate Card with satin sheen, specular bevel fade & spring press physics.
 */
@Composable
fun SleekCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    borderColor: Color = CosmicCardBorder,
    padding: Dp = DesignTokens.Spacing.s16,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = PrismaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && enabled && isPressed) 0.982f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_press"
    )
    val baseBorder = if (borderColor == CosmicCardBorder) c.borderHair else borderColor
    val resolvedBorder = when {
        !enabled -> c.borderHair
        isPressed -> c.borderMid
        else -> baseBorder
    }
    val cardBrush = remember(c.isDark, isPressed) {
        when {
            isPressed && c.isDark -> Brush.verticalGradient(listOf(Color(0xFF26262E), Color(0xFF1A1A20)))
            isPressed && !c.isDark -> Brush.verticalGradient(listOf(Color(0xFFEBEBF0), Color(0xFFE2E2E8)))
            c.isDark -> Brush.verticalGradient(listOf(Color(0xFF16161B), Color(0xFF101013)))
            else -> Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF8F8FA)))
        }
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
            .scale(scale)
            .clip(DesignTokens.Radius.cardShape)
            .background(cardBrush)
            .border(1.dp, resolvedBorder, DesignTokens.Radius.cardShape)
            .specularBevel(
                peakColor = if (c.isDark) c.specularTop.copy(alpha = 0.80f) else Color.White,
                insetDp = 12.dp,
                strokeDp = 0.9.dp
            )
            .let {
                if (onClick != null) {
                    it.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = enabled,
                        onClick = onClick
                    )
                } else it
            }
            .padding(padding),
        content = content
    )
}

/**
 * Sculpted Monochrome Primary Hardware CTA (16–19.9:1 WCAG AAA contrast)
 * with tactile ceramic sheen & crisp spring detent.
 */
@Composable
fun SleekPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null
) {
    val c = PrismaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.972f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "btn_press"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .heightIn(min = DesignTokens.TouchTarget.minSize)
            .clip(DesignTokens.Radius.buttonShape)
            .then(
                if (enabled) Modifier.background(c.ctaBrush) else Modifier.background(c.surfaceSubtle)
            )
            .border(
                width = 1.dp,
                color = if (enabled) {
                    if (c.isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.16f)
                } else c.borderHair,
                shape = DesignTokens.Radius.buttonShape
            )
            .then(
                if (enabled) {
                    Modifier.specularBevel(
                        peakColor = if (c.isDark) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                        insetDp = 12.dp
                    )
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s12),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (enabled) c.ctaInk else c.textMuted
                )
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
            }
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    (fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 3 }) togetherWith
                        (fadeOut(tween(110)) + slideOutVertically(tween(110)) { -it / 3 })
                },
                label = "btn_label"
            ) { label ->
                Text(
                    text = label,
                    color = if (enabled) c.ctaInk else c.textMuted,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SleekSkeletonList(
    rowCount: Int = 5,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.s16),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
    ) {
        repeat(rowCount) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DesignTokens.Radius.cardShape)
                    .background(c.surfaceCard)
                    .border(1.dp, c.borderHair, DesignTokens.Radius.cardShape)
                    .padding(DesignTokens.Spacing.s16),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(DesignTokens.Radius.cardShape)
                        .background(c.surfaceSubtle.copy(alpha = pulse))
                )
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (index % 2 == 0) 0.70f else 0.54f)
                            .height(14.dp)
                            .clip(DesignTokens.Radius.cardShape)
                            .background(c.surfaceSubtle.copy(alpha = pulse))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.40f)
                            .height(12.dp)
                            .clip(DesignTokens.Radius.cardShape)
                            .background(c.borderHair.copy(alpha = pulse))
                    )
                }
            }
        }
    }
}

@Composable
fun SleekSkeletonGrid(
    columns: Int = 2,
    itemCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val transition = rememberInfiniteTransition(label = "grid_shimmer")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rows = (itemCount + columns - 1) / columns
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
            ) {
                for (cIdx in 0 until columns) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(112.dp)
                            .clip(DesignTokens.Radius.cardShape)
                            .background(c.surfaceCard.copy(alpha = pulse))
                            .border(1.dp, c.borderHair, DesignTokens.Radius.cardShape)
                    )
                }
            }
        }
    }
}

@Composable
fun SleekEmptyState(
    icon: ImageVector,
    message: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = SleekCyan
) {
    val c = PrismaTheme.colors
    val effectiveTint = if (iconTint == SleekCyan) c.textPrimary else iconTint
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.s24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        PrismaJewelWell(icon = icon, tint = effectiveTint, size = 56.dp, iconSize = 26.dp)
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
        Text(
            text = message,
            color = c.textSecondary,
            fontSize = DesignTokens.Type.body,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
        SleekPrimaryButton(
            text = ctaLabel,
            onClick = onCtaClick,
            modifier = Modifier.fillMaxWidth(0.75f)
        )
    }
}

@Composable
fun SleekErrorCard(
    title: String,
    explanation: String,
    retryLabel: String = "Retry",
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignTokens.Radius.cardShape)
            .background(c.errorBg)
            .border(1.dp, c.prismCoral, DesignTokens.Radius.cardShape)
            .padding(DesignTokens.Spacing.s16)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = "Error",
                tint = c.prismCoral,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
            Text(
                text = title,
                color = c.textPrimary,
                fontSize = DesignTokens.Type.title,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
        Text(
            text = explanation,
            color = c.textSecondary,
            fontSize = DesignTokens.Type.body
        )
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
        OutlinedButton(
            onClick = onRetry,
            shape = DesignTokens.Radius.buttonShape,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = c.surfaceCard,
                contentColor = c.prismCoral
            ),
            modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
        ) {
            Text(
                text = retryLabel,
                color = c.prismCoral,
                fontSize = DesignTokens.Type.body,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun SleekSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignTokens.Radius.segmentedShape)
            .background(c.surfaceSubtle)
            .border(1.dp, c.borderHair, DesignTokens.Radius.segmentedShape)
            .padding(DesignTokens.Spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val interactionSource = remember(index) { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (isPressed) 0.96f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "seg_ctrl_scale_$index"
            )
            val bgColor by animateColorAsState(
                targetValue = if (selected) c.surfaceCard else Color.Transparent,
                animationSpec = tween(160),
                label = "seg_ctrl_bg_$index"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) c.borderMid else Color.Transparent,
                animationSpec = tween(160),
                label = "seg_ctrl_border_$index"
            )
            val textColor by animateColorAsState(
                targetValue = if (selected) c.textPrimary else c.textSecondary,
                animationSpec = tween(160),
                label = "seg_ctrl_txt_$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .scale(scale)
                    .heightIn(min = DesignTokens.TouchTarget.minSize)
                    .clip(DesignTokens.Radius.segmentedShape)
                    .background(bgColor)
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = borderColor,
                        shape = DesignTokens.Radius.segmentedShape
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(index)
                    }
                    .padding(horizontal = DesignTokens.Spacing.s8),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = textColor,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SleekFilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = PrismaTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "chip_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) c.textPrimary else c.surfaceCard,
        animationSpec = tween(160),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) c.textPrimary else c.borderHair,
        animationSpec = tween(160),
        label = "chip_border"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) c.ctaInk else c.textSecondary,
        animationSpec = tween(160),
        label = "chip_txt"
    )
    Row(
        modifier = modifier
            .scale(scale)
            .heightIn(min = DesignTokens.TouchTarget.minSize)
            .clip(DesignTokens.Radius.chipShape)
            .background(bgColor)
            .border(
                width = 1.dp,
                color = borderColor,
                shape = DesignTokens.Radius.chipShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = DesignTokens.Spacing.s16),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = DesignTokens.Type.label,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SleekStepper(
    label: String,
    valueText: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    enabledDecrement: Boolean = true,
    enabledIncrement: Boolean = true,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    val haptic = LocalHapticFeedback.current
    val decInteraction = remember { MutableInteractionSource() }
    val incInteraction = remember { MutableInteractionSource() }
    val decPressed by decInteraction.collectIsPressedAsState()
    val incPressed by incInteraction.collectIsPressedAsState()
    val decScale by animateFloatAsState(
        targetValue = if (enabledDecrement && decPressed) 0.88f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "step_dec"
    )
    val incScale by animateFloatAsState(
        targetValue = if (enabledIncrement && incPressed) 0.88f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "step_inc"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignTokens.Radius.cardShape)
            .background(c.surfaceSubtle)
            .border(1.dp, c.borderHair, DesignTokens.Radius.cardShape)
            .padding(horizontal = DesignTokens.Spacing.s12, vertical = DesignTokens.Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = c.textPrimary,
            fontSize = DesignTokens.Type.body,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrement()
                },
                enabled = enabledDecrement,
                interactionSource = decInteraction,
                modifier = Modifier
                    .scale(decScale)
                    .size(DesignTokens.TouchTarget.minSize)
                    .clip(DesignTokens.Radius.buttonShape)
                    .background(c.surfaceCard)
                    .border(1.dp, c.borderHair, DesignTokens.Radius.buttonShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Decrease $label",
                    tint = if (enabledDecrement) c.textPrimary else c.textMuted
                )
            }
            AnimatedContent(
                targetState = valueText,
                transitionSpec = {
                    (fadeIn(tween(150)) + slideInVertically(tween(150)) { it / 2 }) togetherWith
                        (fadeOut(tween(100)) + slideOutVertically(tween(100)) { -it / 2 })
                },
                label = "stepper_val"
            ) { v ->
                Text(
                    text = v,
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrement()
                },
                enabled = enabledIncrement,
                interactionSource = incInteraction,
                modifier = Modifier
                    .scale(incScale)
                    .size(DesignTokens.TouchTarget.minSize)
                    .clip(DesignTokens.Radius.buttonShape)
                    .background(c.surfaceCard)
                    .border(1.dp, c.borderHair, DesignTokens.Radius.buttonShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Increase $label",
                    tint = if (enabledIncrement) c.textPrimary else c.textMuted
                )
            }
        }
    }
}

@Composable
fun SleekAccordion(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color = SleekCyan,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = PrismaTheme.colors
    val haptic = LocalHapticFeedback.current
    val effectiveTint = if (iconTint == SleekCyan) c.textPrimary else iconTint
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "accordion_chevron"
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) c.borderMid else c.borderHair,
        animationSpec = tween(180),
        label = "accordion_border"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignTokens.Radius.cardShape)
            .background(c.surfaceCard)
            .border(1.dp, borderColor, DesignTokens.Radius.cardShape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = DesignTokens.TouchTarget.minSize)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                }
                .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                PrismaJewelWell(icon = icon, tint = effectiveTint, size = 36.dp, iconSize = 18.dp)
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                Column {
                    Text(
                        text = title,
                        color = c.textPrimary,
                        fontSize = DesignTokens.Type.body,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = subtitle,
                        color = c.textSecondary,
                        fontSize = DesignTokens.Type.label,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = c.textSecondary,
                modifier = Modifier.rotate(chevronRotation)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeOut(tween(120))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = DesignTokens.Spacing.s16,
                        end = DesignTokens.Spacing.s16,
                        bottom = DesignTokens.Spacing.s16
                    ),
                content = content
            )
        }
    }
}
