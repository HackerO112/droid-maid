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
            // Case 1: On Storage screen, looking for "Clear Cache" button
            val clearCacheNode = findClearCacheButton(rootNode)
            if (clearCacheNode != null && clearCacheNode.isEnabled && lastClearedCachePkg != currentPkg) {
                isProcessingStep = true
                lastClearedCachePkg = currentPkg
                clearCacheNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)

                handler.postDelayed({
                    // Check if confirmation dialog appeared
                    rootInActiveWindow?.let { activeRoot ->
                        val confirmNode = findDialogConfirmButton(activeRoot)
                        confirmNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    }

                    // Move to next app in queue
                    _cleanedCount.value += 1
                    _queue.removeFirstOrNull()
                    isProcessingStep = false
                    proceedNextApp()
                }, 400)
                return
            }

            // Case 2: On App Info screen, looking for "Storage" row/entry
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

    private fun findClearCacheButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val keywords = listOf(
            "clear cache", "cache leeren", "effacer le cache", "limpiar caché",
            "limpar cache", "svuota cache", "wissen", "ochistity", "очистить кэш"
        )

        // 1. Search by exact or partial text
        for (kw in keywords) {
            val nodes = root.findAccessibilityNodeInfosByText(kw)
            for (node in nodes) {
                if (node.isClickable) return node
                node.parent?.let { if (it.isClickable) return it }
            }
        }

        // 2. Search by view ID contains "clear_cache" or "button1"
        return findNodeByViewIdPredicate(root) { id ->
            id.contains("clear_cache", ignoreCase = true) ||
                    id.contains("button3", ignoreCase = true)
        }
    }

    private fun findStorageEntry(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val keywords = listOf(
            "storage & cache", "storage", "speicher", "stockage", "almacenamiento",
            "armazenamento", "spazio", "память", "хранилище"
        )
        for (kw in keywords) {
            val nodes = root.findAccessibilityNodeInfosByText(kw)
            for (node in nodes) {
                if (node.isClickable) return node
                node.parent?.let { if (it.isClickable) return it }
                node.parent?.parent?.let { if (it.isClickable) return it }
            }
        }
        return findNodeByViewIdPredicate(root) { id ->
            id.contains("storage", ignoreCase = true)
        }
    }

    private fun findDialogConfirmButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val confirmKeywords = listOf("ok", "clear", "yes", "confirm", "löschen", "oui", "sí")
        for (kw in confirmKeywords) {
            val nodes = root.findAccessibilityNodeInfosByText(kw)
            for (node in nodes) {
                if (node.isClickable) return node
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
