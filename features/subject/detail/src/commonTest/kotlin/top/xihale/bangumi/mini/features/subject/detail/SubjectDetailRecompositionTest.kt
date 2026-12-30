package top.xihale.bangumi.mini.features.subject.detail

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailHeaderSlice
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePlatform
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.Airtime
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRecommendation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmBlurredHeaderScrim
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * 验证条目详情头部切片 [SubjectDetailHeaderSlice]、固定遮罩 [SubjectDetailHeaderScrim] 与
 * ID-only 标签页（如推荐页）在次要数据与收藏状态更新时跳过多余 Compose 重组。
 */
class SubjectDetailRecompositionTest {

    @Test
    fun headerSliceAndIdOnlyTabSkipRecompositionAcrossSecondaryStateUpdates() = runBlocking {
        val baseSubject = ComposeSubject(
            id = 42L,
            type = SubjectType.ANIME,
            name = "Sousou no Frieren",
            nameCn = "葬送的芙莉莲",
            images = ComposeImages(
                medium = "https://example.com/medium.jpg",
                large = "https://example.com/large.jpg",
            ),
            rating = ComposeRating(rank = 12, score = 8.9),
            airtime = Airtime(date = "2023-09-29"),
            platform = ComposePlatform(id = 1L, typeCN = "TV"),
        )
        var state by mutableStateOf(
            SubjectDetailState(
                id = 42L,
                subject = baseSubject,
            ),
        )

        var beforeHeaderCount = 0
        var afterHeaderCount = 0
        var beforeRecommendationCount = 0
        var afterRecommendationCount = 0

        val onNavUp: () -> Unit = {}
        val onNavScreen: (Screen) -> Unit = {}

        val frameClock = BroadcastFrameClock()
        val recomposer = Recomposer(coroutineContext + frameClock)
        val recomposerJob = launch(frameClock, start = CoroutineStart.UNDISPATCHED) {
            recomposer.runRecomposeAndApplyChanges()
        }
        val composition = Composition(NoOpApplier(), recomposer)

        var frameTimeNanos = 0L
        suspend fun advanceFrame() {
            Snapshot.sendApplyNotifications()
            yield()
            frameTimeNanos += 16_000_000L
            frameClock.sendFrame(frameTimeNanos)
            yield()
        }

        try {
            composition.setContent {
                val currentState = state
                // 模拟重构前：直接传递完整 SubjectDetailState、内联 Scrim 与未记忆化回调
                LegacyWholeStateHeader(
                    state = currentState,
                    scrim = BgmBlurredHeaderScrim.Adaptive(
                        stops = listOf(0f to 0.28f, 0.6f to 0.44f, 1f to 0.56f),
                    ),
                    onUiEvent = { event ->
                        when (event) {
                            is SubjectDetailEvent.UI.OnNavUp -> onNavUp()
                            is SubjectDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
                            else -> Unit
                        }
                    },
                    onComposed = { beforeHeaderCount += 1 },
                )
                LegacyWholeStateRecommendationTab(
                    state = currentState,
                    onUiEvent = { event ->
                        when (event) {
                            is SubjectDetailEvent.UI.OnNavUp -> onNavUp()
                            is SubjectDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
                            else -> Unit
                        }
                    },
                    onComposed = { beforeRecommendationCount += 1 },
                )

                // 重构后：窄不可变切片 + 顶层常量 Scrim + remember 稳定化回调 + 纯 subjectId
                val stableOnUiEvent = remember(onNavUp, onNavScreen) {
                    { event: SubjectDetailEvent.UI ->
                        when (event) {
                            is SubjectDetailEvent.UI.OnNavUp -> onNavUp()
                            is SubjectDetailEvent.UI.OnNavScreen -> onNavScreen(event.screen)
                            else -> Unit
                        }
                    }
                }
                val onAfterHeaderComposed = remember { { afterHeaderCount += 1 } }
                val onAfterRecommendationComposed = remember { { afterRecommendationCount += 1 } }
                ScopedHeaderSliceProbe(
                    header = currentState.toHeaderSlice(),
                    scrim = SubjectDetailHeaderScrim,
                    onUiEvent = stableOnUiEvent,
                    onComposed = onAfterHeaderComposed,
                )
                ScopedRecommendationTabProbe(
                    subjectId = currentState.id,
                    onUiEvent = stableOnUiEvent,
                    onComposed = onAfterRecommendationComposed,
                )
            }
            advanceFrame()

            assertEquals(1, beforeHeaderCount)
            assertEquals(1, afterHeaderCount)
            assertEquals(1, beforeRecommendationCount)
            assertEquals(1, afterRecommendationCount)

            val initialHeaderSlice = state.toHeaderSlice()

            // 模拟次要区块到达与收藏状态变更（9 次与头部/ID 无关的更新）
            val secondaryMutations: List<(SubjectDetailState) -> SubjectDetailState> = listOf(
                { it.copy(subject = it.subject.copy(episodes = persistentListOf(ComposeEpisode(id = 1L, name = "EP1")))) },
                {
                    it.copy(
                        subject = it.subject.copy(webInfo = ComposeSubjectWebInfo(shortInfo = "TV / 2023")),
                        myTags = persistentListOf(ComposeTag(name = "奇幻", count = 5)),
                    )
                },
                { it.copy(characters = persistentListOf(ComposeMonoDisplay(type = 1))) },
                {
                    it.copy(
                        related = persistentListOf(
                            ComposeSubjectRelation(subject = ComposeSubject(id = 20L, nameCn = "原作")),
                        ),
                    )
                },
                {
                    it.copy(
                        recommendations = persistentListOf(
                            ComposeSubjectRecommendation(
                                subject = ComposeSubject(id = 101L, nameCn = "迷宫饭"),
                                sim = 0.9,
                                count = 12,
                            ),
                        ),
                    )
                },
                {
                    it.copy(
                        parade = ComposeParade(
                            litePoints = persistentListOf(ComposeParade.LitePoint(id = "p1", name = "巡礼点")),
                        ),
                    )
                },
                {
                    it.copy(
                        photo = ComposeDoubanPhoto(doubanMediaId = "db-42", doubanMediaType = "tv"),
                        previewLoading = LoadingState.NotLoading,
                    )
                },
                {
                    it.copy(
                        subject = it.subject.copy(
                            interest = ComposeSubjectInterest(type = CollectionType.DOING, rate = 9, epStatus = 4),
                        ),
                    )
                },
                { it.copy(loading = LoadingState.Loading) },
            )

            secondaryMutations.forEach { mutate ->
                state = mutate(state)
                assertEquals(initialHeaderSlice, state.toHeaderSlice())
                advanceFrame()
            }

            // 重构前：每次次要更新均迫使头部和推荐标签页重组
            assertEquals(1 + secondaryMutations.size, beforeHeaderCount)
            assertEquals(1 + secondaryMutations.size, beforeRecommendationCount)

            // 重构后：0 次额外重组
            assertEquals(1, afterHeaderCount, "Expected zero extra header recompositions on secondary/collection updates")
            assertEquals(1, afterRecommendationCount, "Expected zero extra recommendation tab recompositions")

            // 当头部真实字段变更（评分变化）时，头部应正常重组，而 ID-only 推荐标签页仍不重组
            state = state.copy(subject = state.subject.copy(rating = state.subject.rating.copy(score = 9.2)))
            assertNotEquals(initialHeaderSlice, state.toHeaderSlice())
            advanceFrame()

            assertEquals(2, afterHeaderCount, "Expected header to recompose when a real header field changes")
            assertEquals(1, afterRecommendationCount, "Expected ID-only tab to skip even when header metadata changes")
            assertTrue(beforeHeaderCount > afterHeaderCount)
            assertTrue(beforeRecommendationCount > afterRecommendationCount)
        } finally {
            composition.dispose()
            recomposer.cancel()
            recomposerJob.cancel()
        }
    }
}

