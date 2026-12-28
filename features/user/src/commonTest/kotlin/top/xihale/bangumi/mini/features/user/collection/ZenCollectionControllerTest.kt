package top.xihale.bangumi.mini.features.user.collection

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_unknown
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheLayer
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.CacheStats
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.AppEvent
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionFacets
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionTagFacet
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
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

    private class TestHostHarness(
        private val scope: TestScope,
        initialState: ComposeZenCollectionState = ComposeZenCollectionState(),
        resolveUsername: (String?) -> String,
        isMyCollection: (String) -> Boolean,
        shouldHandleSubjectUpdate: () -> Boolean = { true },
        onDimensionChanged: (() -> Unit)? = null,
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
        )
    }

    private class InMemoryMultiLevelCache : MultiLevelCache {
        private val store = mutableMapOf<String, ByteArray>()

        fun putRaw(key: String, bytes: ByteArray) {
            store[key] = bytes
        }

        override suspend fun <T : Any> get(
            key: String,
            options: CacheOptions,
            deserializer: (ByteArray) -> T,
        ): CacheResult<T>? {
            val bytes = store[key] ?: return null
            return CacheResult(
                data = deserializer(bytes),
                layer = CacheLayer.MEMORY,
            )
        }

        override suspend fun <T : Any> put(
            key: String,
            value: T,
            options: CacheOptions,
            serializer: (T) -> ByteArray,
        ) {
            store[key] = serializer(value)
        }

        override suspend fun <T : Any> getOrFetch(
            key: String,
            options: CacheOptions,
            serializer: (T) -> ByteArray,
            deserializer: (ByteArray) -> T,
            fetcher: suspend () -> T,
        ): CacheResult<T> = error("Unused")

        override suspend fun remove(key: String) {
            store.remove(key)
        }

        override suspend fun invalidatePrefix(prefix: String) = Unit
        override suspend fun invalidateNamespace(@CacheNamespace namespace: String) = Unit
        override suspend fun invalidateScope(@CacheScope scope: Int) = Unit
        override suspend fun invalidateTag(tag: String) = Unit
        override suspend fun pruneExpired(): Int = 0
        override suspend fun clearAll(): Long = 0L
        override suspend fun stats(): CacheStats = CacheStats()
        override suspend fun diskSizeBytes(): Long = 0L
    }

    private class FakeSubjectRepository(
        private val responses: Map<Pair<Int, Int>, Result<ComposeCollectionSnapshot>> = emptyMap(),
        private val deferredResponses: Map<Pair<Int, Int>, CompletableDeferred<Result<ComposeCollectionSnapshot>>> = emptyMap(),
    ) : SubjectRepository {
        var myFetchCount: Int = 0
            private set
        var userFetchCount: Int = 0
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

        override fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long> = error("Unused")
        override fun fetchSubjectCommentPager(subjectId: Long, @CollectionType collectionType: Int): MemoryPagingController<ComposeReply, Long> = error("Unused")
        override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> = error("Unused")
        override fun fetchSubjectTagPager(param: ListTagParam): MemoryPagingController<ComposeTag, String> = error("Unused")
        override suspend fun fetchSubjectPreview(subject: ComposeSubject): Result<ComposeDoubanPhoto> = error("Unused")
        override suspend fun fetchCalendar(): Result<Map<String, List<ComposeHomeSection>>> = error("Unused")
        override suspend fun fetchTrends(@SubjectType type: Int, limit: Int): Result<List<ComposeHomeSection>> = error("Unused")
        override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> = error("Unused")
        override suspend fun fetchSubjectDetailByWeb(subjectId: Long): Result<ComposeSubjectWebInfo> = error("Unused")
        override suspend fun fetchSubjectWebInfoAndTags(subjectId: Long): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> = error("Unused")
        override suspend fun fetchSubjectParade(subjectId: Long): Result<ComposeParade> = error("Unused")
        override suspend fun fetchSubjectEpisode(episodeId: Long): Result<ComposeEpisode> = error("Unused")
        override suspend fun fetchSubjectEpisodes(subjectId: Long, @EpisodeType type: Int?, offset: Int, limit: Int): Result<List<ComposeEpisode>> = error("Unused")
        override suspend fun fetchSubjectAllEpisodes(subjectId: Long, @EpisodeType type: Int?): Result<List<ComposeEpisode>> = error("Unused")
        override suspend fun fetchSubjectEpisodeComments(episodeId: Long): Result<List<ComposeReply>> = error("Unused")
        override suspend fun fetchSubjectStats(id: Long): Result<ComposeSubjectStats> = error("Unused")
        override suspend fun fetchSubjectCharacter(subjectId: Long, type: Int?, offset: Int, limit: Int): Result<List<ComposeMonoDisplay>> = error("Unused")
        override suspend fun fetchSubjectPerson(subjectId: Long, position: Int?, offset: Int, limit: Int): Result<List<ComposeMonoDisplay>> = error("Unused")
        override suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchSubjectList(param: ListSubjectParam, offset: Int, pageSize: Int): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun invalidateCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int) = Unit
        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
        override suspend fun fetchSearchSubjects(body: SubjectSearchBody, offset: Int, limit: Int): Result<ComposePage<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
    }
}
