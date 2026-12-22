package com.freedroid.maid

import com.freedroid.maid.core.model.FileCategory
import com.freedroid.maid.core.storage.StorageUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageUtilsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testFormatBytesZeroAndSmall() {
        assertEquals("0 B", StorageUtils.formatBytes(0L))
        assertEquals("0 B", StorageUtils.formatBytes(-50L))
        assertEquals("500 B", StorageUtils.formatBytes(500L))
        assertEquals("1 KB", StorageUtils.formatBytes(1024L))
    }

    @Test
    fun testFormatBytesMegabytesAndGigabytes() {
        assertEquals("1 MB", StorageUtils.formatBytes(1024L * 1024L))
        assertEquals("1.5 MB", StorageUtils.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("1 GB", StorageUtils.formatBytes(1024L * 1024L * 1024L))
        assertEquals("64 GB", StorageUtils.formatBytes(64L * 1024L * 1024L * 1024L))
    }

    @Test
    fun testGetFileCategory() {
        val jpgFile = File("photo.JPG")
        assertEquals(FileCategory.IMAGE, StorageUtils.getFileCategory(jpgFile))

        val videoFile = File("movie.mp4")
        assertEquals(FileCategory.VIDEO, StorageUtils.getFileCategory(videoFile))

        val audioFile = File("song.mp3")
        assertEquals(FileCategory.AUDIO, StorageUtils.getFileCategory(audioFile))

        val docFile = File("document.pdf")
        assertEquals(FileCategory.DOCUMENT, StorageUtils.getFileCategory(docFile))

        val zipFile = File("archive.zip")
        assertEquals(FileCategory.ARCHIVE, StorageUtils.getFileCategory(zipFile))

        val apkFile = File("app.apk")
        assertEquals(FileCategory.APK, StorageUtils.getFileCategory(apkFile))

        val unknownFile = File("data.xyz123")
        assertEquals(FileCategory.OTHER, StorageUtils.getFileCategory(unknownFile))
    }

    @Test
    fun testCalculateFolderSizeAndSafeDelete() {
        val dir = tempFolder.newFolder("test_dir")
        val file1 = File(dir, "f1.txt").apply { writeBytes(ByteArray(100)) }
        val file2 = File(dir, "f2.txt").apply { writeBytes(ByteArray(200)) }
        val subDir = File(dir, "sub").apply { mkdirs() }
        val file3 = File(subDir, "f3.txt").apply { writeBytes(ByteArray(300)) }

        val (size, count) = StorageUtils.calculateFolderSize(dir)
        assertEquals(600L, size)
        assertEquals(3, count)

        // Test safe recursive deletion
        val deleted = StorageUtils.deleteFileSafely(dir)
        assertTrue(deleted)
        assertFalse(dir.exists())
    }

    @Test
    fun testComputeSha256Checksum() {
        val file = tempFolder.newFile("hash_test.txt")
        file.writeText("hello world")

        val hash = StorageUtils.computeSha256(file)
        assertNotNull(hash)
        // Known SHA-256 for "hello world"
        assertEquals("b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9", hash)
    }

    @Test
    fun testComputePartialHashSupportsFilesLargerThanTwoGiB() {
        val file = tempFolder.newFile("large_sparse.bin")
        java.io.RandomAccessFile(file, "rw").use {
            it.setLength(Int.MAX_VALUE.toLong() + 1L)
        }

        assertNotNull(StorageUtils.computePartialHash(file))
    }
}
