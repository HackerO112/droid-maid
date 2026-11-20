package com.freedroid.maid.feature.apps

import android.app.Application
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.core.model.AppInfoItem
import com.freedroid.maid.core.storage.SafManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

enum class AppFilter {
    ALL,
    USER,
    SYSTEM
}

enum class AppSort {
    SIZE_DESC,
    NAME_ASC,
    INSTALL_DATE_DESC
}

data class AppManagerUiState(
    val apps: List<AppInfoItem> = emptyList(),
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val filter: AppFilter = AppFilter.USER,
    val sort: AppSort = AppSort.SIZE_DESC,
    val hasUsageStatsAccess: Boolean = false
)

class AppManagerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AppManagerUiState())
    val uiState: StateFlow<AppManagerUiState> = _uiState.asStateFlow()

    private var _rawApps: List<AppInfoItem> = emptyList()
    private var loadJob: Job? = null

    init {
        loadInstalledApps()
    }

    fun loadInstalledApps() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val context = getApplication<Application>()
            val hasUsage = SafManager.hasUsageStatsPermission(context)

            val list = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(0)
                }

                val storageStatsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasUsage) {
                    context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
                } else null

                val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager

                packages.mapNotNull { pkgInfo ->
                    try {
                        val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                        val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        val appName = pm.getApplicationLabel(appInfo).toString()
                        val icon = pm.getApplicationIcon(appInfo)

                        var apkSize = 0L
                        var dataSize = 0L
                        var cacheSize = 0L

                        if (appInfo.sourceDir != null) {
                            apkSize = File(appInfo.sourceDir).length()
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && storageStatsManager != null && storageManager != null) {
                            try {
                                val uuid = StorageManager.UUID_DEFAULT
                                val stats = storageStatsManager.queryStatsForPackage(uuid, pkgInfo.packageName, Process.myUserHandle())
                                apkSize = stats.appBytes
                                dataSize = stats.dataBytes
                                cacheSize = stats.cacheBytes
                            } catch (_: Exception) {}
                        }

                        val total = apkSize + dataSize + cacheSize

                        val verName = pkgInfo.versionName ?: "1.0"
                        val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            pkgInfo.longVersionCode
                        } else {
                            @Suppress("DEPRECATION")
                            pkgInfo.versionCode.toLong()
                        }

                        AppInfoItem(
                            packageName = pkgInfo.packageName,
                            appName = appName,
                            versionName = verName,
                            versionCode = verCode,
                            isSystemApp = isSystem,
                            apkSize = apkSize,
                            dataSize = dataSize,
                            cacheSize = cacheSize,
                            totalSize = total,
                            firstInstallTime = pkgInfo.firstInstallTime,
                            lastUpdateTime = pkgInfo.lastUpdateTime,
                            icon = icon,
                            sourceDir = appInfo.sourceDir
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
            }

            _rawApps = list
            _uiState.value = _uiState.value.copy(
                apps = sortAndFilterApps(list, _uiState.value.filter, _uiState.value.sort, _uiState.value.searchQuery),
                isLoading = false,
                hasUsageStatsAccess = hasUsage
            )
        }
    }

    fun setFilter(filter: AppFilter) {
        _uiState.value = _uiState.value.copy(filter = filter)
        applyFilters()
    }

    fun setSort(sort: AppSort) {
        _uiState.value = _uiState.value.copy(sort = sort)
        applyFilters()
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFilters()
    }

    private fun applyFilters() {
        val filtered = sortAndFilterApps(
            _rawApps,
            _uiState.value.filter,
            _uiState.value.sort,
            _uiState.value.searchQuery
        )
        _uiState.value = _uiState.value.copy(apps = filtered)
    }

    private fun sortAndFilterApps(
        list: List<AppInfoItem>,
        filter: AppFilter,
        sort: AppSort,
        query: String
    ): List<AppInfoItem> {
        var res = list

        res = when (filter) {
            AppFilter.ALL -> res
            AppFilter.USER -> res.filter { !it.isSystemApp }
            AppFilter.SYSTEM -> res.filter { it.isSystemApp }
        }

        if (query.isNotBlank()) {
            res = res.filter {
                it.appName.contains(query, ignoreCase = true) ||
                        it.packageName.contains(query, ignoreCase = true)
            }
        }

        return when (sort) {
            AppSort.SIZE_DESC -> res.sortedByDescending { it.totalSize }
            AppSort.NAME_ASC -> res.sortedBy { it.appName.lowercase(Locale.ROOT) }
            AppSort.INSTALL_DATE_DESC -> res.sortedByDescending { it.firstInstallTime }
        }
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = getApplication<Application>().packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(intent)
                true
            } else false
        } catch (e: Exception) {
            false
        }
    }

    fun openAppSettings(packageName: String) {
        try {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            getApplication<Application>().startActivity(intent)
        } catch (_: Exception) {}
    }

    fun getUninstallIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
