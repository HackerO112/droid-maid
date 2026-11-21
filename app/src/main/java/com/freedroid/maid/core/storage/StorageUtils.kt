package com.freedroid.maid.core.storage

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.webkit.MimeTypeMap
import com.freedroid.maid.core.model.FileCategory
import com.freedroid.maid.core.model.StorageStats
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.text.DecimalFormat
import java.util.Locale

object StorageUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        val value = bytes / Math.pow(1024.0, index.toDouble())
        val df = DecimalFormat("#,##0.#")
        return "${df.format(value)} ${units[index]}"
    }

    fun getStorageStats(context: Context): StorageStats {
        return try {
            val root = Environment.getExternalStorageDirectory()
            val stat = StatFs(root.path)
            val blockSize = stat.blockSizeLong
            val totalBlocks = stat.blockCountLong
            val availableBlocks = stat.availableBlocksLong

            val totalBytes = totalBlocks * blockSize
            val freeBytes = availableBlocks * blockSize
            val usedBytes = (totalBytes - freeBytes).coerceAtLeast(0L)

            // Calculate category estimates where accessible
            var imgBytes = 0L
            var vidBytes = 0L
            var audBytes = 0L
            var docBytes = 0L

            val dcim = File(root, "DCIM")
            val pictures = File(root, "Pictures")
            val movies = File(root, "Movies")
            val music = File(root, "Music")
            val documents = File(root, "Documents")
            val download = File(root, "Download")

            imgBytes += getFolderSizeQuick(dcim) + getFolderSizeQuick(pictures)
            vidBytes += getFolderSizeQuick(movies)
            audBytes += getFolderSizeQuick(music)
            docBytes += getFolderSizeQuick(documents) + (getFolderSizeQuick(download) / 2)

            val other = (usedBytes - (imgBytes + vidBytes + audBytes + docBytes)).coerceAtLeast(0L)

            StorageStats(
                totalBytes = totalBytes,
                usedBytes = usedBytes,
                freeBytes = freeBytes,
                imagesBytes = imgBytes,
                videosBytes = vidBytes,
                audioBytes = audBytes,
                documentsBytes = docBytes,
                otherBytes = other
            )
        } catch (e: Exception) {
            StorageStats(
                totalBytes = 64L * 1024 * 1024 * 1024,
                usedBytes = 32L * 1024 * 1024 * 1024,
                freeBytes = 32L * 1024 * 1024 * 1024
            )
        }
    }

    private fun getFolderSizeQuick(dir: File, maxDepth: Int = 3): Long {
        if (!dir.exists() || !dir.isDirectory || maxDepth <= 0) return 0L
        var size = 0L
        val files = dir.listFiles() ?: return 0L
        for (f in files) {
            size += if (f.isDirectory) {
                getFolderSizeQuick(f, maxDepth - 1)
            } else {
                f.length()
            }
        }
        return size
    }

    fun getFileCategory(file: File): FileCategory {
        if (file.isDirectory) return FileCategory.DIRECTORY
        val ext = file.extension.lowercase(Locale.ROOT)
        return when (ext) {
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "svg" -> FileCategory.IMAGE
            "mp4", "mkv", "webm", "avi", "3gp", "mov", "flv" -> FileCategory.VIDEO
            "mp3", "m4a", "aac", "wav", "flac", "ogg", "opus" -> FileCategory.AUDIO
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv" -> FileCategory.DOCUMENT
            "zip", "rar", "7z", "tar", "gz" -> FileCategory.ARCHIVE
            "apk", "xapk", "apks" -> FileCategory.APK
            else -> FileCategory.OTHER
        }
    }

    fun getMimeType(file: File): String {
        val ext = file.extension.lowercase(Locale.ROOT)
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    fun calculateFolderSize(
        folder: File,
        checkCancelled: () -> Boolean = { false }
    ): Pair<Long, Int> {
        if (!folder.exists() || !folder.isDirectory) return Pair(0L, 0)
        var totalSize = 0L
        var totalCount = 0

        val stack = ArrayDeque<File>()
        stack.addLast(folder)

        while (stack.isNotEmpty()) {
            if (checkCancelled()) break
            val current = stack.removeLast()
            val list = current.listFiles()
            if (list != null) {
                for (f in list) {
                    if (f.isDirectory) {
                        stack.addLast(f)
                    } else {
                        totalSize += f.length()
                        totalCount++
                    }
                }
            }
        }
        return Pair(totalSize, totalCount)
    }

    fun computeSha256(
        file: File,
        bufferSize: Int = 32768,
        checkCancelled: () -> Boolean = { false }
    ): String? {
        if (!file.exists() || !file.isFile || !file.canRead()) return null
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(bufferSize)
            FileInputStream(file).use { fis ->
                var bytesRead: Int
                while (fis.read(buffer).also { bytesRead = it } != -1) {
                    if (checkCancelled()) return null
                    digest.update(buffer, 0, bytesRead)
                }
            }
            val hashBytes = digest.digest()
            val sb = StringBuilder()
            for (b in hashBytes) {
                sb.append(String.format("%02x", b))
            }
            sb.toString()
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Extremely fast partial hash: reads up to 16KB from head and 16KB from tail.
     * Takes microseconds per file. Used to discard non-duplicate candidates with zero full file I/O.
     */
    fun computePartialHash(
        file: File,
        sampleSize: Int = 16384,
        checkCancelled: () -> Boolean = { false }
    ): String? {
        if (!file.exists() || !file.isFile || !file.canRead()) return null
        val len = file.length()
        if (len == 0L) return "empty"
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val headBuffer = ByteArray(sampleSize.coerceAtMost(len.toInt()))
                val headRead = fis.read(headBuffer)
                if (headRead > 0) {
                    if (checkCancelled()) return null
                    digest.update(headBuffer, 0, headRead)
                }
                if (len > sampleSize * 2) {
                    val channel = fis.channel
                    channel.position(len - sampleSize)
                    val tailBuffer = ByteArray(sampleSize)
                    val tailRead = fis.read(tailBuffer)
                    if (tailRead > 0) {
                        if (checkCancelled()) return null
                        digest.update(tailBuffer, 0, tailRead)
                    }
                }
            }
            val hashBytes = digest.digest()
            val sb = StringBuilder(hashBytes.size * 2)
            for (b in hashBytes) {
                sb.append(String.format("%02x", b))
            }
            sb.toString()
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFileSafely(file: File): Boolean {
        if (!file.exists()) return true
        return try {
            if (file.isDirectory) {
                val children = file.listFiles()
                if (children.isNullOrEmpty()) {
                    file.delete()
                } else {
                    var success = true
                    for (c in children) {
                        success = deleteFileSafely(c) && success
                    }
                    success && file.delete()
                }
            } else {
                file.delete()
            }
        } catch (e: Exception) {
            false
        }
    }
}
