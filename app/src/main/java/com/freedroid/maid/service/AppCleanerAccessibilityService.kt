package com.freedroid.maid.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.freedroid.maid.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/**
 * SD Maid 2 / SE Style Accessibility AppCleaner Engine.
 *
 * Automates clearing application caches across system screens on the user's behalf.
 *
 * CRITICAL SAFETY INVARIANT:
 * This service MUST ONLY clear temporary caches. It is STRICTLY FORBIDDEN from ever
 * clicking "Clear data", "Clear storage", "Delete app data", or confirming any data
 * deletion dialog. Multi-layered positive and negative filters guarantee user data,
 * accounts, and application databases are never touched.
 */
class AppCleanerAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var lastClickedStoragePkg: String? = null
    private var lastClearedCachePkg: String? = null
    private var isProcessingStep = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isServiceRunning.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        _isServiceRunning.value = false
        stopAutomation()
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!_isAutomationActive.value || event == null) return

        val currentPkg = _queue.firstOrNull() ?: run {
            finishAutomation()
            return
        }

        val rootNode = rootInActiveWindow ?: return
        if (isProcessingStep) return

        try {
            // STEP 0: Safety Guard — Immediately abort and dismiss any data deletion dialog
            if (dismissDangerousDataDeletionDialog(rootNode)) {
                return
            }

            // STEP 1: On Storage screen, looking for verified SAFE "Clear Cache" button
            val clearCacheNode = findSafeClearCacheButton(rootNode)
            if (clearCacheNode != null && clearCacheNode.isEnabled && lastClearedCachePkg != currentPkg) {
                isProcessingStep = true
                lastClearedCachePkg = currentPkg
                clearCacheNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)

                handler.postDelayed({
                    rootInActiveWindow?.let { activeRoot ->
                        // Extra safety check: if a data deletion prompt somehow popped up, cancel it!
                        if (!dismissDangerousDataDeletionDialog(activeRoot)) {
                            // Check for OEM-specific "Clear cache? OK" confirmation (e.g. Xiaomi / HyperOS)
                            val safeConfirmNode = findSafeCacheConfirmButton(activeRoot)
                            safeConfirmNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        }
                    }

                    // Move to next app in queue
                    _cleanedCount.value += 1
                    _queue.removeFirstOrNull()
                    isProcessingStep = false
                    proceedNextApp()
                }, 350)
                return
            }

            // STEP 2: On App Info screen, looking for "Storage" row/entry
            if (lastClickedStoragePkg != currentPkg) {
                val storageNode = findStorageEntry(rootNode)
                if (storageNode != null && storageNode.isEnabled) {
                    isProcessingStep = true
                    lastClickedStoragePkg = currentPkg
                    storageNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    handler.postDelayed({ isProcessingStep = false }, 350)
                    return
                }
            }
        } catch (_: Exception) {
            isProcessingStep = false
        }
    }

    /**
     * Checks if a node or its text represents a destructive data/storage operation.
     * ANY node that matches this is strictly forbidden from being clicked.
     */
    private fun isDestructiveDataOrStorage(node: AccessibilityNodeInfo): Boolean {
        val text = (node.text?.toString() ?: "").lowercase(Locale.ROOT)
        val desc = (node.contentDescription?.toString() ?: "").lowercase(Locale.ROOT)
        val resId = (node.viewIdResourceName ?: "").lowercase(Locale.ROOT)

        val destructivePhrases = listOf(
            "clear storage", "clear data", "clear all data", "delete data", "delete app data",
            "manage space", "manage storage",
            "speicherinhalt löschen", "speicher löschen", "daten löschen", "alle daten löschen",
            "effacer le stockage", "effacer les données", "supprimer les données",
            "borrar almacenamiento", "borrar datos", "eliminar datos",
            "limpar armazenamento", "limpar dados", "apagar dados",
            "cancella spazio", "cancella dati", "elimina dati",
            "wissen van opslag", "gegevens wissen",
            "очистить хранилище", "стереть данные", "удалить данные", "очистить все"
        )

        if (destructivePhrases.any { text.contains(it) || desc.contains(it) || resId.contains(it) }) {
            return true
        }

        // Catch nodes containing "storage" or "data" but NOT containing "cache"
        val mentionsStorageOrData = text.contains("storage") || text.contains("data") || text.contains("daten") ||
                desc.contains("storage") || desc.contains("data") || desc.contains("daten") ||
                resId.contains("storage") || resId.contains("data")

        val mentionsCache = text.contains("cache") || desc.contains("cache") || resId.contains("cache") ||
                text.contains("кэш") || desc.contains("кэш")

        return mentionsStorageOrData && !mentionsCache
    }

    /**
     * Locates a verified, non-destructive "Clear Cache" button.
     */
    private fun findSafeClearCacheButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val cachePhrases = listOf(
            "clear cache", "cache leeren", "effacer le cache", "limpiar caché",
            "limpar cache", "svuota cache", "wissen", "ochistity", "очистить кэш"
        )

        // 1. Search by exact or partial localized cache phrases
        for (phrase in cachePhrases) {
            val nodes = root.findAccessibilityNodeInfosByText(phrase)
            for (node in nodes) {
                if (isDestructiveDataOrStorage(node)) continue
                node.parent?.let { if (isDestructiveDataOrStorage(it)) return@let }

                val text = (node.text?.toString() ?: "").lowercase(Locale.ROOT)
                val desc = (node.contentDescription?.toString() ?: "").lowercase(Locale.ROOT)
                val resId = (node.viewIdResourceName ?: "").lowercase(Locale.ROOT)

                // Must explicitly mention cache
                val hasCache = text.contains("cache") || desc.contains("cache") || resId.contains("cache") ||
                        text.contains("кэш") || desc.contains("кэш")
                if (!hasCache) continue

                if (node.isClickable) return node
                node.parent?.let { if (it.isClickable) return it }
            }
        }

        // 2. Search by explicit view ID containing "clear_cache" (NEVER match generic button IDs)
        return findNodeByViewIdPredicate(root) { id ->
            val lowerId = id.lowercase(Locale.ROOT)
            lowerId.contains("clear_cache") || lowerId.contains("btn_clear_cache") || lowerId.contains("button_clear_cache")
        }?.let { node ->
            if (!isDestructiveDataOrStorage(node)) node else null
        }
    }

    /**
     * Locates the "Storage & cache" or "Storage" entry row on the App Info screen.
     */
    private fun findStorageEntry(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val keywords = listOf(
            "storage & cache", "storage", "speicher", "stockage", "almacenamiento",
            "armazenamento", "spazio", "память", "хранилище"
        )
        for (kw in keywords) {
            val nodes = root.findAccessibilityNodeInfosByText(kw)
            for (node in nodes) {
                // Ignore any destructive button on app info
                if (isDestructiveDataOrStorage(node)) continue

                if (node.isClickable) return node
                node.parent?.let { if (it.isClickable && !isDestructiveDataOrStorage(it)) return it }
                node.parent?.parent?.let { if (it.isClickable && !isDestructiveDataOrStorage(it)) return it }
            }
        }
        return findNodeByViewIdPredicate(root) { id ->
            val lowerId = id.lowercase(Locale.ROOT)
            lowerId.contains("storage") && !lowerId.contains("clear") && !lowerId.contains("delete")
        }
    }

    /**
     * Emergency Interceptor: If ANY dialog pops up asking to delete application data,
     * immediately dismiss or cancel it to guarantee user data is never lost.
     */
    private fun dismissDangerousDataDeletionDialog(root: AccessibilityNodeInfo): Boolean {
        val dangerKeywords = listOf(
            "delete app data", "all this app's data", "will be deleted permanently",
            "app data", "permanently", "clear all data", "accounts, files, settings",
            "daten löschen", "supprimer les données", "borrar datos", "apagar dados",
            "все данные этого приложения"
        )

        var hasDangerPrompt = false
        for (danger in dangerKeywords) {
            val matches = root.findAccessibilityNodeInfosByText(danger)
            if (matches.isNotEmpty()) {
                hasDangerPrompt = true
                break
            }
        }

        if (hasDangerPrompt) {
            // Find and tap Cancel immediately
            val cancelKeywords = listOf("cancel", "abbrechen", "annuler", "cancelar", "annulla", "отмена")
            for (cancel in cancelKeywords) {
                val cancelNodes = root.findAccessibilityNodeInfosByText(cancel)
                for (node in cancelNodes) {
                    if (node.isClickable) {
                        node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        return true
                    }
                    node.parent?.let {
                        if (it.isClickable) {
                            it.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                            return true
                        }
                    }
                }
            }
            // Fallback: press Back key to dismiss dialog safely
            performGlobalAction(GLOBAL_ACTION_BACK)
            return true
        }

        return false
    }

    /**
     * Only on OEMs where a confirmation specifically asks "Clear cache? OK/Cancel"
     * (and NOT "Clear all data?").
     */
    private fun findSafeCacheConfirmButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val cacheNodes = root.findAccessibilityNodeInfosByText("cache")
        val rusNodes = root.findAccessibilityNodeInfosByText("кэш")
        if (cacheNodes.isEmpty() && rusNodes.isEmpty()) return null

        // Make sure no destructive phrase exists anywhere in the dialog
        if (dismissDangerousDataDeletionDialog(root)) return null

        val okKeywords = listOf("ok", "clear", "bestätigen", "oui", "sí")
        for (kw in okKeywords) {
            val nodes = root.findAccessibilityNodeInfosByText(kw)
            for (node in nodes) {
                if (node.isClickable && !isDestructiveDataOrStorage(node)) {
                    return node
                }
            }
        }
        return null
    }

    private fun findNodeByViewIdPredicate(
        node: AccessibilityNodeInfo,
        predicate: (String) -> Boolean
    ): AccessibilityNodeInfo? {
        val resId = node.viewIdResourceName
        if (resId != null && predicate(resId) && node.isClickable) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByViewIdPredicate(child, predicate)
            if (found != null) return found
        }
        return null
    }

    private fun proceedNextApp() {
        val nextPkg = _queue.firstOrNull()
        if (nextPkg != null) {
            _currentCleaningPackage.value = nextPkg
            launchAppStorageSettings(this, nextPkg)
        } else {
            finishAutomation()
        }
    }

    private fun finishAutomation() {
        _isAutomationActive.value = false
        _currentCleaningPackage.value = null
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        stopAutomation()
    }

    companion object {
        private val _isServiceRunning = MutableStateFlow(false)
        val isServiceRunning = _isServiceRunning.asStateFlow()

        private val _isAutomationActive = MutableStateFlow(false)
        val isAutomationActive = _isAutomationActive.asStateFlow()

        private val _currentCleaningPackage = MutableStateFlow<String?>(null)
        val currentCleaningPackage = _currentCleaningPackage.asStateFlow()

        private val _cleanedCount = MutableStateFlow(0)
        val cleanedCount = _cleanedCount.asStateFlow()

        private val _totalQueueCount = MutableStateFlow(0)
        val totalQueueCount = _totalQueueCount.asStateFlow()

        private val _queue = ArrayDeque<String>()

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val expectedComponentName = ComponentName(context, AppCleanerAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val colonSplitter = enabledServices.split(":")
            for (serviceName in colonSplitter) {
                val enabledComponent = ComponentName.unflattenFromString(serviceName)
                if (enabledComponent != null && enabledComponent == expectedComponentName) {
                    return true
                }
            }
            return false
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        fun startCleaningQueue(context: Context, packageNames: List<String>) {
            if (packageNames.isEmpty()) return
            _queue.clear()
            _queue.addAll(packageNames)
            _cleanedCount.value = 0
            _totalQueueCount.value = packageNames.size
            _isAutomationActive.value = true

            val first = _queue.first()
            _currentCleaningPackage.value = first
            launchAppStorageSettings(context, first)
        }

        fun stopAutomation() {
            _queue.clear()
            _isAutomationActive.value = false
            _currentCleaningPackage.value = null
        }

        fun launchAppStorageSettings(context: Context, packageName: String) {
            try {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
                }
                context.startActivity(intent)
            } catch (_: Exception) {}
        }
    }
}
