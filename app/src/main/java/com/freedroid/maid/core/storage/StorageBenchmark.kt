package com.freedroid.maid.core.storage

import android.content.Context
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Random

data class StorageBenchmarkResult(
    val readSpeedMbPs: Double,
    val writeSpeedMbPs: Double,
    val filesystemType: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val performanceRating: String
)

object StorageBenchmark {

    suspend fun runBenchmark(context: Context): StorageBenchmarkResult? = withContext(Dispatchers.IO) {
        val cacheDir = context.cacheDir
        val testFile = File(cacheDir, "droidmaid_benchmark_${System.currentTimeMillis()}.tmp")

        try {
            val totalBytesToWrite = 16 * 1024 * 1024 // 16 MB
            val bufferSize = 64 * 1024 // 64 KB buffer
            val buffer = ByteArray(bufferSize)
            Random().nextBytes(buffer)

            // 1. Write Benchmark
            val writeStartTime = System.nanoTime()
            var written = 0
            FileOutputStream(testFile).use { fos ->
                while (written < totalBytesToWrite) {
                    fos.write(buffer)
                    written += bufferSize
                }
                fos.flush()
                fos.fd.sync() // Ensure physical hardware write
            }
            val writeElapsedSec = (System.nanoTime() - writeStartTime) / 1_000_000_000.0
            val writeSpeed = (totalBytesToWrite / (1024.0 * 1024.0)) / writeElapsedSec.coerceAtLeast(0.001)

            // 2. Read Benchmark
            val readStartTime = System.nanoTime()
            var readTotal = 0
            val readBuffer = ByteArray(bufferSize)
            FileInputStream(testFile).use { fis ->
                while (true) {
                    val r = fis.read(readBuffer)
                    if (r <= 0) break
                    readTotal += r
                }
            }
            val readElapsedSec = (System.nanoTime() - readStartTime) / 1_000_000_000.0
            val readSpeed = (totalBytesToWrite / (1024.0 * 1024.0)) / readElapsedSec.coerceAtLeast(0.001)

            // 3. Inspect Filesystem Type from /proc/mounts
            var fsType = "EXT4 / F2FS"
            try {
                val mountsFile = File("/proc/mounts")
                if (mountsFile.exists() && mountsFile.canRead()) {
                    mountsFile.forEachLine { line ->
                        val tokens = line.split("\\s+".toRegex())
                        if (tokens.size >= 3) {
                            val mountPoint = tokens[1]
                            val type = tokens[2]
                            if (mountPoint == "/data" || mountPoint == "/storage/emulated") {
                                fsType = type.uppercase()
                            }
                        }
                    }
                }
            } catch (_: Exception) {}

            // 4. Storage Space Info
            val statFs = StatFs(Environment.getDataDirectory().path)
            val totalStorage = statFs.blockCountLong * statFs.blockSizeLong
            val freeStorage = statFs.availableBlocksLong * statFs.blockSizeLong

            val rating = when {
                writeSpeed > 200.0 && readSpeed > 400.0 -> "Flagship UFS 3.1+ Speed"
                writeSpeed > 100.0 && readSpeed > 200.0 -> "Fast UFS 2.2 Performance"
                writeSpeed > 50.0 && readSpeed > 100.0 -> "Healthy eMMC / Flash Speed"
                else -> "Storage Degraded / Slow I/O"
            }

            StorageBenchmarkResult(
                readSpeedMbPs = readSpeed,
                writeSpeedMbPs = writeSpeed,
                filesystemType = fsType,
                totalBytes = totalStorage,
                freeBytes = freeStorage,
                performanceRating = rating
            )
        } catch (_: Exception) {
            null
        } finally {
            if (testFile.exists()) {
                testFile.delete()
            }
        }
    }
}
