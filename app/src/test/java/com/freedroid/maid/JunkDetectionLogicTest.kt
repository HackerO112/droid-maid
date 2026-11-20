package com.freedroid.maid

import com.freedroid.maid.core.database.ExclusionEntity
import com.freedroid.maid.core.model.JunkCategory
import com.freedroid.maid.core.model.JunkItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class JunkDetectionLogicTest {

    @Test
    fun testExclusionPathAndPatternMatching() {
        val exclusions = listOf(
            ExclusionEntity(pathOrPattern = "/storage/emulated/0/DCIM/Important", isRegex = false),
            ExclusionEntity(pathOrPattern = ".*\\.keep", isRegex = true)
        )

        fun isExcluded(path: String): Boolean {
            for (exc in exclusions) {
                if (exc.isRegex) {
                    if (Regex(exc.pathOrPattern).containsMatchIn(path)) return true
                } else {
                    if (path.startsWith(exc.pathOrPattern, ignoreCase = true)) return true
                }
            }
            return false
        }

        assertTrue(isExcluded("/storage/emulated/0/DCIM/Important/photo1.jpg"))
        assertTrue(isExcluded("/storage/emulated/0/Downloads/data.keep"))
        assertFalse(isExcluded("/storage/emulated/0/DCIM/Camera/photo1.jpg"))
        assertFalse(isExcluded("/storage/emulated/0/Download/temp.tmp"))
    }

    @Test
    fun testJunkItemGroupingAndTotals() {
        val items = listOf(
            JunkItem("1", "cache.tmp", "/sdcard/cache.tmp", 1024L, 0L, JunkCategory.CACHE_FILES, false, true),
            JunkItem("2", "app.log", "/sdcard/app.log", 2048L, 0L, JunkCategory.LOG_FILES, false, true),
            JunkItem("3", "old.apk", "/sdcard/old.apk", 4096L, 0L, JunkCategory.OBSOLETE_APK, false, false)
        )

        val totalBytes = items.sumOf { it.size }
        val selectedBytes = items.filter { it.isSelected }.sumOf { it.size }
        val grouped = items.groupBy { it.category }

        assertEquals(7168L, totalBytes)
        assertEquals(3072L, selectedBytes)
        assertEquals(3, grouped.size)
    }
}
