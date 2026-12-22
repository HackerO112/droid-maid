package com.freedroid.maid.feature.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.freedroid.maid.core.model.AppInfoItem
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.StorageUtils
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.service.AppCleanerAccessibilityService
import com.freedroid.maid.ui.components.CosmicBackground
import com.freedroid.maid.ui.components.CosmicScene
import com.freedroid.maid.ui.components.SleekCard
import com.freedroid.maid.ui.components.SleekEmptyState
import com.freedroid.maid.ui.components.SleekFilterChip
import com.freedroid.maid.ui.components.SleekSegmentedControl
import com.freedroid.maid.ui.components.SleekSkeletonList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * KB-bounded app icon cache (max 2048 KB = 2 MB) tailored for 3GB RAM / Unisoc T603 profile.
 */
private object AppIconBitmapCache {
    private val cache = object : LruCache<String, ImageBitmap>(2048) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
    }

    suspend fun getOrDecode(packageName: String, drawable: Drawable?): ImageBitmap? {
        if (drawable == null) return null
        cache.get(packageName)?.let { return it }
        val decoded = withContext(Dispatchers.Default) {
            val targetPx = 88
            val bmp = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        }
        cache.put(packageName, decoded)
        return decoded
    }
}

@Composable
private fun AppCachedIcon(
    packageName: String,
    drawable: Drawable?,
    contentDescription: String,
    sizeDp: androidx.compose.ui.unit.Dp
) {
    var bmp by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(packageName, drawable) {
        bmp = AppIconBitmapCache.getOrDecode(packageName, drawable)
    }
    bmp?.let {
        Image(
            bitmap = it,
            contentDescription = contentDescription,
            modifier = Modifier.size(sizeDp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerScreen(
    viewModel: AppManagerViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var selectedPermissionApp by remember { mutableStateOf<AppInfoItem?>(null) }
    var selectedOptimizationApp by remember { mutableStateOf<AppInfoItem?>(null) }
    var pendingPermissionChange by remember { mutableStateOf<RuntimePermissionItem?>(null) }
    var pendingPermissionGrant by remember { mutableStateOf(false) }
    var confirmAot by remember { mutableStateOf(false) }

    CosmicBackground(scene = CosmicScene.DEFAULT) {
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
                                        "Search packages...",
                                        color = PrismaTheme.colors.textSecondary,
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
                                text = if (selectedTab == 0) "App Manager" else "AppCleaner Engine",
                                fontSize = DesignTokens.Type.title,
                                fontWeight = FontWeight.Medium,
                                color = PrismaTheme.colors.textPrimary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = PrismaTheme.colors.textPrimary
                            )
                        }
                    },
                    actions = {
                        if (selectedTab == 0) {
                            IconButton(
                                onClick = {
                                    isSearchActive = !isSearchActive
                                    if (!isSearchActive) viewModel.setSearchQuery("")
                                },
                                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(
                                    Icons.Default.Search,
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
                                        Icons.Default.FilterList,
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
                                        text = {
                                            Text(
                                                "Total App Size",
                                                fontSize = DesignTokens.Type.body,
                                                color = PrismaTheme.colors.textPrimary
                                            )
                                        },
                                        onClick = { viewModel.setSort(AppSort.SIZE_DESC); showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Cache Size",
                                                fontSize = DesignTokens.Type.body,
                                                color = PrismaTheme.colors.textPrimary
                                            )
                                        },
                                        onClick = { viewModel.setSort(AppSort.CACHE_DESC); showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Name (A to Z)",
                                                fontSize = DesignTokens.Type.body,
                                                color = PrismaTheme.colors.textPrimary
                                            )
                                        },
                                        onClick = { viewModel.setSort(AppSort.NAME_ASC); showSortMenu = false }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Install Date",
                                                fontSize = DesignTokens.Type.body,
                                                color = PrismaTheme.colors.textPrimary
                                            )
                                        },
                                        onClick = { viewModel.setSort(AppSort.INSTALL_DATE_DESC); showSortMenu = false }
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { viewModel.loadInstalledApps() },
                            modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = PrismaTheme.colors.prismTeal
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            },
            bottomBar = {
                if (selectedTab == 1 && uiState.cacheCandidates.isNotEmpty()) {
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
                                    text = "${uiState.cacheCandidates.count { it.isSelected }} apps queued",
                                    fontSize = DesignTokens.Type.label,
                                    color = PrismaTheme.colors.textSecondary
                                )
                                Text(
                                    text = StorageUtils.formatBytes(uiState.selectedCacheBytes),
                                    fontSize = DesignTokens.Type.title,
                                    fontWeight = FontWeight.Medium,
                                    color = PrismaTheme.colors.prismTeal
                                )
                            }

                            Button(
                                onClick = {
                                    if (uiState.isAccessibilityEnabled) {
                                        viewModel.startAutomatedCacheCleaning()
                                    } else {
                                        AppCleanerAccessibilityService.openAccessibilitySettings(context)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrismaTheme.colors.textPrimary,
                                    contentColor = PrismaTheme.colors.ctaInk
                                ),
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isAccessibilityEnabled) Icons.Default.AutoAwesome else Icons.Default.AccessibilityNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                                Text(
                                    text = if (uiState.isAccessibilityEnabled) "Auto-Wipe Cache" else "Enable Access",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = DesignTokens.Type.label
                                )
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
                SleekSegmentedControl(
                    options = listOf(
                        "Inventory (${uiState.apps.size})",
                        "AppCleaner Cache"
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier.padding(
                        horizontal = DesignTokens.Spacing.s16,
                        vertical = DesignTokens.Spacing.s8
                    )
                )

                if (!uiState.hasUsageStatsAccess) {
                    SleekCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s4),
                        borderColor = PrismaTheme.colors.prismAmber,
                        padding = DesignTokens.Spacing.s12
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = PrismaTheme.colors.prismAmber
                            )
                            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Enable Usage Access",
                                    fontSize = DesignTokens.Type.body,
                                    fontWeight = FontWeight.Medium,
                                    color = PrismaTheme.colors.prismAmber
                                )
                                Text(
                                    "Required to inspect exact per-app cache size.",
                                    fontSize = DesignTokens.Type.label,
                                    color = PrismaTheme.colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                            Button(
                                onClick = { context.startActivity(SafManager.getUsageStatsIntent()) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrismaTheme.colors.prismAmber,
                                    contentColor = PrismaTheme.colors.ctaInk
                                ),
                                shape = DesignTokens.Radius.buttonShape,
                                modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                            ) {
                                Text("Grant", fontWeight = FontWeight.Medium, fontSize = DesignTokens.Type.label)
                            }
                        }
                    }
                }

                if (selectedTab == 0) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DesignTokens.Spacing.s16, vertical = DesignTokens.Spacing.s8),
                        horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
                    ) {
                        item {
                            SleekFilterChip("User Apps", uiState.filter == AppFilter.USER) {
                                viewModel.setFilter(
                                    AppFilter.USER
                                )
                            }
                        }
                        item {
                            SleekFilterChip(
                                "All (${uiState.apps.size})",
                                uiState.filter == AppFilter.ALL
                            ) { viewModel.setFilter(AppFilter.ALL) }
                        }
                        item {
                            SleekFilterChip("System", uiState.filter == AppFilter.SYSTEM) {
                                viewModel.setFilter(
                                    AppFilter.SYSTEM
                                )
                            }
                        }
                        item {
                            SleekFilterChip(
                                "Cache >50MB",
                                uiState.filter == AppFilter.CACHE_HOGS
                            ) { viewModel.setFilter(AppFilter.CACHE_HOGS) }
                        }
                        item {
                            SleekFilterChip(
                                "Large >500MB",
                                uiState.filter == AppFilter.LARGE_APPS
                            ) { viewModel.setFilter(AppFilter.LARGE_APPS) }
                        }
                    }

                    when {
                        uiState.isLoading -> {
                            SleekSkeletonList(rowCount = 5, modifier = Modifier.weight(1f))
                        }

                        uiState.apps.isEmpty() -> {
                            SleekEmptyState(
                                icon = Icons.Default.Search,
                                message = if (uiState.searchQuery.isNotEmpty()) {
                                    "No apps match '${uiState.searchQuery}'."
                                } else {
                                    "No applications found in this category."
                                },
                                ctaLabel = if (uiState.searchQuery.isNotEmpty()) "Clear Search" else "Refresh Apps",
                                onCtaClick = {
                                    if (uiState.searchQuery.isNotEmpty()) viewModel.setSearchQuery("")
                                    else viewModel.loadInstalledApps()
                                },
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
                                    top = DesignTokens.Spacing.s8,
                                    bottom = DesignTokens.Spacing.s32
                                )
                            ) {
                                items(uiState.apps, key = { it.packageName }) { app ->
                                    PremiumAppCard(
                                        app = app,
                                        onOpen = { viewModel.launchApp(app.packageName) },
                                        onSettings = { viewModel.openAppSettings(app.packageName) },
                                        onBackup = { viewModel.backupApk(app.packageName) },
                                        onManagePermissions = {
                                            selectedPermissionApp = app
                                            viewModel.loadRuntimePermissions(app.packageName)
                                        },
                                        onOptimize = {
                                            selectedOptimizationApp = app
                                            viewModel.loadDexoptStatus(app.packageName)
                                        },
                                        onUninstall = {
                                            context.startActivity(viewModel.getUninstallIntent(app.packageName))
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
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
                        item {
                            SleekCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = if (uiState.isAccessibilityEnabled) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral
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
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(DesignTokens.Radius.cardShape)
                                                .background(PrismaTheme.colors.surfaceSubtle)
                                                .border(
                                                    1.dp,
                                                    PrismaTheme.colors.borderHair,
                                                    DesignTokens.Radius.cardShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AccessibilityNew,
                                                contentDescription = null,
                                                tint = if (uiState.isAccessibilityEnabled) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                                        Column {
                                            Text(
                                                text = "Accessibility Engine",
                                                fontSize = DesignTokens.Type.body,
                                                fontWeight = FontWeight.Medium,
                                                color = PrismaTheme.colors.textPrimary
                                            )
                                            Text(
                                                text = if (uiState.isAccessibilityEnabled) "Active & ready" else "Needs enabling in Settings",
                                                fontSize = DesignTokens.Type.label,
                                                color = if (uiState.isAccessibilityEnabled) PrismaTheme.colors.prismMint else PrismaTheme.colors.prismCoral
                                            )
                                        }
                                    }

                                    if (!uiState.isAccessibilityEnabled) {
                                        Button(
                                            onClick = { AppCleanerAccessibilityService.openAccessibilitySettings(context) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PrismaTheme.colors.prismCoral,
                                                contentColor = PrismaTheme.colors.ctaInk
                                            ),
                                            shape = DesignTokens.Radius.buttonShape,
                                            modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                        ) {
                                            Text(
                                                "Enable",
                                                fontWeight = FontWeight.Medium,
                                                fontSize = DesignTokens.Type.label
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(DesignTokens.Spacing.s8))
                                Text(
                                    text = "Automates clearing per-app caches without root.",
                                    fontSize = DesignTokens.Type.body,
                                    color = PrismaTheme.colors.textSecondary
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "App Caches (${uiState.cacheCandidates.size})",
                                    fontSize = DesignTokens.Type.title,
                                    fontWeight = FontWeight.Medium,
                                    color = PrismaTheme.colors.textPrimary
                                )
                                if (uiState.cacheCandidates.isNotEmpty()) {
                                    val allChecked = uiState.cacheCandidates.all { it.isSelected }
                                    OutlinedButton(
                                        onClick = { viewModel.selectAllCacheItems(!allChecked) },
                                        shape = DesignTokens.Radius.buttonShape,
                                        modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                                    ) {
                                        Text(
                                            text = if (allChecked) "Deselect All" else "Select All",
                                            color = PrismaTheme.colors.prismTeal,
                                            fontSize = DesignTokens.Type.label,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isLoading) {
                            item { SleekSkeletonList(rowCount = 4) }
                        } else if (uiState.cacheCandidates.isEmpty()) {
                            item {
                                SleekEmptyState(
                                    icon = Icons.Default.Security,
                                    message = "No app caches found. Check Usage Access.",
                                    ctaLabel = "Refresh Caches",
                                    onCtaClick = { viewModel.loadInstalledApps() }
                                )
                            }
                        } else {
                            items(uiState.cacheCandidates, key = { it.packageName }) { candidate ->
                                CacheCandidateCard(
                                    entry = candidate,
                                    onToggle = { viewModel.toggleCacheItem(candidate.packageName) },
                                    onManualOpen = { viewModel.openAppSettings(candidate.packageName) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.isAutomationRunning) {
        AlertDialog(
            onDismissRequest = {},
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = PrismaTheme.colors.prismTeal)
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))
                    Text(
                        "Automating AppCleaner",
                        fontSize = DesignTokens.Type.title,
                        fontWeight = FontWeight.Medium,
                        color = PrismaTheme.colors.textPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                    Text(
                        text = "Clearing: ${uiState.currentAutomatingPkg ?: "Preparing..."}",
                        fontWeight = FontWeight.Medium,
                        fontSize = DesignTokens.Type.body,
                        color = PrismaTheme.colors.prismTeal
                    )
                    Text(
                        text = "Processed ${uiState.automationProgress.first} of ${uiState.automationProgress.second} apps.",
                        fontSize = DesignTokens.Type.body,
                        color = PrismaTheme.colors.textSecondary
                    )
                    LinearProgressIndicator(
                        progress = {
                            val total = uiState.automationProgress.second
                            if (total > 0) uiState.automationProgress.first.toFloat() / total.toFloat() else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(DesignTokens.Radius.cardShape),
                        color = PrismaTheme.colors.prismTeal,
                        trackColor = PrismaTheme.colors.surfaceSubtle
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.stopAutomatedCacheCleaning() },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrismaTheme.colors.prismCoral,
                        contentColor = PrismaTheme.colors.ctaInk
                    ),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))
                    Text("Stop", fontSize = DesignTokens.Type.body, fontWeight = FontWeight.Medium)
                }
            }
        )
    }

    if (selectedPermissionApp != null && pendingPermissionChange == null) {
        val app = selectedPermissionApp!!
        AlertDialog(
            onDismissRequest = {
                selectedPermissionApp = null
                viewModel.clearRuntimePermissionState()
            },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Text(
                    "${app.appName} permissions",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)
                ) {
                    Text(
                        "Only requested dangerous runtime permissions can be changed here. Special permissions stay in Android Settings.",
                        fontSize = DesignTokens.Type.body,
                        color = PrismaTheme.colors.textSecondary
                    )
                    if (uiState.isLoadingPermissions || uiState.isUpdatingPermission) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    when {
                        uiState.isLoadingPermissions -> Text(
                            "Reading requested permissions…",
                            color = PrismaTheme.colors.textSecondary
                        )

                        uiState.runtimePermissions.isEmpty() -> Text(
                            "No changeable dangerous runtime permissions were found.",
                            color = PrismaTheme.colors.textSecondary
                        )

                        else -> uiState.runtimePermissions.forEach { permission ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        permission.label,
                                        color = PrismaTheme.colors.textPrimary,
                                        fontSize = DesignTokens.Type.body
                                    )
                                    Text(
                                        permission.name,
                                        color = PrismaTheme.colors.textSecondary,
                                        fontSize = DesignTokens.Type.label,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = permission.isGranted,
                                    onCheckedChange = { grant ->
                                        pendingPermissionChange = permission
                                        pendingPermissionGrant = grant
                                    },
                                    enabled = uiState.hasShizukuPermission && !uiState.isUpdatingPermission
                                )
                            }
                        }
                    }
                    uiState.permissionMessage?.let { message ->
                        Text(
                            message,
                            color = PrismaTheme.colors.prismAmber,
                            fontSize = DesignTokens.Type.label
                        )
                    }
                    if (!uiState.isShizukuRunning) {
                        Text(
                            "Start Shizuku to change permissions; opening App Settings remains available below.",
                            color = PrismaTheme.colors.textSecondary,
                            fontSize = DesignTokens.Type.label
                        )
                    } else if (!uiState.hasShizukuPermission) {
                        Text(
                            "Authorize Droid Maid in Shizuku before changing a permission.",
                            color = PrismaTheme.colors.textSecondary,
                            fontSize = DesignTokens.Type.label
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    selectedPermissionApp = null
                    viewModel.clearRuntimePermissionState()
                }) { Text("Close") }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)) {
                    TextButton(onClick = { viewModel.openAppSettings(app.packageName) }) { Text("App Settings") }
                    if (uiState.isShizukuRunning && !uiState.hasShizukuPermission) {
                        Button(onClick = { viewModel.requestShizukuPermission() }) { Text("Authorize") }
                    }
                }
            }
        )
    }

    pendingPermissionChange?.let { permission ->
        val app = selectedPermissionApp
        if (app != null) {
            AlertDialog(
                onDismissRequest = { pendingPermissionChange = null },
                shape = DesignTokens.Radius.cardShape,
                containerColor = PrismaTheme.colors.surfaceCard,
                title = {
                    Text(
                        if (pendingPermissionGrant) "Grant permission?" else "Revoke permission?",
                        fontSize = DesignTokens.Type.title,
                        color = PrismaTheme.colors.textPrimary
                    )
                },
                text = {
                    Text(
                        "${if (pendingPermissionGrant) "Grant" else "Revoke"} ${permission.label} for ${app.appName}? Android may restrict changes for some apps.",
                        fontSize = DesignTokens.Type.body,
                        color = PrismaTheme.colors.textSecondary
                    )
                },
                dismissButton = { TextButton(onClick = { pendingPermissionChange = null }) { Text("Cancel") } },
                confirmButton = {
                    Button(onClick = {
                        viewModel.setRuntimePermission(app.packageName, permission.name, pendingPermissionGrant)
                        pendingPermissionChange = null
                    }) { Text(if (pendingPermissionGrant) "Grant" else "Revoke") }
                }
            )
        }
    }

    selectedOptimizationApp?.let { app ->
        val hasCurrentDexoptState = uiState.dexoptPackageName == app.packageName
        val dexoptStatus = uiState.dexoptStatus.takeIf { hasCurrentDexoptState }
        val dexoptMessage = uiState.dexoptMessage.takeIf { hasCurrentDexoptState }
        val isCheckingDexopt = hasCurrentDexoptState && uiState.isCheckingDexopt
        val isCompilingDexopt = hasCurrentDexoptState && uiState.isCompilingDexopt
        if (confirmAot) {
            AlertDialog(
                onDismissRequest = { confirmAot = false },
                shape = DesignTokens.Radius.cardShape,
                containerColor = PrismaTheme.colors.surfaceCard,
                title = { Text("Confirm full-speed AOT", color = PrismaTheme.colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                        Text(
                            "Compile only ${app.appName} with Android's speed filter. This may increase storage use, heat, and battery use; performance gains are not guaranteed.",
                            color = PrismaTheme.colors.textSecondary
                        )
                        if (app.isSystemApp) {
                            Text(
                                "This is a system package. Continue only if you intentionally selected it.",
                                color = PrismaTheme.colors.prismAmber
                            )
                        }
                        Text(
                            "No force flag is used, and no other package will be compiled.",
                            color = PrismaTheme.colors.textSecondary
                        )
                    }
                },
                dismissButton = { TextButton(onClick = { confirmAot = false }) { Text("Cancel") } },
                confirmButton = {
                    Button(onClick = {
                        confirmAot = false
                        viewModel.compilePackageToSpeed(app.packageName)
                    }) { Text("Compile this app") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = {
                    selectedOptimizationApp = null
                    viewModel.clearDexoptState()
                },
                shape = DesignTokens.Radius.cardShape,
                containerColor = PrismaTheme.colors.surfaceCard,
                title = { Text("${app.appName} AOT", color = PrismaTheme.colors.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                        if (isCheckingDexopt || isCompilingDexopt) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        when {
                            isCheckingDexopt -> Text(
                                "Reading Android compiler status…",
                                color = PrismaTheme.colors.textSecondary
                            )

                            dexoptStatus != null -> {
                                Text(
                                    "Current filter: ${dexoptStatus.filter}",
                                    color = PrismaTheme.colors.textPrimary
                                )
                                dexoptStatus.reason?.let {
                                    Text("Reason: $it", color = PrismaTheme.colors.textSecondary)
                                }
                                Text(
                                    if (dexoptStatus.filter.equals("speed", ignoreCase = true)) {
                                        "Full-speed AOT is already reported; no compile is needed."
                                    } else {
                                        "Profile-guided filters such as speed-profile already compile profiled code; speed requests broader AOT and can use more storage."
                                    },
                                    color = PrismaTheme.colors.textSecondary
                                )
                            }
                        }
                        dexoptMessage?.let { Text(it, color = PrismaTheme.colors.prismAmber) }
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        selectedOptimizationApp = null
                        viewModel.clearDexoptState()
                    }) { Text("Close") }
                },
                confirmButton = {
                    when {
                        isCheckingDexopt || isCompilingDexopt -> Unit
                        uiState.isShizukuRunning && !uiState.hasShizukuPermission -> {
                            Button(onClick = { viewModel.requestShizukuPermission() }) { Text("Authorize Shizuku") }
                        }

                        dexoptStatus == null && uiState.isShizukuRunning && uiState.hasShizukuPermission -> {
                            TextButton(onClick = { viewModel.loadDexoptStatus(app.packageName) }) { Text("Retry status") }
                        }

                        dexoptStatus?.filter.equals("speed", ignoreCase = true) -> Unit
                        dexoptStatus != null -> {
                            Button(onClick = { confirmAot = true }) { Text("Review full AOT") }
                        }
                    }
                }
            )
        }
    }

    uiState.feedbackMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissFeedbackMessage() },
            shape = DesignTokens.Radius.cardShape,
            containerColor = PrismaTheme.colors.surfaceCard,
            title = {
                Text(
                    "App Manager",
                    fontSize = DesignTokens.Type.title,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
            },
            text = { Text(msg, fontSize = DesignTokens.Type.body, color = PrismaTheme.colors.textSecondary) },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissFeedbackMessage() },
                    shape = DesignTokens.Radius.buttonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrismaTheme.colors.textPrimary,
                        contentColor = PrismaTheme.colors.ctaInk
                    ),
                    modifier = Modifier.heightIn(min = DesignTokens.TouchTarget.minSize)
                ) {
                    Text("OK", fontSize = DesignTokens.Type.body)
                }
            }
        )
    }
}

