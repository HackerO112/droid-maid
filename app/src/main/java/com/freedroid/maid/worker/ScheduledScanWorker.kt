package com.freedroid.maid.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.freedroid.maid.R
import com.freedroid.maid.core.storage.FileSystemScanner
import com.freedroid.maid.core.storage.StorageUtils
import kotlinx.coroutines.flow.takeWhile

class ScheduledScanWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val scanner = FileSystemScanner(appContext)
            var totalBytes = 0L
            var itemsCount = 0

            scanner.scanJunkFiles().collect { (progress, items) ->
                if (!progress.isScanning) {
                    totalBytes = progress.bytesFound
                    itemsCount = progress.itemsFoundCount
                }
            }

            if (totalBytes > 10L * 1024 * 1024) { // Only notify if over 10 MB junk
                sendNotification(totalBytes, itemsCount)
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun sendNotification(bytes: Long, items: Int) {
        val channelId = "droid_maid_scans"
        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                appContext.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = appContext.getString(R.string.notification_channel_desc)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val formattedSize = StorageUtils.formatBytes(bytes)
        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Droid Maid Storage Notice")
            .setContentText("Discovered $items potential junk items ($formattedSize) ready for cleanup")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(101, notification)
    }
}
