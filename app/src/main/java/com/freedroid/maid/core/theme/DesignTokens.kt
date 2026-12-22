package com.freedroid.maid.core.theme

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Mandatory Single Source of Design Tokens (Global App UI/UX & Device Standards)
 *
 * Strictly enforces:
 * - Spacing scale ONLY {4, 8, 12, 16, 24, 32} dp
 * - Default Radius = 12.dp (24.dp top radius for bottom sheets)
 * - Fixed Type Scale ONLY {13, 14, 20, 28} sp
 * - Minimum interactive tap target >= 44 x 44 dp
 * - Responsive breakpoints: Compact < 360dp, Medium 360-599dp, Expanded >= 600dp
 */
object DesignTokens {

    object Spacing {
        val s4: Dp = 4.dp
        val s8: Dp = 8.dp
        val s12: Dp = 12.dp
        val s16: Dp = 16.dp
        val s24: Dp = 24.dp
        val s32: Dp = 32.dp
    }

    object Radius {
        val default: Dp = 12.dp
        val bottomSheetTop: Dp = 24.dp

        val cardShape = RoundedCornerShape(default)
        val buttonShape = RoundedCornerShape(default)
        val inputShape = RoundedCornerShape(default)
        val chipShape = RoundedCornerShape(default)
        val segmentedShape = RoundedCornerShape(default)
        val bottomSheetShape = RoundedCornerShape(
            topStart = bottomSheetTop,
            topEnd = bottomSheetTop,
            bottomStart = 0.dp,
            bottomEnd = 0.dp
        )
    }

    object Type {
        val label = 13.sp
        val body = 14.sp
        val title = 20.sp
        val hero = 28.sp
    }

    object TouchTarget {
        val minSize: Dp = 44.dp
    }

    object Breakpoint {
        val compactMax: Dp = 360.dp
        val mediumMax: Dp = 600.dp

        enum class WindowSize {
            COMPACT,
            MEDIUM,
            EXPANDED
        }

        fun resolve(maxWidth: Dp): WindowSize = when {
            maxWidth < compactMax -> WindowSize.COMPACT
            maxWidth < mediumMax -> WindowSize.MEDIUM
            else -> WindowSize.EXPANDED
        }
    }
}

@Composable
fun BoxWithConstraintsScope.windowBreakpoint(): DesignTokens.Breakpoint.WindowSize =
    DesignTokens.Breakpoint.resolve(maxWidth)
