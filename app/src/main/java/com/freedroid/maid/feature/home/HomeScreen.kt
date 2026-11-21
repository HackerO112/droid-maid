package com.freedroid.maid.feature.home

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
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.theme.CardCharcoal
import com.freedroid.maid.core.theme.CoralGlow
import com.freedroid.maid.core.theme.EmeraldAccent
import com.freedroid.maid.core.theme.PureBlack
import com.freedroid.maid.core.theme.TextPrimary
import com.freedroid.maid.core.theme.TextSecondary
import com.freedroid.maid.ui.components.EmeraldParticleSphere
import java.util.Locale

/**
 * Screen A — Home Dashboard (Exact Reference Design Recreation)
 *
 * Features:
 * - Pure black background (#000000)
 * - Minimal top-right settings icon
 * - Large glowing emerald particle-wave sphere in upper-middle
 * - Storage amount (large white number) and GB in center of sphere
 * - Small optimization message below sphere
 * - Green Optimize pill action beneath message
 * - Four dark charcoal feature cards in a 2x2 grid (Cleaner, Storage, Duplicates, Media)
 * - Full-width Manage Installed Apps card at the bottom
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToCleaner: () -> Unit,
    onNavigateToAnalyzer: () -> Unit,
    onNavigateToDuplicates: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToMedia: () -> Unit,
    onNavigateToTools: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToCleaningProgress: () -> Unit,
    onNavigateToDeepClean: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current

    // Used storage calculations
    val usedBytes = uiState.storageStats.usedBytes
    val totalBytes = uiState.storageStats.totalBytes

    val targetGb = if (usedBytes > 0) {
        (usedBytes.toFloat() / (1024f * 1024f * 1024f))
    } else {
        0f
    }
    val animatedGb by animateFloatAsState(
        targetValue = targetGb,
        animationSpec = tween(durationMillis = 800),
        label = "animatedGb"
    )
    val usedGbValue = String.format(Locale.US, "%.1f", animatedGb)

    val totalGbValue = if (totalBytes > 0) {
        String.format(Locale.US, "%.1f", totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
    } else {
        "0.0"
    }

    // Dynamic contextual storage health tip
    val usedRatio = if (totalBytes > 0) usedBytes.toFloat() / totalBytes.toFloat() else 0f
    val (healthTip, tipColor) = when {
        usedRatio >= 0.85f -> "Critical: Storage is nearly full!" to CoralGlow
        usedRatio >= 0.60f -> "Storage can be optimized" to TextSecondary
        else -> "Storage is clean and healthy" to EmeraldAccent
    }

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
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Minimal with Small Settings Icon at top-right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Upper-Middle: Large Glowing Emerald Particle-Wave Sphere
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                EmeraldParticleSphere(
                    modifier = Modifier
                        .size(250.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNavigateToDeepClean()
                        },
                    isScanning = false
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = usedGbValue,
                            color = TextPrimary,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "GB",
                            color = TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.5.sp
                        )
                        if (totalBytes > 0) {
                            Text(
                                text = "/ $totalGbValue GB",
                                color = TextSecondary.copy(alpha = 0.7f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dynamic optimization message below the sphere
            Text(
                text = healthTip,
                color = tipColor,
                fontSize = 13.sp,
                fontWeight = if (usedRatio >= 0.85f) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Health Grade Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(tipColor.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Health: ${uiState.healthGrade}",
                    color = tipColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Green Optimize Action beneath message
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigateToCleaningProgress()
                },
                modifier = Modifier
                    .width(180.dp)
                    .height(44.dp),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldAccent,
                    contentColor = PureBlack
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 2.dp
                )
            ) {
                Text(
                    text = "Optimize",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Four Dark Charcoal Feature Cards arranged in a 2 x 2 Grid
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Row 1: Cleaner & Storage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Cleaner",
                        subtitle = "Junk & cache",
                        icon = Icons.Default.CleaningServices,
                        onClick = onNavigateToCleaner
                    )
                    DashboardFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Storage",
                        subtitle = "Analyzer & files",
                        icon = Icons.Default.PieChart,
                        onClick = onNavigateToAnalyzer
                    )
                }

                // Row 2: Duplicates & Media
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Duplicates",
                        subtitle = "Exact SHA-256",
                        icon = Icons.Default.ContentCopy,
                        onClick = onNavigateToDuplicates
                    )
                    DashboardFeatureCard(
                        modifier = Modifier.weight(1f),
                        title = "Media",
                        subtitle = "Photos & video",
                        icon = Icons.Default.PermMedia,
                        onClick = onNavigateToMedia
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Full-Width Manage Installed Apps Card at the bottom
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateToApps()
                    },
                colors = CardDefaults.cardColors(containerColor = CardCharcoal),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(PureBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manage installed apps",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "App cache & accessibility clean",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Bottom spacing for safe scrolling
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Minimal charcoal feature card matching Screen A 2x2 grid.
 */
@Composable
private fun DashboardFeatureCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Card(
        modifier = modifier
            .height(100.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        colors = CardDefaults.cardColors(containerColor = CardCharcoal),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = EmeraldAccent,
                modifier = Modifier.size(24.dp)
            )

            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}
