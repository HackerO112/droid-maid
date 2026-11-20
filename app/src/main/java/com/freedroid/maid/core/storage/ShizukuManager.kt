package com.freedroid.maid.core.storage

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku

object ShizukuManager {

    fun isRunning(): Boolean {
        return try {
            Shizuku.pingBinder()
        } catch (t: Throwable) {
            false
        }
    }

    fun hasPermission(): Boolean {
        return try {
            if (!isRunning()) return false
            if (Shizuku.isPreV11()) {
                false
            } else {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            }
        } catch (t: Throwable) {
            false
        }
    }

    fun requestPermission(requestCode: Int = 1001) {
        try {
            if (isRunning()) {
                Shizuku.requestPermission(requestCode)
            }
        } catch (t: Throwable) {
            // Handled gracefully
        }
    }

    fun getShizukuVersion(): Int {
        return try {
            if (isRunning()) Shizuku.getVersion() else -1
        } catch (t: Throwable) {
            -1
        }
    }
}
