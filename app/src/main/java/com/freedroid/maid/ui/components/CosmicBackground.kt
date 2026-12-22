package com.freedroid.maid.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.freedroid.maid.core.theme.PrismaTheme

enum class CosmicScene {
    HOME,
    SCANNER,
    STORAGE,
    PRIVACY,
    CELEBRATION,
    TOOLS,
    SETTINGS,
    DEFAULT
}

/**
 * Monolith Pro — Sculpted Studio Softbox Canvas
 *
 * Pure monochrome photographic lighting (zero neon color smog):
 * - True opaque OLED obsidian (#000000) / warm alabaster (#F5F5F7) base
 * - Single localized monochrome studio key-light confined to the upper 40% band
 *   (minimal fill-rate on PowerVR GE8322 GPUs; gives hero cards gallery depth)
 * - Whisper-quiet batched datum matrix drawn in a SINGLE Canvas.drawPoints call
 * - 0% idle CPU/GPU wakeups.
 */
@Composable
fun CosmicBackground(
    scene: CosmicScene,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val c = PrismaTheme.colors
    val studioCore = when {
        c.isDark && scene == CosmicScene.CELEBRATION -> Color(0xFF17221D) // Whisper sage studio bounce
        c.isDark && scene == CosmicScene.SCANNER -> Color(0xFF1C1C22)
        c.isDark -> Color(0xFF1A1A20)
        scene == CosmicScene.CELEBRATION -> Color(0xFFEAF3EE)
        else -> Color(0xFFFFFFFF)
    }
    val dotColor = if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val showStudio = scene == CosmicScene.HOME ||
        scene == CosmicScene.SCANNER ||
        scene == CosmicScene.CELEBRATION ||
        scene == CosmicScene.STORAGE ||
        scene == CosmicScene.PRIVACY
    val showMatrix = scene == CosmicScene.HOME ||
        scene == CosmicScene.SCANNER ||
        scene == CosmicScene.CELEBRATION ||
        scene == CosmicScene.PRIVACY

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.bgApp)
    ) {
        if (showStudio || showMatrix) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bandH = size.height * 0.40f

                if (showStudio) {
                    val keyCenter = if (scene == CosmicScene.CELEBRATION) {
                        Offset(size.width * 0.5f, size.height * 0.36f)
                    } else {
                        Offset(size.width * 0.5f, size.height * 0.06f)
                    }
                    val drawTop = if (scene == CosmicScene.CELEBRATION) 0f else 0f
                    val drawH = if (scene == CosmicScene.CELEBRATION) size.height * 0.72f else bandH
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(studioCore, Color.Transparent),
                            center = keyCenter,
                            radius = size.width * 0.92f
                        ),
                        topLeft = Offset(0f, drawTop),
                        size = Size(size.width, drawH)
                    )
                }

                if (showMatrix) {
                    val step = 24.dp.toPx()
                    val maxH = size.height * 0.28f
                    val cols = (size.width / step).toInt()
                    val rows = (maxH / step).toInt().coerceAtLeast(1)
                    val dotSize = 1.4.dp.toPx()
                    val pts = ArrayList<Offset>(cols * rows)

                    for (r in 1..rows) {
                        val y = r * step
                        for (col in 1..cols) {
                            pts.add(Offset(col * step, y))
                        }
                    }
                    if (pts.isNotEmpty()) {
                        drawPoints(
                            points = pts,
                            pointMode = PointMode.Points,
                            color = dotColor,
                            strokeWidth = dotSize,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        content()
    }
}
