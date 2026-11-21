package com.freedroid.maid.feature.cleaning

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.CardCharcoal
import com.freedroid.maid.core.theme.CardSecondary
import com.freedroid.maid.core.theme.DividerDark
import com.freedroid.maid.core.theme.EmeraldAccent
import com.freedroid.maid.core.theme.PureBlack
import com.freedroid.maid.core.theme.TextPrimary
import com.freedroid.maid.core.theme.TextSecondary
import com.freedroid.maid.feature.apps.AppManagerViewModel
import com.freedroid.maid.feature.duplicate.DuplicateViewModel
import com.freedroid.maid.feature.home.HomeViewModel
import com.freedroid.maid.feature.junk.JunkViewModel

/**
 * Screen C — Deep Clean (Exact Reference Design Recreation)
 *
 * Features:
 * - Pure black background (#000000)
 * - Upper-left back arrow
 * - Centered title: "Deep clean"
 * - Storage usage percentage in prominent white text (e.g. 32%)
 * - Thin horizontal storage progress bar with emerald accent
 * - Available storage information underneath (e.g. "34.3 GB available of 50.5 GB")
 * - Vertical stack of rounded dark-grey recommendation cards:
 *   - Rarely used applications / App cache
 *   - Large files
 *   - Duplicate photos & files
 *   - APK installation files
 * - Circular action icon on the right of each card
 * - Safe preview & navigation: never deletes immediately on tap
 */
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

    val stats = homeUiState.storageStats
    val haptic = LocalHapticFeedback.current

    val targetFraction = if (stats.totalBytes > 0) {
        (stats.usedBytes.toFloat() / stats.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 800),
        label = "animatedProgress"
    )
    val animatedPercent by animateFloatAsState(
        targetValue = targetFraction * 100f,
        animationSpec = tween(durationMillis = 800),
        label = "animatedPercent"
    )

    val availableStr = StorageUtils.formatBytes(stats.freeBytes)
    val totalStr = StorageUtils.formatBytes(stats.totalBytes)

    // Real dynamic counts from sub-engines
    val apkItems = junkUiState.items.filter { it.category == JunkCategory.OBSOLETE_APK }
    val apkCount = apkItems.size
    val apkSize = apkItems.sumOf { it.size }

    val dupCount = dupUiState.groups.sumOf { it.files.size }
    val dupWasted = dupUiState.totalWastedBytes

    val appsCount = appUiState.apps.size
    val appCacheEstimate = appUiState.totalCacheBytes

    val scrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header: Back arrow at upper-left and centered title "Deep clean"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 12.dp)
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Deep clean",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Storage Usage Percentage in prominent white text (Animated)
            Text(
                text = "${animatedPercent.toInt()}%",
                color = TextPrimary,
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Thin Horizontal Storage Progress Bar with emerald accent (Animated)
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = EmeraldAccent,
                trackColor = DividerDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Available Storage Information underneath
            Text(
                text = "$availableStr available of $totalStr",
                color = TextSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Vertical Stack of Rounded Dark-Grey Recommendation Cards (#171717)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Recommendation 1: Rarely used applications
                DeepCleanRecommendationCard(
                    icon = Icons.Default.Apps,
                    title = "Rarely used applications",
                    explanation = "Free space by removing unused packages or clearing app cache",
                    metric = if (appCacheEstimate > 0L) {
                        "$appsCount apps • ${StorageUtils.formatBytes(appCacheEstimate)} cache"
                    } else {
                        "$appsCount installed applications"
                    },
                    onClick = onNavigateToApps
                )

                // Recommendation 2: Large files
                DeepCleanRecommendationCard(
                    icon = Icons.Default.VideoFile,
                    title = "Large files",
                    explanation = "Inspect and safely clean videos, archives and huge files",
                    metric = "Scan largest files across directories",
                    onClick = onNavigateToAnalyzer
                )

                // Recommendation 3: Duplicate photos & files
                DeepCleanRecommendationCard(
                    icon = Icons.Default.ContentCopy,
                    title = "Duplicate files",
                    explanation = "Exact identical copies detected with cryptographic SHA-256",
                    metric = if (dupCount > 0) {
                        "$dupCount duplicates • ${StorageUtils.formatBytes(dupWasted)}"
                    } else {
                        "Ready to scan duplicates"
                    },
                    onClick = onNavigateToDuplicates
                )

                // Recommendation 4: APK installation files
                DeepCleanRecommendationCard(
                    icon = Icons.Default.FolderZip,
                    title = "APK installation files",
                    explanation = "Package installers already installed or obsolete",
                    metric = if (apkCount > 0) {
                        "$apkCount APKs found • ${StorageUtils.formatBytes(apkSize)}"
                    } else {
                        "Clean obsolete package files"
                    },
                    onClick = onNavigateToCleaner
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * Reusable recommendation card matching Screen C specifications.
 */
@Composable
private fun DeepCleanRecommendationCard(
    icon: ImageVector,
    title: String,
    explanation: String,
    metric: String,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        colors = CardDefaults.cardColors(containerColor = CardCharcoal),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PureBlack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = explanation,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = metric,
                    color = EmeraldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Circular action icon on the right
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(CardSecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = "Open",
                    tint = EmeraldAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
