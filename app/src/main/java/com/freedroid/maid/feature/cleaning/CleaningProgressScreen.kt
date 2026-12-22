package com.freedroid.maid.feature.cleaning

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.feature.junk.JunkViewModel
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.FrequencyWaveformVisualizer
import com.freedroid.maid.ui.components.MonolithDivider
import com.freedroid.maid.ui.components.PrismaBeamScanStage
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekEmptyState
import com.freedroid.maid.ui.components.SleekPrimaryButton

/**
 * Screen 2 — Smart Scan (Monolith Precision Optical Aperture)
 * Horological sweep ring (animates only while scanning; 0% idle CPU), tabular readouts,
 * hairline checklist rows, and monochrome acoustic visualizer.
 */
@Composable
fun CleaningProgressScreen(
    junkViewModel: JunkViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeepClean: () -> Unit,
    onNavigateToJunkDetails: () -> Unit
) {
    val uiState by junkViewModel.uiState.collectAsState()
    val c = PrismaTheme.colors

    LaunchedEffect(Unit) {
        if (!uiState.isScanning && uiState.items.isEmpty()) {
            junkViewModel.startScan()
        }
    }

    val cacheBytes = uiState.items
        .filter { it.category == JunkCategory.CACHE_FILES || it.category == JunkCategory.THUMBNAIL_CACHE }
        .sumOf { it.size }
    val residualBytes = uiState.items
        .filter { it.category == JunkCategory.EMPTY_DIRECTORIES || it.category == JunkCategory.LOG_FILES }
        .sumOf { it.size }
    val obsoleteBytes = uiState.items
        .filter { it.category == JunkCategory.OBSOLETE_APK || it.category == JunkCategory.APP_LEFTOVERS }
        .sumOf { it.size }

    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current

    CosmicBackground(
        scene = CosmicScene.SCANNER,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = DesignTokens.Spacing.s16)
                .verticalScroll(scrollState)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DesignTokens.Spacing.s16, bottom = DesignTokens.Spacing.s12),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(DesignTokens.TouchTarget.minSize)
                        .clip(DesignTokens.Radius.buttonShape)
                        .background(c.surfaceCard)
                        .border(1.dp, c.borderHair, DesignTokens.Radius.buttonShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = c.textPrimary
                    )
                }

                Text(
                    text = "Smart Scan",
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.25).sp
                )

                // Restrained live optical badge
                Row(
                    modifier = Modifier
                        .clip(DesignTokens.Radius.chipShape)
                        .background(c.surfaceCard)
                        .border(1.dp, c.borderHair, DesignTokens.Radius.chipShape)
                        .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s4),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (uiState.isScanning) c.textPrimary else c.prismMint)
                    )
                    Text(
                        text = if (uiState.isScanning) "SCAN" else "DONE",
                        color = c.textPrimary,
                        fontSize = DesignTokens.Type.label,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            SleekCard(modifier = Modifier.fillMaxWidth(), padding = DesignTokens.Spacing.s16) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PrismaBeamScanStage(isScanning = uiState.isScanning)
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                    Text(
                        text = if (uiState.isScanning) "Inspecting Strata" else StorageUtils.formatBytes(uiState.totalFoundBytes),
                        color = c.textPrimary,
                        fontSize = DesignTokens.Type.hero,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.5).sp,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                    Text(
                        text = if (uiState.isScanning) {
                            "Checking app cache, leftovers & obsolete APKs"
                        } else {
                            "Identified across ${uiState.items.size} reclaimable items"
                        },
                        color = c.textSecondary,
                        fontSize = DesignTokens.Type.body,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))

            SleekCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = if (!uiState.isScanning && uiState.items.isNotEmpty()) onNavigateToJunkDetails else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)) {
                    ScannerChecklistRow(
                        title = "App & Thumbnail Cache",
                        bytes = cacheBytes,
                        icon = Icons.Default.Storage,
                        iconTint = c.textPrimary,
                        isCompleted = !uiState.isScanning || cacheBytes > 0,
                        isActive = uiState.isScanning && cacheBytes == 0L
                    )
                    MonolithDivider()
                    ScannerChecklistRow(
                        title = "Residual Logs & Empty Dirs",
                        bytes = residualBytes,
                        icon = Icons.Default.Folder,
                        iconTint = c.textPrimary,
                        isCompleted = !uiState.isScanning || residualBytes > 0,
                        isActive = uiState.isScanning && cacheBytes > 0 && residualBytes == 0L
                    )
                    MonolithDivider()
                    ScannerChecklistRow(
                        title = "Obsolete APKs & Leftovers",
                        bytes = obsoleteBytes,
                        icon = Icons.Default.Delete,
                        iconTint = c.textPrimary,
                        isCompleted = !uiState.isScanning || obsoleteBytes > 0,
                        isActive = uiState.isScanning && residualBytes > 0 && obsoleteBytes == 0L
                    )
                }
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))

            FrequencyWaveformVisualizer(isAnimating = uiState.isScanning)

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))

            if (!uiState.isScanning && uiState.items.isEmpty()) {
                SleekEmptyState(
                    icon = Icons.Default.Check,
                    message = "Device storage is already clean.",
                    ctaLabel = "Re-run Smart Scan",
                    onCtaClick = { junkViewModel.startScan() },
                    iconTint = c.prismMint
                )
            } else {
                SleekPrimaryButton(
                    text = if (uiState.isScanning) "Pause & Review Found" else "Review Scan Results",
                    icon = if (uiState.isScanning) Icons.Default.Pause else Icons.Default.Radar,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (uiState.isScanning) {
                            junkViewModel.stopScan()
                        }
                        onNavigateToJunkDetails()
                    }
                )
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s24))
        }
    }
}

@Composable
private fun ScannerChecklistRow(
    title: String,
    bytes: Long,
    icon: ImageVector,
    iconTint: Color,
    isCompleted: Boolean,
    isActive: Boolean
) {
    val c = PrismaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                PrismaJewelWell(icon = icon, tint = iconTint, size = 36.dp, iconSize = 18.dp)
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                Text(
                    text = title,
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (bytes > 0) StorageUtils.formatBytes(bytes) else if (isActive) "Scanning" else "Queued",
                    color = if (bytes > 0) c.textPrimary else c.textSecondary,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                if (isCompleted) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(c.prismMint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Done",
                            tint = c.ctaInk,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
        if (isActive) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(DesignTokens.Radius.cardShape),
                color = c.textPrimary,
                trackColor = c.surfaceSubtle
            )
        }
    }
}
