package top.xihale.bangumi.mini.shared.ui.component.pager

import androidx.compose.foundation.lazy.LazyListItemInfo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class BgmPagerTest {

    private data class FakeLazyListItemInfo(
        override val index: Int,
        override val offset: Int,
        override val size: Int,
        override val key: Any = index,
        override val contentType: Any? = null,
    ) : LazyListItemInfo

    @Test
    fun resolveZenPagerOffsetClampsAcrossBounds() {
        assertEquals(0f, resolveZenPagerOffset(0, -0.3f, 4), 1e-6f)
        assertEquals(0f, resolveZenPagerOffset(0, 0f, 4), 1e-6f)
        assertEquals(0.4f, resolveZenPagerOffset(0, 0.4f, 4), 1e-6f)
        assertEquals(1.75f, resolveZenPagerOffset(2, -0.25f, 4), 1e-6f)
        assertEquals(3f, resolveZenPagerOffset(3, 0.35f, 4), 1e-6f)
        assertEquals(0f, resolveZenPagerOffset(0, 0.5f, 1), 1e-6f)
        assertEquals(0f, resolveZenPagerOffset(0, 0.5f, 0), 1e-6f)
    }

    @Test
    fun resolveZenPillIndicatorLeftXInterpolatesContinuouslyBetweenVariableWidthTabs() {
        val visibleItems = listOf(
            FakeLazyListItemInfo(index = 0, offset = 0, size = 80),
            FakeLazyListItemInfo(index = 1, offset = 92, size = 120),
            FakeLazyListItemInfo(index = 2, offset = 224, size = 100),
        )
        val beforePadding = 16
        val indicatorWidth = 30f
        val viewportWidth = 400f

        // Tab 0 center = 16 + 0 + 40 = 56 -> leftX = 41
        // Tab 1 center = 16 + 92 + 60 = 168 -> leftX = 153
        // Tab 2 center = 16 + 224 + 50 = 290 -> leftX = 275
        assertEquals(
            41f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 0f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
        assertEquals(
            69f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 0.25f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
        assertEquals(
            97f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 0.5f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
        assertEquals(
            125f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 0.75f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
        assertEquals(
            153f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 1f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
        assertEquals(
            214f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 1.5f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
        assertEquals(
            275f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 2f,
                    tabCount = 3,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = beforePadding,
                    viewportWidthPx = viewportWidth,
                    indicatorWidthPx = indicatorWidth,
                )
            ),
            1e-4f,
        )
    }

    @Test
    fun resolveZenPillIndicatorLeftXFallsBackWhenOneEndpointIsOffscreen() {
        val visibleItems = listOf(
            FakeLazyListItemInfo(index = 1, offset = 0, size = 100),
            FakeLazyListItemInfo(index = 2, offset = 112, size = 100),
        )
        // Floor item (index 0) is scrolled offscreen -> falls back to ceil item (index 1).
        // Tab 1 center = 16 + 0 + 50 = 66 -> leftX = 51
        assertEquals(
            51f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 0.4f,
                    tabCount = 4,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = 16,
                    viewportWidthPx = 300f,
                    indicatorWidthPx = 30f,
                )
            ),
            1e-4f,
        )

        // Ceil item (index 3) is scrolled offscreen -> falls back to floor item (index 2).
        // Tab 2 center = 16 + 112 + 50 = 178 -> leftX = 163
        assertEquals(
            163f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 2.6f,
                    tabCount = 4,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = 16,
                    viewportWidthPx = 300f,
                    indicatorWidthPx = 30f,
                )
            ),
            1e-4f,
        )
    }

    @Test
    fun resolveZenPillIndicatorLeftXReturnsNullWhenBothEndpointsOffscreenOrInvalid() {
        val visibleItems = listOf(
            FakeLazyListItemInfo(index = 2, offset = 0, size = 100),
            FakeLazyListItemInfo(index = 3, offset = 112, size = 100),
        )

        assertNull(
            resolveZenPillIndicatorLeftX(
                pageOffset = 0.5f,
                tabCount = 4,
                visibleItems = visibleItems,
                beforeContentPaddingPx = 16,
                viewportWidthPx = 300f,
                indicatorWidthPx = 30f,
            )
        )
        assertNull(
            resolveZenPillIndicatorLeftX(
                pageOffset = Float.NaN,
                tabCount = 4,
                visibleItems = visibleItems,
                beforeContentPaddingPx = 16,
                viewportWidthPx = 300f,
                indicatorWidthPx = 30f,
            )
        )
        assertNull(
            resolveZenPillIndicatorLeftX(
                pageOffset = 0f,
                tabCount = 0,
                visibleItems = visibleItems,
                beforeContentPaddingPx = 16,
                viewportWidthPx = 300f,
                indicatorWidthPx = 30f,
            )
        )
        assertNull(
            resolveZenPillIndicatorLeftX(
                pageOffset = 0f,
                tabCount = 4,
                visibleItems = emptyList(),
                beforeContentPaddingPx = 16,
                viewportWidthPx = 300f,
                indicatorWidthPx = 30f,
            )
        )
    }

    @Test
    fun resolveZenPillIndicatorLeftXClampsOutOfRangeOffsetsAndMirrorsRtl() {
        val visibleItems = listOf(
            FakeLazyListItemInfo(index = 0, offset = 0, size = 80),
            FakeLazyListItemInfo(index = 1, offset = 92, size = 80),
        )

        // Clamped below 0 -> tab 0 center = 16 + 0 + 40 = 56 -> leftX = 41
        assertEquals(
            41f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = -0.8f,
                    tabCount = 2,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = 16,
                    viewportWidthPx = 400f,
                    indicatorWidthPx = 30f,
                )
            ),
            1e-4f,
        )

        // Clamped above lastIndex -> tab 1 center = 16 + 92 + 40 = 148 -> leftX = 133
        assertEquals(
            133f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 5f,
                    tabCount = 2,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = 16,
                    viewportWidthPx = 400f,
                    indicatorWidthPx = 30f,
                )
            ),
            1e-4f,
        )

        // RTL: tab 0 centerFromStart = 56 -> centerX = 400 - 56 = 344 -> leftX = 329
        assertEquals(
            329f,
            assertNotNull(
                resolveZenPillIndicatorLeftX(
                    pageOffset = 0f,
                    tabCount = 2,
                    visibleItems = visibleItems,
                    beforeContentPaddingPx = 16,
                    viewportWidthPx = 400f,
                    indicatorWidthPx = 30f,
                    isRtl = true,
                )
            ),
            1e-4f,
        )
    }
}
