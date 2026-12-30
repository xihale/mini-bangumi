package top.xihale.bangumi.mini.features.main.tab.profile.business

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionAction
import top.xihale.bangumi.mini.features.user.collection.ZenCollectionController
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * [ProfileViewModel] 收藏独立状态流隔离回归测试。
 */
class ProfileViewModelCollectionIsolationTest {

    private val frieren = ComposeSubject(
        id = 1L,
        name = "Sousou no Frieren",
        nameCn = "葬送的芙莉莲",
        type = SubjectType.ANIME,
        eps = 28,
        rating = ComposeRating(rank = 12, score = 8.9, total = 30000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = 9,
            epStatus = 5,
            comment = "神作",
            tags = persistentListOf("奇幻"),
            updatedAt = 1_700_000_300_000L,
        ),
    )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun collectionActionsAndSubjectUpdatesDoNotEmitRootProfileState() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = object : StubUserRepository() {},
            personalStateStore = personalStateStore,
        )
        val episodes = (1..28).map { index ->
            ComposeEpisode(
                id = 200L + index,
                sortOrder = index.toDouble(),
                episodeType = EpisodeType.TYPE_MAIN,
                collection = if (index <= 5) {
                    ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE)
                } else {
                    ComposeEpisode.EpCollection.Empty
                },
            )
        }
        val subjectRepository = object : StubSubjectRepository() {
            override suspend fun fetchMyCollectionSnapshot(
                @SubjectType subjectType: Int,
                @CollectionType collectionType: Int,
                forceRefresh: Boolean,
            ): Result<ComposeCollectionSnapshot> = Result.success(
                ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = subjectType,
                    collectionType = collectionType,
                    items = persistentListOf(frieren),
                    totalCount = 1,
                    lastSyncedAtMs = 1_700_000_500_000L,
                )
            )

            override suspend fun fetchSubjectAllEpisodes(
                subjectId: Long,
                @EpisodeType type: Int?,
            ): Result<List<ComposeEpisode>> = Result.success(episodes)

            override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
        }
        val collectionRepository = object : StubCollectionRepository() {
            override suspend fun submitUpdateUserEpisode(
                subjectId: Long,
                episodes: List<ComposeEpisode>,
                @CollectionEpisodeType type: Int,
            ): Result<Unit> = Result.success(Unit)
        }
        val multiLevelCache = NoOpMultiLevelCache()
        val viewModel = ProfileViewModel(
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            multiLevelCache = multiLevelCache,
            userManager = userManager,
            personalStateStore = personalStateStore,
        )
        viewModel.collectionController = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = multiLevelCache,
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
            computeDispatcher = Dispatchers.Default,
            ioDispatcher = Dispatchers.Default,
            keywordDebounceMs = 10L,
            progressDebounceMs = 10L,
        )

        val rootEmissions = mutableListOf<UiState<ProfileState>>()
        var observerJob: Job? = null
        try {
            viewModel.onEvent(ProfileEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeCollectionType(CollectionType.DOING)))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.filteredItems.map { it.id } == listOf(frieren.id)
            }

            delay(30)
            observerJob = launch(Dispatchers.Default) {
                viewModel.container.stateFlow.drop(1).collect { state ->
                    rootEmissions.add(state)
                }
            }
            delay(20)

            viewModel.onEvent(ProfileEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Frieren")))
            viewModel.onEvent(ProfileEvent.Action.OnCollectionAction(ZenCollectionAction.OnToggleHasComment))
            viewModel.onEvent(ProfileEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeSortField(CollectionSortField.RATE)))
            viewModel.onEvent(ProfileEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeViewMode(CollectionViewMode.DETAILED)))
            awaitCondition(pollMs = 5L) {
                val state = viewModel.collectionState.value
                state.query.keyword == "Frieren" &&
                    state.query.hasComment == true &&
                    state.query.sortField == CollectionSortField.RATE &&
                    state.viewMode == CollectionViewMode.DETAILED
            }

            viewModel.onEvent(
                ProfileEvent.Action.OnCollectionAction(
                    ZenCollectionAction.OnIncrementProgress(subject = frieren)
                )
            )
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.rawSnapshotItems.single().interest.epStatus == 6
            }
            // 等待防抖进度提交完成，避免提交回写覆盖后续 SubjectUpdated 验证事件
            delay(40)

            val updatedFrieren = frieren.copy(
                interest = frieren.interest.copy(epStatus = 6, comment = "个人页隔离验证"),
            )
            personalStateStore.emitSubjectUpdated(id = frieren.id, data = updatedFrieren, isMutation = true)
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.rawSnapshotItems.single().interest.comment == "个人页隔离验证"
            }

            delay(40)
            assertEquals(
                emptyList(),
                rootEmissions,
                "ProfileViewModel collection updates must not emit container.stateFlow",
            )
        } finally {
            observerJob?.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }
}
