package com.freedroid.maid.feature.analyzer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.freedroid.maid.core.model.FileCategory
import com.freedroid.maid.core.model.StorageItem
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.PrismaJewelWell
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekDonutChart
import com.freedroid.maid.ui.components.SleekEmptyState
import com.freedroid.maid.ui.components.SleekPrimaryButton
import com.freedroid.maid.ui.components.SleekSegmentedControl
import com.freedroid.maid.ui.components.SleekSkeletonList
import java.io.File

/**
 * Screen 4 — Sleek Storage Analyzer
 * Features:
 * - Forma 3D Booster Rocket (storage_rocket_3d.glb) inside "Free Up More Space" card & 24dp Bottom Sheet
 * - Real dynamic Segmented Donut Chart bound to uiState.categoryTotals
 * - Semantic SegmentedControl (Current Folder / Top 10 Largest)
 * - Structured Skeleton Rows while scanning (never spinners) & Empty State with CTA
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageAnalyzerScreen(
    viewModel: StorageAnalyzerViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedSegment by remember { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var showSpaceSheet by remember { mutableStateOf(false) }

    BackHandler {
        val navigatedUp = viewModel.navigateUp()
        if (!navigatedUp) {
            onNavigateBack()
        }
    }

    val appsBytes = (uiState.categoryTotals[FileCategory.APK] ?: 0L) +
        (uiState.categoryTotals[FileCategory.ARCHIVE] ?: 0L)
    val mediaBytes = (uiState.categoryTotals[FileCategory.IMAGE] ?: 0L) +
        (uiState.categoryTotals[FileCategory.VIDEO] ?: 0L) +
        (uiState.categoryTotals[FileCategory.AUDIO] ?: 0L)
    val docsBytes = uiState.categoryTotals[FileCategory.DOCUMENT] ?: 0L
    val otherBytes = (uiState.categoryTotals[FileCategory.OTHER] ?: 0L) +
        (uiState.categoryTotals[FileCategory.DIRECTORY] ?: 0L)
    val totalSumBytes = appsBytes + mediaBytes + docsBytes + otherBytes

    CosmicBackground(scene = CosmicScene.STORAGE) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        if (isSearchActive) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.setSearchQuery(it) },
                                placeholder = {
                                    Text(
                                        "Search files...",
                                        color = PrismaTheme.colors.textMuted,
                                        fontSize = DesignTokens.Type.body
                                    )
                                },
                                singleLine = true,
                                shape = DesignTokens.Radius.inputShape,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrismaTheme.colors.prismTeal,
                                    unfocusedBorderColor = PrismaTheme.colors.borderHair,
                                    focusedTextColor = PrismaTheme.colors.textPrimary,
                                    unfocusedTextColor = PrismaTheme.colors.textPrimary
                                )
                            )
                        } else {
                            Text(
                                text = "Storage Analyzer",
                                fontWeight = FontWeight.Medium,
                                fontSize = DesignTokens.Type.title,
                                color = PrismaTheme.colors.textPrimary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { if (!viewModel.navigateUp()) onNavigateBack() },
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
                            onClick = {
                                isSearchActive = !isSearchActive
                                if (!isSearchActive) viewModel.setSearchQuery("")
                            },
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = if (isSearchActive) PrismaTheme.colors.prismTeal else PrismaTheme.colors.textPrimary
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Sort",
                                    tint = PrismaTheme.colors.prismTeal
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false },
                                modifier = Modifier.background(PrismaTheme.colors.surfaceCard)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Size (Largest First)", color = PrismaTheme.colors.textPrimary, fontSize = DesignTokens.Type.body) },
                                    onClick = {
                                        viewModel.setSortMode(SortMode.SIZE_DESC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Size (Smallest First)", color = PrismaTheme.colors.textPrimary, fontSize = DesignTokens.Type.body) },
                                    onClick = {
                                        viewModel.setSortMode(SortMode.SIZE_ASC)
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Name (A to Z)", color = PrismaTheme.colors.textPrimary, fontSize = DesignTokens.Type.body) },
                                    onClick = {
                                        viewModel.setSortMode(SortMode.NAME_ASC)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.exportScanReport() },
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Export Report",
                                tint = PrismaTheme.colors.textPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Hero: Segmented Donut Chart with Live Category Breakdown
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
                        SleekDonutChart(
                            appsBytes = appsBytes,
                            mediaBytes = mediaBytes,
                            docsBytes = docsBytes,
                            otherBytes = otherBytes,
                            totalFormatted = StorageUtils.formatBytes(totalSumBytes)
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8),
                            modifier = Modifier.padding(start = DesignTokens.Spacing.s12)
                        ) {
                            DonutLegendItem(PrismaTheme.colors.bandPrimary, "APKs & Archives", StorageUtils.formatBytes(appsBytes))
                            DonutLegendItem(PrismaTheme.colors.bandSecondary, "Media", StorageUtils.formatBytes(mediaBytes))
                            DonutLegendItem(PrismaTheme.colors.bandTertiary, "Documents", StorageUtils.formatBytes(docsBytes))
                            DonutLegendItem(PrismaTheme.colors.borderMid, "Other & Dirs", StorageUtils.formatBytes(otherBytes))
                        }
                    }
                }

                // "Free Up More Space" Forma 3D Rocket Action Card
                SleekCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DesignTokens.Spacing.s16),
                    onClick = { showSpaceSheet = true },
                    borderColor = PrismaTheme.colors.borderMid,
                    padding = DesignTokens.Spacing.s12
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            PrismaJewelWell(
                                icon = Icons.Default.Folder,
                                tint = PrismaTheme.colors.prismTeal,
                                size = 44.dp,
                                iconSize = 22.dp
                            )
                            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                            Column {
                                Text(
                                    text = "Free Up More Space",
                                    color = PrismaTheme.colors.textPrimary,
                                    fontSize = DesignTokens.Type.body,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Inspect heavy folders & top files",
                                    color = PrismaTheme.colors.textSecondary,
                                    fontSize = DesignTokens.Type.label,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                            contentDescription = "Open Booster Tips",
                            tint = PrismaTheme.colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))

                BreadcrumbsBar(
                    breadcrumbs = uiState.breadcrumbs,
                    onSelectFolder = { viewModel.navigateToDirectory(it) }
                )

                SleekSegmentedControl(
                    options = listOf(
                        "Folder (${uiState.items.size})",
                        "Largest Files"
                    ),
                    selectedIndex = selectedSegment,
                    onSelect = { selectedSegment = it },
                    modifier = Modifier.padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s8)
                )

                if (uiState.isScanning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = PrismaTheme.colors.prismTeal,
                        trackColor = PrismaTheme.colors.surfaceSubtle
                    )
                    SleekSkeletonList(rowCount = 4)
                } else {
                    val displayList = if (selectedSegment == 0) uiState.items else uiState.largestFiles

                    if (displayList.isEmpty()) {
                        SleekEmptyState(
                            icon = Icons.Default.Folder,
                            message = if (uiState.searchQuery.isNotEmpty()) "No matching files found." else "This directory has no visible files.",
                            ctaLabel = if (uiState.searchQuery.isNotEmpty()) "Clear Filter" else "Parent Folder",
                            onCtaClick = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    viewModel.setSearchQuery("")
                                } else {
                                    viewModel.navigateUp()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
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
                            items(displayList, key = { it.path }) { item ->
                                StorageItemRow(
                                    item = item,
                                    onClick = {
                                        if (item.isDirectory) {
                                            viewModel.navigateToDirectory(item.file)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpaceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSpaceSheet = false },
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
                    icon = Icons.Default.Folder,
                    tint = PrismaTheme.colors.prismTeal,
                    size = 64.dp,
                    iconSize = 32.dp,
                    circle = true
                )
                Text(
                    text = "Storage Booster Insights",
                    color = PrismaTheme.colors.textPrimary,
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Media uses ${StorageUtils.formatBytes(mediaBytes)} and APKs/Archives occupy ${StorageUtils.formatBytes(appsBytes)} in ${uiState.currentDirectory.name}.",
                    color = PrismaTheme.colors.textSecondary,
                    fontSize = DesignTokens.Type.body
                )
                SleekPrimaryButton(
                    text = "Jump to Largest Files",
                    onClick = {
                        selectedSegment = 1
                        showSpaceSheet = false
                    }
                )
                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s16))
            }
        }
    }

    uiState.reportExportedPath?.let { path ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissReportDialog() },
            shape = DesignTokens.Radius.cardShape,
            title = {
                Text(
                    text = "Report Exported",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Storage analysis saved to:\n\n$path",
                    fontSize = DesignTokens.Type.body,
                    color = PrismaTheme.colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissReportDialog() }) {
                    Text("OK", color = PrismaTheme.colors.prismTeal, fontSize = DesignTokens.Type.body)
                }
            },
            containerColor = PrismaTheme.colors.surfaceCard
        )
    }
}

@Composable
private fun DonutLegendItem(color: Color, title: String, size: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
                .background(color)
                .border(1.dp, PrismaTheme.colors.borderHair, androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
        )
        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
        Column {
            Text(
                text = title,
                color = PrismaTheme.colors.textPrimary,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = size,
                color = PrismaTheme.colors.textSecondary,
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun BreadcrumbsBar(
    breadcrumbs: List<File>,
    onSelectFolder: (File) -> Unit
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s4),
        verticalAlignment = Alignment.CenterVertically
    ) {
        breadcrumbs.forEachIndexed { index, file ->
            val isLast = index == breadcrumbs.size - 1
            val name = if (file.name.isEmpty() || file.path == "/storage/emulated/0" || file.path == "/sdcard") {
                "Storage"
            } else {
                file.name
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
                    .clip(DesignTokens.Radius.chipShape)
                    .background(PrismaTheme.colors.surfaceCard)
                    .border(1.dp, if (isLast) PrismaTheme.colors.prismTeal else PrismaTheme.colors.borderHair, DesignTokens.Radius.chipShape)
                    .clickable(enabled = !isLast) { onSelectFolder(file) }
                    .padding(horizontal = DesignTokens.Spacing.s12),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = name,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium,
                    color = if (isLast) PrismaTheme.colors.prismTeal else PrismaTheme.colors.textSecondary
                )
            }
            if (!isLast) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(horizontal = DesignTokens.Spacing.s8)
                        .size(12.dp),
                    tint = PrismaTheme.colors.textMuted
                )
            }
        }
    }
}

@Composable
fun StorageItemRow(
    item: StorageItem,
    onClick: () -> Unit
) {
    val (icon, tint) = when {
        item.isDirectory -> Icons.Default.Folder to PrismaTheme.colors.textPrimary
        item.category == FileCategory.VIDEO -> Icons.Default.VideoFile to PrismaTheme.colors.textPrimary
        item.category == FileCategory.IMAGE -> Icons.Default.Image to PrismaTheme.colors.textSecondary
        item.category == FileCategory.AUDIO -> Icons.Default.AudioFile to PrismaTheme.colors.textSecondary
        else -> Icons.AutoMirrored.Filled.InsertDriveFile to PrismaTheme.colors.textMuted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = DesignTokens.TouchTarget.minSize)
            .clip(DesignTokens.Radius.cardShape)
            .background(PrismaTheme.colors.surfaceCard)
            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = DesignTokens.Spacing.s12, vertical = DesignTokens.Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(DesignTokens.Radius.cardShape)
                    .background(PrismaTheme.colors.surfaceSubtle)
                    .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))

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
                    text = if (item.isDirectory) "${item.childCount} items" else item.category.displayName,
                    color = PrismaTheme.colors.textSecondary,
                    fontSize = DesignTokens.Type.label,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Text(
            text = StorageUtils.formatBytes(item.size),
            color = PrismaTheme.colors.prismTeal,
            fontSize = DesignTokens.Type.label,
            fontWeight = FontWeight.Medium
        )
    }
}
