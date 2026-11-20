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

    // Standard Android system and user data directories that must NEVER be flagged as corpses
    private val protectedWhitelist = setOf(
        "dcim", "pictures", "music", "movies", "download", "downloads",
        "documents", "podcasts", "ringtones", "alarms", "notifications",
        "audiobooks", "recordings", "droidmaid", ".android_secure", "lost.dir",
        "system volume information", "backups", "miui", "android", "fonts"
    )

    // Known mapping from common folder names to their package identifiers
    private val wellKnownAppFolderMap = mapOf(
        "whatsapp" to "com.whatsapp",
        "telegram" to "org.telegram.messenger",
        ".estrongs" to "com.estrongs.android.pop",
        "esfileexplorer" to "com.estrongs.android.pop",
        "facebook" to "com.facebook.katana",
        "instagram" to "com.instagram.android",
        "snapchat" to "com.snapchat.android",
        "twitter" to "com.twitter.android",
        "spotify" to "com.spotify.music",
        "duolingo" to "com.duolingo",
        "viber" to "com.viber.voip",
        "tiktok" to "com.zhiliaoapp.musically"
    )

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

        // 3. Scan root external storage /sdcard/ for orphaned app packages or well-known app folders
        externalStorage.listFiles()?.forEach { rootFolder ->
            if (rootFolder.isDirectory) {
                val folderName = rootFolder.name.lowercase(Locale.ROOT)
                if (!protectedWhitelist.contains(folderName)) {
                    // Check if it's an explicit package name folder (e.g. com.tencent.ig)
                    val isPackageName = isPackageNameFormat(folderName)
                    val mappedPkg = wellKnownAppFolderMap[folderName]

                    val suspectedPkg = when {
                        isPackageName -> folderName
                        mappedPkg != null -> mappedPkg
                        else -> null
                    }

                    if (suspectedPkg != null && !installedPackages.contains(suspectedPkg)) {
                        val (size, count) = getDirectoryMetrics(rootFolder)
                        if (size > 0 || count > 0) {
                            results.add(
                                CorpseItem(
                                    id = UUID.randomUUID().toString(),
                                    name = rootFolder.name,
                                    path = rootFolder.absolutePath,
                                    size = size,
                                    fileCount = count,
                                    suspectedPackage = suspectedPkg,
                                    lastModified = rootFolder.lastModified()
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

    private fun isPackageNameFormat(name: String): Boolean {
        val parts = name.split(".")
        return parts.size >= 2 && (parts[0] in listOf("com", "org", "net", "io", "ru", "de", "cn", "jp", "uk"))
    }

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
        return try {
            corpse.file.deleteRecursively()
        } catch (_: Exception) {
            false
        }
    }
}
