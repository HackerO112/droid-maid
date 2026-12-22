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

    private fun executeCommand(arguments: Array<String>): Result<String> {
        return try {
            if (!isRunning() || !hasPermission()) {
                return Result.failure(IllegalStateException("Shizuku service is not running or permission not granted."))
            }
            require(arguments.isNotEmpty() && arguments.none { '\u0000' in it })

            val newProcessMethod = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            newProcessMethod.isAccessible = true
            val process = newProcessMethod.invoke(null, arguments, null, null) as Process
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            val exitCode = process.waitFor()

            if (exitCode == 0) {
                Result.success(output.trim())
            } else {
                val errorOutput = BufferedReader(InputStreamReader(process.errorStream)).use { it.readText() }
                Result.failure(
                    Exception(
                        "Process exited with code $exitCode: ${
                            errorOutput.ifBlank { output }.trim()
                        }"
                    )
                )
            }
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    fun getDexoptStatus(packageName: String): Result<DexoptStatus?> {
        if (!isSafePackageIdentifier(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name."))
        }
        return executeCommand(arrayOf("dumpsys", "package", packageName)).map {
            parseDexoptStatus(it, packageName)
        }
    }

    fun compilePackageToSpeed(packageName: String): Result<String> {
        if (!isSafePackageIdentifier(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name."))
        }
        return executeCommand(arrayOf("cmd", "package", "compile", "-m", "speed", packageName))
    }

    fun setRuntimePermission(packageName: String, permissionName: String, grant: Boolean): Result<String> {
        if (!isSafePackageIdentifier(packageName) || !isSafePackageIdentifier(permissionName)) {
            return Result.failure(IllegalArgumentException("Invalid package or permission name."))
        }
        val action = if (grant) "grant" else "revoke"
        return executeCommand(arrayOf("pm", action, packageName, permissionName))
    }

    /** Uses Package Manager's cache trim operation; no shell parsing is involved. */
    fun trimAllCaches(): Result<String> =
        executeCommand(arrayOf("pm", "trim-caches", "999G"))
}
