package com.freedroid.maid.core.storage

import android.content.Context
import android.os.Environment
import com.freedroid.maid.core.model.MessengerCategory
import com.freedroid.maid.core.model.MessengerMediaItem
import com.freedroid.maid.core.model.MessengerType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.File
import java.util.UUID

class MessengerScanner(private val context: Context) {

    fun scanMessengerMedia(): Flow<List<MessengerMediaItem>> = flow {
        val results = mutableListOf<MessengerMediaItem>()
        val extStorage = Environment.getExternalStorageDirectory() ?: return@flow emit(emptyList())

        val now = System.currentTimeMillis()
        val thirtyDaysAgo = now - (30L * 24 * 60 * 60 * 1000)

        // 1. Possible WhatsApp Media Roots
        val whatsappRoots = listOf(
            File(extStorage, "Android/media/com.whatsapp/WhatsApp/Media"),
            File(extStorage, "WhatsApp/Media")
        )

        for (root in whatsappRoots) {
            if (!root.exists() || !root.isDirectory) continue

            // A. Statuses (.Statuses)
            val statusDir = File(root, ".Statuses")
            if (statusDir.exists() && statusDir.isDirectory) {
                statusDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                    results.add(
                        MessengerMediaItem(
                            id = UUID.randomUUID().toString(),
                            name = file.name,
                            path = file.absolutePath,
                            size = file.length(),
                            lastModified = file.lastModified(),
                            type = MessengerType.WHATSAPP,
                            category = MessengerCategory.STATUSES
                        )
                    )
                }
            }

            // B. Sent Media (WhatsApp Images/Sent, WhatsApp Video/Sent)
            val sentDirs = listOf(
                File(root, "WhatsApp Images/Sent"),
                File(root, "WhatsApp Video/Sent"),
                File(root, "WhatsApp Animated Gifs/Sent")
            )
            for (sentDir in sentDirs) {
                if (sentDir.exists() && sentDir.isDirectory) {
                    sentDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                        results.add(
                            MessengerMediaItem(
                                id = UUID.randomUUID().toString(),
                                name = file.name,
                                path = file.absolutePath,
                                size = file.length(),
                                lastModified = file.lastModified(),
                                type = MessengerType.WHATSAPP,
                                category = MessengerCategory.SENT_MEDIA
                            )
                        )
                    }
                }
            }

            // C. Voice Notes older than 30 days
            val voiceDir = File(root, "WhatsApp Voice Notes")
            if (voiceDir.exists() && voiceDir.isDirectory) {
                voiceDir.walkTopDown().maxDepth(3).filter { it.isFile }.forEach { file ->
                    if (file.lastModified() < thirtyDaysAgo) {
                        results.add(
                            MessengerMediaItem(
                                id = UUID.randomUUID().toString(),
                                name = file.name,
                                path = file.absolutePath,
                                size = file.length(),
                                lastModified = file.lastModified(),
                                type = MessengerType.WHATSAPP,
                                category = MessengerCategory.VOICE_NOTES
                            )
                        )
                    }
                }
            }

            // D. Stickers & GIF Caches
            val stickerDir = File(root, "WhatsApp Stickers")
            if (stickerDir.exists() && stickerDir.isDirectory) {
                stickerDir.listFiles()?.filter { it.isFile }?.forEach { file ->
                    results.add(
                        MessengerMediaItem(
                            id = UUID.randomUUID().toString(),
                            name = file.name,
                            path = file.absolutePath,
                            size = file.length(),
                            lastModified = file.lastModified(),
                            type = MessengerType.WHATSAPP,
                            category = MessengerCategory.STICKERS_GIFS
                        )
                    )
                }
            }
        }

        // 2. Telegram Media Roots
        val telegramRoots = listOf(
            File(extStorage, "Telegram"),
            File(extStorage, "Android/media/org.telegram.messenger/Telegram")
        )
        for (root in telegramRoots) {
            if (!root.exists() || !root.isDirectory) continue

            // Telegram Video or Audio
            val tDirs = listOf(File(root, "Telegram Video"), File(root, "Telegram Audio"), File(root, "Telegram Documents"))
            for (dir in tDirs) {
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles()?.filter { it.isFile && it.lastModified() < thirtyDaysAgo }?.forEach { file ->
                        results.add(
                            MessengerMediaItem(
                                id = UUID.randomUUID().toString(),
                                name = file.name,
                                path = file.absolutePath,
                                size = file.length(),
                                lastModified = file.lastModified(),
                                type = MessengerType.TELEGRAM,
                                category = MessengerCategory.SENT_MEDIA
                            )
                        )
                    }
                }
            }
        }

        emit(results.sortedByDescending { it.size })
    }.flowOn(Dispatchers.IO)

    fun deleteItem(item: MessengerMediaItem): Boolean {
        return try {
            item.file.delete()
        } catch (_: Exception) {
            false
        }
    }
}
