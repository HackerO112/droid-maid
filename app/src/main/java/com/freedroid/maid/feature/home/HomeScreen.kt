package com.freedroid.maid.feature.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.model.StorageStats
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.AmberGlow
import com.freedroid.maid.core.theme.BlueElectric
import com.freedroid.maid.core.theme.CoralGlow
import com.freedroid.maid.core.theme.CyanNeon
import com.freedroid.maid.core.theme.MintNeon
import com.freedroid.maid.core.theme.ObsidianBorder
import com.freedroid.maid.core.theme.ObsidianCard
import com.freedroid.maid.core.theme.ObsidianSurface
import com.freedroid.maid.core.theme.PurpleCyber
import com.freedroid.maid.core.theme.TealAccent
import com.freedroid.maid.core.theme.TextMuted
import com.freedroid.maid.core.theme.TextPrimary
import com.freedroid.maid.core.theme.TextSecondary
import com.freedroid.maid.service.AppCleanerAccessibilityService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onNavigateToSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val recentCleanings by viewModel.recentCleanings.collectAsState()
    val totalFreed by viewModel.totalBytesFreed.collectAsState()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(listOf(CyanNeon, TealAccent))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CleaningServices,
                                contentDescription = null,
                                tint = ObsidianSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Droid Maid",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CyanNeon.copy(alpha = 0.15f))
                                        .border(0.5.dp, CyanNeon.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "PRO ENGINE",
                                        color = CyanNeon,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                            Text(
                                text = "Autonomous Storage & AppCleaner",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshStats() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = CyanNeon
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
        ) {
            // Permission Alert Banner if All Files Access is missing
            if (!uiState.hasAllFilesAccess) {
                item {
                    PremiumAlertBanner(
                        title = "Storage Permission Required",
                        description = "Grant All Files Access so Droid Maid can safely analyze, clean caches, and discover obsolete APKs.",
                        actionText = "Authorize",
                        onAction = {
                            val intent = SafManager.getAllFilesAccessIntent(context)
                            context.startActivity(intent)
                        }
                    )
                }
            }

            // Hero Storage Visualizer Card
            item {
                StorageHeroGaugeCard(
                    stats = uiState.storageStats,
                    totalFreed = totalFreed ?: 0L,
                    onQuickScan = onNavigateToCleaner
                )
            }

            // Accessibility AppCleaner Feature Card (SD Maid 2 Style)
            item {
                AccessibilityCleanerBanner(
                    isServiceEnabled = uiState.isAccessibilityEnabled,
                    onAction = {
                        if (uiState.isAccessibilityEnabled) {
                            onNavigateToApps()
                        } else {
                            AppCleanerAccessibilityService.openAccessibilitySettings(context)
                        }
                    }
                )
            }

            // System Capabilities & Permission Pill Row
            item {
                SystemStatusPillRow(
                    hasStorageAccess = uiState.hasAllFilesAccess,
                    hasUsageAccess = uiState.hasUsageStatsAccess,
                    hasAccessibility = uiState.isAccessibilityEnabled,
                    isShizukuRunning = uiState.isShizukuRunning,
                    onNavigateToTools = onNavigateToTools
                )
            }

            // Module Navigation Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Maintenance Modules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Autonomous Tools",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PremiumModuleCard(
                        modifier = Modifier.weight(1f),
                        title = "Junk Cleaner",
                        subtitle = "Cache, APKs & Logs",
                        badge = "SAFE",
                        badgeColor = TealAccent,
                        icon = Icons.Default.CleaningServices,
                        accentColor = CyanNeon,
                        onClick = onNavigateToCleaner
                    )
                    PremiumModuleCard(
                        modifier = Modifier.weight(1f),
                        title = "Storage Analyzer",
                        subtitle = "Deep folder explorer",
                        badge = "EXPLORE",
                        badgeColor = BlueElectric,
                        icon = Icons.Default.PieChart,
                        accentColor = BlueElectric,
                        onClick = onNavigateToAnalyzer
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PremiumModuleCard(
                        modifier = Modifier.weight(1f),
                        title = "Duplicate Finder",
                        subtitle = "Exact SHA-256 Match",
                        badge = "EXACT",
                        badgeColor = AmberGlow,
                        icon = Icons.Default.ContentCopy,
                        accentColor = AmberGlow,
                        onClick = onNavigateToDuplicates
                    )
                    PremiumModuleCard(
                        modifier = Modifier.weight(1f),
                        title = "App Manager",
                        subtitle = "Cache & Accessibility",
                        badge = "ENGINE",
                        badgeColor = PurpleCyber,
                        icon = Icons.Default.Apps,
                        accentColor = PurpleCyber,
                        onClick = onNavigateToApps
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PremiumModuleCard(
                        modifier = Modifier.weight(1f),
                        title = "Media Cleanup",
                        subtitle = "Large files & Compress",
                        badge = "MEDIA",
                        badgeColor = CoralGlow,
                        icon = Icons.Default.PermMedia,
                        accentColor = CoralGlow,
                        onClick = onNavigateToMedia
                    )
                    PremiumModuleCard(
                        modifier = Modifier.weight(1f),
                        title = "Advanced Tools",
                        subtitle = "Shizuku & Custom Rules",
                        badge = "RULES",
                        badgeColor = MintNeon,
                        icon = Icons.Default.Security,
                        accentColor = MintNeon,
                        onClick = onNavigateToTools
                    )
                }
            }

            // Recent Cleaning Activity
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Operations",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    if (recentCleanings.isNotEmpty()) {
                        Text(
                            text = "View History",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanNeon,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { onNavigateToHistory() }
                        )
                    }
                }
            }

            if (recentCleanings.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = ObsidianCard),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No maintenance logs yet. Start with a quick scan!",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(recentCleanings) { record ->
                    RecentCleaningCard(record)
                }
            }
        }
    }
}

