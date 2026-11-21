package com.freedroid.maid.feature.cleaning

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.CardCharcoal
import com.freedroid.maid.core.theme.DividerDark
import com.freedroid.maid.core.theme.EmeraldAccent
import com.freedroid.maid.core.theme.PureBlack
import com.freedroid.maid.core.theme.TextPrimary
import com.freedroid.maid.core.theme.TextSecondary
import com.freedroid.maid.feature.junk.JunkViewModel
import com.freedroid.maid.ui.components.EmeraldParticleSphere

/**
 * Screen B — Cleaning Progress (Exact Reference Design Recreation)
 *
 * Features:
 * - Pure black background (#000000)
 * - Minimal top-right settings icon
 * - Centered title: "Cleaning..."
 * - Large animated emerald particle-wave sphere with live scanned data inside
 * - Anchored charcoal statistics card at the bottom with real engine metrics:
 *   - Cache files
 *   - Obsolete files
 *   - Residuals
 *   - Storage-related data
 * - Cancellation and appropriate progress states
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

    // Automatically initiate scan if not currently running or populated
    LaunchedEffect(Unit) {
        if (!uiState.isScanning && uiState.items.isEmpty()) {
            junkViewModel.startScan()
        }
    }

    // Real metric calculations from current scan engine state
    val cacheBytes = uiState.items
        .filter { it.category == JunkCategory.CACHE_FILES || it.category == JunkCategory.THUMBNAIL_CACHE }
        .sumOf { it.size }
    val cacheCount = uiState.items
        .count { it.category == JunkCategory.CACHE_FILES || it.category == JunkCategory.THUMBNAIL_CACHE }

    val obsoleteBytes = uiState.items
        .filter { it.category == JunkCategory.OBSOLETE_APK || it.category == JunkCategory.APP_LEFTOVERS }
        .sumOf { it.size }
    val obsoleteCount = uiState.items
        .count { it.category == JunkCategory.OBSOLETE_APK || it.category == JunkCategory.APP_LEFTOVERS }

    val residualBytes = uiState.items
        .filter { it.category == JunkCategory.EMPTY_DIRECTORIES || it.category == JunkCategory.LOG_FILES }
        .sumOf { it.size }
    val residualCount = uiState.items
        .count { it.category == JunkCategory.EMPTY_DIRECTORIES || it.category == JunkCategory.LOG_FILES }

    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current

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
            // Top Header: Centered title "Cleaning..." with minimal top-right Settings icon
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 8.dp)
        ) {
            Text(
                text = if (uiState.isScanning) "Cleaning..." else "Scan Complete",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Center)
            )

            IconButton(
                onClick = onNavigateToSettings,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = TextSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Large Animated Emerald Particle-Wave Sphere with live stats inside
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            EmeraldParticleSphere(
                modifier = Modifier.size(260.dp),
                isScanning = uiState.isScanning
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    val formattedTotal = StorageUtils.formatBytes(uiState.totalFoundBytes)
                    val parts = formattedTotal.split(" ")
                    val valuePart = parts.firstOrNull() ?: "0"
                    val unitPart = parts.drop(1).joinToString(" ")

                    Text(
                        text = valuePart,
                        color = TextPrimary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )

                    Text(
                        text = unitPart,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (uiState.isScanning) {
                            uiState.progress.phase.title
                        } else {
                            "${uiState.items.size} files found"
                        },
                        color = EmeraldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Anchored Charcoal Statistics Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = CardCharcoal),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Scan Summary",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Row 1: Cache Files
                ScanCategoryRow(
                    icon = Icons.Default.Cached,
                    label = "Cache files",
                    value = StorageUtils.formatBytes(cacheBytes),
                    count = "$cacheCount items"
                )

                RowDivider()

                // Row 2: Obsolete Files
                ScanCategoryRow(
                    icon = Icons.Default.FolderZip,
                    label = "Obsolete files",
                    value = StorageUtils.formatBytes(obsoleteBytes),
                    count = "$obsoleteCount items"
                )

                RowDivider()

                // Row 3: Residuals
                ScanCategoryRow(
                    icon = Icons.Default.DeleteSweep,
                    label = "Residuals & Logs",
                    value = StorageUtils.formatBytes(residualBytes),
                    count = "$residualCount items"
                )

                RowDivider()

                // Row 4: Total Storage Data
                ScanCategoryRow(
                    icon = Icons.Default.Layers,
                    label = "Reclaimable space",
                    value = StorageUtils.formatBytes(uiState.totalFoundBytes),
                    count = "${uiState.items.size} total files",
                    isHighlight = true
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Bottom Action Button Row
                if (uiState.isScanning) {
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            junkViewModel.stopScan()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Stop Scanning",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateToJunkDetails()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                        ) {
                            Text(
                                text = "Review Items",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNavigateToDeepClean()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldAccent,
                                contentColor = PureBlack
                            )
                        ) {
                            Text(
                                text = "Deep Clean",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
}

@Composable
private fun ScanCategoryRow(
    icon: ImageVector,
    label: String,
    value: String,
    count: String,
    isHighlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isHighlight) EmeraldAccent else TextSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = if (isHighlight) TextPrimary else TextPrimary.copy(alpha = 0.9f),
                fontSize = 13.sp,
                fontWeight = if (isHighlight) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = count,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        Text(
            text = value,
            color = if (isHighlight) EmeraldAccent else TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.5.dp)
            .background(DividerDark)
            .padding(vertical = 4.dp)
    )
}
