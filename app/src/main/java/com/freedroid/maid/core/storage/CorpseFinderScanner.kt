package com.freedroid.maid.core.storage

import android.content.Context
import android.os.Environment
import com.freedroid.maid.core.model.CorpseItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.util.Locale
import java.util.UUID

class CorpseFinderScanner(private val context: Context) {


    fun scanOrphanedResidues(): Flow<List<CorpseItem>> = flow {
        val pm = context.packageManager
        val installedPackages = pm.getInstalledPackages(0).map { it.packageName.lowercase(Locale.ROOT) }.toSet()

        val results = mutableListOf<CorpseItem>()
        val externalStorage = Environment.getExternalStorageDirectory() ?: return@flow emit(emptyList())

        // 1. Scan /sdcard/Android/media/
        val mediaDir = File(externalStorage, "Android/media")
        if (mediaDir.exists() && mediaDir.isDirectory) {
            mediaDir.listFiles()?.forEach { packageFolder ->
                if (packageFolder.isDirectory) {
                    val pkg = packageFolder.name.lowercase(Locale.ROOT)
                    if (isPackageNameFormat(pkg) && !installedPackages.contains(pkg)) {
                        val (size, count) = getDirectoryMetrics(packageFolder)
                        if (size > 0 || count > 0) {
                            results.add(
                                CorpseItem(
                                    id = UUID.randomUUID().toString(),
                                    name = packageFolder.name,
                                    path = packageFolder.absolutePath,
                                    size = size,
                                    fileCount = count,
                                    suspectedPackage = packageFolder.name,
                                    lastModified = packageFolder.lastModified()
                                )
                            )
                            emit(results.toList())
                        }
                    }
                }
            }
        }

        // 2. Scan /sdcard/Android/obb/
        val obbDir = File(externalStorage, "Android/obb")
        if (obbDir.exists() && obbDir.isDirectory) {
            obbDir.listFiles()?.forEach { packageFolder ->
                if (packageFolder.isDirectory) {
                    val pkg = packageFolder.name.lowercase(Locale.ROOT)
                    if (isPackageNameFormat(pkg) && !installedPackages.contains(pkg)) {
                        val (size, count) = getDirectoryMetrics(packageFolder)
                        if (size > 0 || count > 0) {
                            results.add(
                                CorpseItem(
                                    id = UUID.randomUUID().toString(),
                                    name = packageFolder.name,
                                    path = packageFolder.absolutePath,
                                    size = size,
                                    fileCount = count,
                                    suspectedPackage = packageFolder.name,
                                    lastModified = packageFolder.lastModified()
                                )
                            )
                            emit(results.toList())
                        }
                    }
                }
            }
        }


        emit(results.sortedByDescending { it.size })
    }.flowOn(Dispatchers.IO)

    private fun getDirectoryMetrics(dir: File): Pair<Long, Int> {
        var size = 0L
        var count = 0
        try {
            dir.walkTopDown().maxDepth(6).forEach { file ->
                if (file.isFile) {
                    size += file.length()
                    count++
                }
            }
        } catch (_: Exception) {}
        return Pair(size, count)
    }

    fun deleteCorpse(corpse: CorpseItem): Boolean {
        val externalStorage = Environment.getExternalStorageDirectory() ?: return false
        if (!isSafeCorpsePath(corpse, externalStorage)) return false
        return try {
            corpse.file.deleteRecursively()
        } catch (_: Exception) {
            false
        }
    }
}

private fun isPackageNameFormat(name: String): Boolean {
    val parts = name.split(".")
    return parts.size >= 2 && parts[0] in setOf("com", "org", "net", "io", "ru", "de", "cn", "jp", "uk")
}

internal fun isSafeCorpsePath(corpse: CorpseItem, storageRoot: File): Boolean {
    if (!corpse.isSelected) return false
    return try {
        val root = storageRoot.canonicalFile
        val target = corpse.file.canonicalFile
        val parent = target.parentFile ?: return false
        val allowedParents = setOf(
            File(root, "Android/media").canonicalFile,
            File(root, "Android/obb").canonicalFile
        )
        target.isDirectory && parent in allowedParents &&
            target.name.equals(corpse.suspectedPackage, ignoreCase = true) &&
            isPackageNameFormat(target.name.lowercase(Locale.ROOT))
    } catch (_: Exception) {
        false
    }
}
