package com.freedroid.maid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.core.theme.DroidMaidTheme
import com.freedroid.maid.core.theme.PrismaTheme
import com.freedroid.maid.core.theme.windowBreakpoint
import com.freedroid.maid.feature.analyzer.StorageAnalyzerScreen
import com.freedroid.maid.feature.analyzer.StorageAnalyzerViewModel
import com.freedroid.maid.feature.apps.AppManagerScreen
import com.freedroid.maid.feature.apps.AppManagerViewModel
import com.freedroid.maid.feature.cleaning.CleaningProgressScreen
import com.freedroid.maid.feature.cleaning.DeepCleanScreen
import com.freedroid.maid.feature.duplicate.DuplicateScreen
import com.freedroid.maid.feature.duplicate.DuplicateViewModel
import com.freedroid.maid.feature.history.HistoryScreen
import com.freedroid.maid.feature.history.HistoryViewModel
import com.freedroid.maid.feature.home.HomeScreen
import com.freedroid.maid.feature.home.HomeViewModel
import com.freedroid.maid.feature.junk.JunkScreen
import com.freedroid.maid.feature.junk.JunkViewModel
import com.freedroid.maid.feature.media.MediaCleanupScreen
import com.freedroid.maid.feature.media.MediaCleanupViewModel
import com.freedroid.maid.feature.settings.AppThemeMode
import com.freedroid.maid.feature.settings.SettingsScreen
import com.freedroid.maid.feature.settings.SettingsViewModel
import com.freedroid.maid.feature.tools.AdvancedToolsScreen
import com.freedroid.maid.feature.tools.AdvancedToolsViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector? = null) {
    object Home : Screen("home", "Clean", Icons.Default.Home)
    object Cleaner : Screen("cleaner", "Junk", Icons.Default.Delete)
    object Storage : Screen("storage", "Explore", Icons.Default.Folder)
    object Tools : Screen("tools", "Tools", Icons.Default.Build)
    object Settings : Screen("settings", "More", Icons.Default.MoreHoriz)
    object Apps : Screen("apps", "Apps")
    object Duplicates : Screen("duplicates", "Duplicates")
    object Media : Screen("media", "Media")
    object History : Screen("history", "History")
    object Cleaning : Screen("cleaning", "Cleaning")
    object DeepClean : Screen("deep_clean", "Deep Clean")
    object Privacy : Screen("privacy", "Privacy")
}

class MainActivity : ComponentActivity() {

