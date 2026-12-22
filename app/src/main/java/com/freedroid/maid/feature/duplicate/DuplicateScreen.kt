package com.freedroid.maid.feature.duplicate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freedroid.maid.core.model.DuplicateFileItem
import com.freedroid.maid.core.model.DuplicateGroup
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekEmptyState
import com.freedroid.maid.ui.components.SleekSkeletonList
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicateScreen(
    viewModel: DuplicateViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }

    CosmicBackground(scene = CosmicScene.DEFAULT) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Duplicate Finder",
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
                        if (uiState.groups.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.selectAllDuplicates() },
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier
                                    .padding(end = DesignTokens.Spacing.s8)
                                    .heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Text(
                                    "Select Copies",
                                    color = PrismaTheme.colors.prismTeal,
                                    fontSize = DesignTokens.Type.label,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            bottomBar = {
                if (uiState.groups.isNotEmpty() && !uiState.isScanning) {
                    com.freedroid.maid.feature.junk.SurfaceBottomBar(
                        selectedCount = uiState.selectedCount,
                        selectedBytes = uiState.selectedBytes,
                        isCleaning = uiState.isCleaning,
                        onCleanClick = { showConfirmDeleteDialog = true }
                    )
                }
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when {
                    uiState.isScanning -> {
                        ScanningDuplicatesCard(
                            progressText = uiState.scanProgressText,
                            onStop = { viewModel.stopScan() }
                        )
                        SleekSkeletonList(rowCount = 4)
                    }
                    uiState.groups.isEmpty() -> {
                        SleekEmptyState(
                            icon = if (uiState.hasScanned) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                            message = if (uiState.hasScanned) {
                                "No exact duplicate files discovered."
                            } else {
                                "Finds byte-identical copies via SHA-256."
                            },
                            ctaLabel = if (uiState.hasScanned) "Scan Again" else "Scan for Duplicates",
                            onCtaClick = { viewModel.startScan() },
                            iconTint = if (uiState.hasScanned) PrismaTheme.colors.prismMint else PrismaTheme.colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.s16),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s12),
                            contentPadding = PaddingValues(
                                top = DesignTokens.Spacing.s12,
                                bottom = DesignTokens.Spacing.s32
                            )
                        ) {
                            items(uiState.groups, key = { it.sha256 }) { group ->
                                DuplicateGroupCard(
                                    group = group,
                                    onToggleFile = { path -> viewModel.toggleFileSelection(group.sha256, path) }
                                )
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
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Text(
                    "Confirm Duplicate Deletion",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = {
                Text(
                    "Permanently delete ${uiState.selectedCount} duplicate copies (${StorageUtils.formatBytes(uiState.selectedBytes)})? Original copies stay safe.",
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
                    Text("Delete Duplicates", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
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
            }
        )
    }

    uiState.cleaningResult?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissResult() },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (result.failedDeletions == 0) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (result.failedDeletions == 0) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral
                    )
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                    Text(
                        "Duplicates Removed",
                        fontSize = DesignTokens.Type.title,
                        fontWeight = FontWeight.Medium,
                        color = PrismaTheme.colors.textPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)) {
                    Text(
                        "Removed ${result.successfulDeletions} copies.",
                        fontSize = DesignTokens.Type.body,
                        color = PrismaTheme.colors.textSecondary
                    )
                    Text(
                        "Reclaimed: ${StorageUtils.formatBytes(result.bytesFreed)}",
                        fontSize = DesignTokens.Type.body,
                        fontWeight = FontWeight.Medium,
                        color = PrismaTheme.colors.prismTeal
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissResult() },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.textPrimary, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Done", fontSize = DesignTokens.Type.body)
                }
            }
        )
    }
}

@Composable
fun ScanningDuplicatesCard(
    progressText: String,
    onStop: () -> Unit
) {
    SleekCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(DesignTokens.Spacing.s16)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Analyzing Files...",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.prismTeal
                )
                Text(
                    text = progressText,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onStop,
                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Stop", tint = PrismaTheme.colors.prismCoral)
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
    }
}

@Composable
fun DuplicateGroupCard(
    group: DuplicateGroup,
    onToggleFile: (String) -> Unit
) {
    SleekCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SHA-256: ${group.sha256.take(12)}...",
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textSecondary
                )
                Text(
                    text = "${group.files.size} copies • ${StorageUtils.formatBytes(group.fileSize)}",
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(DesignTokens.Radius.chipShape)
                    .background(PrismaTheme.colors.surfaceSubtle)
                    .border(1.dp, PrismaTheme.colors.prismCoral, DesignTokens.Radius.chipShape)
                    .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s4)
            ) {
                Text(
                    text = "${StorageUtils.formatBytes(group.wastedBytes)} extra",
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.prismCoral
                )
            }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))

        Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
            group.files.forEach { file ->
                DuplicateFileRow(
                    file = file,
                    onToggle = { onToggleFile(file.path) }
                )
            }
        }
    }
}

@Composable
fun DuplicateFileRow(
    file: DuplicateFileItem,
    onToggle: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
            .clip(DesignTokens.Radius.cardShape)
            .background(PrismaTheme.colors.surfaceSubtle)
            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
            .clickable(onClick = onToggle)
            .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s8),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = file.isSelectedForDeletion,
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
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = file.name,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (file.isOriginalRecommendation) {
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                    Box(
                        modifier = Modifier
                            .clip(DesignTokens.Radius.chipShape)
                            .background(PrismaTheme.colors.surfaceCard)
                            .border(1.dp, PrismaTheme.colors.prismMint, DesignTokens.Radius.chipShape)
                            .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s4)
                    ) {
                        Text(
                            text = "Keep",
                            fontSize = DesignTokens.Type.label,
                            color = PrismaTheme.colors.prismMint,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Text(
                text = "${file.path} • ${dateFormat.format(Date(file.lastModified))}",
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
