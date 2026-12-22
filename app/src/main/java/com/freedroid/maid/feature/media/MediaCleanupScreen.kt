package com.freedroid.maid.feature.media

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
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.freedroid.maid.core.model.MediaCleanupType
import com.freedroid.maid.core.model.MediaItem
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
fun MediaCleanupScreen(
    viewModel: MediaCleanupViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showCompressDialog by remember { mutableStateOf(false) }

    CosmicBackground(scene = CosmicScene.DEFAULT) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Media Cleanup",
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
                        if (uiState.filteredItems.isNotEmpty()) {
                            val allSelected = uiState.filteredItems.all { it.isSelected }
                            OutlinedButton(
                                onClick = { viewModel.selectAllInTab(!allSelected) },
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier
                                    .padding(end = DesignTokens.Spacing.s4)
                                    .heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Text(
                                    text = if (allSelected) "Deselect" else "Select All",
                                    color = PrismaTheme.colors.prismTeal,
                                    fontSize = DesignTokens.Type.label,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.loadMedia() },
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = PrismaTheme.colors.prismTeal)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            bottomBar = {
                if (uiState.selectedItems.isNotEmpty()) {
                    SleekCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(DesignTokens.Spacing.s16)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${uiState.selectedItems.size} items",
                                    fontSize = DesignTokens.Type.label,
                                    color = PrismaTheme.colors.textSecondary
                                )
                                Text(
                                    text = StorageUtils.formatBytes(uiState.selectedBytes),
                                    fontSize = DesignTokens.Type.title,
                                    fontWeight = FontWeight.Medium,
                                    color = PrismaTheme.colors.prismTeal
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                                if (uiState.selectedTab == MediaCleanupType.LARGE_IMAGES || uiState.selectedTab == MediaCleanupType.SCREENSHOTS) {
                                    Button(
                                        onClick = { showCompressDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismTeal, contentColor = PrismaTheme.colors.ctaInk),
                                        shape = DesignTokens.Radius.buttonShape,
                                        modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                    ) {
                                        Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s4))
                                        Text("Compress", fontSize = DesignTokens.Type.label, fontWeight = FontWeight.Medium)
                                    }
                                }

                                Button(
                                    onClick = { showDeleteConfirmDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismCoral, contentColor = PrismaTheme.colors.ctaInk),
                                    shape = DesignTokens.Radius.buttonShape,
                                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s4))
                                    Text("Delete", fontSize = DesignTokens.Type.label, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                val tabs = MediaCleanupType.entries.toTypedArray()
                val selectedIndex = tabs.indexOf(uiState.selectedTab).coerceAtLeast(0)

                ScrollableTabRow(
                    selectedTabIndex = selectedIndex,
                    containerColor = PrismaTheme.colors.bgApp,
                    contentColor = PrismaTheme.colors.textPrimary,
                    edgePadding = DesignTokens.Spacing.s16,
                    divider = { com.freedroid.maid.ui.components.MonolithDivider() },
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                            color = PrismaTheme.colors.textPrimary,
                            height = 2.dp
                        )
                    }
                ) {
                    tabs.forEach { tab ->
                        val count = uiState.items.count { it.cleanupType == tab }
                        Tab(
                            selected = uiState.selectedTab == tab,
                            onClick = { viewModel.setTab(tab) },
                            text = {
                                Text(
                                    text = "${tab.title} ($count)",
                                    fontSize = DesignTokens.Type.label,
                                    fontWeight = FontWeight.Medium,
                                    color = if (uiState.selectedTab == tab) PrismaTheme.colors.prismTeal else PrismaTheme.colors.textSecondary
                                )
                            }
                        )
                    }
                }

                when {
                    uiState.isLoading -> {
                        SleekSkeletonList(rowCount = 5)
                    }
                    uiState.filteredItems.isEmpty() -> {
                        SleekEmptyState(
                            icon = Icons.Default.CheckCircle,
                            message = "No media items found in this filter.",
                            ctaLabel = "Refresh Media",
                            onCtaClick = { viewModel.loadMedia() },
                            iconTint = PrismaTheme.colors.prismMint,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = DesignTokens.Spacing.s16),
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8),
                            contentPadding = PaddingValues(
                                top = DesignTokens.Spacing.s12,
                                bottom = DesignTokens.Spacing.s32
                            )
                        ) {
                            items(uiState.filteredItems, key = { it.id }) { item ->
                                MediaItemRow(
                                    item = item,
                                    onToggle = { viewModel.toggleItemSelection(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCompressDialog) {
        var quality by remember { mutableFloatStateOf(75f) }
        var preserveOriginal by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCompressDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Safe Image Compression", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                    Text("Compresses ${uiState.selectedItems.size} images safely.", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textSecondary)
                    Text("Quality: ${quality.toInt()}%", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.prismTeal)
                    Slider(
                        value = quality,
                        onValueChange = { quality = it },
                        valueRange = 40f..95f,
                        steps = 11,
                        colors = SliderDefaults.colors(thumbColor = PrismaTheme.colors.prismTeal, activeTrackColor = PrismaTheme.colors.prismTeal)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = preserveOriginal,
                            onCheckedChange = { preserveOriginal = it },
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
                        Text("Preserve originals", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textPrimary)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompressDialog = false
                        viewModel.compressSelectedImages(quality.toInt(), preserveOriginal)
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.textPrimary, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Compress", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showCompressDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Confirm Media Deletion", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = {
                Text(
                    "Permanently delete ${uiState.selectedItems.size} media files (${StorageUtils.formatBytes(uiState.selectedBytes)})?",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteSelectedMedia()
                    },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.prismCoral, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Delete", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirmDialog = false },
                    shape = DesignTokens.Radius.buttonShape,
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("Cancel", color = PrismaTheme.colors.textSecondary, fontSize = DesignTokens.Type.body)
                }
            }
        )
    }

    uiState.compressedResultPath?.let { path ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissResult() },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = { Text("Compression Finished", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)) {
                    Text("Images compressed successfully.", fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textSecondary)
                    Text("Saved: ${StorageUtils.formatBytes(uiState.compressedSizeSavings)}", color = PrismaTheme.colors.prismMint, fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                    Text("Location: $path", fontSize = DesignTokens.Type.label, color = PrismaTheme.colors.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissResult() },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(containerColor = PrismaTheme.colors.textPrimary, contentColor = PrismaTheme.colors.ctaInk),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("OK", fontSize = DesignTokens.Type.body)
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
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrismaTheme.colors.prismMint)
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                    Text("Media Deleted", fontSize = DesignTokens.Type.title, fontWeight = FontWeight.Medium, color = PrismaTheme.colors.textPrimary)
                }
            },
            text = {
                Text(
                    "Deleted ${result.successfulDeletions} files (${StorageUtils.formatBytes(result.bytesFreed)} freed).",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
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
fun MediaItemRow(
    item: MediaItem,
    onToggle: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
            .clip(DesignTokens.Radius.cardShape)
            .background(PrismaTheme.colors.surfaceCard)
            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
            .clickable(onClick = onToggle)
            .padding(horizontal = DesignTokens.Spacing.s12, vertical = DesignTokens.Spacing.s8),
        verticalAlignment = Alignment.CenterVertically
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

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(DesignTokens.Radius.cardShape)
                .background(PrismaTheme.colors.surfaceSubtle)
                .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (item.cleanupType == MediaCleanupType.LARGE_VIDEOS) Icons.Default.Videocam else Icons.Default.Image,
                contentDescription = null,
                tint = PrismaTheme.colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontSize = DesignTokens.Type.body,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.subtitle != null) {
                Text(
                    text = item.subtitle,
                    fontSize = DesignTokens.Type.label,
                    color = PrismaTheme.colors.prismMint,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${item.path} • ${dateFormat.format(Date(item.dateAdded))}",
                fontSize = DesignTokens.Type.label,
                color = PrismaTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))

        Text(
            text = StorageUtils.formatBytes(item.size),
            fontSize = DesignTokens.Type.label,
            fontWeight = FontWeight.Medium,
            color = PrismaTheme.colors.prismTeal
        )
    }
}
