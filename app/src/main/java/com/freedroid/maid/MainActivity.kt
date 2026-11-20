package com.freedroid.maid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.freedroid.maid.core.theme.DroidMaidTheme
import com.freedroid.maid.core.theme.Slate400
import com.freedroid.maid.core.theme.Slate850
import com.freedroid.maid.core.theme.Slate950
import com.freedroid.maid.core.theme.TealAccent
import com.freedroid.maid.feature.analyzer.StorageAnalyzerScreen
import com.freedroid.maid.feature.analyzer.StorageAnalyzerViewModel
import com.freedroid.maid.feature.apps.AppManagerScreen
import com.freedroid.maid.feature.apps.AppManagerViewModel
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
    object Home : Screen("home", "Home", Icons.Default.Home)
    object Cleaner : Screen("cleaner", "Cleaner", Icons.Default.CleaningServices)
    object Storage : Screen("storage", "Storage", Icons.Default.PieChart)
    object Apps : Screen("apps", "Apps", Icons.Default.Apps)
    object Tools : Screen("tools", "Tools", Icons.Default.Security)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
    object Duplicates : Screen("duplicates", "Duplicates")
    object Media : Screen("media", "Media")
    object History : Screen("history", "History")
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

    val bottomNavItems = listOf(
        Screen.Home,
        Screen.Cleaner,
        Screen.Storage,
        Screen.Apps,
        Screen.Tools,
        Screen.Settings
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (bottomNavItems.any { it.route == currentRoute }) {
                NavigationBar(
                    containerColor = Slate850,
                    contentColor = TealAccent
                ) {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                screen.icon?.let {
                                    Icon(imageVector = it, contentDescription = screen.title)
                                }
                            },
                            label = { Text(screen.title) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Slate950,
                                selectedTextColor = TealAccent,
                                indicatorColor = TealAccent,
                                unselectedIconColor = Slate400,
                                unselectedTextColor = Slate400
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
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
                    onNavigateToHistory = { navController.navigate(Screen.History.route) }
                )
            }

            composable(Screen.Cleaner.route) {
                JunkScreen(
                    viewModel = junkViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Storage.route) {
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
                AppManagerScreen(
                    viewModel = appManagerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Media.route) {
                MediaCleanupScreen(
                    viewModel = mediaViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Tools.route) {
                AdvancedToolsScreen(
                    viewModel = toolsViewModel,
                    onNavigateBack = { navController.popBackStack() }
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
        }
    }
}
