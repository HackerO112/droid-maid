package com.freedroid.maid

import com.freedroid.maid.core.model.DuplicateFileItem
import com.freedroid.maid.core.model.DuplicateGroup
import com.freedroid.maid.core.storage.StorageUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DuplicateDetectorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testIdenticalFilesProduceMatchingHashes() {
        val fileA = tempFolder.newFile("photo_copy1.jpg")
        val fileB = tempFolder.newFile("photo_copy2.jpg")

        val sampleData = "Sample exact image byte content 123456789".toByteArray()
        fileA.writeBytes(sampleData)
        fileB.writeBytes(sampleData)

        val hashA = StorageUtils.computeSha256(fileA)
        val hashB = StorageUtils.computeSha256(fileB)

        assertEquals(hashA, hashB)

        val itemA = DuplicateFileItem(
            path = fileA.absolutePath,
            name = fileA.name,
            size = fileA.length(),
            lastModified = fileA.lastModified(),
            sha256 = hashA!!,
            isOriginalRecommendation = true,
            isSelectedForDeletion = false
        )

        val itemB = DuplicateFileItem(
            path = fileB.absolutePath,
            name = fileB.name,
            size = fileB.length(),
            lastModified = fileB.lastModified() + 1000L,
            sha256 = hashB!!,
            isOriginalRecommendation = false,
            isSelectedForDeletion = true
        )

        val group = DuplicateGroup(
            sha256 = hashA,
            fileSize = fileA.length(),
            files = listOf(itemA, itemB)
        )

        assertEquals(fileA.length(), group.wastedBytes)
        assertEquals(fileB.length(), group.selectedBytes)
        assertEquals(1, group.files.count { it.isSelectedForDeletion })
    }

    @Test
    fun testDifferentFilesProduceDifferentHashes() {
        val fileA = tempFolder.newFile("fileA.txt")
        val fileB = tempFolder.newFile("fileB.txt")

        fileA.writeText("Content AAA")
        fileB.writeText("Content BBB")

        val hashA = StorageUtils.computeSha256(fileA)
        val hashB = StorageUtils.computeSha256(fileB)

        assertFalse(hashA == hashB)
    }
}
