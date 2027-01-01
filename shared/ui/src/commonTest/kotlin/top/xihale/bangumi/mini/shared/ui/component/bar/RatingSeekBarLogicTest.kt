package top.xihale.bangumi.mini.shared.ui.component.bar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * [RatingSeekBar] 评分步进计算、边界防护与拖拽去重单元测试。
 */
class RatingSeekBarLogicTest {

    @Test
    fun resolveSeekBarRatingGuardsZeroOrNegativeWidthAndStars() {
        assertNull(resolveSeekBarRating(positionX = 50f, widthPx = 0, stars = 5))
        assertNull(resolveSeekBarRating(positionX = 50f, widthPx = -100, stars = 5))
        assertNull(resolveSeekBarRating(positionX = 50f, widthPx = 200, stars = 0))
        assertNull(resolveSeekBarRating(positionX = 50f, widthPx = 200, stars = -3))
    }

    @Test
    fun resolveSeekBarRatingUsesFloatDivisionAndClampsRange() {
        // 104 / 5 浮点为 20.8f（而非整数 20），x = 104 应精确映射到满分 10
        assertEquals(0, resolveSeekBarRating(positionX = -20f, widthPx = 104, stars = 5))
        assertEquals(0, resolveSeekBarRating(positionX = 0f, widthPx = 104, stars = 5))
        assertEquals(5, resolveSeekBarRating(positionX = 52f, widthPx = 104, stars = 5))
        assertEquals(10, resolveSeekBarRating(positionX = 104f, widthPx = 104, stars = 5))
        assertEquals(10, resolveSeekBarRating(positionX = 500f, widthPx = 104, stars = 5))
    }

    @Test
    fun resolveNextEmittedRatingDeduplicatesUnchangedSteps() {
        val emitted = mutableListOf<Int>()
        var lastRating: Int? = 0

        // 在同一分值刻度内移动多个像素不重复回调
        listOf(1f, 2f, 4f, 11f, 12f, 14f, 21f, 23f, 100f, 100f).forEach { x ->
            val next = resolveNextEmittedRating(
                lastEmittedRating = lastRating,
                positionX = x,
                widthPx = 100,
                stars = 5,
            )
            if (next != null) {
                lastRating = next
                emitted.add(next)
            }
        }

        assertEquals(listOf(1, 2, 10), emitted)
    }

    @Test
    fun resolveNextEmittedRatingReturnsNullForInvalidDimensions() {
        assertNull(
            resolveNextEmittedRating(
                lastEmittedRating = 4,
                positionX = 30f,
                widthPx = 0,
                stars = 5,
            ),
        )
        assertNull(
            resolveNextEmittedRating(
                lastEmittedRating = 4,
                positionX = 30f,
                widthPx = 100,
                stars = 0,
            ),
        )
    }
}
