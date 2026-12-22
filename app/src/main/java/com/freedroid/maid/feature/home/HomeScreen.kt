package com.freedroid.maid.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.core.theme.windowBreakpoint
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.IsometricCubeLogo
import com.freedroid.maid.ui.components.MonolithDivider
import com.freedroid.maid.ui.components.MonolithSectionLabel
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.PrismaStorageStrataCard
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekPrimaryButton
import com.freedroid.maid.ui.components.SleekSkeletonGrid
import com.freedroid.maid.ui.components.StorageStratumUi

private data class BentoDestination(
    val index: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

private data class QuickSuiteCard(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

/**
 * Screen 1 — DroidMaid Monolith Precision Storage Instrument
 *
 * 95% quiet architectural monochrome with restrained semantic signals:
 * - Signature Optical Storage Caliper with graduated luminance ramp + hatched junk marker
 * - Swiss Vernier hairline ruler scale + smooth animated stratum detail strip
 * - Indexed architectural module grid with machined recessed icon wells
 * - Zero ambient color smog, zero idle CPU wakeups, >= 4.8:1 contrast across Dark & Light
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onNavigateToDeepClean: () -> Unit,
    onNavigateToPrivacy: () -> Unit = onNavigateToTools
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    val c = PrismaTheme.colors
    var showHubSheet by remember { mutableStateOf(false) }
    var selectedStratumId by remember { mutableStateOf("junk") }

    val stats = uiState.storageStats
    val totalSafe = stats.totalBytes.coerceAtLeast(1L)
    val usedSafe = stats.usedBytes.coerceAtLeast(0L)
    val freeSafe = stats.freeBytes.coerceAtLeast(0L)

    val measuredJunkBytes = uiState.measuredJunkBytes
    val hasJunkScanned = measuredJunkBytes != null
    val junkBytes = measuredJunkBytes ?: 0L
    val hasJunkEstimate = junkBytes > 0L

    // Real disk metrics from StatFs + folder scan (zero fabricated percentage guesses)
    val mediaBytes = stats.imagesBytes + stats.videosBytes + stats.audioBytes
    val docsBytes = stats.documentsBytes
    val appsBytes = if (stats.appsBytes > 0L) {
        stats.appsBytes
    } else {
        (stats.otherBytes - junkBytes).coerceAtLeast(0L)
    }

    val freeText = if (stats.totalBytes > 0L) {
        "${StorageUtils.formatBytes(freeSafe)} free"
    } else if (uiState.isRefreshing) {
        "Scanning..."
    } else {
        "Storage unavailable"
    }
    val usedSummaryText = if (stats.totalBytes > 0L) {
        "${StorageUtils.formatBytes(usedSafe)} used of ${StorageUtils.formatBytes(stats.totalBytes)}"
    } else if (uiState.isRefreshing) {
        "Reading local device storage"
    } else {
        "Unable to read local device storage"
    }
    val junkCount = uiState.measuredJunkCount
    val junkBadgeText = when {
        !hasJunkScanned -> "Scan junk"
        junkBytes > 0L -> "${StorageUtils.formatBytes(junkBytes)} junk"
        junkCount > 0 -> "$junkCount item${if (junkCount == 1) "" else "s"} • 0 B"
        else -> "0 B junk"
    }
    val junkSizeText = if (hasJunkScanned) StorageUtils.formatBytes(junkBytes) else "Not scanned"
    val junkDetailText = when {
        !hasJunkScanned -> "Tap to measure real junk files"
        junkBytes > 0L -> "$junkCount real items found • Tap to clean"
        junkCount > 0 -> "$junkCount reclaimable item${if (junkCount == 1) "" else "s"} • Tap to review"
        else -> "No junk found • Tap to re-scan"
    }

    val freeFraction = if (stats.totalBytes > 0L) {
        (freeSafe.toFloat() / totalSafe.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val strataList = remember(
        appsBytes, mediaBytes, docsBytes, junkBytes, junkSizeText, junkDetailText, hasJunkEstimate, freeSafe, totalSafe, c,
        onNavigateToApps, onNavigateToMedia, onNavigateToAnalyzer, onNavigateToCleaner, onNavigateToDeepClean
    ) {
        listOf(
            StorageStratumUi(
                id = "apps",
                label = "Apps & System",
                sizeText = StorageUtils.formatBytes(appsBytes),
                detail = "Manage packages & clear app cache",
                weight = (appsBytes.toFloat() / totalSafe).coerceIn(0.08f, 0.55f),
                color = c.bandPrimary,
                onOpen = onNavigateToApps
            ),
            StorageStratumUi(
                id = "media",
                label = "Media",
                sizeText = StorageUtils.formatBytes(mediaBytes),
                detail = "Photos, videos & lossless compression",
                weight = (mediaBytes.toFloat() / totalSafe).coerceIn(0.07f, 0.50f),
                color = c.bandSecondary,
                onOpen = onNavigateToMedia
            ),
            StorageStratumUi(
                id = "docs",
                label = "Documents",
                sizeText = StorageUtils.formatBytes(docsBytes),
                detail = "Browse folders & largest archives",
                weight = (docsBytes.toFloat() / totalSafe).coerceIn(0.07f, 0.35f),
                color = c.bandTertiary,
                onOpen = onNavigateToAnalyzer
            ),
            StorageStratumUi(
                id = "junk",
                label = "Reclaimable",
                sizeText = junkSizeText,
                detail = junkDetailText,
                weight = if (hasJunkEstimate) (junkBytes.toFloat() / totalSafe).coerceIn(0.07f, 0.25f) else 0.07f,
                color = if (hasJunkEstimate) c.prismCoral.copy(alpha = if (c.isDark) 0.16f else 0.10f) else c.surfaceSubtle,
                isJunk = hasJunkEstimate,
                onOpen = onNavigateToCleaner
            ),
            StorageStratumUi(
                id = "free",
                label = "Available",
                sizeText = StorageUtils.formatBytes(freeSafe),
                detail = "Open curated Deep Clean picks",
                weight = (freeSafe.toFloat() / totalSafe).coerceIn(0.08f, 0.55f),
                color = c.bandFree,
                isFree = true,
                onOpen = onNavigateToDeepClean
            )
        )
    }

    val bentoItems = remember(c, onNavigateToApps, onNavigateToMedia, onNavigateToDuplicates, onNavigateToTools) {
        listOf(
            BentoDestination("01", "App Manager", "Cache & packages", Icons.Default.Apps, c.textPrimary, onNavigateToApps),
            BentoDestination("02", "Safe Compress", "Shrink large photos", Icons.Default.PhotoLibrary, c.textPrimary, onNavigateToMedia),
            BentoDestination("03", "Duplicates", "SHA-256 exact match", Icons.Default.ContentCopy, c.textPrimary, onNavigateToDuplicates),
            BentoDestination("04", "Pro Tools", "Shizuku & benchmark", Icons.Default.Build, c.textPrimary, onNavigateToTools)
        )
    }

    val suiteCards = remember(c, onNavigateToCleaner, onNavigateToAnalyzer, onNavigateToHistory, onNavigateToPrivacy) {
        listOf(
            QuickSuiteCard("Junk Sweep", "Cache & APKs", Icons.Default.Delete, c.prismCoral, onNavigateToCleaner),
            QuickSuiteCard("Explorer", "Live breadcrumbs", Icons.Default.Storage, c.textPrimary, onNavigateToAnalyzer),
            QuickSuiteCard("History", "Clean audit log", Icons.Default.History, c.textPrimary, onNavigateToHistory),
            QuickSuiteCard("Privacy", "Zero network", Icons.Default.Security, c.prismMint, onNavigateToPrivacy)
        )
    }

    CosmicBackground(
        scene = CosmicScene.HOME,
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val breakpoint = windowBreakpoint()
            val columns = when (breakpoint) {
                DesignTokens.Breakpoint.WindowSize.COMPACT -> 1
                else -> 2
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .verticalScroll(scrollState)
                    .padding(horizontal = DesignTokens.Spacing.s16),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Architectural Top App Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = DesignTokens.Spacing.s16, bottom = DesignTokens.Spacing.s16),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(DesignTokens.Radius.cardShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showHubSheet = true
                            }
                            .padding(end = DesignTokens.Spacing.s8)
                    ) {
                        IsometricCubeLogo(size = 40.dp, interactive = false)
                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                        Column {
                            Text(
                                text = "DroidMaid",
                                color = c.textPrimary,
                                fontSize = DesignTokens.Type.title,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.25).sp
                            )
                            Text(
                                text = "STORAGE INSTRUMENT",
                                color = c.textMuted,
                                fontSize = DesignTokens.Type.label,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showHubSheet = true
                            },
                            modifier = Modifier
                                .size(DesignTokens.TouchTarget.minSize)
                                .clip(DesignTokens.Radius.buttonShape)
                                .background(c.surfaceCard)
                                .border(1.dp, c.borderHair, DesignTokens.Radius.buttonShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Engine Status",
                                tint = c.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateToSettings()
                            },
                            modifier = Modifier
                                .size(DesignTokens.TouchTarget.minSize)
                                .clip(DesignTokens.Radius.buttonShape)
                                .background(c.surfaceCard)
                                .border(1.dp, c.borderHair, DesignTokens.Radius.buttonShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = c.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Signature Optical Storage Caliper Hero
                PrismaStorageStrataCard(
                    freeStorageText = freeText,
                    usedSummaryText = usedSummaryText,
                    junkBadgeText = junkBadgeText,
                    strata = strataList,
                    selectedId = selectedStratumId,
                    freeFraction = freeFraction,
                    hasReclaimableJunk = hasJunkEstimate,
                    onSelectStratum = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedStratumId = it
                    },
                    onPrimaryScanClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigateToCleaningProgress()
                    }
                )

                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))

                // Curated Deep Clean Showcase Strip with Micro Bar Telemetry
                SleekCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNavigateToDeepClean()
                    },
                    padding = DesignTokens.Spacing.s12
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            PrismaJewelWell(
                                icon = Icons.Default.AutoAwesome,
                                tint = c.textPrimary
                            )
                            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                            Column {
                                Text(
                                    text = "Deep Clean Studio",
                                    color = c.textPrimary,
                                    fontSize = DesignTokens.Type.body,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Heavy apps, APKs & duplicates",
                                    color = c.textSecondary,
                                    fontSize = DesignTokens.Type.label,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                        // Monochrome precision micro-equalizer badge (static, 0% idle CPU)
                        Canvas(
                            modifier = Modifier
                                .width(32.dp)
                                .height(20.dp)
                        ) {
                            val heights = floatArrayOf(0.45f, 0.85f, 0.62f, 1.0f, 0.55f)
                            val gap = size.width / (heights.size + 1)
                            heights.forEachIndexed { idx, frac ->
                                val x = gap * (idx + 1)
                                val h = size.height * frac
                                drawLine(
                                    color = if (idx == 3) c.textPrimary else c.textMuted,
                                    start = Offset(x, size.height - h),
                                    end = Offset(x, size.height),
                                    strokeWidth = 2.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Deep Clean",
                            tint = c.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s24))

                // Indexed Architectural Module Grid
                MonolithSectionLabel(text = "Modules", trailingText = "04")
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))

                if (uiState.isRefreshing && uiState.storageStats.totalBytes == 0L) {
                    SleekSkeletonGrid(columns = columns, itemCount = 4)
                } else {
                    val rows = bentoItems.chunked(columns)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
                    ) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
                            ) {
                                rowItems.forEach { item ->
                                    PrismaBentoTile(
                                        modifier = Modifier.weight(1f),
                                        index = item.index,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        icon = item.icon,
                                        iconTint = item.tint,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            item.onClick()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s24))

                // Horizontal Quick Suites Strip
                MonolithSectionLabel(text = "Quick Suites", trailingText = "Swipe")
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12),
                    contentPadding = PaddingValues(vertical = DesignTokens.Spacing.s4)
                ) {
                    items(suiteCards) { card ->
                        SleekCard(
                            modifier = Modifier.width(184.dp),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                card.onClick()
                            },
                            padding = DesignTokens.Spacing.s12
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PrismaJewelWell(icon = card.icon, tint = card.tint, size = 36.dp, iconSize = 18.dp)
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                Column {
                                    Text(
                                        text = card.title,
                                        color = c.textPrimary,
                                        fontSize = DesignTokens.Type.body,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = card.subtitle,
                                        color = c.textSecondary,
                                        fontSize = DesignTokens.Type.label,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom clearance prevents Quick Sweep FAB overlapping content
                Spacer(modifier = Modifier.height(92.dp))
            }

            // Quiet Architectural Monochrome FAB with recessed bolt medallion
            ExtendedFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onNavigateToCleaningProgress()
                },
                icon = {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(c.ctaBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = c.ctaInk,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                },
                text = {
                    Text(
                        text = "Quick Sweep",
                        color = c.textPrimary,
                        fontSize = DesignTokens.Type.label,
                        fontWeight = FontWeight.Medium
                    )
                },
                shape = DesignTokens.Radius.buttonShape,
                containerColor = c.surfaceCard,
                contentColor = c.textPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    hoveredElevation = 0.dp,
                    focusedElevation = 0.dp
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(DesignTokens.Spacing.s16)
                    .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
                    .border(1.dp, c.borderMid, DesignTokens.Radius.buttonShape)
            )
        }
    }

    if (showHubSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHubSheet = false },
            sheetState = sheetState,
            shape = DesignTokens.Radius.bottomSheetShape,
            containerColor = c.surfaceCard,
            contentColor = c.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.Spacing.s24, vertical = DesignTokens.Spacing.s16),
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s16)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IsometricCubeLogo(size = 44.dp)
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                    Column {
                        Text(
                            text = "DroidMaid Monolith Engine",
                            color = c.textPrimary,
                            fontSize = DesignTokens.Type.title,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.25).sp
                        )
                        Text(
                            text = "Offline by design • Zero telemetry • 0% idle CPU",
                            color = c.textSecondary,
                            fontSize = DesignTokens.Type.label,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                SleekCard(padding = DesignTokens.Spacing.s16) {
                    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)) {
                        Text(
                            text = "SYSTEM STATUS",
                            color = c.textMuted,
                            fontSize = DesignTokens.Type.label,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        )
                        EngineStatusRow(
                            label = "Accessibility Cleaner",
                            status = if (uiState.isAccessibilityEnabled) "Enabled" else "Standby",
                            active = uiState.isAccessibilityEnabled
                        )
                        MonolithDivider()
                        EngineStatusRow(
                            label = "Shizuku Binder",
                            status = if (uiState.isShizukuRunning) "Connected" else "Rootless ADB",
                            active = uiState.isShizukuRunning
                        )
                    }
                }

                SleekPrimaryButton(
                    text = "Launch Smart Scan",
                    icon = Icons.Default.Radar,
                    onClick = {
                        showHubSheet = false
                        onNavigateToCleaningProgress()
                    }
                )
                SleekCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        showHubSheet = false
                        onNavigateToPrivacy()
                    },
                    padding = DesignTokens.Spacing.s12,
                    borderColor = c.borderMid
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = c.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                        Text(
                            text = "Open Privacy & Security",
                            color = c.textPrimary,
                            fontSize = DesignTokens.Type.body,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
            }
        }
    }
}

@Composable
private fun EngineStatusRow(label: String, status: String, active: Boolean) {
    val c = PrismaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = c.textPrimary,
            fontSize = DesignTokens.Type.body,
            fontWeight = FontWeight.Medium
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (active) c.prismMint else c.textMuted)
            )
            Text(
                text = status,
                color = if (active) c.prismMint else c.textSecondary,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun PrismaBentoTile(
    index: String,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = PrismaTheme.colors
    SleekCard(
        modifier = modifier.defaultMinSize(minHeight = 120.dp),
        onClick = onClick,
        padding = DesignTokens.Spacing.s16
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            PrismaJewelWell(icon = icon, tint = iconTint, size = 38.dp, iconSize = 19.dp)
            Text(
                text = index,
                color = c.textMuted,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
        MonolithDivider()
        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = c.textPrimary,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))
                Text(
                    text = subtitle,
                    color = c.textSecondary,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s4))
            Icon(
                imageVector = Icons.Default.NorthEast,
                contentDescription = null,
                tint = c.textMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
