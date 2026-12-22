package com.freedroid.maid.feature.tools

import android.os.Build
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freedroid.maid.core.database.CustomRuleEntity
import com.freedroid.maid.core.database.ExclusionEntity
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.core.theme.windowBreakpoint
import com.freedroid.maid.service.AppCleanerAccessibilityService
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekEmptyState
import com.freedroid.maid.ui.components.SleekErrorCard
import com.freedroid.maid.ui.components.SleekPrimaryButton
import com.freedroid.maid.ui.components.SleekSkeletonList
import com.freedroid.maid.ui.components.SleekStepper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private data class ProToolTile(
    val title: String,
    val status: String,
    val statusColor: Color,
    val icon: ImageVector,
    val tint: Color,
    val borderColor: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedToolsScreen(
    viewModel: AdvancedToolsViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val exclusions by viewModel.exclusions.collectAsState()
    val customRules by viewModel.customRules.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddExclusionDialog by remember { mutableStateOf(false) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showConfirmCorpseDeleteDialog by remember { mutableStateOf(false) }
    var showAssistantSheet by remember { mutableStateOf(false) }
    var isA11y by remember { mutableStateOf(false) }

    // Off-main-thread Binder/Settings query (zero main-thread I/O)
    LaunchedEffect(Unit) {
        isA11y = withContext(Dispatchers.IO) {
            AppCleanerAccessibilityService.isAccessibilityServiceEnabled(context)
        }
    }

    val proTiles = listOf(
        ProToolTile(
            title = "Shizuku Binder",
            status = if (uiState.isShizukuRunning) "Active • Trim" else "Standby",
            statusColor = if (uiState.isShizukuRunning) PrismaTheme.colors.prismMint else PrismaTheme.colors.textMuted,
            icon = Icons.Default.FlashOn,
            tint = PrismaTheme.colors.textPrimary,
            borderColor = PrismaTheme.colors.borderHair,
            onClick = {
                if (uiState.isShizukuRunning && uiState.hasShizukuPermission) {
                    viewModel.trimCachesViaShizuku()
                } else {
                    viewModel.requestShizukuPermission()
                }
            }
        ),
        ProToolTile(
            title = "CorpseFinder",
            status = if (uiState.corpseItems.isNotEmpty()) "${uiState.corpseItems.size} residues" else "Scan residues",
            statusColor = PrismaTheme.colors.textSecondary,
            icon = Icons.Default.DeleteSweep,
            tint = PrismaTheme.colors.textPrimary,
            borderColor = PrismaTheme.colors.borderHair,
            onClick = { viewModel.scanCorpseFiles() }
        ),
        ProToolTile(
            title = "Flash Benchmark",
            status = uiState.benchmarkResult?.let {
                "${String.format(Locale.US, "%.1f", it.writeSpeedMbPs)} MB/s"
            } ?: "16MB fsync",
            statusColor = PrismaTheme.colors.textSecondary,
            icon = Icons.Default.Speed,
            tint = PrismaTheme.colors.textPrimary,
            borderColor = PrismaTheme.colors.borderHair,
            onClick = { viewModel.runStorageBenchmark() }
        ),
        ProToolTile(
            title = "Accessibility Engine",
            status = if (isA11y) "Active Loop" else "Setup Needed",
            statusColor = if (isA11y) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismAmber,
            icon = Icons.Default.AccessibilityNew,
            tint = PrismaTheme.colors.textPrimary,
            borderColor = PrismaTheme.colors.borderHair,
            onClick = { AppCleanerAccessibilityService.openAccessibilitySettings(context) }
        )
    )

    CosmicBackground(scene = CosmicScene.TOOLS) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "More Tools & System",
                            fontSize = DesignTokens.Type.title,
                            fontWeight = FontWeight.Medium,
                            color = PrismaTheme.colors.textPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = PrismaTheme.colors.textPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onNavigateToHistory,
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(Icons.Default.History, contentDescription = "History", tint = PrismaTheme.colors.prismTeal)
                        }
                        IconButton(
                            onClick = onNavigateToSettings,
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = PrismaTheme.colors.textPrimary)
                        }
                        IconButton(
                            onClick = { viewModel.refreshStatus() },
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = PrismaTheme.colors.prismTeal)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddRuleDialog = true },
                    shape = DesignTokens.Radius.buttonShape,
                    containerColor = PrismaTheme.colors.textPrimary,
                    contentColor = PrismaTheme.colors.ctaInk,
                    modifier = Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Custom Rule")
                }
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val breakpoint = windowBreakpoint()
                val columns = when (breakpoint) {
                    DesignTokens.Breakpoint.WindowSize.COMPACT -> 1
                    DesignTokens.Breakpoint.WindowSize.MEDIUM -> 2
                    DesignTokens.Breakpoint.WindowSize.EXPANDED -> 4
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = DesignTokens.Spacing.s16),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12),
                    contentPadding = PaddingValues(
                        top = DesignTokens.Spacing.s8,
                        bottom = 88.dp
                    )
                ) {
                    // Adaptive Pro Bento Grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)) {
                            proTiles.chunked(columns).forEach { rowTiles ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
                                ) {
                                    rowTiles.forEach { tile ->
                                        SleekCard(
                                            modifier = Modifier.weight(1f),
                                            onClick = tile.onClick,
                                            borderColor = tile.borderColor,
                                            padding = DesignTokens.Spacing.s12
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(DesignTokens.Radius.cardShape)
                                                    .background(PrismaTheme.colors.surfaceSubtle)
                                                    .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = tile.icon,
                                                    contentDescription = null,
                                                    tint = tile.tint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                                            Text(
                                                text = tile.title,
                                                color = PrismaTheme.colors.textPrimary,
                                                fontSize = DesignTokens.Type.body,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tile.status,
                                                color = tile.statusColor,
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
                    }

                    // DroidMaid Assistant Card (Opens Interactive Bottom Sheet)
                    item {
                        SleekCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showAssistantSheet = true },
                            borderColor = PrismaTheme.colors.borderMid,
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
                                        tint = PrismaTheme.colors.textPrimary,
                                        size = 44.dp,
                                        iconSize = 20.dp
                                    )
                                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                    Column {
                                        Text(
                                            text = "Optimization Assistant",
                                            color = PrismaTheme.colors.textPrimary,
                                            fontSize = DesignTokens.Type.body,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Guided cleanup recommendations & checks",
                                            color = PrismaTheme.colors.textSecondary,
                                            fontSize = DesignTokens.Type.label,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open Assistant",
                                    tint = PrismaTheme.colors.textMuted
                                )
                            }
                        }
                    }

                    // Shizuku Integration Card
                    item {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(DesignTokens.Radius.cardShape)
                                            .background(PrismaTheme.colors.surfaceSubtle)
                                            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, tint = PrismaTheme.colors.textPrimary)
                                    }
                                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                    Column {
                                        Text(
                                            text = "Shizuku Integration",
                                            fontSize = DesignTokens.Type.title,
                                            fontWeight = FontWeight.Medium,
                                            color = PrismaTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = if (uiState.isShizukuRunning) "Binder Running (v${uiState.shizukuVersion})" else "Service offline",
                                            fontSize = DesignTokens.Type.label,
                                            fontWeight = FontWeight.Medium,
                                            color = if (uiState.isShizukuRunning) PrismaTheme.colors.prismMint else PrismaTheme.colors.textMuted
                                        )
                                    }
                                }
                                if (uiState.isShizukuRunning && !uiState.hasShizukuPermission) {
                                    Button(
                                        onClick = { viewModel.requestShizukuPermission() },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.textPrimary, contentColor = PrismaTheme.colors.ctaInk),
                                        shape = DesignTokens.Radius.buttonShape,
                                        modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                    ) {
                                        Text("Authorize", fontSize = DesignTokens.Type.label, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                            Text(
                                text = "Enables instant binder cache trim without root. Standard cleanup works without Shizuku.",
                                fontSize = DesignTokens.Type.body,
                                color = PrismaTheme.colors.textSecondary
                            )

                            if (uiState.isShizukuRunning && uiState.hasShizukuPermission) {
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                                SleekPrimaryButton(
                                    text = if (uiState.isShizukuTrimming) "Trimming system caches..." else "Instant Cache Trim (pm trim-caches)",
                                    icon = Icons.Default.FlashOn,
                                    enabled = !uiState.isShizukuTrimming,
                                    onClick = { viewModel.trimCachesViaShizuku() }
                                )
                                if (uiState.isShizukuTrimming) {
                                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().height(4.dp),
                                        color = PrismaTheme.colors.prismTeal,
                                        trackColor = PrismaTheme.colors.surfaceSubtle
                                    )
                                }
                                uiState.shizukuTrimResult?.let { msg ->
                                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(DesignTokens.Radius.cardShape)
                                            .background(PrismaTheme.colors.surfaceSubtle)
                                            .border(1.dp, PrismaTheme.colors.prismMint, DesignTokens.Radius.cardShape)
                                            .padding(DesignTokens.Spacing.s12),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = PrismaTheme.colors.prismMint)
                                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                                        Text(
                                            text = msg,
                                            fontSize = DesignTokens.Type.body,
                                            color = PrismaTheme.colors.prismMint,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { viewModel.clearShizukuTrimResult() },
                                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = PrismaTheme.colors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CorpseFinder Section
                    item {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(DesignTokens.Radius.cardShape)
                                            .background(PrismaTheme.colors.surfaceSubtle)
                                            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = PrismaTheme.colors.textPrimary)
                                    }
                                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                    Column {
                                        Text(
                                            text = "CorpseFinder",
                                            fontSize = DesignTokens.Type.title,
                                            fontWeight = FontWeight.Medium,
                                            color = PrismaTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = "Orphaned App Residues",
                                            fontSize = DesignTokens.Type.label,
                                            fontWeight = FontWeight.Medium,
                                            color = PrismaTheme.colors.textSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = { viewModel.scanCorpseFiles() },
                                    enabled = !uiState.isScanningCorpses,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PrismaTheme.colors.textPrimary,
                                        contentColor = PrismaTheme.colors.ctaInk
                                    ),
                                    shape = DesignTokens.Radius.buttonShape,
                                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                ) {
                                    Text(
                                        text = if (uiState.isScanningCorpses) "Scanning" else "Scan",
                                        fontWeight = FontWeight.Medium,
                                        fontSize = DesignTokens.Type.body
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                            Text(
                                text = "Detects folders left behind after uninstalling apps.",
                                fontSize = DesignTokens.Type.body,
                                color = PrismaTheme.colors.textSecondary
                            )

                            if (uiState.isScanningCorpses) {
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                                SleekSkeletonList(rowCount = 2)
                            } else if (uiState.corpseScanFinished) {
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                                if (uiState.corpseItems.isEmpty()) {
                                    SleekEmptyState(
                                        icon = Icons.Default.Check,
                                        message = "No orphaned app residues found.",
                                        ctaLabel = "Re-scan Residues",
                                        onCtaClick = { viewModel.scanCorpseFiles() },
                                        iconTint = PrismaTheme.colors.prismMint
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${uiState.corpseItems.size} corpses (${StorageUtils.formatBytes(uiState.totalCorpseBytes)})",
                                            fontSize = DesignTokens.Type.body,
                                            color = PrismaTheme.colors.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Button(
                                            onClick = { showConfirmCorpseDeleteDialog = true },
                                            enabled = uiState.corpseItems.any { it.isSelected },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PrismaTheme.colors.prismCoral,
                                                contentColor = PrismaTheme.colors.ctaInk
                                            ),
                                            shape = DesignTokens.Radius.buttonShape,
                                            modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s4))
                                            Text("Delete", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                                    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                                        uiState.corpseItems.forEach { item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
                                                    .clip(DesignTokens.Radius.cardShape)
                                                    .background(PrismaTheme.colors.surfaceSubtle)
                                                    .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
                                                    .clickable { viewModel.toggleCorpseSelection(item.id) }
                                                    .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s8),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = item.isSelected,
                                                    onCheckedChange = { viewModel.toggleCorpseSelection(item.id) },
                                                    colors = CheckboxDefaults.colors(
                                                        checkedColor = PrismaTheme.colors.textPrimary,
                                                        checkmarkColor = PrismaTheme.colors.ctaInk,
                                                        uncheckedColor = PrismaTheme.colors.textMuted
                                                    ),
                                                    modifier = Modifier.defaultMinSize(
                                                        minWidth = DesignTokens.TouchTarget.minSize,
                                                        minHeight = DesignTokens.TouchTarget.minSize
                                                    )
                                                )
                                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(item.name, fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                                                    Text(item.suspectedPackage, fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                                                }
                                                Text(
                                                    text = StorageUtils.formatBytes(item.size),
                                                    fontSize = DesignTokens.Type.label,
                                                    color = PrismaTheme.colors.textPrimary,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Hardware Storage Benchmark Card
                    item {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(DesignTokens.Radius.cardShape)
                                            .background(PrismaTheme.colors.surfaceSubtle)
                                            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Speed, contentDescription = null, tint = PrismaTheme.colors.prismTeal)
                                    }
                                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                    Column {
                                        Text(
                                            text = "Flash Benchmark",
                                            fontSize = DesignTokens.Type.title,
                                            fontWeight = FontWeight.Medium,
                                            color = PrismaTheme.colors.textPrimary
                                        )
                                        Text(
                                            text = "16 MB fsync write/read test",
                                            fontSize = DesignTokens.Type.label,
                                            fontWeight = FontWeight.Medium,
                                            color = PrismaTheme.colors.textSecondary
                                        )
                                    }
                                }
                                Button(
                                    onClick = { viewModel.runStorageBenchmark() },
                                    enabled = !uiState.isBenchmarking,
                                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismTeal, contentColor = PrismaTheme.colors.ctaInk),
                                    shape = DesignTokens.Radius.buttonShape,
                                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                ) {
                                    Text(
                                        text = if (uiState.isBenchmarking) "Running" else "Run",
                                        fontSize = DesignTokens.Type.body,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            if (uiState.isBenchmarking) {
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                                SleekSkeletonList(rowCount = 1)
                            }

                            uiState.benchmarkResult?.let { bench ->
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(DesignTokens.Radius.cardShape)
                                        .background(PrismaTheme.colors.surfaceSubtle)
                                        .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
                                        .padding(DesignTokens.Spacing.s12),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Write", fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                                        Text("${String.format(Locale.US, "%.1f", bench.writeSpeedMbPs)} MB/s", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.prismMint, fontWeight = FontWeight.Medium)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Read", fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                                        Text("${String.format(Locale.US, "%.1f", bench.readSpeedMbPs)} MB/s", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.prismTeal, fontWeight = FontWeight.Medium)
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("FS", fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                                        Text(bench.filesystemType.uppercase(), fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }

                            uiState.benchmarkErrorMessage?.let { err ->
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                                SleekErrorCard(
                                    title = "Benchmark Interrupted",
                                    explanation = err,
                                    retryLabel = "Retry Benchmark",
                                    onRetry = { viewModel.runStorageBenchmark() }
                                )
                            }
                        }
                    }

                    // Scheduled Scans & Interval Stepper
                    item {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, tint = PrismaTheme.colors.prismTeal)
                                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                                    Column {
                                        Text("Scheduled Scans", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                                        Text("WorkManager periodic checks (0% idle CPU)", fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                                    }
                                }
                                Switch(
                                    checked = uiState.isScheduledScanEnabled,
                                    onCheckedChange = { viewModel.toggleScheduledScan(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = PrismaTheme.colors.ctaInk,
                                        checkedTrackColor = PrismaTheme.colors.textPrimary,
                                        uncheckedThumbColor = PrismaTheme.colors.textMuted,
                                        uncheckedTrackColor = PrismaTheme.colors.surfaceSubtle,
                                        uncheckedBorderColor = PrismaTheme.colors.borderMid
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                            SleekStepper(
                                label = "Scan Interval",
                                valueText = "${uiState.scheduleIntervalDays}d",
                                onDecrement = { viewModel.setScheduleIntervalDays(uiState.scheduleIntervalDays - 1L) },
                                onIncrement = { viewModel.setScheduleIntervalDays(uiState.scheduleIntervalDays + 1L) },
                                enabledDecrement = uiState.scheduleIntervalDays > 1L,
                                enabledIncrement = uiState.scheduleIntervalDays < 30L
                            )
                        }
                    }

                    // Platform Authorizations
                    item {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Text("Platform Authorizations", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                            PermissionStatusRow("All Files Access", uiState.hasAllFilesAccess) {
                                context.startActivity(SafManager.getAllFilesAccessIntent(context))
                            }
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                            PermissionStatusRow("Usage Stats Access", uiState.hasUsageStatsAccess) {
                                context.startActivity(SafManager.getUsageStatsIntent())
                            }
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                            PermissionStatusRow("Shizuku Binder", uiState.hasShizukuPermission) {
                                viewModel.requestShizukuPermission()
                            }
                        }
                    }

                    // Folder Exclusions
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Exclusions (${exclusions.size})", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                            OutlinedButton(
                                onClick = { showAddExclusionDialog = true },
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrismaTheme.colors.prismTeal)
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s4))
                                Text("Add Folder", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.label)
                            }
                        }
                    }

                    if (exclusions.isEmpty()) {
                        item {
                            SleekEmptyState(
                                icon = Icons.Default.Shield,
                                message = "No folder exclusions saved.",
                                ctaLabel = "Add Exclusion",
                                onCtaClick = { showAddExclusionDialog = true }
                            )
                        }
                    } else {
                        items(exclusions, key = { it.id }) { exclusion ->
                            ExclusionRow(
                                exclusion = exclusion,
                                onDelete = {
                                    viewModel.removeExclusion(exclusion.id)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Removed ${exclusion.pathOrPattern}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.addExclusion(
                                                exclusion.pathOrPattern,
                                                exclusion.isRegex,
                                                exclusion.description
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Custom Rules
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Custom Rules (${customRules.size})", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                            OutlinedButton(
                                onClick = { showAddRuleDialog = true },
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = PrismaTheme.colors.prismTeal)
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s4))
                                Text("Add Rule", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.label)
                            }
                        }
                    }

                    if (customRules.isEmpty()) {
                        item {
                            SleekEmptyState(
                                icon = Icons.AutoMirrored.Filled.Rule,
                                message = "No custom rules added yet.",
                                ctaLabel = "Create Rule",
                                onCtaClick = { showAddRuleDialog = true }
                            )
                        }
                    } else {
                        items(customRules, key = { it.id }) { rule ->
                            CustomRuleRow(
                                rule = rule,
                                onDelete = {
                                    viewModel.removeCustomRule(rule.id)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = "Deleted rule ${rule.name}",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.addCustomRule(
                                                rule.name,
                                                rule.targetDirectory,
                                                rule.fileExtension,
                                                rule.minAgeDays,
                                                rule.isRecursive
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Telemetry Graphs & Hardware Info
                    item {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Devices, contentDescription = null, tint = PrismaTheme.colors.prismTeal)
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                                Text("Target Device Telemetry", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                            }
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                            Text(
                                text = "Device: ${Build.MANUFACTURER} ${Build.MODEL} • Profile: 3GB RAM / Unisoc T603 / API 36",
                                fontSize = DesignTokens.Type.body,
                                color = PrismaTheme.colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
                            ) {
                                    TelemetrySparkCard(Modifier.weight(1f), "Storage", PrismaTheme.colors.textPrimary)
                                    TelemetrySparkCard(Modifier.weight(1f), "CPU", PrismaTheme.colors.bandSecondary)
                                    TelemetrySparkCard(Modifier.weight(1f), "Battery", PrismaTheme.colors.prismMint)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAssistantSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAssistantSheet = false },
            sheetState = sheetState,
            shape = DesignTokens.Radius.bottomSheetShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            contentColor = PrismaTheme.colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DesignTokens.Spacing.s24, vertical = DesignTokens.Spacing.s16),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
            ) {
                PrismaJewelWell(
                    icon = Icons.Default.AutoAwesome,
                    tint = PrismaTheme.colors.textPrimary,
                    size = 64.dp,
                    iconSize = 32.dp,
                    circle = true
                )
                Text(
                    text = "DroidMaid Assistant",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
                Text(
                    text = if (uiState.isShizukuRunning) {
                        "Shizuku Binder is active. Run Instant Cache Trim or CorpseFinder to reclaim system space safely."
                    } else {
                        "Tip: Enable Shizuku Binder or the Accessibility Engine to clear per-app caches automatically."
                    },
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
                SleekPrimaryButton(
                    text = "Run CorpseFinder Scan",
                    icon = Icons.Default.AutoAwesome,
                    onClick = {
                        showAssistantSheet = false
                        viewModel.scanCorpseFiles()
                    }
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
            }
        }
    }

    if (showAddExclusionDialog) {
        var pathText by remember { mutableStateOf("") }
        var descText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddExclusionDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Add Folder Exclusion", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                    OutlinedTextField(
                        value = pathText,
                        onValueChange = { pathText = it },
                        label = { Text("Directory Path", fontSize = DesignTokens.Type.label) },
                        placeholder = { Text("/storage/emulated/0/MyFolder", fontSize = DesignTokens.Type.body) },
                        singleLine = true,
                        shape = DesignTokens.Radius.inputShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrismaTheme.colors.prismTeal,
                            unfocusedBorderColor = PrismaTheme.colors.borderHair,
                            focusedTextColor = PrismaTheme.colors.textPrimary,
                            unfocusedTextColor = PrismaTheme.colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descText,
                        onValueChange = { descText = it },
                        label = { Text("Reason", fontSize = DesignTokens.Type.label) },
                        singleLine = true,
                        shape = DesignTokens.Radius.inputShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrismaTheme.colors.prismTeal,
                            unfocusedBorderColor = PrismaTheme.colors.borderHair,
                            focusedTextColor = PrismaTheme.colors.textPrimary,
                            unfocusedTextColor = PrismaTheme.colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pathText.isNotBlank()) {
                            viewModel.addExclusion(pathText.trim(), false, descText.trim())
                            showAddExclusionDialog = false
                        }
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.textPrimary, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Add", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showAddExclusionDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    if (showAddRuleDialog) {
        var ruleName by remember { mutableStateOf("") }
        var folderPath by remember { mutableStateOf("/storage/emulated/0/Download") }
        var extension by remember { mutableStateOf("tmp") }
        var minAge by remember { mutableStateOf("7") }

        AlertDialog(
            onDismissRequest = { showAddRuleDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Add Custom Rule", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                    OutlinedTextField(
                        value = ruleName,
                        onValueChange = { ruleName = it },
                        label = { Text("Rule Name", fontSize = DesignTokens.Type.label) },
                        singleLine = true,
                        shape = DesignTokens.Radius.inputShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = folderPath,
                        onValueChange = { folderPath = it },
                        label = { Text("Target Directory", fontSize = DesignTokens.Type.label) },
                        singleLine = true,
                        shape = DesignTokens.Radius.inputShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = extension,
                        onValueChange = { extension = it },
                        label = { Text("Extension", fontSize = DesignTokens.Type.label) },
                        singleLine = true,
                        shape = DesignTokens.Radius.inputShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minAge,
                        onValueChange = { minAge = it },
                        label = { Text("Min Age (Days)", fontSize = DesignTokens.Type.label) },
                        singleLine = true,
                        shape = DesignTokens.Radius.inputShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (ruleName.isNotBlank() && folderPath.isNotBlank()) {
                            val age = minAge.toIntOrNull() ?: 0
                            viewModel.addCustomRule(ruleName.trim(), folderPath.trim(), extension.trim(), age, true)
                            showAddRuleDialog = false
                        }
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.textPrimary, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Save Rule", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showAddRuleDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    if (showConfirmCorpseDeleteDialog) {
        val selectedCount = uiState.corpseItems.count { it.isSelected }
        val selectedBytes = StorageUtils.formatBytes(uiState.totalCorpseBytes)
        AlertDialog(
            onDismissRequest = { showConfirmCorpseDeleteDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Delete Orphaned Residues?", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = {
                Text(
                    "Permanently delete $selectedCount orphaned folders ($selectedBytes) from uninstalled apps?",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSelectedCorpses()
                        showConfirmCorpseDeleteDialog = false
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismCoral, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Delete", fontWeight = FontWeight.Medium, fontSize = DesignTokens.Type.body)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmCorpseDeleteDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    uiState.corpseFeedbackMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissCorpseFeedback() },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("CorpseFinder", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = { Text(msg, fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissCorpseFeedback() }) {
                    Text("OK", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }
}

@Composable
private fun TelemetrySparkCard(
    modifier: Modifier,
    title: String,
    accent: Color
) {
    Column(
        modifier = modifier
            .clip(DesignTokens.Radius.cardShape)
            .background(PrismaTheme.colors.surfaceSubtle)
            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
            .padding(DesignTokens.Spacing.s12),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            color = PrismaTheme.colors.textSecondary,
            fontSize = DesignTokens.Type.label,
            fontWeight = FontWeight.Medium
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .padding(top = DesignTokens.Spacing.s4)
        ) {
            val path = Path().apply {
                moveTo(0f, size.height * 0.7f)
                quadraticTo(size.width * 0.25f, size.height * 0.2f, size.width * 0.5f, size.height * 0.6f)
                quadraticTo(size.width * 0.75f, size.height * 0.9f, size.width, size.height * 0.3f)
            }
            drawPath(path, color = accent, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

@Composable
fun PermissionStatusRow(
    label: String,
    isGranted: Boolean,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(PrismaTheme.colors.surfaceSubtle)
                    .border(1.dp, if (isGranted) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isGranted) Icons.Default.Check else Icons.Default.Close,
                    contentDescription = null,
                    tint = if (isGranted) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
            Text(text = label, fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textPrimary)
        }

        if (!isGranted) {
            OutlinedButton(
                onClick = onGrant,
                shape = DesignTokens.Radius.buttonShape,
                modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
            ) {
                Text("Grant", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.label, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ExclusionRow(
    exclusion: ExclusionEntity,
    onDelete: () -> Unit
) {
    SleekCard(modifier = Modifier.fillMaxWidth(), padding = DesignTokens.Spacing.s12) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(exclusion.pathOrPattern, fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                if (exclusion.description.isNotBlank()) {
                    Text(exclusion.description, fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = PrismaTheme.colors.prismCoral)
            }
        }
    }
}

@Composable
fun CustomRuleRow(
    rule: CustomRuleEntity,
    onDelete: () -> Unit
) {
    SleekCard(modifier = Modifier.fillMaxWidth(), padding = DesignTokens.Spacing.s12) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(rule.name, fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                Text(
                    "${rule.targetDirectory} • *${if (rule.fileExtension.isBlank()) ".*" else ".${rule.fileExtension}"} • >${rule.minAgeDays}d",
                    fontSize = DesignTokens.Type.label,
                    color = PrismaTheme.colors.textSecondary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = PrismaTheme.colors.prismCoral)
            }
        }
    }
}
