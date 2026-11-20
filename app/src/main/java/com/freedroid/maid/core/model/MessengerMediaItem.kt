package com.freedroid.maid.core.model

import java.io.File

enum class MessengerType(val title: String) {
    WHATSAPP("WhatsApp"),
    TELEGRAM("Telegram")
}

enum class MessengerCategory(val title: String, val description: String) {
    STATUSES("Statuses (24h Expired)", "Temporary status previews cached on your device"),
    SENT_MEDIA("Sent Media Copies", "Media sent to others; often duplicates of original photos/videos"),
    VOICE_NOTES("Old Voice Notes (>30d)", "Audio messages older than 30 days taking disk space"),
    STICKERS_GIFS("Stickers & Animation Caches", "Cached stickers and animated sticker packs")
}

data class MessengerMediaItem(
    val id: String,
    val name: String,
    val path: String,
    val size: Long,
    val lastModified: Long,
    val type: MessengerType,
    val category: MessengerCategory,
    val isSelected: Boolean = true
) {
    val file: File get() = File(path)
}
