package top.xihale.bangumi.mini.features.user.collection

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 验证将 [ComposeZenCollectionState] 拆分为独立 [StateFlow] 后，
 * 收藏搜索输入与行内 `+1` 进度更新仅触发收藏 Tab 重组，根脚手架、头部与兄弟 Tab 重组次数保持为零。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectionRecompositionIsolationTest {

    @Test
    fun collectionKeywordAndProgressUpdatesDoNotRecomposeRootHeaderOrSiblingTabs() = runTest {
        val initialSubject = ComposeSubject(
            id = 10L,
            name = "Sousou no Frieren",
            nameCn = "葬送的芙莉莲",
            type = SubjectType.ANIME,
            eps = 28,
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                epStatus = 5,
            ),
        )
        val rootStateFlow = MutableStateFlow(
            UiState(
                data = UserState(
                    username = "xihale",
                    user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
                ),
            )
        )
        val collectionStateFlow = MutableStateFlow(
            ComposeZenCollectionState(
                rawSnapshotItems = persistentListOf(initialSubject),
                filteredItems = persistentListOf(initialSubject),
            )
        )

        var routeRecompositions = 0
        var scaffoldRecompositions = 0
        var headerRecompositions = 0
        var siblingTabRecompositions = 0
        var collectionTabRecompositions = 0
        var observedCollectionState = collectionStateFlow.value

        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val frameClock = BroadcastFrameClock()
        val recomposer = Recomposer(testDispatcher + frameClock)
        val recomposerJob = launch(context = testDispatcher + frameClock, start = CoroutineStart.UNDISPATCHED) {
            recomposer.runRecomposeAndApplyChanges()
        }
        val composition = Composition(NoOpApplier(), recomposer)

        var frameTimeNanos = 0L
        fun flushComposition() {
            advanceUntilIdle()
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            while (frameClock.hasAwaiters) {
                frameTimeNanos += 16_000_000L
                frameClock.sendFrame(frameTimeNanos)
                advanceUntilIdle()
                Snapshot.sendApplyNotifications()
                advanceUntilIdle()
            }
        }

        try {
            composition.setContent {
                UserRouteHarness(
                    rootStateFlow = rootStateFlow,
                    collectionStateFlow = collectionStateFlow,
                    onRouteRecompose = { routeRecompositions++ },
                    onScaffoldRecompose = { scaffoldRecompositions++ },
                    onHeaderRecompose = { headerRecompositions++ },
                    onSiblingTabRecompose = { siblingTabRecompositions++ },
                    onCollectionTabRecompose = { state ->
                        collectionTabRecompositions++
                        observedCollectionState = state
                    },
                )
            }
            flushComposition()

            assertEquals(1, routeRecompositions)
            assertEquals(1, scaffoldRecompositions)
            assertEquals(1, headerRecompositions)
            assertEquals(1, siblingTabRecompositions)
            assertEquals(1, collectionTabRecompositions)

            // 1. 模拟搜索关键词连续输入：仅收藏 Tab 重组
            collectionStateFlow.value = collectionStateFlow.value.copy(
                query = ComposeCollectionQuery(keyword = "F"),
            )
            flushComposition()

            collectionStateFlow.value = collectionStateFlow.value.copy(
                query = ComposeCollectionQuery(keyword = "Frieren"),
            )
            flushComposition()

            assertEquals(1, routeRecompositions)
            assertEquals(1, scaffoldRecompositions)
            assertEquals(1, headerRecompositions)
            assertEquals(1, siblingTabRecompositions)
            assertEquals(3, collectionTabRecompositions)
            assertEquals("Frieren", observedCollectionState.query.keyword)

            // 2. 模拟行内 +1 进度推进：仅收藏 Tab 重组
            val incrementedSubject = initialSubject.copy(
                interest = initialSubject.interest.copy(epStatus = 6),
            )
            collectionStateFlow.value = collectionStateFlow.value.copy(
                rawSnapshotItems = persistentListOf(incrementedSubject),
                filteredItems = persistentListOf(incrementedSubject),
            )
            flushComposition()

            assertEquals(1, routeRecompositions)
            assertEquals(1, scaffoldRecompositions)
            assertEquals(1, headerRecompositions)
            assertEquals(1, siblingTabRecompositions)
            assertEquals(4, collectionTabRecompositions)
            assertEquals(6, observedCollectionState.filteredItems.single().interest.epStatus)

            recomposer.cancel()
            recomposerJob.cancel()
        } finally {
            composition.dispose()
            Dispatchers.resetMain()
        }
    }
}

@Composable
private fun UserRouteHarness(
    rootStateFlow: StateFlow<UiState<UserState>>,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    onRouteRecompose: () -> Unit,
    onScaffoldRecompose: () -> Unit,
    onHeaderRecompose: () -> Unit,
    onSiblingTabRecompose: () -> Unit,
    onCollectionTabRecompose: (ComposeZenCollectionState) -> Unit,
) {
    onRouteRecompose()
    val uiState by rootStateFlow.collectAsState()
    ScaffoldHostHarness(
        uiState = uiState,
        collectionStateFlow = collectionStateFlow,
        onScaffoldRecompose = onScaffoldRecompose,
        onHeaderRecompose = onHeaderRecompose,
        onSiblingTabRecompose = onSiblingTabRecompose,
        onCollectionTabRecompose = onCollectionTabRecompose,
    )
}

@Composable
private fun ScaffoldHostHarness(
    uiState: UiState<UserState>,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    onScaffoldRecompose: () -> Unit,
    onHeaderRecompose: () -> Unit,
    onSiblingTabRecompose: () -> Unit,
    onCollectionTabRecompose: (ComposeZenCollectionState) -> Unit,
) {
    onScaffoldRecompose()
    HeaderHarness(state = uiState.data, onRecompose = onHeaderRecompose)
    SiblingTabHarness(state = uiState.data, onRecompose = onSiblingTabRecompose)
    CollectionTabHarness(
        state = uiState.data,
        collectionStateFlow = collectionStateFlow,
        onRecompose = onCollectionTabRecompose,
    )
}

@Composable
private fun HeaderHarness(
    state: UserState,
    onRecompose: () -> Unit,
) {
    state.user.nickname
    onRecompose()
}

@Composable
private fun SiblingTabHarness(
    state: UserState,
    onRecompose: () -> Unit,
) {
    state.username
    onRecompose()
}

@Composable
private fun CollectionTabHarness(
    state: UserState,
    collectionStateFlow: StateFlow<ComposeZenCollectionState>,
    onRecompose: (ComposeZenCollectionState) -> Unit,
) {
    state.username
    val collectionState by collectionStateFlow.collectAsState()
    onRecompose(collectionState)
}

private class NoOpApplier : AbstractApplier<Unit>(Unit) {
    override fun insertBottomUp(index: Int, instance: Unit) = Unit
    override fun insertTopDown(index: Int, instance: Unit) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
    override fun remove(index: Int, count: Int) = Unit
}
