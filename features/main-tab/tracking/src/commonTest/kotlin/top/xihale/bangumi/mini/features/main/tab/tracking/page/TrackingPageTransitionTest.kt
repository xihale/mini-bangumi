package top.xihale.bangumi.mini.features.main.tab.tracking.page

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 追番页内容区离散状态分桶的单元测试。
 */
class TrackingPageTransitionTest {

    @Test
    fun resolveTrackingPageStateMapsFilterEmptyCategoryEmptyAndContent() {
        assertEquals(
            TrackingPageState.FILTER_EMPTY,
            resolveTrackingPageState(isEmpty = true, hasActiveFilters = true),
        )
        assertEquals(
            TrackingPageState.CATEGORY_EMPTY,
            resolveTrackingPageState(isEmpty = true, hasActiveFilters = false),
        )
        assertEquals(
            TrackingPageState.CONTENT,
            resolveTrackingPageState(isEmpty = false, hasActiveFilters = true),
        )
        assertEquals(
            TrackingPageState.CONTENT,
            resolveTrackingPageState(isEmpty = false, hasActiveFilters = false),
        )
    }
}
