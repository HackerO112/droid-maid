package com.freedroid.maid.core.storage

import android.content.Context
import android.os.Environment
import com.freedroid.maid.core.database.CustomRuleEntity
import com.freedroid.maid.core.database.ExclusionEntity
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.model.JunkItem
import com.freedroid.maid.core.model.ScanPhase
import com.freedroid.maid.core.model.ScanProgress
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.File
import java.util.UUID

class FileSystemScanner(private val context: Context) {

    fun scanJunkFiles(
        exclusions: List<ExclusionEntity> = emptyList(),
        customRules: List<CustomRuleEntity> = emptyList()
    ): Flow<Pair<ScanProgress, List<JunkItem>>> = flow {
        val junkList = mutableListOf<JunkItem>()
        var scannedFilesCount = 0L
        var totalBytesFound = 0L

        fun isExcluded(file: File): Boolean {
            val path = file.absolutePath
            for (exc in exclusions) {
                if (exc.isRegex) {
                    try {
                        if (Regex(exc.pathOrPattern).containsMatchIn(path)) return true
                    } catch (_: Exception) {}
                } else {
                    if (path.startsWith(exc.pathOrPattern, ignoreCase = true) ||
                        file.name.equals(exc.pathOrPattern, ignoreCase = true)
                    ) return true
                }
            }
            return false
        }

        // Helper to report progress
        suspend fun report(phase: ScanPhase, currentPath: String) {
            currentCoroutineContext().ensureActive()
            emit(
                Pair(
                    ScanProgress(
                        phase = phase,
                        currentPath = currentPath,
                        filesScannedCount = scannedFilesCount,
                        itemsFoundCount = junkList.size,
                        bytesFound = totalBytesFound,
                        isScanning = true
                    ),
                    junkList.toList()
                )
            )
        }

        report(ScanPhase.PREPARING, "Starting scan...")

        // Phase 1: Internal & External App Caches
        report(ScanPhase.CACHE, "Inspecting application caches...")
        val cacheDirs = mutableListOf<File>()
        context.cacheDir?.let { cacheDirs.add(it) }
        context.externalCacheDirs?.forEach { it?.let { d -> cacheDirs.add(d) } }

        for (cacheDir in cacheDirs) {
            currentCoroutineContext().ensureActive()
            if (!cacheDir.exists() || isExcluded(cacheDir)) continue
            val files = cacheDir.walkTopDown().maxDepth(5).filter { it.isFile }
            for (f in files) {
                currentCoroutineContext().ensureActive()
                scannedFilesCount++
                if (isExcluded(f)) continue
                val len = f.length()
                if (len > 0) {
                    val item = JunkItem(
                        id = UUID.randomUUID().toString(),
                        name = f.name,
                        path = f.absolutePath,
                        size = len,
                        lastModified = f.lastModified(),
                        category = JunkCategory.CACHE_FILES,
                        isDirectory = false,
                        mimeType = StorageUtils.getMimeType(f)
                    )
                    junkList.add(item)
                    totalBytesFound += len
                    if (scannedFilesCount % 20 == 0L) {
                        report(ScanPhase.CACHE, f.name)
                    }
                }
            }
        }

        // Phase 2: User Storage Traversal (Downloads, Pictures, Documents, Temp)
        val extStorage = Environment.getExternalStorageDirectory()
        if (extStorage != null && extStorage.exists() && extStorage.canRead()) {
            val rootDirs = extStorage.listFiles() ?: emptyArray()

            for (dir in rootDirs) {
                currentCoroutineContext().ensureActive()
                if (isExcluded(dir)) continue

                // Check for thumbnail caches and monolithic thumbdata
                if (dir.name.equals(".thumbnails", ignoreCase = true) ||
                    dir.name.equals("LOST.DIR", ignoreCase = true) ||
                    dir.name.equals(".cache", ignoreCase = true)
                ) {
                    report(ScanPhase.THUMBNAILS, dir.path)
                    val (folderSize, _) = StorageUtils.calculateFolderSize(dir)
                    if (folderSize > 0) {
                        junkList.add(
                            JunkItem(
                                id = UUID.randomUUID().toString(),
                                name = dir.name,
                                path = dir.absolutePath,
                                size = folderSize,
                                lastModified = dir.lastModified(),
                                category = JunkCategory.THUMBNAIL_CACHE,
                                isDirectory = true
                            )
                        )
                        totalBytesFound += folderSize
                    }
                    continue
                }

                // Explicit deep check for DCIM/.thumbnails monolithic thumbdata files
                if (dir.name.equals("DCIM", ignoreCase = true) || dir.name.equals("Pictures", ignoreCase = true)) {
                    val innerThumbs = File(dir, ".thumbnails")
                    if (innerThumbs.exists() && innerThumbs.isDirectory && !isExcluded(innerThumbs)) {
                        innerThumbs.listFiles()?.forEach { thumbFile ->
                            if (thumbFile.isFile && (thumbFile.name.startsWith(".thumbdata") || thumbFile.name.endsWith(".thumb"))) {
                                val tLen = thumbFile.length()
                                if (tLen > 0) {
                                    junkList.add(
                                        JunkItem(
                                            id = UUID.randomUUID().toString(),
                                            name = thumbFile.name,
                                            path = thumbFile.absolutePath,
                                            size = tLen,
                                            lastModified = thumbFile.lastModified(),
                                            category = JunkCategory.THUMBNAIL_CACHE,
                                            isDirectory = false
                                        )
                                    )
                                    totalBytesFound += tLen
                                }
                            }
                        }
                    }
                }

                // Check common user folders
                val targetFolders = listOf("Download", "Downloads", "Documents", "Temp", "tmp")
                if (targetFolders.any { it.equals(dir.name, ignoreCase = true) }) {
                    report(ScanPhase.LOGS_TEMPS, dir.name)
                    dir.walkTopDown().maxDepth(4).forEach { f ->
                        currentCoroutineContext().ensureActive()
                        scannedFilesCount++

                        if (!isExcluded(f)) {
                            if (f.isDirectory) {
                                // Phase: Empty directories or dangling .nomedia directories
                                val children = f.listFiles()
                                val isEmptyDir = children != null && (
                                    children.isEmpty() || (children.size == 1 && children[0].name.equals(".nomedia", ignoreCase = true))
                                )
                                if (isEmptyDir && f != dir) {
                                    junkList.add(
                                        JunkItem(
                                            id = UUID.randomUUID().toString(),
                                            name = f.name,
                                            path = f.absolutePath,
                                            size = 0L,
                                            lastModified = f.lastModified(),
                                            category = JunkCategory.EMPTY_DIRECTORIES,
                                            isDirectory = true
                                        )
                                    )
                                }
                            } else {
                                val name = f.name.lowercase()
                                val len = f.length()
                                val now = System.currentTimeMillis()
                                val ageMillis = now - f.lastModified()
                                when {
                                    name.endsWith(".tmp") || name.endsWith(".temp") || name.endsWith(".bak") -> {
                                        junkList.add(
                                            JunkItem(
                                                id = UUID.randomUUID().toString(),
                                                name = f.name,
                                                path = f.absolutePath,
                                                size = len,
                                                lastModified = f.lastModified(),
                                                category = JunkCategory.CACHE_FILES,
                                                isDirectory = false
                                            )
                                        )
                                        totalBytesFound += len
                                    }
                                    // Incomplete downloads older than 24 hours
                                    (name.endsWith(".crdownload") || name.endsWith(".part") || name.endsWith(".download")) && ageMillis > 86400000L -> {
                                        junkList.add(
                                            JunkItem(
                                                id = UUID.randomUUID().toString(),
                                                name = f.name,
                                                path = f.absolutePath,
                                                size = len,
                                                lastModified = f.lastModified(),
                                                category = JunkCategory.CACHE_FILES,
                                                isDirectory = false
                                            )
                                        )
                                        totalBytesFound += len
                                    }
                                    name.endsWith(".log") || name.endsWith(".log.old") -> {
                                        junkList.add(
                                            JunkItem(
                                                id = UUID.randomUUID().toString(),
                                                name = f.name,
                                                path = f.absolutePath,
                                                size = len,
                                                lastModified = f.lastModified(),
                                                category = JunkCategory.LOG_FILES,
                                                isDirectory = false
                                            )
                                        )
                                        totalBytesFound += len
                                    }
                                    name.endsWith(".apk") -> {
                                        junkList.add(
                                            JunkItem(
                                                id = UUID.randomUUID().toString(),
                                                name = f.name,
                                                path = f.absolutePath,
                                                size = len,
                                                lastModified = f.lastModified(),
                                                category = JunkCategory.OBSOLETE_APK,
                                                isDirectory = false
                                            )
                                        )
                                        totalBytesFound += len
                                    }
                                }
                            }
                        }

                        if (scannedFilesCount % 25 == 0L) {
                            report(ScanPhase.LOGS_TEMPS, f.name)
                        }
                    }
                }
            }
        }

        // Phase 3: Custom Rules
        if (customRules.isNotEmpty()) {
            report(ScanPhase.CUSTOM_RULES, "Evaluating custom rules...")
            for (rule in customRules) {
                currentCoroutineContext().ensureActive()
                val targetDir = File(rule.targetDirectory)
                if (!targetDir.exists() || !targetDir.isDirectory || isExcluded(targetDir)) continue

                val sequence = if (rule.isRecursive) {
                    targetDir.walkTopDown().maxDepth(5)
                } else {
                    targetDir.listFiles()?.asSequence() ?: emptySequence()
                }

                val now = System.currentTimeMillis()
                val minAgeMillis = rule.minAgeDays * 86400000L

                for (f in sequence) {
                    currentCoroutineContext().ensureActive()
                    if (f.isFile && !isExcluded(f)) {
                        scannedFilesCount++
                        val extMatch = rule.fileExtension.isBlank() ||
                                f.extension.equals(rule.fileExtension.trimStart('.'), ignoreCase = true)
                        val ageMatch = rule.minAgeDays <= 0 || (now - f.lastModified() >= minAgeMillis)
                        if (extMatch && ageMatch) {
                            val len = f.length()
                            junkList.add(
                                JunkItem(
                                    id = UUID.randomUUID().toString(),
                                    name = f.name,
                                    path = f.absolutePath,
                                    size = len,
                                    lastModified = f.lastModified(),
                                    category = JunkCategory.CUSTOM_RULES,
                                    isDirectory = false
                                )
                            )
                            totalBytesFound += len
                        }
                    }
                }
            }
        }

        // Final Completed State
        emit(
            Pair(
                ScanProgress(
                    phase = ScanPhase.COMPLETED,
                    currentPath = "Scan complete",
                    filesScannedCount = scannedFilesCount,
                    itemsFoundCount = junkList.size,
                    bytesFound = totalBytesFound,
                    isScanning = false
                ),
                junkList.toList()
            )
        )
    }
}
