package com.freedroid.maid.feature.junk

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.model.JunkItem
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.SleekAccordion
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekEmptyState
import com.freedroid.maid.ui.components.SleekPrimaryButton
import com.freedroid.maid.ui.components.SleekSkeletonList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JunkScreen(
    viewModel: JunkViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    val expandedCategories = remember { mutableStateMapOf<JunkCategory, Boolean>() }
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val cleaningResult = uiState.cleaningResult
    if (cleaningResult != null) {
        CleanupCelebrationScreen(
            freedBytes = cleaningResult.bytesFreed,
            deletedCount = cleaningResult.successfulDeletions,
            onDone = {
                viewModel.dismissResult()
                onNavigateBack()
            }
        )
        return
    }

    CosmicBackground(scene = CosmicScene.SCANNER) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Scan Results",
                            fontWeight = FontWeight.Medium,
                            fontSize = DesignTokens.Type.title,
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
                        if (uiState.items.isNotEmpty()) {
                            val allSelected = uiState.items.all { it.isSelected }
                            OutlinedButton(
                                onClick = {
                                    val prev = allSelected
                                    viewModel.toggleSelectAll(!prev)
                                    scope.launch {
                                        val res = snackbarHostState.showSnackbar(
                                            message = if (prev) "Selection cleared" else "All items selected",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (res == SnackbarResult.ActionPerformed) {
                                            viewModel.toggleSelectAll(prev)
                                        }
                                    }
                                },
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier
                                    .padding(end = DesignTokens.Spacing.s8)
                                    .heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Text(
                                    text = if (allSelected) "Deselect" else "Select All",
                                    color = PrismaTheme.colors.prismTeal,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = DesignTokens.Type.label
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (uiState.items.isNotEmpty() && !uiState.isScanning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s8),
                        verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
                    ) {
                        SleekCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(DesignTokens.Radius.cardShape)
                                        .background(PrismaTheme.colors.surfaceSubtle)
                                        .border(1.dp, PrismaTheme.colors.prismMint, DesignTokens.Radius.cardShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = PrismaTheme.colors.prismMint,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                Column {
                                    Text(
                                        text = StorageUtils.formatBytes(uiState.totalFoundBytes),
                                        color = PrismaTheme.colors.textPrimary,
                                        fontSize = DesignTokens.Type.hero,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Junk Ready to Clean",
                                        color = PrismaTheme.colors.textSecondary,
                                        fontSize = DesignTokens.Type.body
                                    )
                                }
                            }
                        }

                        SleekPrimaryButton(
                            text = if (uiState.isCleaning) "Cleaning selected items..." else "Clean Now (${StorageUtils.formatBytes(uiState.selectedBytes)})",
                            icon = Icons.Default.FlashOn,
                            enabled = uiState.selectedCount > 0 && !uiState.isCleaning,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showConfirmDeleteDialog = true
                            }
                        )

                        SleekCard(
                            modifier = Modifier.fillMaxWidth(),
                            padding = DesignTokens.Spacing.s12
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = PrismaTheme.colors.prismMint,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                Column {
                                    Text(
                                        text = "Safe to clean",
                                        color = PrismaTheme.colors.textPrimary,
                                        fontSize = DesignTokens.Type.body,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Personal media and user documents stay untouched.",
                                        color = PrismaTheme.colors.textSecondary,
                                        fontSize = DesignTokens.Type.label,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    uiState.isScanning -> {
                        ScanningProgressCard(
                            progress = uiState.progress,
                            onStop = { viewModel.stopScan() }
                        )
                        SleekSkeletonList(rowCount = 4)
                    }
                    uiState.items.isEmpty() -> {
                        SleekEmptyState(
                            icon = if (uiState.hasScanned) Icons.Default.Check else Icons.Default.Delete,
                            message = if (uiState.hasScanned) {
                                "No temporary cache or junk residues found."
                            } else {
                                "Scan safely removes cache, APKs, and logs."
                            },
                            ctaLabel = if (uiState.hasScanned) "Scan Again" else "Start Junk Scan",
                            onCtaClick = { viewModel.startScan() },
                            iconTint = if (uiState.hasScanned) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismTeal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    else -> {
                        val prismaColors = PrismaTheme.colors
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.s16),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8),
                            contentPadding = PaddingValues(
                                top = DesignTokens.Spacing.s8,
                                bottom = DesignTokens.Spacing.s32
                            )
                        ) {
                            uiState.groupedItems.forEach { (category, items) ->
                                val isExpanded = expandedCategories[category] ?: false
                                val catSelected = items.all { it.isSelected }
                                val catBytes = items.sumOf { it.size }
                                val (catIcon, catTint) = when (category) {
                                    JunkCategory.CACHE_FILES, JunkCategory.THUMBNAIL_CACHE -> Icons.Default.Storage to prismaColors.textPrimary
                                    JunkCategory.EMPTY_DIRECTORIES, JunkCategory.LOG_FILES -> Icons.Default.Folder to prismaColors.textPrimary
                                    JunkCategory.OBSOLETE_APK, JunkCategory.APP_LEFTOVERS -> Icons.Default.Delete to prismaColors.prismCoral
                                    else -> Icons.Default.Folder to prismaColors.textPrimary
                                }

                                item(key = category.name) {
                                    SleekAccordion(
                                        title = category.displayName,
                                        subtitle = "${items.size} items • ${StorageUtils.formatBytes(catBytes)}",
                                        icon = catIcon,
                                        iconTint = catTint,
                                        expanded = isExpanded,
                                        onToggle = { expandedCategories[category] = !isExpanded }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(bottom = DesignTokens.Spacing.s8),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Include category in cleanup",
                                                color = PrismaTheme.colors.textSecondary,
                                                fontSize = DesignTokens.Type.label,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Checkbox(
                                                checked = catSelected,
                                                onCheckedChange = { select -> viewModel.toggleCategory(category, select) },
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
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                                            items.forEach { item ->
                                                JunkItemRow(
                                                    item = item,
                                                    onToggle = { viewModel.toggleItem(item.id) },
                                                    onInfo = { viewModel.setPreviewItem(item) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            shape = DesignTokens.Radius.cardShape,
            title = {
                Text(
                    text = "Confirm Safe Deletion",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Permanently remove ${uiState.selectedCount} items (${StorageUtils.formatBytes(uiState.selectedBytes)})?",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteDialog = false
                        viewModel.cleanSelected()
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismCoral, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Clean Permanently", fontWeight = FontWeight.Medium, fontSize = DesignTokens.Type.body)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showConfirmDeleteDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            },
            containerColor = PrismaTheme.colors.surfaceCard
        )
    }

    uiState.selectedItemForPreview?.let { item ->
        ItemDetailBottomSheet(
            item = item,
            onDismiss = { viewModel.setPreviewItem(null) }
        )
    }
}

/**
 * Screen 8 — Cosmic Cleanup Celebration Screen powered by Forma 3D Orbital Checkmark Badge
 */
@Composable
fun CleanupCelebrationScreen(
    freedBytes: Long,
    deletedCount: Int,
    onDone: () -> Unit
) {
    val c = PrismaTheme.colors
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val emblemScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.78f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "celebration_reveal"
    )
    CosmicBackground(
        scene = CosmicScene.CELEBRATION,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s24)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Triple concentric machined keynote reveal rings (0% idle CPU after mount settle)
            Box(
                modifier = Modifier
                    .scale(emblemScale)
                    .size(136.dp)
                    .clip(CircleShape)
                    .border(1.dp, c.prismMint.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(c.surfaceCard)
                        .border(1.dp, c.prismMint.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(c.surfaceSubtle)
                            .border(1.dp, c.borderMid, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Complete",
                            tint = c.prismMint,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s24))

            Text(
                text = "CLEANUP COMPLETE",
                color = c.textMuted,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))

            Text(
                text = StorageUtils.formatBytes(freedBytes),
                color = c.textPrimary,
                fontSize = DesignTokens.Type.hero,
                fontWeight = FontWeight.Medium,
                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
            )

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s4))

            Text(
                text = "Reclaimed across $deletedCount items",
                color = c.textSecondary,
                fontSize = DesignTokens.Type.body,
                style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
            )

            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s32))

            SleekPrimaryButton(
                text = "Done",
                icon = Icons.Default.Check,
                onClick = onDone
            )
        }
    }
}

@Composable
fun ScanningProgressCard(
    progress: com.freedroid.maid.core.model.ScanProgress,
    onStop: () -> Unit
) {
    SleekCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s8)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = progress.phase.title,
                    color = PrismaTheme.colors.prismTeal,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = progress.currentPath,
                    color = PrismaTheme.colors.textSecondary,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Stop Scan",
                    tint = PrismaTheme.colors.prismCoral
                )
            }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))

        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(DesignTokens.Radius.cardShape),
            color = PrismaTheme.colors.prismTeal,
            trackColor = PrismaTheme.colors.surfaceSubtle
        )

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${progress.filesScannedCount} examined",
                color = PrismaTheme.colors.textSecondary,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${progress.itemsFoundCount} found (${StorageUtils.formatBytes(progress.bytesFound)})",
                color = PrismaTheme.colors.textPrimary,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun JunkItemRow(
    item: JunkItem,
    onToggle: () -> Unit,
    onInfo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
            .clip(DesignTokens.Radius.cardShape)
            .background(PrismaTheme.colors.surfaceSubtle)
            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
            .clickable(onClick = onToggle)
            .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Checkbox(
                checked = item.isSelected,
                onCheckedChange = { onToggle() },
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
            Column {
                Text(
                    text = item.name,
                    color = PrismaTheme.colors.textPrimary,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.path,
                    color = PrismaTheme.colors.textMuted,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = StorageUtils.formatBytes(item.size),
                color = PrismaTheme.colors.prismTeal,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = onInfo,
                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Details",
                    tint = PrismaTheme.colors.textSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailBottomSheet(
    item: JunkItem,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = DesignTokens.Radius.bottomSheetShape,
        containerColor = PrismaTheme.colors.surfaceCard,
        contentColor = PrismaTheme.colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DesignTokens.Spacing.s24, vertical = DesignTokens.Spacing.s16),
            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12)
        ) {
            Text(
                text = item.name,
                fontSize = DesignTokens.Type.title,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.textPrimary
            )
            Text(
                text = "Category: ${item.category.displayName}",
                fontSize = DesignTokens.Type.body,
                color = PrismaTheme.colors.textSecondary
            )
            Text(
                text = "Size: ${StorageUtils.formatBytes(item.size)}",
                fontSize = DesignTokens.Type.body,
                color = PrismaTheme.colors.prismTeal
            )
            Text(
                text = "Path: ${item.path}",
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.textMuted
            )
            SleekPrimaryButton(
                text = "Close Details",
                onClick = onDismiss
            )
            Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
        }
    }
}

@Composable
fun SurfaceBottomBar(
    selectedCount: Int,
    selectedBytes: Long,
    isCleaning: Boolean,
    onCleanClick: () -> Unit
) {
    SleekCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.s16),
        padding = DesignTokens.Spacing.s16
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "$selectedCount items selected",
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textSecondary
                )
                Text(
                    text = StorageUtils.formatBytes(selectedBytes),
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.prismTeal
                )
            }
            Button(
                onClick = onCleanClick,
                enabled = selectedCount > 0 && !isCleaning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrismaTheme.colors.textPrimary,
                    contentColor = PrismaTheme.colors.ctaInk,
                    disabledContainerColor = PrismaTheme.colors.surfaceSubtle,
                    disabledContentColor = PrismaTheme.colors.textMuted
                ),
                shape = DesignTokens.Radius.buttonShape,
                modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                Text(
                    text = if (isCleaning) "Cleaning..." else "Clean",
                    fontWeight = FontWeight.Medium,
                    fontSize = DesignTokens.Type.body
                )
            }
        }
    }
}
