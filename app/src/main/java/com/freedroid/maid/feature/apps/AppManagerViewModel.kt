package com.freedroid.maid.feature.apps

import android.app.Application
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.storage.StorageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.freedroid.maid.core.model.AppInfoItem
import com.freedroid.maid.core.storage.DexoptStatus
import com.freedroid.maid.core.storage.SafManager
import com.freedroid.maid.core.storage.ShizukuManager
import com.freedroid.maid.service.AppCleanerAccessibilityService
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
    SYSTEM,
    CACHE_HOGS,
    LARGE_APPS
}

enum class AppSort {
    SIZE_DESC,
    CACHE_DESC,
    NAME_ASC,
    INSTALL_DATE_DESC
}

data class AppCacheEntry(
    val packageName: String,
    val appName: String,
    val cacheSize: Long,
    val icon: android.graphics.drawable.Drawable?,
    val isSelected: Boolean = true
)

data class RuntimePermissionItem(
    val name: String,
    val label: String,
    val isGranted: Boolean
)

private data class AppLoadSnapshot(
    val hasUsageStatsAccess: Boolean,
    val isAccessibilityEnabled: Boolean,
    val isShizukuRunning: Boolean,
    val hasShizukuPermission: Boolean,
    val apps: List<AppInfoItem>
)

data class AppManagerUiState(
    val apps: List<AppInfoItem> = emptyList(),
    val cacheCandidates: List<AppCacheEntry> = emptyList(),
    val totalCacheBytes: Long = 0L,
    val isLoading: Boolean = false,
    val searchQuery: String = "",
    val filter: AppFilter = AppFilter.USER,
    val sort: AppSort = AppSort.SIZE_DESC,
    val hasUsageStatsAccess: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isShizukuRunning: Boolean = false,
    val hasShizukuPermission: Boolean = false,
    val runtimePermissionPackageName: String? = null,
    val runtimePermissions: List<RuntimePermissionItem> = emptyList(),
    val isLoadingPermissions: Boolean = false,
    val isUpdatingPermission: Boolean = false,
    val permissionMessage: String? = null,
    val dexoptPackageName: String? = null,
    val dexoptStatus: DexoptStatus? = null,
    val isCheckingDexopt: Boolean = false,
    val isCompilingDexopt: Boolean = false,
    val dexoptMessage: String? = null,
    val isAutomationRunning: Boolean = false,
    val currentAutomatingPkg: String? = null,
    val automationProgress: Pair<Int, Int> = Pair(0, 0),
    val feedbackMessage: String? = null
) {
    val selectedCacheBytes: Long
        get() = cacheCandidates.filter { it.isSelected }.sumOf { it.cacheSize }
}

class AppManagerViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AppManagerUiState())
    val uiState: StateFlow<AppManagerUiState> = _uiState.asStateFlow()

    private var _rawApps: List<AppInfoItem> = emptyList()
    private var loadJob: Job? = null

    init {
        observeAccessibilityState()
    }

    private fun observeAccessibilityState() {
        viewModelScope.launch {
            AppCleanerAccessibilityService.isAutomationActive.collect { active ->
                _uiState.value = _uiState.value.copy(isAutomationRunning = active)
                if (!active) {
                    // Reload apps once automation completes to show updated cache numbers
                    loadInstalledApps()
                }
            }
        }
        viewModelScope.launch {
            AppCleanerAccessibilityService.currentCleaningPackage.collect { pkg ->
                _uiState.value = _uiState.value.copy(currentAutomatingPkg = pkg)
            }
        }
        viewModelScope.launch {
            AppCleanerAccessibilityService.cleanedCount.collect { done ->
                val total = AppCleanerAccessibilityService.totalQueueCount.value
                _uiState.value = _uiState.value.copy(automationProgress = Pair(done, total))
            }
        }
        viewModelScope.launch {
            AppCleanerAccessibilityService.completionMessage.collect { msg ->
                if (msg != null) {
                    _uiState.value = _uiState.value.copy(feedbackMessage = msg)
                }
            }
        }
    }

    fun loadInstalledApps() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val context = getApplication<Application>()
            val snapshot = withContext(Dispatchers.IO) {
                val usageGranted = SafManager.hasUsageStatsPermission(context)
                val a11yEnabled = AppCleanerAccessibilityService.isAccessibilityServiceEnabled(context)
                val shizukuRunning = ShizukuManager.isRunning()
                val shizukuPermission = ShizukuManager.hasPermission()
                val pm = context.packageManager
                val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstalledPackages(0)
                }

                val storageStatsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && usageGranted) {
                    context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
                } else null

                val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager

                val apps = packages.mapNotNull { pkgInfo ->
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
                                val stats = storageStatsManager.queryStatsForPackage(
                                    uuid,
                                    pkgInfo.packageName,
                                    Process.myUserHandle()
                                )
                                apkSize = stats.appBytes
                                dataSize = stats.dataBytes
                                cacheSize = stats.cacheBytes
                            } catch (_: Exception) {
                            }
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
                AppLoadSnapshot(usageGranted, a11yEnabled, shizukuRunning, shizukuPermission, apps)
            }
            val list = snapshot.apps
            _rawApps = list

            val cacheEntries = list
                .filter { !it.isSystemApp && it.cacheSize > 0 }
                .sortedByDescending { it.cacheSize }
                .map {
                    AppCacheEntry(
                        packageName = it.packageName,
                        appName = it.appName,
                        cacheSize = it.cacheSize,
                        icon = it.icon,
                        isSelected = true
                    )
                }

            val totalCache = cacheEntries.sumOf { it.cacheSize }

            _uiState.value = _uiState.value.copy(
                apps = sortAndFilterApps(list, _uiState.value.filter, _uiState.value.sort, _uiState.value.searchQuery),
                cacheCandidates = cacheEntries,
                totalCacheBytes = totalCache,
                isLoading = false,
                hasUsageStatsAccess = snapshot.hasUsageStatsAccess,
                isAccessibilityEnabled = snapshot.isAccessibilityEnabled,
                isShizukuRunning = snapshot.isShizukuRunning,
                hasShizukuPermission = snapshot.hasShizukuPermission
            )
        }
    }

    fun requestShizukuPermission() {
        ShizukuManager.requestPermission()
    }

    fun loadRuntimePermissions(packageName: String) {
        if (_rawApps.none { it.packageName == packageName }) return
        _uiState.value = _uiState.value.copy(
            runtimePermissionPackageName = packageName,
            runtimePermissions = emptyList(),
            isLoadingPermissions = true,
            permissionMessage = null
        )
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { readDangerousRuntimePermissions(packageName) }
            }
            if (_uiState.value.runtimePermissionPackageName != packageName) return@launch
            _uiState.value = _uiState.value.copy(
                runtimePermissions = result.getOrDefault(emptyList()),
                isLoadingPermissions = false,
                permissionMessage = result.exceptionOrNull()?.message
            )
        }
    }

    fun clearRuntimePermissionState() {
        _uiState.value = _uiState.value.copy(
            runtimePermissionPackageName = null,
            runtimePermissions = emptyList(),
            isLoadingPermissions = false,
            isUpdatingPermission = false,
            permissionMessage = null
        )
    }

    fun setRuntimePermission(packageName: String, permissionName: String, grant: Boolean) {
        val state = _uiState.value
        if (state.isUpdatingPermission || !state.hasShizukuPermission) return
        if (state.runtimePermissionPackageName != packageName || _rawApps.none { it.packageName == packageName }) return
        _uiState.value = _uiState.value.copy(isUpdatingPermission = true, permissionMessage = null)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val requested = readDangerousRuntimePermissions(packageName)
                    check(requested.any { it.name == permissionName }) {
                        "This app did not request that dangerous runtime permission."
                    }
                    ShizukuManager.setRuntimePermission(packageName, permissionName, grant).getOrThrow()
                    readDangerousRuntimePermissions(packageName).also { updated ->
                        check(updated.firstOrNull { it.name == permissionName }?.isGranted == grant) {
                            "Android did not apply the requested permission change."
                        }
                    }
                }
            }
            if (_uiState.value.runtimePermissionPackageName != packageName) return@launch
            _uiState.value = _uiState.value.copy(
                runtimePermissions = result.getOrDefault(_uiState.value.runtimePermissions),
                isUpdatingPermission = false,
                permissionMessage = result.fold(
                    onSuccess = { "Permission change applied." },
                    onFailure = { it.message ?: "Android could not change this permission." }
                )
            )
        }
    }

    private fun readDangerousRuntimePermissions(packageName: String): List<RuntimePermissionItem> {
        val pm = getApplication<Application>().packageManager
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        }
        return packageInfo.requestedPermissions.orEmpty().distinct().mapNotNull { name ->
            val permissionInfo = try {
                @Suppress("DEPRECATION")
                pm.getPermissionInfo(name, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                return@mapNotNull null
            }

            @Suppress("DEPRECATION")
            val baseProtection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                permissionInfo.protection
            } else {
                permissionInfo.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE
            }
            if (baseProtection != PermissionInfo.PROTECTION_DANGEROUS) return@mapNotNull null
            RuntimePermissionItem(
                name = name,
                label = permissionInfo.loadLabel(pm).toString().ifBlank { name },
                isGranted = pm.checkPermission(name, packageName) == PackageManager.PERMISSION_GRANTED
            )
        }.sortedBy { it.label.lowercase(Locale.ROOT) }
    }

    fun loadDexoptStatus(packageName: String) {
        if (_rawApps.none { it.packageName == packageName }) return
        _uiState.value = _uiState.value.copy(
            dexoptPackageName = packageName,
            dexoptStatus = null,
            dexoptMessage = null,
            isCheckingDexopt = true
        )
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                when {
                    !ShizukuManager.isRunning() -> Result.failure(IllegalStateException("Start Shizuku to inspect compiler status."))
                    !ShizukuManager.hasPermission() -> Result.failure(IllegalStateException("Authorize Droid Maid in Shizuku first."))
                    else -> ShizukuManager.getDexoptStatus(packageName)
                }
            }
            if (_uiState.value.dexoptPackageName != packageName) return@launch
            val status = result.getOrNull()
            _uiState.value = _uiState.value.copy(
                isCheckingDexopt = false,
                dexoptStatus = status,
                dexoptMessage = result.exceptionOrNull()?.message
                    ?: if (status == null) "Android did not report dexopt status for this app; no compile was started." else null
            )
        }
    }

    fun compilePackageToSpeed(packageName: String) {
        val state = _uiState.value
        if (state.isCompilingDexopt || state.dexoptPackageName != packageName || state.dexoptStatus == null) return
        if (state.dexoptStatus.filter.equals("speed", ignoreCase = true)) {
            _uiState.value = state.copy(dexoptMessage = "Full-speed AOT is already reported; no work was needed.")
            return
        }
        if (_rawApps.none { it.packageName == packageName }) return

        _uiState.value = state.copy(isCompilingDexopt = true, dexoptMessage = null)
        viewModelScope.launch {
            val (compileResult, statusResult) = withContext(Dispatchers.IO) {
                val compile = ShizukuManager.compilePackageToSpeed(packageName)
                compile to if (compile.isSuccess) ShizukuManager.getDexoptStatus(packageName) else null
            }
            if (_uiState.value.dexoptPackageName != packageName) return@launch
            val status = statusResult?.getOrNull()
            val message = when {
                compileResult.isFailure -> compileResult.exceptionOrNull()?.message
                    ?: "Android rejected the compile request."

                status?.filter.equals("speed", ignoreCase = true) -> "Android now reports full-speed AOT."
                statusResult?.isFailure == true -> "Compile command completed, but Android could not verify the resulting filter."
                else -> "Compile command completed; Android reports ${status?.filter ?: "an unknown filter"}."
            }
            _uiState.value = _uiState.value.copy(
                isCompilingDexopt = false,
                dexoptStatus = if (compileResult.isSuccess) status else _uiState.value.dexoptStatus,
                dexoptMessage = message
            )
        }
    }

    fun clearDexoptState() {
        _uiState.value = _uiState.value.copy(
            dexoptPackageName = null,
            dexoptStatus = null,
            isCheckingDexopt = false,
            isCompilingDexopt = false,
            dexoptMessage = null
        )
    }

    fun toggleCacheItem(packageName: String) {
        val updated = _uiState.value.cacheCandidates.map {
            if (it.packageName == packageName) it.copy(isSelected = !it.isSelected) else it
        }
        _uiState.value = _uiState.value.copy(cacheCandidates = updated)
    }

    fun selectAllCacheItems(select: Boolean) {
        val updated = _uiState.value.cacheCandidates.map { it.copy(isSelected = select) }
        _uiState.value = _uiState.value.copy(cacheCandidates = updated)
    }

    fun startAutomatedCacheCleaning() {
        val toClean = _uiState.value.cacheCandidates.filter { it.isSelected }.map { it.packageName }
        if (toClean.isEmpty()) {
            _uiState.value = _uiState.value.copy(feedbackMessage = "Select at least one app to clear cache.")
            return
        }
        if (!_uiState.value.isAccessibilityEnabled) {
            _uiState.value =
                _uiState.value.copy(feedbackMessage = "Accessibility service required. Tap 'Enable' to grant permission.")
            return
        }
        AppCleanerAccessibilityService.startCleaningQueue(getApplication(), toClean)
    }

    fun stopAutomatedCacheCleaning() {
        AppCleanerAccessibilityService.stopAutomation()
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
            AppFilter.CACHE_HOGS -> res.filter { it.cacheSize > 50 * 1024 * 1024L }
            AppFilter.LARGE_APPS -> res.filter { it.totalSize > 500 * 1024 * 1024L }
        }

        if (query.isNotBlank()) {
            res = res.filter {
                it.appName.contains(query, ignoreCase = true) ||
                        it.packageName.contains(query, ignoreCase = true)
            }
        }

        return when (sort) {
            AppSort.SIZE_DESC -> res.sortedByDescending { it.totalSize }
            AppSort.CACHE_DESC -> res.sortedByDescending { it.cacheSize }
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
        } catch (_: Exception) {
        }
    }

    fun getUninstallIntent(packageName: String): Intent {
        return Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun backupApk(packageName: String) {
        viewModelScope.launch {
            val res: Result<String> = withContext(Dispatchers.IO) {
                try {
                    val pm = getApplication<Application>().packageManager
                    val appInfo = pm.getApplicationInfo(packageName, 0)
                    val baseApk = File(appInfo.sourceDir)
                    if (!baseApk.exists() || !baseApk.canRead()) {
                        return@withContext Result.failure<String>(Exception("Cannot read source APK"))
                    }

                    val appLabel = pm.getApplicationLabel(appInfo).toString().replace("[^a-zA-Z0-9.-]".toRegex(), "_")
                    val pInfo = pm.getPackageInfo(packageName, 0)
                    val versionName = pInfo.versionName ?: "1.0"

                    val backupDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                        "DroidMaid/Backups"
                    )
                    if (!backupDir.exists()) backupDir.mkdirs()

                    val targetFile = File(backupDir, "${appLabel}_v${versionName}_${packageName}.apk")
                    baseApk.copyTo(targetFile, overwrite = true)
                    Result.success(targetFile.name)
                } catch (e: Exception) {
                    Result.failure<String>(e)
                }
            }

            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    feedbackMessage = "APK saved to Downloads/DroidMaid/Backups"
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    feedbackMessage = "Backup failed: package files inaccessible."
                )
            }
        }
    }

    fun dismissFeedbackMessage() {
        _uiState.value = _uiState.value.copy(feedbackMessage = null)
        AppCleanerAccessibilityService.clearCompletionMessage()
    }
}
