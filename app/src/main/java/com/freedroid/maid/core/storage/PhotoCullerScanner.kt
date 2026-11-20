package com.freedroid.maid.core.storage

import android.content.Context
import android.os.Environment
import com.freedroid.maid.core.model.BurstPhotoGroup
import com.freedroid.maid.core.model.BurstPhotoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.util.UUID
import kotlin.math.abs

class PhotoCullerScanner(private val context: Context) {

    private val supportedPhotoExtensions = setOf("jpg", "jpeg", "png", "heic", "webp", "dng")

    fun scanBurstAndSimilarPhotos(): Flow<List<BurstPhotoGroup>> = flow {
        val groups = mutableListOf<BurstPhotoGroup>()
        val extStorage = Environment.getExternalStorageDirectory() ?: return@flow emit(emptyList())

        // Camera locations
        val candidateDirs = listOf(
            File(extStorage, "DCIM/Camera"),
            File(extStorage, "Pictures/Camera"),
            File(extStorage, "DCIM/100ANDRO")
        )

        val photoFiles = mutableListOf<File>()
        for (dir in candidateDirs) {
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.filter { file ->
                    file.isFile && supportedPhotoExtensions.contains(file.extension.lowercase()) && file.length() > 50 * 1024
                }?.let { photoFiles.addAll(it) }
            }
        }

        // Sort chronologically
        photoFiles.sortBy { it.lastModified() }

        var currentCluster = mutableListOf<File>()
        for (i in photoFiles.indices) {
            val file = photoFiles[i]
            if (currentCluster.isEmpty()) {
                currentCluster.add(file)
            } else {
                val prev = currentCluster.last()
                val diffMs = abs(file.lastModified() - prev.lastModified())

                // Photos taken within 2.5 seconds of each other are considered a burst sequence
                if (diffMs <= 2500) {
                    currentCluster.add(file)
                } else {
                    if (currentCluster.size >= 2) {
                        groups.add(buildBurstGroup(currentCluster))
                        emit(groups.toList())
                    }
                    currentCluster = mutableListOf(file)
                }
            }
        }

        if (currentCluster.size >= 2) {
            groups.add(buildBurstGroup(currentCluster))
        }

        emit(groups.sortedByDescending { it.wastedBytes })
    }.flowOn(Dispatchers.IO)

    private fun buildBurstGroup(files: List<File>): BurstPhotoGroup {
        val sortedBySize = files.sortedByDescending { it.length() }
        val bestPhoto = sortedBySize.first()

        val items = files.map { file ->
            val isBest = file.absolutePath == bestPhoto.absolutePath
            BurstPhotoItem(
                id = UUID.randomUUID().toString(),
                path = file.absolutePath,
                name = file.name,
                size = file.length(),
                dateTaken = file.lastModified(),
                isOriginalRecommendation = isBest,
                isSelectedForDeletion = !isBest
            )
        }

        return BurstPhotoGroup(
            id = UUID.randomUUID().toString(),
            timestamp = files.first().lastModified(),
            photos = items
        )
    }

    fun deleteBurstPhoto(item: BurstPhotoItem): Boolean {
        return try {
            item.file.delete()
        } catch (_: Exception) {
            false
        }
    }
}
