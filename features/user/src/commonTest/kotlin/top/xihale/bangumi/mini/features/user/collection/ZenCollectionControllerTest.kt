package top.xihale.bangumi.mini.features.user.collection

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_unknown
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionTagFacet
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * [ZenCollectionController] 编排逻辑单元测试，使用确定性测试调度器覆盖偏好回填、
 * 事件过滤、维度重置、防重加载、任务取消、陈旧键拒绝与错误状态更新。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ZenCollectionControllerTest {

    private val subjectA = ComposeSubject(
        id = 101L,
        name = "Alpha",
        nameCn = "阿尔法",
        type = SubjectType.ANIME,
        rating = ComposeRating(rank = 20, score = 8.4, total = 1000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 7,
            comment = "不错",
            tags = persistentListOf("科幻"),
            updatedAt = 1_700_000_100_000L,
        ),
    )

    private val subjectB = ComposeSubject(
        id = 102L,
        name = "Beta",
        nameCn = "贝塔",
        type = SubjectType.ANIME,
        rating = ComposeRating(rank = 5, score = 9.2, total = 2000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 10,
            comment = "神作",
            tags = persistentListOf("奇幻"),
            updatedAt = 1_700_000_200_000L,
        ),
    )

    private val bookSubject = ComposeSubject(
        id = 201L,
        name = "Book One",
        nameCn = "书籍一",
        type = SubjectType.BOOK,
        rating = ComposeRating(rank = 15, score = 8.6, total = 800),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = 9,
            comment = "好看",
            tags = persistentListOf("小说"),
            updatedAt = 1_700_000_300_000L,
        ),
    )

    @Test
    fun hydratePreferencesAppliesSavedPreferencesAndRequeriesExistingSnapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val cache = InMemoryMultiLevelCache()
        val savedPrefs = ComposeCollectionDisplayPreferences(
            viewMode = CollectionViewMode.DETAILED,
            sortField = CollectionSortField.RATE,
            sortDirection = SortDirection.ASC,
            showRank = false,
            showComment = false,
            showTags = true,
        )
        cache.putRaw(
            key = CacheKey.build(CacheNamespace.USER, "collection_zen_prefs"),
            bytes = Json.encodeToString(ComposeCollectionDisplayPreferences.serializer(), savedPrefs).encodeToByteArray(),
        )
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = cache,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                rawSnapshotItems = persistentListOf(subjectB, subjectA),
                filteredItems = persistentListOf(subjectB, subjectA),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.DONE),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        controller.hydratePreferences(harness.host)
        advanceUntilIdle()

        val state = harness.state
        assertEquals(CollectionViewMode.DETAILED, state.viewMode)
        assertEquals(CollectionSortField.RATE, state.query.sortField)
        assertEquals(SortDirection.ASC, state.query.sortDirection)
        assertFalse(state.showRank)
        assertFalse(state.showComment)
        assertTrue(state.showTags)
        // 按个人评分升序重排后，rate=7 的 subjectA 排在 rate=10 的 subjectB 之前
        assertEquals(listOf(subjectA.id, subjectB.id), state.filteredItems.map { it.id })
    }

    @Test
    fun observeSubjectUpdatesRespectsShouldHandlePredicateAndUpdatesMatchingItem() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val events = MutableSharedFlow<AppEvent>(extraBufferCapacity = 4)
        var shouldHandle = false
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.DONE)
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                rawSnapshotItems = persistentListOf(subjectA, subjectB),
                filteredItems = persistentListOf(subjectA, subjectB),
                totalCount = 2,
                loadedKey = loadedKey,
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
            shouldHandleSubjectUpdate = { shouldHandle },
        )

        val observerJob = controller.observeSubjectUpdates(harness.host, events)
        advanceUntilIdle()

        val updatedA = subjectA.copy(
            interest = subjectA.interest.copy(
                rate = 9,
                comment = "二刷更赞",
                tags = persistentListOf("科幻", "神回"),
            ),
        )
        // 当 shouldHandleSubjectUpdate 返回 false 时应忽略事件
        events.tryEmit(AppEvent.SubjectUpdated(id = subjectA.id, data = updatedA))
        advanceUntilIdle()
        assertEquals(7, harness.state.rawSnapshotItems.first { it.id == subjectA.id }.interest.rate)

        // 开启后应增量更新原始列表、过滤列表与分面标签
        shouldHandle = true
        events.tryEmit(AppEvent.SubjectUpdated(id = subjectA.id, data = updatedA))
        advanceUntilIdle()
        assertEquals(9, harness.state.rawSnapshotItems.first { it.id == subjectA.id }.interest.rate)
        assertEquals("二刷更赞", harness.state.filteredItems.first { it.id == subjectA.id }.interest.comment)
        assertTrue(harness.state.facets.tags.any { it.name == "神回" })

        observerJob.cancel()
    }

    @Test
    fun resetSnapshotForDimensionChangeClearsAllSixSnapshotFields() {
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = InMemoryMultiLevelCache(),
        )
        val populated = ComposeZenCollectionState(
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
            rawSnapshotItems = persistentListOf(subjectA),
            filteredItems = persistentListOf(subjectA),
            facets = ComposeCollectionFacets(tags = persistentListOf(ComposeCollectionTagFacet(name = "科幻", count = 1))),
            isPartial = true,
            uiError = UiError.Resource(Res.string.error_unknown),
            loadedKey = "alice:2:2",
        )

        val reset = controller.resetSnapshotForDimensionChange(
            state = populated,
            subjectType = SubjectType.BOOK,
        )

        assertEquals(SubjectType.BOOK, reset.subjectType)
        assertEquals(CollectionType.DONE, reset.collectionType)
        assertTrue(reset.rawSnapshotItems.isEmpty())
        assertTrue(reset.filteredItems.isEmpty())
        assertEquals(ComposeCollectionFacets.Empty, reset.facets)
        assertFalse(reset.isPartial)
        assertNull(reset.uiError)
        assertEquals("", reset.loadedKey)
    }

    @Test
    fun onChangeSubjectTypeUpdatesHostDimensionInvokesCallbackAndLoadsTargetSnapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeSubjectRepository(
            responses = mapOf(
                (SubjectType.BOOK to CollectionType.DONE) to Result.success(
                    ComposeCollectionSnapshot(
                        username = "alice",
                        subjectType = SubjectType.BOOK,
                        collectionType = CollectionType.DONE,
                        items = persistentListOf(bookSubject),
                        totalCount = 1,
                        lastSyncedAtMs = 1_700_000_999_000L,
                    ),
                ),
            ),
        )
        val controller = ZenCollectionController(
            subjectRepository = repository,
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        var dimensionChangeCount = 0
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                rawSnapshotItems = persistentListOf(subjectA),
                filteredItems = persistentListOf(subjectA),
                isPartial = true,
                uiError = UiError.Resource(Res.string.error_unknown),
                loadedKey = "alice:2:2",
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
            onDimensionChanged = { dimensionChangeCount++ },
        )

        controller.handleAction(harness.host, ZenCollectionAction.OnChangeSubjectType(SubjectType.BOOK))
        advanceUntilIdle()

        assertEquals(SubjectType.BOOK, harness.selectedSubjectType)
        assertEquals(1, dimensionChangeCount)
        assertEquals(SubjectType.BOOK, harness.state.subjectType)
        assertEquals(
            ComposeZenCollectionState.snapshotKey("alice", SubjectType.BOOK, CollectionType.DONE),
            harness.state.loadedKey,
        )
        assertEquals(listOf(bookSubject.id), harness.state.filteredItems.map { it.id })
        assertFalse(harness.state.isPartial)
        assertNull(harness.state.uiError)
    }

    @Test
    fun skipIfLoadedSkipsWhenKeyMatchesWithoutErrorAndReloadsAfterError() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val snapshot = ComposeCollectionSnapshot(
            username = "alice",
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
            items = persistentListOf(subjectA),
            totalCount = 1,
            lastSyncedAtMs = 1_700_000_500_000L,
        )
        val repository = FakeSubjectRepository(
            responses = mapOf((SubjectType.ANIME to CollectionType.DONE) to Result.success(snapshot)),
        )
        val controller = ZenCollectionController(
            subjectRepository = repository,
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val harness = TestHostHarness(
            scope = this,
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        // 首次 EnsureLoaded 发起一次请求
        controller.handleAction(harness.host, ZenCollectionAction.EnsureLoaded("alice"))
        advanceUntilIdle()
        assertEquals(1, repository.myFetchCount)

        // 已加载且无错时再次 EnsureLoaded 应跳过
        controller.handleAction(harness.host, ZenCollectionAction.EnsureLoaded("alice"))
        advanceUntilIdle()
        assertEquals(1, repository.myFetchCount)

        // 存在错误状态时 EnsureLoaded 应允许重新加载
        harness.state = harness.state.copy(uiError = UiError.Resource(Res.string.error_unknown))
        controller.handleAction(harness.host, ZenCollectionAction.EnsureLoaded("alice"))
        advanceUntilIdle()
        assertEquals(2, repository.myFetchCount)

        // OnRefresh 应绕过 skipIfLoaded 强制触发刷新
        controller.handleAction(harness.host, ZenCollectionAction.OnRefresh("alice", forceRefresh = true))
        advanceUntilIdle()
        assertEquals(3, repository.myFetchCount)
    }

    @Test
    fun rapidDimensionSwitchCancelsPriorJobAndRejectsStaleResponse() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val slowAnimeDeferred = CompletableDeferred<Result<ComposeCollectionSnapshot>>()
        val fastBookDeferred = CompletableDeferred<Result<ComposeCollectionSnapshot>>()
        val repository = FakeSubjectRepository(
            deferredResponses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to slowAnimeDeferred,
                (SubjectType.BOOK to CollectionType.DONE) to fastBookDeferred,
            ),
        )
        val controller = ZenCollectionController(
            subjectRepository = repository,
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val harness = TestHostHarness(
            scope = this,
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        // 启动 ANIME 加载（挂起在 slowAnimeDeferred）
        controller.handleAction(harness.host, ZenCollectionAction.EnsureLoaded("alice"))
        advanceUntilIdle()
        val firstJob = controller.collectionJob
        assertNotNull(firstJob)
        assertTrue(firstJob.isActive)

        // 快速切换到 BOOK，前序 ANIME 任务必须被取消
        controller.handleAction(harness.host, ZenCollectionAction.OnChangeSubjectType(SubjectType.BOOK))
        advanceUntilIdle()
        assertTrue(firstJob.isCancelled)

        // 即使旧请求结果延迟完成，也不得覆盖新维度状态
        slowAnimeDeferred.complete(
            Result.success(
                ComposeCollectionSnapshot(
                    username = "alice",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(subjectA),
                    totalCount = 1,
                ),
            ),
        )
        fastBookDeferred.complete(
            Result.success(
                ComposeCollectionSnapshot(
                    username = "alice",
                    subjectType = SubjectType.BOOK,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(bookSubject),
                    totalCount = 1,
                ),
            ),
        )
        advanceUntilIdle()

        assertEquals(SubjectType.BOOK, harness.state.subjectType)
        assertEquals(listOf(bookSubject.id), harness.state.filteredItems.map { it.id })
        assertEquals(
            ComposeZenCollectionState.snapshotKey("alice", SubjectType.BOOK, CollectionType.DONE),
            harness.state.loadedKey,
        )
    }

    @Test
    fun staleKeyResponseIsRejectedEvenIfStateMutatedBeforeCancellation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val pendingAnime = CompletableDeferred<Result<ComposeCollectionSnapshot>>()
        val repository = FakeSubjectRepository(
            deferredResponses = mapOf((SubjectType.ANIME to CollectionType.DONE) to pendingAnime),
        )
        val controller = ZenCollectionController(
            subjectRepository = repository,
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val harness = TestHostHarness(
            scope = this,
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        controller.loadCollection(harness.host, username = "alice")
        advanceUntilIdle()

        // 模拟外部已将当前维度切换至 BOOK，但未取消旧请求
        harness.state = harness.state.copy(subjectType = SubjectType.BOOK)
        pendingAnime.complete(
            Result.success(
                ComposeCollectionSnapshot(
                    username = "alice",
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    items = persistentListOf(subjectA),
                    totalCount = 1,
                ),
            ),
        )
        advanceUntilIdle()

        assertEquals(SubjectType.BOOK, harness.state.subjectType)
        assertTrue(harness.state.rawSnapshotItems.isEmpty())
        assertEquals("", harness.state.loadedKey)
    }

    @Test
    fun loggedOutGuardSkipsFetchWhileOtherUserStillFetchesPublicSnapshot() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val otherSnapshot = ComposeCollectionSnapshot(
            username = "bob",
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
            items = persistentListOf(subjectB),
            totalCount = 1,
        )
        val repository = FakeSubjectRepository(
            responses = mapOf((SubjectType.ANIME to CollectionType.DONE) to Result.success(otherSnapshot)),
        )
        val controller = ZenCollectionController(
            subjectRepository = repository,
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )

        // 模拟 ProfileViewModel 未登录场景：resolveUsername 返回空字符串
        val loggedOutProfileHarness = TestHostHarness(
            scope = this,
            resolveUsername = { "" },
            isMyCollection = { true },
        )
        controller.handleAction(loggedOutProfileHarness.host, ZenCollectionAction.EnsureLoaded("alice"))
        controller.handleAction(loggedOutProfileHarness.host, ZenCollectionAction.OnChangeCollectionType(CollectionType.DOING))
        advanceUntilIdle()
        assertEquals(0, repository.myFetchCount)
        assertEquals(0, repository.userFetchCount)
        assertEquals(CollectionType.DOING, loggedOutProfileHarness.state.collectionType)

        // 模拟 UserViewModel 未登录访问他人主页：isMyCollection = false，仍走 fetchUserCollectionSnapshot
        val publicUserHarness = TestHostHarness(
            scope = this,
            resolveUsername = { it?.takeIf { name -> name.isNotBlank() } ?: "bob" },
            isMyCollection = { false },
        )
        controller.handleAction(publicUserHarness.host, ZenCollectionAction.EnsureLoaded("bob"))
        advanceUntilIdle()
        assertEquals(0, repository.myFetchCount)
        assertEquals(1, repository.userFetchCount)
        assertEquals(listOf(subjectB.id), publicUserHarness.state.filteredItems.map { it.id })
    }

    @Test
    fun fetchFailureClearsLoadingFlagsAndPopulatesErrorMessage() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = FakeSubjectRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.failure(IllegalStateException("timeout")),
            ),
        )
        val controller = ZenCollectionController(
            subjectRepository = repository,
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val harness = TestHostHarness(
            scope = this,
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        controller.handleAction(harness.host, ZenCollectionAction.EnsureLoaded("alice"))
        advanceUntilIdle()

        assertFalse(harness.state.isLoading)
        assertFalse(harness.state.isRefreshing)
        assertEquals(UiError.Resource(Res.string.error_unknown), harness.state.uiError)
        assertEquals("", harness.state.loadedKey)
    }

    @Test
    fun visibilityFilterAppliesRemovesAndClearsProperly() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val privateSubject = subjectB.copy(
            interest = subjectB.interest.copy(isPrivate = true),
        )
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = InMemoryMultiLevelCache(),
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                rawSnapshotItems = persistentListOf(subjectA, privateSubject),
                filteredItems = persistentListOf(subjectA, privateSubject),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.DONE),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        // 应用“仅私密”筛选
        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnApplySheetFilters(
                query = harness.state.query.copy(isPrivate = true),
                viewMode = harness.state.viewMode,
                showRank = harness.state.showRank,
                showComment = harness.state.showComment,
                showTags = harness.state.showTags,
            ),
        )
        advanceUntilIdle()
        assertEquals(true, harness.state.query.isPrivate)
        assertEquals(listOf(privateSubject.id), harness.state.filteredItems.map { it.id })

        // 移除可见性活跃筛选胶囊应重置 isPrivate 与 includePrivate
        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnRemoveActiveFilter(ZenCollectionFilterKeys.VISIBILITY),
        )
        advanceUntilIdle()
        assertNull(harness.state.query.isPrivate)
        assertTrue(harness.state.query.includePrivate)
        assertEquals(listOf(privateSubject.id, subjectA.id), harness.state.filteredItems.map { it.id })

        // 应用“仅公开” + 遗留 includePrivate = false 后执行一键清除全部筛选
        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnApplySheetFilters(
                query = ComposeCollectionQuery(
                    isPrivate = false,
                    includePrivate = false,
                    hasComment = true,
                ),
                viewMode = harness.state.viewMode,
                showRank = harness.state.showRank,
                showComment = harness.state.showComment,
                showTags = harness.state.showTags,
            ),
        )
        advanceUntilIdle()
        assertEquals(false, harness.state.query.isPrivate)
        assertEquals(listOf(subjectA.id), harness.state.filteredItems.map { it.id })

        controller.handleAction(harness.host, ZenCollectionAction.OnClearAllFilters)
        advanceUntilIdle()
        assertNull(harness.state.query.isPrivate)
        assertTrue(harness.state.query.includePrivate)
        assertNull(harness.state.query.hasComment)
        assertEquals(listOf(privateSubject.id, subjectA.id), harness.state.filteredItems.map { it.id })
    }

    @Test
    fun incrementProgressDebouncesRapidAnimeTapsAndBroadcastsUpdates() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val doingAnime = ComposeSubject(
            id = 301L,
            name = "Doing Anime",
            nameCn = "在看动画",
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                epStatus = 1,
            ),
        )
        val episodes = listOf(
            ComposeEpisode(
                id = 1001L,
                subjectId = 301L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
            ),
            ComposeEpisode(
                id = 1002L,
                subjectId = 301L,
                sortOrder = 2.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 1003L,
                subjectId = 301L,
                sortOrder = 3.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 1004L,
                subjectId = 301L,
                sortOrder = 4.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val subjectRepository = FakeSubjectRepository(
            episodesBySubject = mapOf(301L to Result.success(episodes)),
        )
        val collectionRepository = RecordingCollectionRepository()
        val personalStateStore = PersonalStateStore()
        val receivedEvents = mutableListOf<AppEvent>()
        val eventCollector = launch(dispatcher) {
            personalStateStore.events.collect { receivedEvents += it }
        }
        val controller = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 600L,
        )
        val promptedCompletions = mutableListOf<ComposeSubject>()
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DOING,
                rawSnapshotItems = persistentListOf(doingAnime),
                filteredItems = persistentListOf(doingAnime),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.DOING),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
            onPromptCompletion = { promptedCompletions += it },
        )

        // 连续两次 +1：先乐观推进到 ep 2、ep 3，在防抖窗口内不提交网络请求
        controller.handleAction(harness.host, ZenCollectionAction.OnIncrementProgress(doingAnime))
        advanceTimeBy(200L)
        assertEquals(2, harness.state.filteredItems.first().interest.epStatus)
        assertTrue(collectionRepository.episodeCalls.isEmpty())

        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(harness.state.filteredItems.first()),
        )
        advanceTimeBy(200L)
        assertEquals(3, harness.state.filteredItems.first().interest.epStatus)
        assertTrue(collectionRepository.episodeCalls.isEmpty())

        // 防抖到期后合并为一次批量剧集更新并广播全局同步事件
        advanceUntilIdle()
        assertEquals(1, collectionRepository.episodeCalls.size)
        val (subjectId, committedEpisodes, status) = collectionRepository.episodeCalls.single()
        assertEquals(301L, subjectId)
        assertEquals(listOf(1002L, 1003L), committedEpisodes.map { it.id })
        assertEquals(CollectionEpisodeType.DONE, status)
        assertTrue(receivedEvents.any { it is AppEvent.SubjectUpdated && it.id == 301L && it.data.interest.epStatus == 3 })
        assertTrue(receivedEvents.any { it is AppEvent.UpdateTrackingSuccess && it.id == 301L })
        assertTrue(promptedCompletions.isEmpty())

        eventCollector.cancel()
    }

    @Test
    fun incrementProgressRoutesBookThroughSubjectProgressAndPromptsCompletionOnFinalStep() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val finalVolumeBook = ComposeSubject(
            id = 401L,
            name = "Final Vol Book",
            nameCn = "最终卷书籍",
            type = SubjectType.BOOK,
            volumes = 10,
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                volStatus = 9,
            ),
        )
        val collectionRepository = RecordingCollectionRepository()
        val personalStateStore = PersonalStateStore()
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val promptedCompletions = mutableListOf<ComposeSubject>()
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.BOOK,
                collectionType = CollectionType.DOING,
                rawSnapshotItems = persistentListOf(finalVolumeBook),
                filteredItems = persistentListOf(finalVolumeBook),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.BOOK, CollectionType.DOING),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
            onPromptCompletion = { promptedCompletions += it },
        )

        controller.handleAction(harness.host, ZenCollectionAction.OnIncrementProgress(finalVolumeBook))
        advanceUntilIdle()

        assertEquals(1, collectionRepository.progressCalls.size)
        val (subjectId, param) = collectionRepository.progressCalls.single()
        assertEquals(401L, subjectId)
        assertEquals(10, param.volStatus)
        assertNull(param.epStatus)
        assertEquals(1, promptedCompletions.size)
        assertEquals(401L, promptedCompletions.single().id)
        assertEquals(10, promptedCompletions.single().interest.volStatus)
    }

    @Test
    fun incrementProgressWithMoveToDoingUpdatesCollectionBeforeProgress() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val wishBook = ComposeSubject(
            id = 402L,
            name = "Wish Book",
            nameCn = "想读的书",
            type = SubjectType.BOOK,
            eps = 20,
            interest = ComposeSubjectInterest(
                type = CollectionType.WISH,
                epStatus = 0,
            ),
        )
        val collectionRepository = RecordingCollectionRepository()
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.BOOK,
                collectionType = CollectionType.WISH,
                rawSnapshotItems = persistentListOf(wishBook),
                filteredItems = persistentListOf(wishBook),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.BOOK, CollectionType.WISH),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(wishBook, moveToDoing = true),
        )
        advanceUntilIdle()

        assertEquals(listOf("collection", "progress"), collectionRepository.callOrder)
        assertEquals(CollectionType.DOING, collectionRepository.collectionCalls.single().second.type)
        assertEquals(1, collectionRepository.progressCalls.single().second.epStatus)
    }

    @Test
    fun incrementProgressRollsBackAndShowsToastOnCommitFailure() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val doingBook = ComposeSubject(
            id = 403L,
            name = "Fail Book",
            nameCn = "失败书籍",
            type = SubjectType.BOOK,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                epStatus = 4,
            ),
        )
        val collectionRepository = RecordingCollectionRepository(
            progressResult = Result.failure(IllegalStateException("network down")),
        )
        val toasts = mutableListOf<Throwable>()
        val controller = ZenCollectionController(
            subjectRepository = FakeSubjectRepository(),
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.BOOK,
                collectionType = CollectionType.DOING,
                rawSnapshotItems = persistentListOf(doingBook),
                filteredItems = persistentListOf(doingBook),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.BOOK, CollectionType.DOING),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
            onShowToast = { toasts += it },
        )

        controller.handleAction(harness.host, ZenCollectionAction.OnIncrementProgress(doingBook))
        advanceTimeBy(100L)
        assertEquals(5, harness.state.filteredItems.first().interest.epStatus)

        advanceUntilIdle()
        assertEquals(4, harness.state.rawSnapshotItems.first().interest.epStatus)
        assertEquals(4, harness.state.filteredItems.first().interest.epStatus)
        assertEquals(1, toasts.size)
        assertEquals("network down", toasts.single().message)
    }

    @Test
    fun incrementProgressReusesStoredMainEpisodesAcrossConsecutiveAnimeCommits() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val doingAnime = ComposeSubject(
            id = 501L,
            name = "Repeat Anime",
            nameCn = "连续点击动画",
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                epStatus = 1,
            ),
        )
        val episodes = listOf(
            ComposeEpisode(
                id = 1001L,
                subjectId = 501L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
            ),
            ComposeEpisode(
                id = 1002L,
                subjectId = 501L,
                sortOrder = 2.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 1003L,
                subjectId = 501L,
                sortOrder = 3.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val subjectRepository = FakeSubjectRepository(
            episodesBySubject = mapOf(501L to Result.success(episodes)),
        )
        val collectionRepository = RecordingCollectionRepository()
        val controller = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DOING,
                rawSnapshotItems = persistentListOf(doingAnime),
                filteredItems = persistentListOf(doingAnime),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.DOING),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        // 首次冷提交：拉取本篇剧集 + 更新剧集状态（共 2 次请求）
        controller.handleAction(harness.host, ZenCollectionAction.OnIncrementProgress(doingAnime))
        advanceUntilIdle()
        assertEquals(1, subjectRepository.episodeFetchCount)
        assertEquals(1, collectionRepository.episodeCalls.size)
        assertEquals(listOf(1002L), collectionRepository.episodeCalls[0].second.map { it.id })
        assertEquals(2, harness.state.filteredItems.first().interest.epStatus)
        val firstCommitTotalRequests = subjectRepository.episodeFetchCount + collectionRepository.episodeCalls.size
        assertEquals(2, firstCommitTotalRequests)

        // 第二次提交：复用状态中的本篇剧集，不发起剧集拉取（仅 1 次请求）
        val fetchCountBeforeSecond = subjectRepository.episodeFetchCount
        val episodeCallsBeforeSecond = collectionRepository.episodeCalls.size
        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(harness.state.filteredItems.first()),
        )
        advanceUntilIdle()
        assertEquals(1, subjectRepository.episodeFetchCount)
        assertEquals(2, collectionRepository.episodeCalls.size)
        assertEquals(listOf(1003L), collectionRepository.episodeCalls[1].second.map { it.id })
        assertEquals(3, harness.state.filteredItems.first().interest.epStatus)
        val secondCommitEpisodeFetches = subjectRepository.episodeFetchCount - fetchCountBeforeSecond
        val secondCommitTotalRequests = secondCommitEpisodeFetches +
            (collectionRepository.episodeCalls.size - episodeCallsBeforeSecond)
        assertEquals(0, secondCommitEpisodeFetches)
        assertEquals(1, secondCommitTotalRequests)
    }

    @Test
    fun incrementProgressColdMoveToDoingOverlapsCollectionUpdateAndEpisodeFetch() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val wishAnime = ComposeSubject(
            id = 502L,
            name = "Wish Anime",
            nameCn = "想看动画",
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.WISH,
                epStatus = 0,
            ),
        )
        val episodes = listOf(
            ComposeEpisode(
                id = 2001L,
                subjectId = 502L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 2002L,
                subjectId = 502L,
                sortOrder = 2.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val collectionDeferred = CompletableDeferred<Result<Unit>>()
        val episodesDeferred = CompletableDeferred<Result<List<ComposeEpisode>>>()
        var collectionUpdateStarted = false
        var episodeFetchStarted = false
        val subjectRepository = FakeSubjectRepository(
            deferredEpisodesBySubject = mapOf(502L to episodesDeferred),
            onEpisodeFetchStarted = { episodeFetchStarted = true },
        )
        val collectionRepository = RecordingCollectionRepository(
            deferredCollectionResult = collectionDeferred,
            onCollectionUpdateStarted = { collectionUpdateStarted = true },
        )
        val controller = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.WISH,
                rawSnapshotItems = persistentListOf(wishAnime),
                filteredItems = persistentListOf(wishAnime),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.WISH),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(wishAnime, moveToDoing = true),
        )
        advanceTimeBy(200L)
        runCurrent()

        // 第 1 波：收藏状态更新与全量本篇剧集拉取必须并发启动，且尚未提交剧集进度
        assertTrue(collectionUpdateStarted)
        assertTrue(episodeFetchStarted)
        assertEquals(1, subjectRepository.episodeFetchCount)
        assertEquals(1, collectionRepository.collectionCalls.size)
        assertTrue(collectionRepository.episodeCalls.isEmpty())

        // 即使剧集拉取先返回，在收藏状态更新成功前也不得提交剧集进度
        episodesDeferred.complete(Result.success(episodes))
        runCurrent()
        assertTrue(collectionRepository.episodeCalls.isEmpty())

        // 第 2 波：收藏状态更新完成后才调用 submitUpdateUserEpisode（共 2 个串行波次）
        collectionDeferred.complete(Result.success(Unit))
        advanceUntilIdle()
        assertEquals(listOf("collection", "episode"), collectionRepository.callOrder)
        assertEquals(1, collectionRepository.episodeCalls.size)
        assertEquals(listOf(2001L), collectionRepository.episodeCalls.single().second.map { it.id })
        assertEquals(CollectionType.DOING, harness.state.filteredItems.first().interest.type)
        assertEquals(1, harness.state.filteredItems.first().interest.epStatus)
    }

    @Test
    fun incrementProgressFallsBackToNetworkWhenStoredEpisodesLackUnwatchedSteps() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val staleStoredEpisodes = persistentListOf(
            ComposeEpisode(
                id = 3001L,
                subjectId = 503L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
            ),
            ComposeEpisode(
                id = 3002L,
                subjectId = 503L,
                sortOrder = 2.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 3099L,
                subjectId = 503L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_SP,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val doingAnime = ComposeSubject(
            id = 503L,
            name = "Stale Episodes Anime",
            nameCn = "缓存剧集不足动画",
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                epStatus = 1,
            ),
            episodes = staleStoredEpisodes,
        )
        val freshEpisodes = listOf(
            ComposeEpisode(
                id = 3001L,
                subjectId = 503L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
            ),
            ComposeEpisode(
                id = 3002L,
                subjectId = 503L,
                sortOrder = 2.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 3003L,
                subjectId = 503L,
                sortOrder = 3.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val subjectRepository = FakeSubjectRepository(
            episodesBySubject = mapOf(503L to Result.success(freshEpisodes)),
        )
        val collectionRepository = RecordingCollectionRepository()
        val controller = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 300L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DOING,
                rawSnapshotItems = persistentListOf(doingAnime),
                filteredItems = persistentListOf(doingAnime),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.DOING),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        // 连续两次 +1（deltaSteps = 2），缓存中仅有 1 集未看本篇（SP 剧集不计入），应回退拉取服务端剧集
        controller.handleAction(harness.host, ZenCollectionAction.OnIncrementProgress(doingAnime))
        advanceTimeBy(100L)
        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(harness.state.filteredItems.first()),
        )
        advanceUntilIdle()

        assertEquals(1, subjectRepository.episodeFetchCount)
        assertEquals(1, collectionRepository.episodeCalls.size)
        assertEquals(listOf(3002L, 3003L), collectionRepository.episodeCalls.single().second.map { it.id })
        assertEquals(3, harness.state.filteredItems.first().interest.epStatus)
    }

    @Test
    fun incrementProgressMoveToDoingWithReusableEpisodesUpdatesCollectionBeforeEpisode() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val cachedEpisodes = persistentListOf(
            ComposeEpisode(
                id = 4001L,
                subjectId = 504L,
                sortOrder = 1.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
            ComposeEpisode(
                id = 4002L,
                subjectId = 504L,
                sortOrder = 2.0,
                episodeType = EpisodeType.TYPE_MAIN,
                collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
            ),
        )
        val wishAnimeWithEpisodes = ComposeSubject(
            id = 504L,
            name = "Cached Wish Anime",
            nameCn = "已缓存剧集的想看动画",
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.WISH,
                epStatus = 0,
            ),
            episodes = cachedEpisodes,
        )
        val collectionDeferred = CompletableDeferred<Result<Unit>>()
        val subjectRepository = FakeSubjectRepository()
        val collectionRepository = RecordingCollectionRepository(
            deferredCollectionResult = collectionDeferred,
        )
        val controller = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.WISH,
                rawSnapshotItems = persistentListOf(wishAnimeWithEpisodes),
                filteredItems = persistentListOf(wishAnimeWithEpisodes),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.WISH),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
        )

        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(wishAnimeWithEpisodes, moveToDoing = true),
        )
        advanceTimeBy(200L)
        runCurrent()

        assertEquals(0, subjectRepository.episodeFetchCount)
        assertEquals(1, collectionRepository.collectionCalls.size)
        assertTrue(collectionRepository.episodeCalls.isEmpty())

        collectionDeferred.complete(Result.success(Unit))
        advanceUntilIdle()

        assertEquals(0, subjectRepository.episodeFetchCount)
        assertEquals(listOf("collection", "episode"), collectionRepository.callOrder)
        assertEquals(listOf(4001L), collectionRepository.episodeCalls.single().second.map { it.id })
        assertEquals(1, harness.state.filteredItems.first().interest.epStatus)
    }

    @Test
    fun incrementProgressColdMoveToDoingFailureCancelsSiblingAndRollsBack() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val wishAnime = ComposeSubject(
            id = 505L,
            name = "Fail Concurrent Anime",
            nameCn = "并发失败动画",
            type = SubjectType.ANIME,
            eps = 12,
            interest = ComposeSubjectInterest(
                type = CollectionType.WISH,
                epStatus = 0,
            ),
        )
        val collectionDeferred = CompletableDeferred<Result<Unit>>()
        val episodesDeferred = CompletableDeferred<Result<List<ComposeEpisode>>>()
        var collectionUpdateCancelled = false
        val toasts = mutableListOf<Throwable>()
        val subjectRepository = FakeSubjectRepository(
            deferredEpisodesBySubject = mapOf(505L to episodesDeferred),
        )
        val collectionRepository = RecordingCollectionRepository(
            deferredCollectionResult = collectionDeferred,
            onCollectionUpdateCancelled = { collectionUpdateCancelled = true },
        )
        val controller = ZenCollectionController(
            subjectRepository = subjectRepository,
            multiLevelCache = InMemoryMultiLevelCache(),
            collectionRepository = collectionRepository,
            computeDispatcher = dispatcher,
            keywordDebounceMs = 0L,
            ioDispatcher = dispatcher,
            progressDebounceMs = 200L,
        )
        val harness = TestHostHarness(
            scope = this,
            initialState = ComposeZenCollectionState(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.WISH,
                rawSnapshotItems = persistentListOf(wishAnime),
                filteredItems = persistentListOf(wishAnime),
                loadedKey = ComposeZenCollectionState.snapshotKey("alice", SubjectType.ANIME, CollectionType.WISH),
            ),
            resolveUsername = { it ?: "alice" },
            isMyCollection = { true },
            onShowToast = { toasts += it },
        )

        controller.handleAction(
            harness.host,
            ZenCollectionAction.OnIncrementProgress(wishAnime, moveToDoing = true),
        )
        advanceTimeBy(200L)
        runCurrent()

        episodesDeferred.complete(Result.failure(IllegalStateException("episodes failed")))
        advanceUntilIdle()

        assertTrue(collectionUpdateCancelled)
        assertTrue(collectionRepository.episodeCalls.isEmpty())
        assertEquals(CollectionType.WISH, harness.state.rawSnapshotItems.first().interest.type)
        assertEquals(0, harness.state.rawSnapshotItems.first().interest.epStatus)
        assertEquals(1, toasts.size)
        assertEquals("episodes failed", toasts.single().message)
    }

    private class TestHostHarness(
        private val scope: TestScope,
        initialState: ComposeZenCollectionState = ComposeZenCollectionState(),
        resolveUsername: (String?) -> String,
        isMyCollection: (String) -> Boolean,
        shouldHandleSubjectUpdate: () -> Boolean = { true },
        onDimensionChanged: (() -> Unit)? = null,
        onShowToast: ((Throwable) -> Unit)? = null,
        onPromptCompletion: ((ComposeSubject) -> Unit)? = null,
    ) {
        var state: ComposeZenCollectionState = initialState
        @SubjectType
        var selectedSubjectType: Int = initialState.subjectType
        @CollectionType
        var selectedCollectType: Int = initialState.collectionType

        private val intentScope = object : ZenCollectionIntentScope {
            override val collectionState: ComposeZenCollectionState
                get() = state

            override suspend fun reduceCollection(
                transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
            ) {
                state = transform(state)
            }

            override suspend fun reduceSubjectTypeChange(
                @SubjectType subjectType: Int,
                transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
            ) {
                selectedSubjectType = subjectType
                state = transform(state)
            }

            override suspend fun reduceCollectionTypeChange(
                @CollectionType collectionType: Int,
                transform: (ComposeZenCollectionState) -> ComposeZenCollectionState,
            ) {
                selectedCollectType = collectionType
                state = transform(state)
            }
        }

        val host = ZenCollectionHost(
            scope = scope,
            dispatchIntent = { block ->
                scope.launch {
                    intentScope.block()
                }
            },
            resolveUsername = resolveUsername,
            isMyCollection = isMyCollection,
            shouldHandleSubjectUpdate = shouldHandleSubjectUpdate,
            onDimensionChanged = onDimensionChanged,
            onShowToast = onShowToast,
            onPromptCompletion = onPromptCompletion,
        )
    }

    private class FakeSubjectRepository(
        private val responses: Map<Pair<Int, Int>, Result<ComposeCollectionSnapshot>> = emptyMap(),
        private val deferredResponses: Map<Pair<Int, Int>, CompletableDeferred<Result<ComposeCollectionSnapshot>>> = emptyMap(),
        private val episodesBySubject: Map<Long, Result<List<ComposeEpisode>>> = emptyMap(),
        private val deferredEpisodesBySubject: Map<Long, CompletableDeferred<Result<List<ComposeEpisode>>>> = emptyMap(),
        private val onEpisodeFetchStarted: ((Long) -> Unit)? = null,
        private val onEpisodeFetchCancelled: ((Long) -> Unit)? = null,
    ) : StubSubjectRepository() {
        var myFetchCount: Int = 0
            private set
        var userFetchCount: Int = 0
            private set
        var episodeFetchCount: Int = 0
            private set

        override suspend fun fetchMyCollectionSnapshot(
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
            forceRefresh: Boolean,
        ): Result<ComposeCollectionSnapshot> {
            myFetchCount++
            deferredResponses[subjectType to collectionType]?.let { return it.await() }
            return responses[subjectType to collectionType]
                ?: Result.success(ComposeCollectionSnapshot.Empty)
        }

        override suspend fun fetchUserCollectionSnapshot(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
            forceRefresh: Boolean,
        ): Result<ComposeCollectionSnapshot> {
            userFetchCount++
            deferredResponses[subjectType to collectionType]?.let { return it.await() }
            return responses[subjectType to collectionType]
                ?: Result.success(ComposeCollectionSnapshot.Empty)
        }

        override suspend fun fetchSubjectAllEpisodes(
            subjectId: Long,
            @EpisodeType type: Int?,
        ): Result<List<ComposeEpisode>> {
            episodeFetchCount++
            onEpisodeFetchStarted?.invoke(subjectId)
            deferredEpisodesBySubject[subjectId]?.let { deferred ->
                return try {
                    deferred.await()
                } catch (cancel: kotlin.coroutines.cancellation.CancellationException) {
                    onEpisodeFetchCancelled?.invoke(subjectId)
                    throw cancel
                }
            }
            return episodesBySubject[subjectId] ?: Result.success(emptyList())
        }

        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
    }

    private class RecordingCollectionRepository(
        private val episodeResult: Result<Unit> = Result.success(Unit),
        private val collectionResult: Result<Unit> = Result.success(Unit),
        private val progressResult: Result<Unit> = Result.success(Unit),
        private val deferredCollectionResult: CompletableDeferred<Result<Unit>>? = null,
        private val onCollectionUpdateStarted: ((Long) -> Unit)? = null,
        private val onCollectionUpdateCancelled: ((Long) -> Unit)? = null,
    ) : StubCollectionRepository() {
        val callOrder = mutableListOf<String>()
        val episodeCalls = mutableListOf<Triple<Long, List<ComposeEpisode>, Int>>()
        val collectionCalls = mutableListOf<Pair<Long, CollectionSubjectParam>>()
        val progressCalls = mutableListOf<Pair<Long, CollectionSubjectProgressParam>>()

        override suspend fun submitUpdateUserEpisode(
            subjectId: Long,
            episodes: List<ComposeEpisode>,
            @CollectionEpisodeType type: Int,
        ): Result<Unit> {
            callOrder += "episode"
            episodeCalls += Triple(subjectId, episodes, type)
            return episodeResult
        }

        override suspend fun submitUpdateSubjectCollection(
            subjectId: Long,
            update: CollectionSubjectParam,
        ): Result<Unit> {
            callOrder += "collection"
            collectionCalls += subjectId to update
            onCollectionUpdateStarted?.invoke(subjectId)
            deferredCollectionResult?.let { deferred ->
                return try {
                    deferred.await()
                } catch (cancel: kotlin.coroutines.cancellation.CancellationException) {
                    onCollectionUpdateCancelled?.invoke(subjectId)
                    throw cancel
                }
            }
            return collectionResult
        }

        override suspend fun submitUpdateSubjectProgress(
            subjectId: Long,
            update: CollectionSubjectProgressParam,
        ): Result<Unit> {
            callOrder += "progress"
            progressCalls += subjectId to update
            return progressResult
        }
    }
}
