package com.freedroid.maid

import com.freedroid.maid.core.theme.DesignTokens
import com.freedroid.maid.ui.components.FormaMotionStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class DesignTokensAndFormaTest {

    @Test
    fun spacingScale_containsOnlyApprovedTokens() {
        val allowed = listOf(4f, 8f, 12f, 16f, 24f, 32f)
        val actual = listOf(
            DesignTokens.Spacing.s4.value,
            DesignTokens.Spacing.s8.value,
            DesignTokens.Spacing.s12.value,
            DesignTokens.Spacing.s16.value,
            DesignTokens.Spacing.s24.value,
            DesignTokens.Spacing.s32.value
        )
        assertEquals(allowed, actual)
    }

    @Test
    fun typeScale_containsOnlyFixedValues() {
        val allowed = listOf(13f, 14f, 20f, 28f)
        val actual = listOf(
            DesignTokens.Type.label.value,
            DesignTokens.Type.body.value,
            DesignTokens.Type.title.value,
            DesignTokens.Type.hero.value
        )
        assertEquals(allowed, actual)
    }

    @Test
    fun radiusAndTapTargets_matchStandards() {
        assertEquals(12f, DesignTokens.Radius.default.value)
        assertEquals(24f, DesignTokens.Radius.bottomSheetTop.value)
        assertEquals(44f, DesignTokens.TouchTarget.minSize.value)
    }

    @Test
    fun breakpoints_resolveCorrectBuckets() {
        assertEquals(DesignTokens.Breakpoint.WindowSize.COMPACT, DesignTokens.Breakpoint.resolve(320f.let { androidx.compose.ui.unit.Dp(it) }))
        assertEquals(DesignTokens.Breakpoint.WindowSize.MEDIUM, DesignTokens.Breakpoint.resolve(360f.let { androidx.compose.ui.unit.Dp(it) }))
        assertEquals(DesignTokens.Breakpoint.WindowSize.MEDIUM, DesignTokens.Breakpoint.resolve(599f.let { androidx.compose.ui.unit.Dp(it) }))
        assertEquals(DesignTokens.Breakpoint.WindowSize.EXPANDED, DesignTokens.Breakpoint.resolve(600f.let { androidx.compose.ui.unit.Dp(it) }))
    }

    @Test
    fun formaGlbAssets_allExistAndValidGlbHeader() {
        val modelNames = listOf(
            "droidmaid_emblem.glb",
            "holo_scanner_cube.glb",
            "celebration_orbital_badge.glb",
            "security_shield_3d.glb",
            "storage_rocket_3d.glb",
            "droid_companion_3d.glb"
        )
        val candidates = listOf(
            File("src/main/assets/models"),
            File("app/src/main/assets/models")
        )
        val dir = candidates.first { it.exists() && it.isDirectory }

        modelNames.forEach { name ->
            val file = File(dir, name)
            assertTrue("Missing Forma asset: $name", file.exists())
            val bytes = file.readBytes()
            assertTrue("Empty Forma GLB asset: $name", bytes.size > 1024)
            // glTF binary magic header "glTF" little-endian 0x46546C67
            val magic = (bytes[0].toInt() and 0xFF) or
                ((bytes[1].toInt() and 0xFF) shl 8) or
                ((bytes[2].toInt() and 0xFF) shl 16) or
                ((bytes[3].toInt() and 0xFF) shl 24)
            assertEquals("Invalid GLB magic on $name", 0x46546C67, magic)
            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            val jsonLen = buf.getInt(12)
            val jsonChunk = String(bytes, 20, minOf(jsonLen, bytes.size - 20), Charsets.UTF_8)
            assertTrue("Missing POSITION attribute on $name", jsonChunk.contains("\"POSITION\""))
            assertTrue("Missing smooth NORMAL attribute on $name", jsonChunk.contains("\"NORMAL\""))
        }
    }

    @Test
    fun formaMotionStyle_autoResolvesExpectedPresets() {
        assertEquals(FormaMotionStyle.EMBLEM_FLOAT, FormaMotionStyle.resolve("droidmaid_emblem.glb", FormaMotionStyle.AUTO))
        assertEquals(FormaMotionStyle.SCANNER_GYRO, FormaMotionStyle.resolve("holo_scanner_cube.glb", FormaMotionStyle.AUTO))
        assertEquals(FormaMotionStyle.CELEBRATION_ORBIT, FormaMotionStyle.resolve("celebration_orbital_badge.glb", FormaMotionStyle.AUTO))
        assertEquals(FormaMotionStyle.SHIELD_SWEEP, FormaMotionStyle.resolve("security_shield_3d.glb", FormaMotionStyle.AUTO))
        assertEquals(FormaMotionStyle.ROCKET_THRUST, FormaMotionStyle.resolve("storage_rocket_3d.glb", FormaMotionStyle.AUTO))
        assertEquals(FormaMotionStyle.COMPANION_ALIVE, FormaMotionStyle.resolve("droid_companion_3d.glb", FormaMotionStyle.AUTO))
    }
}
