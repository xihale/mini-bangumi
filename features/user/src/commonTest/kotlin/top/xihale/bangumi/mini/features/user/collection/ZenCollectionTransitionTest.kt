package top.xihale.bangumi.mini.features.user.collection

import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.IntOffset
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/**
 * 收藏主体区状态分桶与重排位移动画规则的单元测试。
 */
class ZenCollectionTransitionTest {

    @Test
    fun resolveZenCollectionBodyStateMapsLoadingErrorEmptyAndContent() {
        val sampleSubject = ComposeSubject(id = 1L, name = "Frieren")

        assertEquals(
            ZenCollectionBodyState.LOADING,
            resolveZenCollectionBodyState(
                ComposeZenCollectionState(
                    isLoading = true,
                    rawSnapshotItems = persistentListOf(),
                    filteredItems = persistentListOf(),
                )
            ),
        )

        assertEquals(
            ZenCollectionBodyState.ERROR,
            resolveZenCollectionBodyState(
                ComposeZenCollectionState(
                    isLoading = false,
                    uiError = UiError.Text("network error"),
                    rawSnapshotItems = persistentListOf(),
                    filteredItems = persistentListOf(),
                )
            ),
        )

        assertEquals(
            ZenCollectionBodyState.EMPTY,
            resolveZenCollectionBodyState(
                ComposeZenCollectionState(
                    isLoading = false,
                    rawSnapshotItems = persistentListOf(sampleSubject),
                    filteredItems = persistentListOf(),
                )
            ),
        )

        assertEquals(
            ZenCollectionBodyState.CONTENT,
            resolveZenCollectionBodyState(
                ComposeZenCollectionState(
                    isLoading = true,
                    rawSnapshotItems = persistentListOf(sampleSubject),
                    filteredItems = persistentListOf(sampleSubject),
                )
            ),
        )
    }

    @Test
    fun resolveZenCollectionItemPlacementSpecDisablesPlacementWhenReducedMotionActive() {
        val spatialSpec = spring<IntOffset>()
        assertSame(
            spatialSpec,
            resolveZenCollectionItemPlacementSpec(
                reducedMotion = false,
                defaultSpatialSpec = spatialSpec,
            ),
        )
        assertNull(
            resolveZenCollectionItemPlacementSpec(
                reducedMotion = true,
                defaultSpatialSpec = spatialSpec,
            ),
        )
    }
}