    private val homeViewModel: HomeViewModel by viewModels()
    private val junkViewModel: JunkViewModel by viewModels()
    private val analyzerViewModel: StorageAnalyzerViewModel by viewModels()
    private val duplicateViewModel: DuplicateViewModel by viewModels()
    private val appManagerViewModel: AppManagerViewModel by viewModels()
    private val mediaViewModel: MediaCleanupViewModel by viewModels()
    private val historyViewModel: HistoryViewModel by viewModels()
    private val toolsViewModel: AdvancedToolsViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsUiState by settingsViewModel.uiState.collectAsState()
            val isDark = when (settingsUiState.themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            DroidMaidTheme(darkTheme = isDark) {
                MainAppScaffold(
                    homeViewModel = homeViewModel,
                    junkViewModel = junkViewModel,
                    analyzerViewModel = analyzerViewModel,
                    duplicateViewModel = duplicateViewModel,
                    appManagerViewModel = appManagerViewModel,
                    mediaViewModel = mediaViewModel,
                    historyViewModel = historyViewModel,
                    toolsViewModel = toolsViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        homeViewModel.refreshStats()
        toolsViewModel.refreshStatus()
    }
}

@Composable
fun MainAppScaffold(
    homeViewModel: HomeViewModel,
    junkViewModel: JunkViewModel,
    analyzerViewModel: StorageAnalyzerViewModel,
    duplicateViewModel: DuplicateViewModel,
    appManagerViewModel: AppManagerViewModel,
    mediaViewModel: MediaCleanupViewModel,
    historyViewModel: HistoryViewModel,
    toolsViewModel: AdvancedToolsViewModel,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val c = PrismaTheme.colors
    val haptic = LocalHapticFeedback.current

    // Live sync real scanned / post-clean junk bytes straight into Home (0 ms lag, zero fake estimates)
    val junkUiState by junkViewModel.uiState.collectAsState()
    LaunchedEffect(junkUiState.hasScanned, junkUiState.items, junkUiState.isCleaning) {
        if (junkUiState.hasScanned && !junkUiState.isCleaning) {
            homeViewModel.updateMeasuredJunk(
                bytes = junkUiState.totalFoundBytes,
                count = junkUiState.items.size
            )
        }
    }

    val primaryNavItems = listOf(
        Screen.Home,
        Screen.Cleaner,
        Screen.Storage,
        Screen.Tools,
        Screen.Settings
    )
    val primaryRoutes = primaryNavItems.map { it.route }.toSet()

    val navigateTab: (Screen) -> Unit = { screen ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navController.navigate(screen.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bgApp)
    ) {
        val showNavChrome = primaryNavItems.any { it.route == currentRoute }
        val breakpoint = windowBreakpoint()
        val isExpanded = breakpoint == DesignTokens.Breakpoint.WindowSize.EXPANDED
        val dockHorizontalPad = if (breakpoint == DesignTokens.Breakpoint.WindowSize.COMPACT) {
            DesignTokens.Spacing.s8
        } else {
            DesignTokens.Spacing.s12
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = c.bgApp,
            bottomBar = {
                if (showNavChrome && !isExpanded) {
                    // Spatial Floating Machined Dock (strict 12.dp radius, single hairline rim)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(c.bgApp)
                            .padding(
                                start = dockHorizontalPad,
                                end = dockHorizontalPad,
                                bottom = DesignTokens.Spacing.s8
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        NavigationBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                                .clip(DesignTokens.Radius.cardShape)
                                .background(c.navBg)
                                .border(1.dp, c.borderMid, DesignTokens.Radius.cardShape),
                            containerColor = c.navBg,
                            contentColor = c.textPrimary,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            primaryNavItems.forEach { screen ->
                                val isSelected = currentRoute == screen.route
                                val iconScale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.08f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "dock_icon_${screen.route}"
                                )
                                NavigationBarItem(
                                    selected = isSelected,
                                    alwaysShowLabel = true,
                                    onClick = { navigateTab(screen) },
                                    icon = {
                                        screen.icon?.let {
                                            Icon(
                                                imageVector = it,
                                                contentDescription = screen.title,
                                                modifier = Modifier.scale(iconScale)
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = screen.title,
                                            maxLines = 1,
                                            softWrap = false,
                                            fontSize = DesignTokens.Type.label,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = c.textPrimary,
                                        selectedTextColor = c.textPrimary,
                                        indicatorColor = c.surfaceSubtle,
                                        unselectedIconColor = c.textMuted,
                                        unselectedTextColor = c.textMuted
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showNavChrome && isExpanded) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(88.dp),
                        containerColor = c.navBg,
                        contentColor = c.textPrimary
                    ) {
                        primaryNavItems.forEach { screen ->
                            NavigationRailItem(
                                selected = currentRoute == screen.route,
                                alwaysShowLabel = true,
                                onClick = { navigateTab(screen) },
                                icon = {
                                    screen.icon?.let {
                                        Icon(imageVector = it, contentDescription = screen.title)
                                    }
                                },
                                label = {
                                    Text(
                                        text = screen.title,
                                        maxLines = 1,
                                        softWrap = false,
                                        fontSize = DesignTokens.Type.label,
                                        fontWeight = FontWeight.Medium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = c.textPrimary,
                                    selectedTextColor = c.textPrimary,
                                    indicatorColor = c.surfaceSubtle,
                                    unselectedIconColor = c.textMuted,
                                    unselectedTextColor = c.textMuted
                                )
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = c.borderHair)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(c.bgApp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .widthIn(max = 840.dp)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = Screen.Home.route,
                            modifier = Modifier.fillMaxSize(),
                            enterTransition = {
                                val target = targetState.destination.route
                                if (target in primaryRoutes && initialState.destination.route in primaryRoutes) {
                                    fadeIn(tween(180, easing = FastOutSlowInEasing))
                                } else {
                                    slideInHorizontally(
                                        initialOffsetX = { (it * 0.14f).toInt() },
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ) + fadeIn(tween(180))
                                }
                            },
                            exitTransition = {
                                val target = targetState.destination.route
                                if (target in primaryRoutes && initialState.destination.route in primaryRoutes) {
                                    fadeOut(tween(140, easing = FastOutSlowInEasing))
                                } else {
                                    slideOutHorizontally(
                                        targetOffsetX = { -(it * 0.08f).toInt() },
                                        animationSpec = tween(220, easing = FastOutSlowInEasing)
                                    ) + fadeOut(tween(140))
                                }
                            },
                            popEnterTransition = {
                                slideInHorizontally(
                                    initialOffsetX = { -(it * 0.08f).toInt() },
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                ) + fadeIn(tween(180))
                            },
                            popExitTransition = {
                                slideOutHorizontally(
                                    targetOffsetX = { (it * 0.14f).toInt() },
                                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                                ) + fadeOut(tween(140))
                            }
                        ) {
                            composable(Screen.Home.route) {
                                HomeScreen(
                                    viewModel = homeViewModel,
                                    onNavigateToCleaner = { navController.navigate(Screen.Cleaner.route) },
                                    onNavigateToAnalyzer = { navController.navigate(Screen.Storage.route) },
                                    onNavigateToDuplicates = { navController.navigate(Screen.Duplicates.route) },
                                    onNavigateToApps = { navController.navigate(Screen.Apps.route) },
                                    onNavigateToMedia = { navController.navigate(Screen.Media.route) },
                                    onNavigateToTools = { navController.navigate(Screen.Tools.route) },
                                    onNavigateToHistory = { navController.navigate(Screen.History.route) },
                                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                                    onNavigateToCleaningProgress = { navController.navigate(Screen.Cleaning.route) },
                                    onNavigateToDeepClean = { navController.navigate(Screen.DeepClean.route) },
                                    onNavigateToPrivacy = { navController.navigate(Screen.Privacy.route) }
                                )
                            }

                            composable(Screen.Cleaning.route) {
                                CleaningProgressScreen(
                                    junkViewModel = junkViewModel,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                                    onNavigateToDeepClean = { navController.navigate(Screen.DeepClean.route) },
                                    onNavigateToJunkDetails = { navController.navigate(Screen.Cleaner.route) }
                                )
                            }

                            composable(Screen.DeepClean.route) {
                                LaunchedEffect(Unit) { appManagerViewModel.loadInstalledApps() }
                                DeepCleanScreen(
                                    homeViewModel = homeViewModel,
                                    junkViewModel = junkViewModel,
                                    appManagerViewModel = appManagerViewModel,
                                    duplicateViewModel = duplicateViewModel,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToApps = { navController.navigate(Screen.Apps.route) },
                                    onNavigateToAnalyzer = { navController.navigate(Screen.Storage.route) },
                                    onNavigateToDuplicates = { navController.navigate(Screen.Duplicates.route) },
                                    onNavigateToCleaner = { navController.navigate(Screen.Cleaner.route) }
                                )
                            }

                            composable(Screen.Cleaner.route) {
                                JunkScreen(
                                    viewModel = junkViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Storage.route) {
                                LaunchedEffect(Unit) { analyzerViewModel.refreshCurrentDirectory() }
                                StorageAnalyzerScreen(
                                    viewModel = analyzerViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Duplicates.route) {
                                DuplicateScreen(
                                    viewModel = duplicateViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Apps.route) {
                                LaunchedEffect(Unit) { appManagerViewModel.loadInstalledApps() }
                                AppManagerScreen(
                                    viewModel = appManagerViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Media.route) {
                                LaunchedEffect(Unit) { mediaViewModel.loadMedia() }
                                MediaCleanupScreen(
                                    viewModel = mediaViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Tools.route) {
                                AdvancedToolsScreen(
                                    viewModel = toolsViewModel,
                                    onNavigateBack = { navController.popBackStack() },
                                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                                    onNavigateToHistory = { navController.navigate(Screen.History.route) }
                                )
                            }

                            composable(Screen.History.route) {
                                HistoryScreen(
                                    viewModel = historyViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Settings.route) {
                                SettingsScreen(
                                    viewModel = settingsViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(Screen.Privacy.route) {
                                com.freedroid.maid.feature.privacy.PrivacySecurityScreen(
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