@Composable
fun StorageHeroGaugeCard(
    stats: StorageStats,
    totalFreed: Long,
    onQuickScan: () -> Unit
) {
    val animatedPercent by animateFloatAsState(
        targetValue = stats.usedPercent,
        animationSpec = tween(durationMillis = 800),
        label = "gauge"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "INTERNAL STORAGE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CyanNeon,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${StorageUtils.formatBytes(stats.usedBytes)} of ${StorageUtils.formatBytes(stats.totalBytes)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CyanNeon.copy(alpha = 0.12f))
                        .border(0.5.dp, CyanNeon.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${(stats.usedPercent * 100).toInt()}% USED",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanNeon,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Visual Segmented Glowing Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(ObsidianSurface)
                    .border(0.5.dp, ObsidianBorder, RoundedCornerShape(7.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = animatedPercent.coerceIn(0.02f, 1f))
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(TealAccent, CyanNeon, BlueElectric)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Storage Breakdown Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(
                    label = "AVAILABLE",
                    value = StorageUtils.formatBytes(stats.freeBytes),
                    accentColor = TealAccent
                )
                MetricColumn(
                    label = "APPS & DATA",
                    value = StorageUtils.formatBytes(stats.usedBytes / 2),
                    accentColor = BlueElectric
                )
                MetricColumn(
                    label = "LIFETIME RECLAIMED",
                    value = StorageUtils.formatBytes(totalFreed),
                    accentColor = CyanNeon
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Quick Scan Action Button
            Button(
                onClick = onQuickScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent
                ),
                contentPadding = PaddingValues()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(listOf(CyanNeon, TealAccent))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = ObsidianSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "START JUNK SCAN",
                            fontWeight = FontWeight.ExtraBold,
                            color = ObsidianSurface,
                            fontSize = 14.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetricColumn(label: String, value: String, accentColor: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accentColor
        )
    }
}

@Composable
fun AccessibilityCleanerBanner(
    isServiceEnabled: Boolean,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isServiceEnabled) TealAccent.copy(alpha = 0.4f) else AmberGlow.copy(alpha = 0.3f),
                RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isServiceEnabled) TealAccent.copy(alpha = 0.15f)
                        else AmberGlow.copy(alpha = 0.15f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AccessibilityNew,
                    contentDescription = null,
                    tint = if (isServiceEnabled) TealAccent else AmberGlow,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AppCleaner Automation",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isServiceEnabled) TealAccent.copy(alpha = 0.2f)
                                else AmberGlow.copy(alpha = 0.2f)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isServiceEnabled) "READY" else "ACTION REQUIRED",
                            color = if (isServiceEnabled) TealAccent else AmberGlow,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isServiceEnabled)
                        "Accessibility engine active. Automate app cache wipes without root."
                    else
                        "Enable Accessibility Service to clear third-party app caches automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isServiceEnabled) ObsidianSurface else AmberGlow
                ),
                shape = RoundedCornerShape(10.dp),
                border = if (isServiceEnabled) androidx.compose.foundation.BorderStroke(1.dp, TealAccent) else null,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isServiceEnabled) "Launch" else "Setup",
                    color = if (isServiceEnabled) TealAccent else ObsidianSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun SystemStatusPillRow(
    hasStorageAccess: Boolean,
    hasUsageAccess: Boolean,
    hasAccessibility: Boolean,
    isShizukuRunning: Boolean,
    onNavigateToTools: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToTools() },
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusTag(
            label = "Storage",
            isActive = hasStorageAccess,
            modifier = Modifier.weight(1f)
        )
        StatusTag(
            label = "Usage Stats",
            isActive = hasUsageAccess,
            modifier = Modifier.weight(1f)
        )
        StatusTag(
            label = "Accessibility",
            isActive = hasAccessibility,
            modifier = Modifier.weight(1f)
        )
        StatusTag(
            label = "Shizuku",
            isActive = isShizukuRunning,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StatusTag(label: String, isActive: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ObsidianCard)
            .border(
                0.5.dp,
                if (isActive) TealAccent.copy(alpha = 0.4f) else ObsidianBorder,
                RoundedCornerShape(8.dp)
            )
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isActive) TealAccent else CoralGlow)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) TextPrimary else TextMuted
            )
        }
    }
}

@Composable
fun PremiumModuleCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: Color,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(badgeColor.copy(alpha = 0.12f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        color = badgeColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PremiumAlertBanner(
    title: String,
    description: String,
    actionText: String,
    onAction: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CoralGlow.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E0E14))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = CoralGlow,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = CoralGlow
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = CoralGlow),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(text = actionText, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun RecentCleaningCard(record: com.freedroid.maid.core.database.CleaningRecordEntity) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.getDefault())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ObsidianCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = record.operationType,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "${record.fileCount} items cleaned · ${dateFormat.format(Date(record.timestamp))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
            Text(
                text = "+${StorageUtils.formatBytes(record.bytesFreed)}",
                style = MaterialTheme.typography.titleSmall,
                color = TealAccent,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