@Composable
private fun LegacyWholeStateHeader(
    state: SubjectDetailState,
    scrim: BgmBlurredHeaderScrim,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onComposed: () -> Unit,
) {
    // 读取完整 state 与 scrim，复现重构前传参模式
    val title = state.subject.displayName
    val scrimRef = scrim
    val callbackRef = onUiEvent
    SideEffect {
        check(title.length >= 0 && scrimRef === scrim && callbackRef === onUiEvent)
        onComposed()
    }
}

@Composable
private fun LegacyWholeStateRecommendationTab(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onComposed: () -> Unit,
) {
    val subjectId = state.id
    val callbackRef = onUiEvent
    SideEffect {
        check(subjectId >= 0L && callbackRef === onUiEvent)
        onComposed()
    }
}

@Composable
private fun ScopedHeaderSliceProbe(
    header: SubjectDetailHeaderSlice,
    scrim: BgmBlurredHeaderScrim,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onComposed: () -> Unit,
) {
    val title = header.displayName
    val scrimRef = scrim
    val callbackRef = onUiEvent
    SideEffect {
        check(title.length >= 0 && scrimRef === scrim && callbackRef === onUiEvent)
        onComposed()
    }
}

@Composable
private fun ScopedRecommendationTabProbe(
    subjectId: Long,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onComposed: () -> Unit,
) {
    val callbackRef = onUiEvent
    SideEffect {
        check(subjectId >= 0L && callbackRef === onUiEvent)
        onComposed()
    }
}

private class NoOpApplier : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) = Unit
    override fun insertBottomUp(index: Int, instance: Unit) = Unit
    override fun remove(index: Int, count: Int) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
}
