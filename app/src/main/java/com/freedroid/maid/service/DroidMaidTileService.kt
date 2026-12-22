package com.freedroid.maid.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.freedroid.maid.MainActivity
import com.freedroid.maid.core.storage.StorageUtils

/**
 * Android Quick Settings Notification Shade Tile.
 * Provides a 1-tap shortcut to Droid Maid directly from the system shade,
 * displaying real-time available storage on the tile subtitle.
 */
class DroidMaidTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val stats = StorageUtils.getStorageStats(applicationContext)
        val freeStr = if (stats.totalBytes > 0L) "${StorageUtils.formatBytes(stats.freeBytes)} Free" else "Unavailable"
        tile.state = Tile.STATE_ACTIVE
        tile.label = "Droid Maid"
        tile.subtitle = freeStr
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
