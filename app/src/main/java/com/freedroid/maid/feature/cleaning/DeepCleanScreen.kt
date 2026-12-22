package com.freedroid.maid.feature.cleaning

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.feature.apps.AppManagerViewModel
import com.freedroid.maid.feature.duplicate.DuplicateViewModel
import com.freedroid.maid.feature.home.HomeViewModel
import com.freedroid.maid.feature.junk.JunkViewModel
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.MonolithSectionLabel
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.SleekCard

@Composable
fun DeepCleanScreen(
    homeViewModel: HomeViewModel,
    junkViewModel: JunkViewModel,
    appManagerViewModel: AppManagerViewModel,
    duplicateViewModel: DuplicateViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToAnalyzer: () -> Unit,
    onNavigateToDuplicates: () -> Unit,
    onNavigateToCleaner: () -> Unit
) {
    val homeUiState by homeViewModel.uiState.collectAsState()
    val junkUiState by junkViewModel.uiState.collectAsState()
    val appUiState by appManagerViewModel.uiState.collectAsState()
    val dupUiState by duplicateViewModel.uiState.collectAsState()

    val c = PrismaTheme.colors
    val stats = homeUiState.storageStats
    val haptic = LocalHapticFeedback.current

    val targetFraction = if (stats.totalBytes > 0) {
        (stats.usedBytes.toFloat() / stats.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 600),
        label = "animatedProgress"
    )

    val availableStr = StorageUtils.formatBytes(stats.freeBytes)
    val totalStr = StorageUtils.formatBytes(stats.totalBytes)

    val apkItems = junkUiState.items.filter { it.category == JunkCategory.OBSOLETE_APK }
    val apkCount = apkItems.size
    val apkSize = apkItems.sumOf { it.size }
    val dupCount = dupUiState.groups.sumOf { it.files.size }
    val dupWasted = dupUiState.totalWastedBytes
    val appsCount = appUiState.apps.size
    val appCacheEstimate = appUiState.totalCacheBytes

    val scrollState = rememberScrollState()

    CosmicBackground(
        scene = CosmicScene.DEFAULT,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = DesignTokens.Spacing.s16)
                .verticalScroll(scrollState)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = DesignTokens.Spacing.s16, bottom = DesignTokens.Spacing.s12)
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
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
                    text = "Deep Clean",
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.25).sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))

            SleekCard(modifier = Modifier.fillMaxWidth(), padding = DesignTokens.Spacing.s24) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "STORAGE UTILIZED",
                        color = c.textMuted,
                        fontSize = DesignTokens.Type.label,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                    Text(
                        text = "${(animatedProgress * 100f).toInt()}%",
                        color = c.textPrimary,
                        fontSize = DesignTokens.Type.hero,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.5).sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(DesignTokens.Radius.cardShape),
                        color = c.textPrimary,
                        trackColor = c.surfaceSubtle
                    )
                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                    Text(
                        text = "$availableStr available of $totalStr",
                        color = c.textSecondary,
                        fontSize = DesignTokens.Type.body,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s24))

            MonolithSectionLabel(text = "Recommendations", trailingText = "04")
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
            ) {
                DeepCleanRecommendationCard(
                    icon = Icons.Default.Apps,
                    title = "Rarely used applications",
                    explanation = "Inspect packages and clear accumulated app cache",
                    metric = if (appCacheEstimate > 0L) {
                        "$appsCount apps • ${StorageUtils.formatBytes(appCacheEstimate)} cache"
                    } else {
                        "$appsCount installed applications"
                    },
                    onClick = onNavigateToApps
                )

                DeepCleanRecommendationCard(
                    icon = Icons.Default.VideoFile,
                    title = "Large files",
                    explanation = "Inspect and clean heavy videos, archives, and files",
                    metric = "Inspect largest files by directory",
                    onClick = onNavigateToAnalyzer
                )

                DeepCleanRecommendationCard(
                    icon = Icons.Default.ContentCopy,
                    title = "Duplicate files",
                    explanation = "Exact identical copies verified via SHA-256",
                    metric = if (dupCount > 0) {
                        "$dupCount duplicates • ${StorageUtils.formatBytes(dupWasted)}"
                    } else {
                        "Ready to scan duplicates"
                    },
                    onClick = onNavigateToDuplicates
                )

                DeepCleanRecommendationCard(
                    icon = Icons.Default.FolderZip,
                    title = "APK installation files",
                    explanation = "Obsolete package installers ready for cleanup",
                    metric = if (apkCount > 0) {
                        "$apkCount APKs • ${StorageUtils.formatBytes(apkSize)}"
                    } else {
                        "Clean obsolete package files"
                    },
                    onClick = onNavigateToCleaner
                )
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s32))
        }
    }
}

@Composable
private fun DeepCleanRecommendationCard(
    icon: ImageVector,
    title: String,
    explanation: String,
    metric: String,
    onClick: () -> Unit
) {
    val c = PrismaTheme.colors
    val haptic = LocalHapticFeedback.current
    SleekCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrismaJewelWell(
                icon = icon,
                tint = c.textPrimary,
                size = 44.dp,
                iconSize = 20.dp
            )

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                Text(
                    text = explanation,
                    color = c.textSecondary,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                Text(
                    text = metric,
                    color = c.textMuted,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open",
                tint = c.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