@Composable
fun CacheCandidateCard(
    entry: AppCacheEntry,
    onToggle: () -> Unit,
    onManualOpen: () -> Unit
) {
    SleekCard(modifier = Modifier.fillMaxWidth(), padding = DesignTokens.Spacing.s12) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = entry.isSelected,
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
                    .size(44.dp)
                    .clip(DesignTokens.Radius.cardShape)
                    .background(PrismaTheme.colors.surfaceSubtle)
                    .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                contentAlignment = Alignment.Center
            ) {
                AppCachedIcon(entry.packageName, entry.icon, entry.appName, 32.dp)
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onToggle)
            ) {
                Text(
                    text = entry.appName,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.packageName,
                    fontSize = DesignTokens.Type.label,
                    color = PrismaTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))

            Text(
                text = StorageUtils.formatBytes(entry.cacheSize),
                fontSize = DesignTokens.Type.label,
                fontWeight = FontWeight.Medium,
                color = PrismaTheme.colors.prismTeal
            )

            IconButton(
                onClick = onManualOpen,
                modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open Settings",
                    tint = PrismaTheme.colors.textSecondary
                )
            }
        }
    }
}

@Composable
fun PremiumAppCard(
    app: AppInfoItem,
    onOpen: () -> Unit,
    onSettings: () -> Unit,
    onBackup: () -> Unit,
    onManagePermissions: () -> Unit,
    onOptimize: () -> Unit,
    onUninstall: () -> Unit
) {
    var showActions by remember(app.packageName) { mutableStateOf(false) }
    SleekCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(DesignTokens.Radius.cardShape)
                    .background(PrismaTheme.colors.surfaceSubtle)
                    .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.cardShape),
                contentAlignment = Alignment.Center
            ) {
                AppCachedIcon(app.packageName, app.icon, app.appName, 36.dp)
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s12))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (app.isSystemApp) "SYSTEM" else "USER"} • v${app.versionName}",
                    fontSize = DesignTokens.Type.label,
                    color = if (app.isSystemApp) PrismaTheme.colors.textSecondary else PrismaTheme.colors.prismTeal,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(DesignTokens.Spacing.s8))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = StorageUtils.formatBytes(app.totalSize),
                    fontSize = DesignTokens.Type.body,
                    fontWeight = FontWeight.Medium,
                    color = PrismaTheme.colors.textPrimary
                )
                if (app.cacheSize > 0) {
                    Text(
                        text = "Cache: ${StorageUtils.formatBytes(app.cacheSize)}",
                        fontSize = DesignTokens.Type.label,
                        color = PrismaTheme.colors.prismTeal,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(DesignTokens.Spacing.s12))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s8)) {
                if (app.apkSize > 0) MicroMetricTag("APK", StorageUtils.formatBytes(app.apkSize))
                if (app.dataSize > 0) MicroMetricTag("Data", StorageUtils.formatBytes(app.dataSize))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(DesignTokens.Spacing.s4)) {
                IconButton(onClick = onOpen, modifier = Modifier.size(DesignTokens.TouchTarget.minSize)) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open",
                        tint = PrismaTheme.colors.prismTeal
                    )
                }
                IconButton(
                    onClick = { showActions = true },
                    modifier = Modifier.size(DesignTokens.TouchTarget.minSize)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "More app actions",
                        tint = PrismaTheme.colors.textSecondary
                    )
                }
                DropdownMenu(
                    expanded = showActions,
                    onDismissRequest = { showActions = false },
                    modifier = Modifier.background(PrismaTheme.colors.surfaceCard)
                ) {
                    DropdownMenuItem(
                        text = { Text("App info", color = PrismaTheme.colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                        onClick = { showActions = false; onSettings() }
                    )
                    DropdownMenuItem(
                        text = { Text("Manage permissions", color = PrismaTheme.colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Security, contentDescription = null) },
                        onClick = { showActions = false; onManagePermissions() }
                    )
                    DropdownMenuItem(
                        text = { Text("AOT status / optimize", color = PrismaTheme.colors.textPrimary) },
                        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                        onClick = { showActions = false; onOptimize() }
                    )
                }
                IconButton(onClick = onBackup, modifier = Modifier.size(DesignTokens.TouchTarget.minSize)) {
                    Icon(
                        Icons.Default.FileDownload,
                        contentDescription = "Backup APK",
                        tint = PrismaTheme.colors.prismTeal
                    )
                }
                if (!app.isSystemApp) {
                    IconButton(onClick = onUninstall, modifier = Modifier.size(DesignTokens.TouchTarget.minSize)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Uninstall",
                            tint = PrismaTheme.colors.prismCoral
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MicroMetricTag(label: String, value: String) {
    Box(
        modifier = Modifier
            .clip(DesignTokens.Radius.chipShape)
            .background(PrismaTheme.colors.surfaceSubtle)
            .border(1.dp, PrismaTheme.colors.borderHair, DesignTokens.Radius.chipShape)
            .padding(horizontal = DesignTokens.Spacing.s8, vertical = DesignTokens.Spacing.s4)
    ) {
        Text(
            text = "$label: $value",
            fontSize = DesignTokens.Type.label,
            color = PrismaTheme.colors.textSecondary,
            fontWeight = FontWeight.Medium
        )
    }
}
