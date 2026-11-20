package com.freedroid.maid.core.storage

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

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

    /**
     * Executes a privileged shell command via Shizuku binder.
     */
    fun executeCommand(command: String): Result<String> {
        return try {
            if (!isRunning() || !hasPermission()) {
                return Result.failure(IllegalStateException("Shizuku service is not running or permission not granted."))
            }

            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcessMethod.isAccessible = true
            val process = newProcessMethod.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                Result.success(output.trim())
            } else {
                val errorOutput = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
                Result.failure(Exception("Process exited with code $exitCode: $errorOutput"))
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Privileged 1-second system-wide cache trim.
     * Uses Android Package Manager's native `pm trim-caches` command to instantly
     * reclaim all application caches across the entire device without manual UI automation.
     */
    fun trimAllCaches(): Result<String> {
        // 999G instructs PM to trim as much as possible down to requested threshold
        return executeCommand("pm trim-caches 999G")
    }
}
