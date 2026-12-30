package top.xihale.bangumi.mini.features.user.collection

import androidx.lifecycle.viewModelScope
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.user.business.FakeTimeMachineStringResolver
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.features.user.business.UserViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.putProto
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.TestUserManagerFactory
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [UserViewModel] 与 [ZenCollectionController] 后台计算卸载、防抖取消与并发序列号防覆盖单元测试。
 */
class ZenCollectionCoordinationTest {

    private val frieren = ComposeSubject(
        id = 1L,
        name = "Sousou no Frieren",
        nameCn = "葬送的芙莉莲",
        type = SubjectType.ANIME,
        rating = ComposeRating(rank = 12, score = 8.9, total = 30000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 9,
            comment = "神作",
            tags = persistentListOf("奇幻"),
            updatedAt = 1_700_000_300_000L,
        ),
    )

    private val cowboyBebop = ComposeSubject(
        id = 2L,
        name = "Cowboy Bebop",
        nameCn = "星际牛仔",
        type = SubjectType.ANIME,
        rating = ComposeRating(rank = 5, score = 9.1, total = 25000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 10,
            comment = "太空歌剧",
            tags = persistentListOf("科幻"),
            updatedAt = 1_700_000_200_000L,
        ),
    )

    private val doingAnime = ComposeSubject(
        id = 3L,
        name = "Dungeon Meshi",
        nameCn = "迷宫饭",
        type = SubjectType.ANIME,
        rating = ComposeRating(rank = 30, score = 8.5, total = 12000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DOING,
            rate = 8,
            comment = "好吃",
            tags = persistentListOf("美食"),
            updatedAt = 1_700_000_400_000L,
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
    fun rapidKeywordChangesUpdateQueryImmediatelyCancelSupersededJobsAndApplyOnlyLatestResult() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = createStubUserRepository(),
            personalStateStore = personalStateStore,
        )
        val subjectRepository = FakeCollectionSubjectRepository(
            snapshots = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(frieren, cowboyBebop),
                    totalCount = 2,
                    lastSyncedAtMs = 1_700_000_500_000L,
                ),
            ),
        )
        val multiLevelCache = NoOpMultiLevelCache()
        try {
            val viewModel = UserViewModel(
                args = Screen.UserDetail(username = "xihale"),
                multiLevelCache = multiLevelCache,
                userRepository = createStubUserRepository(),
                subjectRepository = subjectRepository,
                collectionRepository = StubCollectionRepository(),
                personalStateStore = personalStateStore,
                userManager = userManager,
            )
            viewModel.timeMachineStringResolver = FakeTimeMachineStringResolver
            viewModel.collectionController = ZenCollectionController(
                subjectRepository = subjectRepository,
                multiLevelCache = multiLevelCache,
                computeDispatcher = Dispatchers.Default,
                keywordDebounceMs = 80L,
            )

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.EnsureLoaded("xihale")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.filteredItems.map { it.id } == listOf(1L, 2L)
            }

            // 连续快速输入关键词：UI 状态中的 query.keyword 必须立即更新，且前序在途检索任务必须被取消
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Cowboy")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.query.keyword == "Cowboy" &&
                    viewModel.collectionQueryJob != null
            }
            val firstJob = viewModel.collectionQueryJob

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("NonExistent")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.query.keyword == "NonExistent" &&
                    firstJob?.isCancelled == true &&
                    viewModel.collectionQueryJob != null &&
                    viewModel.collectionQueryJob !== firstJob
            }
            val secondJob = viewModel.collectionQueryJob

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Frieren")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.query.keyword == "Frieren" &&
                    secondJob?.isCancelled == true
            }

            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.filteredItems.map { it.id } == listOf(frieren.id)
            }
            // 等待可能的残留协程
            delay(30)
            val finalCollection = viewModel.collectionState.value
            assertEquals("Frieren", finalCollection.query.keyword)
            assertEquals(listOf(frieren.id), finalCollection.filteredItems.map { it.id })
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun subjectUpdateCancelsInFlightQueryAndIncrementallyUpdatesIndexAndFacets() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = createStubUserRepository(),
            personalStateStore = personalStateStore,
        )
        val subjectRepository = FakeCollectionSubjectRepository(
            snapshots = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(frieren, cowboyBebop),
                    totalCount = 2,
                    lastSyncedAtMs = 1_700_000_500_000L,
                ),
            ),
        )
        val multiLevelCache = NoOpMultiLevelCache()
        try {
            val viewModel = UserViewModel(
                args = Screen.UserDetail(username = "xihale"),
                multiLevelCache = multiLevelCache,
                userRepository = createStubUserRepository(),
                subjectRepository = subjectRepository,
                collectionRepository = StubCollectionRepository(),
                personalStateStore = personalStateStore,
                userManager = userManager,
            )
            viewModel.timeMachineStringResolver = FakeTimeMachineStringResolver
            viewModel.collectionController = ZenCollectionController(
                subjectRepository = subjectRepository,
                multiLevelCache = multiLevelCache,
                computeDispatcher = Dispatchers.Default,
                keywordDebounceMs = 200L,
            )

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.EnsureLoaded("xihale")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.rawSnapshotItems.size == 2
            }

            // 启动一个防抖中的关键词检索，然后立即触发条目变更事件
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("二刷")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.query.keyword == "二刷" &&
                    viewModel.collectionQueryJob != null
            }
            val inFlightKeywordJob = viewModel.collectionQueryJob

            val updatedFrieren = frieren.copy(
                interest = frieren.interest.copy(
                    rate = 10,
                    comment = "二刷神作",
                    tags = persistentListOf("二刷", "奇幻"),
                ),
            )
            personalStateStore.emitSubjectUpdated(id = frieren.id, data = updatedFrieren, isMutation = true)
            awaitCondition(pollMs = 5L) {
                val collection = viewModel.collectionState.value
                inFlightKeywordJob?.isCancelled == true &&
                    collection.filteredItems.map { it.id } == listOf(frieren.id) &&
                    collection.facets.tags.any { it.name == "二刷" && it.isUserTag }
            }

            assertTrue(inFlightKeywordJob?.isCancelled == true)
            val collection = viewModel.collectionState.value
            assertEquals(listOf(frieren.id), collection.filteredItems.map { it.id })
            assertEquals(10, collection.rawSnapshotItems.first { it.id == frieren.id }.interest.rate)
            assertTrue(collection.facets.tags.any { it.name == "二刷" && it.isUserTag })
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun switchingCollectionTypeCancelsInFlightQueryAndLoadsTargetSnapshotCleanly() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = createStubUserRepository(),
            personalStateStore = personalStateStore,
        )
        val subjectRepository = FakeCollectionSubjectRepository(
            snapshots = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(frieren, cowboyBebop),
                    totalCount = 2,
                    lastSyncedAtMs = 1_700_000_500_000L,
                ),
                (SubjectType.ANIME to CollectionType.DOING) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DOING,
                    items = persistentListOf(doingAnime),
                    totalCount = 1,
                    lastSyncedAtMs = 1_700_000_600_000L,
                ),
            ),
        )
        val multiLevelCache = NoOpMultiLevelCache()
        try {
            val viewModel = UserViewModel(
                args = Screen.UserDetail(username = "xihale"),
                multiLevelCache = multiLevelCache,
                userRepository = createStubUserRepository(),
                subjectRepository = subjectRepository,
                collectionRepository = StubCollectionRepository(),
                personalStateStore = personalStateStore,
                userManager = userManager,
            )
            viewModel.timeMachineStringResolver = FakeTimeMachineStringResolver
            viewModel.collectionController = ZenCollectionController(
                subjectRepository = subjectRepository,
                multiLevelCache = multiLevelCache,
                computeDispatcher = Dispatchers.Default,
                keywordDebounceMs = 200L,
            )

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.EnsureLoaded("xihale")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.filteredItems.map { it.id } == listOf(1L, 2L)
            }

            // 触发防抖检索后立即切换收藏状态维度
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Cowboy")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.query.keyword == "Cowboy" &&
                    viewModel.collectionQueryJob != null
            }
            val previousQueryJob = viewModel.collectionQueryJob

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeCollectionType(CollectionType.DOING)))
            val expectedDoingKey = ComposeZenCollectionState.snapshotKey("xihale", SubjectType.ANIME, CollectionType.DOING)
            awaitCondition(pollMs = 5L) {
                previousQueryJob?.isCancelled == true &&
                    viewModel.collectionState.value.loadedKey == expectedDoingKey
            }
            assertTrue(previousQueryJob?.isCancelled == true)

            // 清除关键词以查看 DOING 快照
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnClearAllFilters))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.filteredItems.map { it.id } == listOf(doingAnime.id)
            }

            val finalCollection = viewModel.collectionState.value
            assertEquals(CollectionType.DOING, finalCollection.collectionType)
            assertEquals(expectedDoingKey, finalCollection.loadedKey)
            assertEquals(listOf(doingAnime.id), finalCollection.filteredItems.map { it.id })
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun collectionInteractionsAndSubjectUpdatesDoNotEmitRootUserState() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = createStubUserRepository(),
            personalStateStore = personalStateStore,
        )
        val frierenDoing = frieren.copy(
            eps = 28,
            interest = frieren.interest.copy(
                type = CollectionType.DOING,
                epStatus = 5,
            ),
        )
        val doingWithProgress = doingAnime.copy(
            eps = 12,
            interest = doingAnime.interest.copy(
                type = CollectionType.DOING,
                epStatus = 3,
            ),
        )
        val episodes = (1..12).map { index ->
            ComposeEpisode(
                id = 100L + index,
                sortOrder = index.toDouble(),
                episodeType = EpisodeType.TYPE_MAIN,
                collection = if (index <= 3) {
                    ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE)
                } else {
                    ComposeEpisode.EpCollection.Empty
                },
            )
        }
        val subjectRepository = FakeCollectionSubjectRepository(
            snapshots = mapOf(
                (SubjectType.ANIME to CollectionType.DOING) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DOING,
                    items = persistentListOf(frierenDoing, doingWithProgress),
                    totalCount = 2,
                    lastSyncedAtMs = 1_700_000_500_000L,
                ),
            ),
            episodesBySubject = mapOf(doingWithProgress.id to episodes),
        )
        val collectionRepository = object : StubCollectionRepository() {
            override suspend fun submitUpdateUserEpisode(
                subjectId: Long,
                episodes: List<ComposeEpisode>,
                @CollectionEpisodeType type: Int,
            ): Result<Unit> = Result.success(Unit)
        }
        val multiLevelCache = NoOpMultiLevelCache()
        val viewModel = UserViewModel(
            args = Screen.UserDetail(username = "xihale"),
            multiLevelCache = multiLevelCache,
            userRepository = createStubUserRepository(),
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
        viewModel.timeMachineStringResolver = FakeTimeMachineStringResolver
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

        val rootEmissions = mutableListOf<UiState<UserState>>()
        var observerJob: kotlinx.coroutines.Job? = null
        try {
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeCollectionType(CollectionType.DOING)))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.filteredItems.map { it.id }.toSet() == setOf(frierenDoing.id, doingWithProgress.id)
            }

            // 等待根状态稳定后开始监听，确保后续任何收藏操作都不触发根状态发射
            delay(30)
            observerJob = launch(Dispatchers.Default) {
                viewModel.container.stateFlow.drop(1).collect { state ->
                    rootEmissions.add(state)
                }
            }
            delay(20)

            // 1. 关键词搜索
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Frieren")))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.query.keyword == "Frieren" &&
                    viewModel.collectionState.value.filteredItems.map { it.id } == listOf(frierenDoing.id)
            }

            // 2. 筛选、排序、视图模式切换
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnClearAllFilters))
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnToggleHasComment))
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeSortField(CollectionSortField.RATE)))
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeViewMode(CollectionViewMode.DETAILED)))
            awaitCondition(pollMs = 5L) {
                val state = viewModel.collectionState.value
                state.query.hasComment == true &&
                    state.query.sortField == CollectionSortField.RATE &&
                    state.viewMode == CollectionViewMode.DETAILED
            }

            // 3. 行内 +1 进度推进
            viewModel.onEvent(
                UserEvent.Action.OnCollectionAction(
                    ZenCollectionAction.OnIncrementProgress(subject = doingWithProgress)
                )
            )
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.rawSnapshotItems
                    .first { it.id == doingWithProgress.id }
                    .interest.epStatus == 4
            }

            // 4. 后台 AppEvent.SubjectUpdated 增量同步
            val updatedFrieren = frierenDoing.copy(
                interest = frierenDoing.interest.copy(rate = 10, comment = "根状态隔离验证"),
            )
            personalStateStore.emitSubjectUpdated(id = frierenDoing.id, data = updatedFrieren, isMutation = true)
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.rawSnapshotItems
                    .first { it.id == frierenDoing.id }
                    .interest.comment == "根状态隔离验证"
            }

            delay(40)
            assertEquals(
                emptyList(),
                rootEmissions,
                "Collection keyword, filter, sort, view-mode, +1 progress, and SubjectUpdated actions must not emit UserViewModel.container.stateFlow",
            )
        } finally {
            observerJob?.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun dimensionChangesOnlyEmitRootUserStateWhenSelectionChanges() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = createStubUserRepository(),
            personalStateStore = personalStateStore,
        )
        val subjectRepository = FakeCollectionSubjectRepository(
            snapshots = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(frieren),
                    totalCount = 1,
                    lastSyncedAtMs = 1_700_000_500_000L,
                ),
                (SubjectType.GAME to CollectionType.DONE) to ComposeCollectionSnapshot(
                    username = "xihale",
                    subjectType = SubjectType.GAME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(),
                    totalCount = 0,
                    lastSyncedAtMs = 1_700_000_600_000L,
                ),
            ),
        )
        val multiLevelCache = NoOpMultiLevelCache()
        val viewModel = UserViewModel(
            args = Screen.UserDetail(username = "xihale"),
            multiLevelCache = multiLevelCache,
            userRepository = createStubUserRepository(),
            subjectRepository = subjectRepository,
            collectionRepository = StubCollectionRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
        viewModel.timeMachineStringResolver = FakeTimeMachineStringResolver
        viewModel.collectionController = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = multiLevelCache,
            computeDispatcher = Dispatchers.Default,
            keywordDebounceMs = 10L,
        )

        val rootEmissions = mutableListOf<UiState<UserState>>()
        var observerJob: kotlinx.coroutines.Job? = null
        try {
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.EnsureLoaded("xihale")))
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

            // 重复选择当前维度不触发根状态发射
            viewModel.onEvent(UserEvent.Action.OnChangeSubjectTypeFilter(SubjectType.ANIME))
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeCollectionType(CollectionType.DONE)))
            delay(30)
            assertEquals(0, rootEmissions.size)

            // 切换至新条目类型时更新 collectionState 并仅触发一次根状态持久化字段更新
            viewModel.onEvent(UserEvent.Action.OnChangeSubjectTypeFilter(SubjectType.GAME))
            awaitCondition(pollMs = 5L) {
                viewModel.collectionState.value.subjectType == SubjectType.GAME &&
                    viewModel.container.stateFlow.value.data.selectedSubjectType == SubjectType.GAME &&
                    rootEmissions.size == 1
            }
            assertEquals(SubjectType.GAME, rootEmissions.single().data.selectedSubjectType)
        } finally {
            observerJob?.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun cacheHydrationRestoresCollectionDimensionsIntoDedicatedCollectionState() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "xihale", nickname = "xihale"),
            userRepository = createStubUserRepository(),
            personalStateStore = personalStateStore,
        )
        val multiLevelCache = InMemoryMultiLevelCache()
        val cacheKey = CacheKey.build(CacheNamespace.USER, "xihale")
        val cacheOptions = CacheOptions(
            namespace = CacheNamespace.USER,
            scope = CacheScope.USER,
            tags = setOf("user:xihale"),
        )
        multiLevelCache.putProto(
            key = cacheKey,
            value = UserState(
                username = "xihale",
                user = ComposeUser(id = 1L, username = "xihale", nickname = "Cached Xihale"),
                selectedSubjectType = SubjectType.BOOK,
                selectedCollectType = CollectionType.WISH,
            ),
            options = cacheOptions,
        )

        val viewModel = UserViewModel(
            args = Screen.UserDetail(username = "xihale"),
            multiLevelCache = multiLevelCache,
            userRepository = createStubUserRepository(),
            subjectRepository = FakeCollectionSubjectRepository(snapshots = emptyMap()),
            collectionRepository = StubCollectionRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
        viewModel.timeMachineStringResolver = FakeTimeMachineStringResolver
        try {
            awaitCondition(pollMs = 5L) {
                viewModel.container.stateFlow.value.data.selectedSubjectType == SubjectType.BOOK &&
                    viewModel.collectionState.value.subjectType == SubjectType.BOOK &&
                    viewModel.collectionState.value.collectionType == CollectionType.WISH
            }
            assertEquals(SubjectType.BOOK, viewModel.collectionState.value.subjectType)
            assertEquals(CollectionType.WISH, viewModel.collectionState.value.collectionType)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private fun createStubUserRepository() = object : StubUserRepository() {
        override suspend fun fetchUserCollectionSubject(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType type: Int,
            offset: Int,
            limit: Int,
        ): Result<List<ComposeSubjectRelation>> = Result.success(emptyList())

        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = Result.success(ComposeUser.Empty)

        override suspend fun fetchUserByUsername(username: String): Result<ComposeUser> = Result.success(ComposeUser.Empty)
    }

    private class FakeCollectionSubjectRepository(
        private val snapshots: Map<Pair<Int, Int>, ComposeCollectionSnapshot>,
        private val episodesBySubject: Map<Long, List<ComposeEpisode>> = emptyMap(),
    ) : StubSubjectRepository() {
        override suspend fun fetchMyCollectionSnapshot(
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
            forceRefresh: Boolean,
        ): Result<ComposeCollectionSnapshot> =
            snapshots[subjectType to collectionType]?.let { Result.success(it) }
                ?: Result.success(ComposeCollectionSnapshot.Empty)

        override suspend fun fetchUserCollectionSnapshot(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
            forceRefresh: Boolean,
        ): Result<ComposeCollectionSnapshot> = fetchMyCollectionSnapshot(subjectType, collectionType, forceRefresh)

        override suspend fun fetchSubjectAllEpisodes(
            subjectId: Long,
            @EpisodeType type: Int?,
        ): Result<List<ComposeEpisode>> = Result.success(episodesBySubject[subjectId].orEmpty())

        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
    }
}
