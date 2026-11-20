package com.freedroid.maid.feature.junk

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.sp
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.model.JunkItem
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.CoralError
import com.freedroid.maid.core.theme.CyanAccent
import com.freedroid.maid.core.theme.GreenSuccess
import com.freedroid.maid.core.theme.ObsidianBorder
import com.freedroid.maid.core.theme.Slate400
import com.freedroid.maid.core.theme.Slate700
import com.freedroid.maid.core.theme.Slate800
import com.freedroid.maid.core.theme.Slate850
import com.freedroid.maid.core.theme.TealAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JunkScreen(
    viewModel: JunkViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    val expandedCategories = remember { mutableStateMapOf<JunkCategory, Boolean>() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Junk Cleaner", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState.items.isNotEmpty()) {
                        val allSelected = uiState.items.all { it.isSelected }
                        TextButton(onClick = { viewModel.toggleSelectAll(!allSelected) }) {
                            Text(
                                text = if (allSelected) "Deselect All" else "Select All",
                                color = TealAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (uiState.items.isNotEmpty() && !uiState.isScanning) {
                SurfaceBottomBar(
                    selectedCount = uiState.selectedCount,
                    selectedBytes = uiState.selectedBytes,
                    isCleaning = uiState.isCleaning,
                    onCleanClick = { showConfirmDeleteDialog = true }
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Live Scanning Status or Start Action
            if (uiState.isScanning) {
                ScanningProgressCard(
                    progress = uiState.progress,
                    onStop = { viewModel.stopScan() }
                )
            } else if (uiState.items.isEmpty()) {
                if (uiState.hasScanned) {
                    NoJunkFoundCard(onScanAgain = { viewModel.startScan() })
                } else {
                    EmptyOrInitialCard(
                        isScanning = uiState.isScanning,
                        onStartScan = { viewModel.startScan() }
                    )
                }
            }

            // Grouped Category List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
            ) {
                uiState.groupedItems.forEach { (category, items) ->
                    val isExpanded = expandedCategories[category] ?: true
                    val catSelected = items.all { it.isSelected }
                    val catBytes = items.sumOf { it.size }

                    item(key = category.name) {
                        CategoryHeaderCard(
                            category = category,
                            itemsCount = items.size,
                            totalBytes = catBytes,
                            isSelected = catSelected,
                            isExpanded = isExpanded,
                            onToggleSelect = { select -> viewModel.toggleCategory(category, select) },
                            onToggleExpand = { expandedCategories[category] = !isExpanded }
                        )
                    }

                    if (isExpanded) {
                        items(items, key = { it.id }) { item ->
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

    // Confirmation Dialog before deletion
    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            title = {
                Text(text = "Confirm Safe Deletion", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete ${uiState.selectedCount} items (${StorageUtils.formatBytes(uiState.selectedBytes)})?\n\nThis operation will remove temporary caches, obsolete APKs, and empty directories. It cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteDialog = false
                        viewModel.cleanSelected()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showConfirmDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Item Detail / Preview Dialog
    uiState.selectedItemForPreview?.let { item ->
        ItemDetailDialog(
            item = item,
            onDismiss = { viewModel.setPreviewItem(null) }
        )
    }

    // Cleaning Result Dialog
    uiState.cleaningResult?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissResult() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (result.failedDeletions == 0) Icons.Default.CheckCircle else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (result.failedDeletions == 0) GreenSuccess else CoralError
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Cleanup Finished", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(
                        text = "Successfully deleted ${result.successfulDeletions} items.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Space freed: ${StorageUtils.formatBytes(result.bytesFreed)}",
                        fontWeight = FontWeight.Bold,
                        color = TealAccent
                    )
                    if (result.failedDeletions > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${result.failedDeletions} items could not be deleted due to Android file access permissions.",
                            color = CoralError,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissResult() },
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent)
                ) {
                    Text("Done", color = MaterialTheme.colorScheme.background)
                }
            }
        )
    }
}

@Composable
fun ScanningProgressCard(
    progress: com.freedroid.maid.core.model.ScanProgress,
    onStop: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp)),
        colors = CardDefaults.cardColors(containerColor = Slate850),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = progress.phase.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TealAccent
                    )
                    Text(
                        text = progress.currentPath,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onStop) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = "Stop Scan",
                        tint = CoralError
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = TealAccent,
                trackColor = Slate800
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${progress.filesScannedCount} files examined",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400
                )
                Text(
                    text = "${progress.itemsFoundCount} junk found (${StorageUtils.formatBytes(progress.bytesFound)})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccent
                )
            }
        }
    }
}

@Composable
fun NoJunkFoundCard(onScanAgain: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Slate850),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(44.dp),
                    tint = TealAccent
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "NO Junk Files Found",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Your device storage is clean and optimized! No temporary caches, obsolete APKs, or empty directories found.",
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
                modifier = Modifier.padding(horizontal = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(TealAccent.copy(alpha = 0.12f))
                    .border(0.5.dp, TealAccent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Clean Storage Status Verified",
                    color = TealAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onScanAgain,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Again", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EmptyOrInitialCard(
    isScanning: Boolean,
    onStartScan: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Slate850),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CleaningServices,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = TealAccent
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Clean Application & System Junk",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Scans caches, logs, obsolete APKs, and empty directories safely without deleting personal files.",
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
                modifier = Modifier.padding(horizontal = 24.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onStartScan,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Junk Scan", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CategoryHeaderCard(
    category: JunkCategory,
    itemsCount: Int,
    totalBytes: Long,
    isSelected: Boolean,
    isExpanded: Boolean,
    onToggleSelect: (Boolean) -> Unit,
    onToggleExpand: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Slate850)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = onToggleSelect,
                colors = CheckboxDefaults.colors(
                    checkedColor = TealAccent,
                    checkmarkColor = MaterialTheme.colorScheme.background
                )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onToggleExpand() }
            ) {
                Text(
                    text = category.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$itemsCount items · ${StorageUtils.formatBytes(totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400
                )
            }
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand",
                    tint = Slate400
                )
            }
        }
    }
}

@Composable
fun JunkItemRow(
    item: JunkItem,
    onToggle: () -> Unit,
    onInfo: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, ObsidianBorder, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Slate800)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isSelected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = TealAccent,
                    checkmarkColor = MaterialTheme.colorScheme.background
                )
            )
            Icon(
                imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                contentDescription = null,
                tint = if (item.isDirectory) CyanAccent else Slate400,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onToggle() }
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.path,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = StorageUtils.formatBytes(item.size),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TealAccent
            )
            IconButton(onClick = onInfo, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Details",
                    tint = Slate400,
                    modifier = Modifier.size(16.dp)
                )
            }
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Slate850)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "$selectedCount items selected",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate400
                )
                Text(
                    text = StorageUtils.formatBytes(selectedBytes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TealAccent
                )
            }
            Button(
                onClick = onCleanClick,
                enabled = selectedCount > 0 && !isCleaning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealAccent,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isCleaning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.background
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Cleaning...")
                } else {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Clean", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ItemDetailDialog(
    item: JunkItem,
    onDismiss: () -> Unit
) {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = item.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailRow("Type", if (item.isDirectory) "Directory" else "File")
                DetailRow("Category", item.category.displayName)
                DetailRow("Size", StorageUtils.formatBytes(item.size))
                DetailRow("Modified", dateFormat.format(Date(item.lastModified)))
                DetailRow("Full Path", item.path)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TealAccent)
            }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Slate400)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}
