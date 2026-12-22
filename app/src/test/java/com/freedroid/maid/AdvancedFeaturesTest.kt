package com.freedroid.maid

import com.freedroid.maid.core.model.BurstPhotoGroup
import com.freedroid.maid.core.model.BurstPhotoItem
import com.freedroid.maid.core.model.CorpseItem
import com.freedroid.maid.core.model.MessengerCategory
import com.freedroid.maid.core.model.MessengerType
import com.freedroid.maid.core.storage.isSafeCorpsePath
import com.freedroid.maid.core.storage.StorageBenchmarkResult
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AdvancedFeaturesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun testCorpseItemProperties() {
        val corpse = CorpseItem(
            id = "c1",
            name = "org.example.uninstalled",
            path = "/storage/emulated/0/Android/media/org.example.uninstalled",
            size = 1048576L,
            fileCount = 12,
            suspectedPackage = "org.example.uninstalled",
            lastModified = System.currentTimeMillis(),
            isSelected = true
        )

        assertEquals("org.example.uninstalled", corpse.name)
        assertEquals(1048576L, corpse.size)
        assertEquals(12, corpse.fileCount)
        assertTrue(corpse.isSelected)
        assertEquals("/storage/emulated/0/Android/media/org.example.uninstalled", corpse.file.path)
    }

    @Test
    fun corpseDeletionRequiresOptInAndAnAndroidAppDataPath() {
        val storageRoot = tempFolder.newFolder("storage")
        val appFolder = File(storageRoot, "Android/media/org.example.uninstalled").apply { mkdirs() }
        val corpse = CorpseItem(
            id = "c2",
            name = appFolder.name,
            path = appFolder.absolutePath,
            size = 1L,
            fileCount = 1,
            suspectedPackage = appFolder.name,
            lastModified = 1L
        )

        assertFalse(corpse.isSelected)
        assertFalse(isSafeCorpsePath(corpse, storageRoot))
        assertTrue(isSafeCorpsePath(corpse.copy(isSelected = true), storageRoot))

        val userFolder = File(storageRoot, "com.family.photos").apply { mkdirs() }
        val rootFolderItem = corpse.copy(
            name = userFolder.name,
            path = userFolder.absolutePath,
            suspectedPackage = userFolder.name,
            isSelected = true
        )
        assertFalse(isSafeCorpsePath(rootFolderItem, storageRoot))
    }

    @Test
    fun testBurstPhotoGroupSelection() {
        val item1 = BurstPhotoItem(
            id = "p1",
            path = "/sdcard/DCIM/Camera/p1.jpg",
            name = "p1.jpg",
            dateTaken = 1000L,
            size = 2048576L,
            isOriginalRecommendation = true,
            isSelectedForDeletion = false
        )
        val item2 = BurstPhotoItem(
            id = "p2",
            path = "/sdcard/DCIM/Camera/p2.jpg",
            name = "p2.jpg",
            dateTaken = 1800L,
            size = 2040000L,
            isOriginalRecommendation = false,
            isSelectedForDeletion = true
        )
        val item3 = BurstPhotoItem(
            id = "p3",
            path = "/sdcard/DCIM/Camera/p3.jpg",
            name = "p3.jpg",
            dateTaken = 2400L,
            size = 2050000L,
            isOriginalRecommendation = false,
            isSelectedForDeletion = true
        )

        val group = BurstPhotoGroup(
            id = "group_1000",
            timestamp = 1000L,
            photos = listOf(item1, item2, item3)
        )

        assertEquals(3, group.photos.size)
        assertEquals(2040000L + 2050000L, group.wastedBytes)
        assertEquals(2048576L + 2040000L + 2050000L, group.totalBytes)
        assertTrue(group.photos.first().isOriginalRecommendation)
    }

    @Test
    fun testMessengerCategoryProperties() {
        val statusCategory = MessengerCategory.STATUSES
        val sentCategory = MessengerCategory.SENT_MEDIA
        val voiceNotes = MessengerCategory.VOICE_NOTES
        val stickerCache = MessengerCategory.STICKERS_GIFS

        assertEquals("Statuses (24h Expired)", statusCategory.title)
        assertEquals("Sent Media Copies", sentCategory.title)
        assertEquals("Old Voice Notes (>30d)", voiceNotes.title)
        assertEquals("Stickers & Animation Caches", stickerCache.title)
    }

    @Test
    fun testStorageBenchmarkResultEvaluation() {
        val benchResult = StorageBenchmarkResult(
            readSpeedMbPs = 245.5,
            writeSpeedMbPs = 120.2,
            filesystemType = "f2fs",
            totalBytes = 64L * 1024 * 1024 * 1024,
            freeBytes = 32L * 1024 * 1024 * 1024,
            performanceRating = "EXCELLENT (High-Speed NAND)"
        )

        assertEquals(245.5, benchResult.readSpeedMbPs, 0.01)
        assertEquals(120.2, benchResult.writeSpeedMbPs, 0.01)
        assertEquals("f2fs", benchResult.filesystemType)
        assertTrue(benchResult.performanceRating.contains("EXCELLENT"))
    }

    @Test
    fun testAppCleanerCompletionMessageFlow() {
        val serviceClass = com.freedroid.maid.service.AppCleanerAccessibilityService::class.java
        val field = serviceClass.getDeclaredField("_completionMessage")
        field.isAccessible = true
        val stateFlow = field.get(null) as kotlinx.coroutines.flow.MutableStateFlow<String?>
        stateFlow.value = "Cache cleaning completed: 5 apps processed."
        assertEquals("Cache cleaning completed: 5 apps processed.", com.freedroid.maid.service.AppCleanerAccessibilityService.completionMessage.value)
        com.freedroid.maid.service.AppCleanerAccessibilityService.clearCompletionMessage()
        assertEquals(null, com.freedroid.maid.service.AppCleanerAccessibilityService.completionMessage.value)
    }
}
