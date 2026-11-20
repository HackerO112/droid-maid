package com.freedroid.maid

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.freedroid.maid.core.database.AppDatabase
import com.freedroid.maid.worker.ScheduledScanWorker
import java.util.concurrent.TimeUnit

class DroidMaidApp : Application() {

    lateinit var database: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = AppDatabase.getDatabase(this)
        createNotificationChannels()
    }

    fun setupScheduledScans(enabled: Boolean, intervalDays: Long = 7) {
        val workManager = WorkManager.getInstance(this)
        if (enabled) {
            val periodicRequest = PeriodicWorkRequestBuilder<ScheduledScanWorker>(
                intervalDays,
                TimeUnit.DAYS
            ).build()
            workManager.enqueueUniquePeriodicWork(
                "DroidMaidScheduledScan",
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicRequest
            )
        } else {
            workManager.cancelUniqueWork("DroidMaidScheduledScan")
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "droid_maid_scans",
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        lateinit var instance: DroidMaidApp
            private set
    }
}
