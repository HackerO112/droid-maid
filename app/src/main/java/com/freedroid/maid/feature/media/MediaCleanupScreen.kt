package com.freedroid.maid.feature.media

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.freedroid.maid.core.theme.CoralError
import com.freedroid.maid.core.theme.CyanAccent
import com.freedroid.maid.core.theme.GreenSuccess
import com.freedroid.maid.core.theme.Slate400
import com.freedroid.maid.core.theme.Slate800
import com.freedroid.maid.core.theme.Slate850
import com.freedroid.maid.core.theme.TealAccent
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Media Cleanup", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState.filteredItems.isNotEmpty()) {
                        val allSelected = uiState.filteredItems.all { it.isSelected }
                        TextButton(onClick = { viewModel.selectAllInTab(!allSelected) }) {
                            Text(
                                text = if (allSelected) "Deselect" else "Select All",
                                color = TealAccent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.loadMedia() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = TealAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (uiState.selectedItems.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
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
                                text = "${uiState.selectedItems.size} items",
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate400
                            )
                            Text(
                                text = StorageUtils.formatBytes(uiState.selectedBytes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TealAccent
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (uiState.selectedTab == MediaCleanupType.LARGE_IMAGES || uiState.selectedTab == MediaCleanupType.SCREENSHOTS) {
                                Button(
                                    onClick = { showCompressDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Compress", color = MaterialTheme.colorScheme.background)
                                }
                            }

                            Button(
                                onClick = { showDeleteConfirmDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralError),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Category Tabs
            val tabs = MediaCleanupType.values()
            val selectedIndex = tabs.indexOf(uiState.selectedTab)

            ScrollableTabRow(
                selectedTabIndex = selectedIndex,
                containerColor = Slate850,
                contentColor = TealAccent,
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                        color = TealAccent
                    )
                }
            ) {
                tabs.forEach { tab ->
                    val count = uiState.items.count { it.cleanupType == tab }
                    Tab(
                        selected = uiState.selectedTab == tab,
                        onClick = { viewModel.setTab(tab) },
                        text = {
                            Text("${tab.title} ($count)")
                        }
                    )
                }
            }

            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealAccent)
                }
            } else if (uiState.filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Slate850),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(38.dp),
                                tint = TealAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "NO Media Files Found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No large photos, videos, screenshots, or old downloads matching this filter were discovered.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 80.dp)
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

    // Image Compression Dialog
    if (showCompressDialog) {
        var quality by remember { mutableFloatStateOf(75f) }
        var preserveOriginal by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCompressDialog = false },
            title = { Text("Safe Image Compression", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Compresses ${uiState.selectedItems.size} images safely.")
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Quality: ${quality.toInt()}%", fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = quality,
                        onValueChange = { quality = it },
                        valueRange = 40f..95f,
                        steps = 11,
                        colors = SliderDefaults.colors(thumbColor = TealAccent, activeTrackColor = TealAccent)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = preserveOriginal,
                            onCheckedChange = { preserveOriginal = it },
                            colors = CheckboxDefaults.colors(checkedColor = TealAccent)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preserve original files (Recommended)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompressDialog = false
                        viewModel.compressSelectedImages(quality.toInt(), preserveOriginal)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent)
                ) {
                    Text("Start Compression", color = MaterialTheme.colorScheme.background)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCompressDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Confirm Media Deletion", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to permanently delete ${uiState.selectedItems.size} media files (${StorageUtils.formatBytes(uiState.selectedBytes)})? This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteSelectedMedia()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) {
                    Text("Delete Permanently")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Compression Finished Dialog
    uiState.compressedResultPath?.let { path ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissResult() },
            title = { Text("Compression Finished", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Images compressed successfully!")
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Estimated space saved: ${StorageUtils.formatBytes(uiState.compressedSizeSavings)}", color = TealAccent, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Saved to: $path", style = MaterialTheme.typography.bodySmall, color = Slate400)
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissResult() },
                    colors = ButtonDefaults.buttonColors(containerColor = TealAccent)
                ) {
                    Text("OK", color = MaterialTheme.colorScheme.background)
                }
            }
        )
    }

    // Deletion Result Dialog
    uiState.cleaningResult?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissResult() },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = GreenSuccess)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Media Deleted", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text("Successfully deleted ${result.successfulDeletions} files (${StorageUtils.formatBytes(result.bytesFreed)} freed).")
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
fun MediaItemRow(
    item: MediaItem,
    onToggle: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Slate850)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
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

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Slate800),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.cleanupType == MediaCleanupType.LARGE_VIDEOS) Icons.Default.Videocam else Icons.Default.Image,
                    contentDescription = null,
                    tint = if (item.cleanupType == MediaCleanupType.LARGE_VIDEOS) Color(0xFF8338EC) else CyanAccent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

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
                if (item.subtitle != null) {
                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = TealAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${item.path} · ${dateFormat.format(Date(item.dateAdded))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = StorageUtils.formatBytes(item.size),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TealAccent
            )
        }
    }
}
