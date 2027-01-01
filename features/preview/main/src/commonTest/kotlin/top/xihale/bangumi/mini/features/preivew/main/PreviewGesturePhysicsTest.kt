package top.xihale.bangumi.mini.features.preivew.main

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import top.xihale.bangumi.mini.shared.ui.component.navigation.CONTAINER_TRANSFORM_DURATION_MS
import top.xihale.bangumi.mini.shared.ui.component.navigation.CONTAINER_TRANSFORM_EXIT_DURATION_MS
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * 预览页拖拽阈值扣除、退出时长缩放与动态圆角形状单元测试。
 */
class PreviewGesturePhysicsTest {

    @Test
    fun `subtractTouchSlop returns zero at or below slop and preserves vector direction above slop`() {
        assertEquals(Offset.Zero, subtractTouchSlop(Offset.Zero, 24f))
        assertEquals(Offset.Zero, subtractTouchSlop(Offset(0f, 24f), 24f))
        assertEquals(Offset.Zero, subtractTouchSlop(Offset(10f, 10f), 24f))

        val vertical = subtractTouchSlop(Offset(0f, 25f), 24f)
        assertTrue(abs(vertical.x) < 1e-4f)
        assertTrue(abs(vertical.y - 1f) < 1e-4f)

        val diagonal = subtractTouchSlop(Offset(30f, 40f), 20f)
        // Original magnitude is 50; after subtracting 20, magnitude is 30 -> (18, 24)
        assertTrue(abs(diagonal.x - 18f) < 1e-4f)
        assertTrue(abs(diagonal.y - 24f) < 1e-4f)
        assertTrue(abs(hypot(diagonal.x, diagonal.y) - 30f) < 1e-4f)
    }

    @Test
    fun `preview dismiss durations align with shared container transform exit timing`() {
        assertEquals(CONTAINER_TRANSFORM_EXIT_DURATION_MS, ORIGIN_EXPAND_EXIT_DURATION_MS)
        assertEquals(CONTAINER_TRANSFORM_EXIT_DURATION_MS, FALLBACK_FADE_DURATION_MS)
        assertTrue(ORIGIN_EXPAND_EXIT_DURATION_MS <= CONTAINER_TRANSFORM_DURATION_MS)
        assertTrue(FALLBACK_FADE_DURATION_MS <= CONTAINER_TRANSFORM_DURATION_MS)
    }

    @Test
    fun `resolveScaledExitDurationMs scales proportionally with expandAnim value`() {
        assertEquals(0, resolveScaledExitDurationMs(420, 0f))
        assertEquals(0, resolveScaledExitDurationMs(420, 0.001f))
        assertEquals(420, resolveScaledExitDurationMs(420, 1f))
        assertEquals(210, resolveScaledExitDurationMs(420, 0.5f))
        assertEquals(1, resolveScaledExitDurationMs(420, 0.002f))
        assertEquals(420, resolveScaledExitDurationMs(420, 1.5f))

        assertEquals(0, resolveScaledExitDurationMs(ORIGIN_EXPAND_EXIT_DURATION_MS, 0f))
        assertEquals(0, resolveScaledExitDurationMs(ORIGIN_EXPAND_EXIT_DURATION_MS, 0.001f))
        assertEquals(220, resolveScaledExitDurationMs(ORIGIN_EXPAND_EXIT_DURATION_MS, 1f))
        assertEquals(110, resolveScaledExitDurationMs(ORIGIN_EXPAND_EXIT_DURATION_MS, 0.5f))
        assertEquals(1, resolveScaledExitDurationMs(ORIGIN_EXPAND_EXIT_DURATION_MS, 0.002f))
        assertEquals(220, resolveScaledExitDurationMs(ORIGIN_EXPAND_EXIT_DURATION_MS, 1.5f))
    }

    @Test
    fun `DynamicRoundedCornerShape reuses single instance and clamps radius to half min dimension`() {
        val shape = DynamicRoundedCornerShape()
        val density = Density(1f)
        val size = Size(100f, 200f)

        shape.radiusPx = 0f
        assertIs<Outline.Rectangle>(shape.createOutline(size, LayoutDirection.Ltr, density))

        shape.radiusPx = 16f
        val rounded = assertIs<Outline.Rounded>(shape.createOutline(size, LayoutDirection.Ltr, density))
        assertEquals(16f, rounded.roundRect.topLeftCornerRadius.x)
        assertEquals(16f, rounded.roundRect.topLeftCornerRadius.y)

        shape.radiusPx = 80f
        val clamped = assertIs<Outline.Rounded>(shape.createOutline(size, LayoutDirection.Ltr, density))
        assertEquals(50f, clamped.roundRect.topLeftCornerRadius.x)
        assertEquals(50f, clamped.roundRect.topLeftCornerRadius.y)
    }
}
