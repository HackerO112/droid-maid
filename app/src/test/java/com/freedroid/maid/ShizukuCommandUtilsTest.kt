package com.freedroid.maid

import com.freedroid.maid.core.storage.isSafePackageIdentifier
import com.freedroid.maid.core.storage.parseDexoptStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuCommandUtilsTest {
    @Test
    fun parsesDexoptStatusForExactPackage() {
        val dump = """
            Dexopt state:
              [com.example.app]
                path: /data/app/example/base.apk
                  arm64: [status=speed-profile] [reason=bg-dexopt] [primary-abi]
              [com.example.other]
                path: /data/app/other/base.apk
                  arm64: [status=speed] [reason=install] [primary-abi]
            Compiler stats:
        """.trimIndent()

        assertEquals("speed-profile", parseDexoptStatus(dump, "com.example.app")?.filter)
        assertEquals("bg-dexopt", parseDexoptStatus(dump, "com.example.app")?.reason)
        assertEquals("speed", parseDexoptStatus(dump, "com.example.other")?.filter)
    }

    @Test
    fun mixedSplitFiltersAreNotReportedAsFullyOptimized() {
        val dump = """
            Dexopt state:
              [com.example.app]
                path: /data/app/example/base.apk
                  arm64: [status=speed-profile] [reason=bg-dexopt]
                path: /data/app/example/split.apk
                  arm64: [status=speed] [reason=install]
            Compiler stats:
        """.trimIndent()

        assertEquals("speed-profile / speed", parseDexoptStatus(dump, "com.example.app")?.filter)
    }

    @Test
    fun doesNotGuessWhenDexoptStateIsMissing() {
        assertNull(parseDexoptStatus("Package has no dexopt section", "com.example.app"))
        assertNull(parseDexoptStatus("Dexopt state:\n  [com.example.other]", "com.example.app"))
    }

    @Test
    fun packageIdentifiersRejectShellSyntaxAndEmptySegments() {
        assertTrue(isSafePackageIdentifier("com.example.app"))
        assertTrue(isSafePackageIdentifier("android"))
        assertFalse(isSafePackageIdentifier("com.example;id"))
        assertFalse(isSafePackageIdentifier("com..example"))
        assertFalse(isSafePackageIdentifier("com.example."))
        assertFalse(isSafePackageIdentifier("com.example\npm"))
    }
}
