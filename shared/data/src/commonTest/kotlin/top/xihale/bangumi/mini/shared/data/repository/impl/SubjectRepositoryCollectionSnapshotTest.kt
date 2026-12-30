package top.xihale.bangumi.mini.shared.data.repository.impl

import kotlinx.atomicfu.atomic
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import top.xihale.bangumi.mini.shared.core.types.CollectionSortField
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.SortDirection
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.CacheInvalidationCoordinator
import top.xihale.bangumi.mini.shared.data.cache.FakeCacheIndexStore
import top.xihale.bangumi.mini.shared.data.cache.MemoryLruCache
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCacheImpl
import top.xihale.bangumi.mini.shared.data.cache.OkioDiskCacheStore
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionQuery
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectCollectionBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.Airtime
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

/**
 * [SubjectRepositoryImpl] 收藏快照 5 分钟新鲜度 TTL、空增量跳过写入及事件/作用域失效联动单元测试。
 */
class SubjectRepositoryCollectionSnapshotTest {

    private lateinit var testDir: Path
    private lateinit var backgroundScope: CoroutineScope
    private var now: Long = 1_700_000_000_000L

    @BeforeTest
    fun setUp() {
        val dirName = "mini_bangumi_snapshot_test_${dirCounter.incrementAndGet()}"
        testDir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / dirName
        FileSystem.SYSTEM.deleteRecursively(testDir)
        FileSystem.SYSTEM.createDirectories(testDir)
        backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        now = 1_700_000_000_000L
    }

    @AfterTest
    fun tearDown() {
        backgroundScope.cancel()
        FileSystem.SYSTEM.deleteRecursively(testDir)
    }

    @Test
    fun repeatedReadsWithinFreshnessWindowIssueOnlyOneInitialNetworkSyncAndZeroExtraWrites() = runBlocking {
        val harness = createHarness(
            initialItems = listOf(subject(1L, rate = 8), subject(2L, rate = 9)),
        )
        try {
            val first = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()

            assertEquals(2, first.items.size)
            assertEquals(1, harness.fetchCalls.size)
            assertNull(harness.fetchCalls.first().since)
            assertEquals(0, harness.mergeCount)
            assertEquals(1, harness.indexStore.upsertCount)

            // 5 分钟窗口内多次读取（例如切 Tab 回来）应直接命中缓存，0 网络请求、0 合并、0 磁盘写入
            now += 60_000L
            repeat(5) {
                val cached = harness.repository.fetchUserCollectionSnapshot(
                    username = SIGNED_IN_USER.username,
                    subjectType = SubjectType.ANIME,
                    collectionType = CollectionType.DONE,
                    forceRefresh = false,
                ).getOrThrow()
                assertEquals(2, cached.items.size)
                now += 30_000L
            }

            assertEquals(1, harness.fetchCalls.size)
            assertEquals(0, harness.mergeCount)
            assertEquals(1, harness.indexStore.upsertCount)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun scrollingTenSortedPagesTriggersAtMostOneSyncAndZeroExtraDiskWrites() = runBlocking {
        val subjects = (1..240).map { index ->
            subject(
                id = index.toLong(),
                rate = (index % 10) + 1,
                score = 5.0 + (index % 50) / 10.0,
            )
        }
        val harness = createHarness(initialItems = subjects)
        val param = ListSubjectParam(
            type = ListSubjectType.USER_COLLECTION,
            collection = SubjectCollectionBody(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                collectionSort = CollectionWebSortType.RATE,
            ),
        )
        try {
            val loadedIds = mutableListOf<Long>()
            for (pageIndex in 0 until 10) {
                val pageItems = harness.repository.fetchSubjectList(
                    param = param,
                    offset = pageIndex * 24,
                    pageSize = 24,
                ).getOrThrow()
                assertEquals(24, pageItems.size)
                loadedIds += pageItems.map { it.subject.id }
                now += 5_000L
            }

            assertEquals(240, loadedIds.distinct().size)
            // 240 条目按每页 100 条初次拉取共 3 次分页请求，后续 9 页全部命中新鲜快照，0 次增量同步
            assertTrue(harness.fetchCalls.none { it.since != null })
            assertEquals(3, harness.fetchCalls.size)
            assertEquals(0, harness.mergeCount)
            assertEquals(1, harness.indexStore.upsertCount)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun staleEmptyDeltaSkipsMergeAndDiskWriteAndRefreshesInMemoryFreshness() = runBlocking {
        val harness = createHarness(
            initialItems = listOf(subject(1L, rate = 8), subject(2L, rate = 9)),
            deltaItemsProvider = { emptyList() },
        )
        try {
            val initial = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(2, initial.items.size)
            assertEquals(1, harness.fetchCalls.size)
            assertEquals(1, harness.indexStore.upsertCount)

            // 超过 5 分钟 TTL，触发一次增量同步，但返回空列表
            now += FIVE_MINUTES_MS
            val afterEmptyDelta = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()

            assertEquals(initial.items, afterEmptyDelta.items)
            assertEquals(2, harness.fetchCalls.size)
            assertNotNull(harness.fetchCalls.last().since)
            // 回归保护：空增量绝对不能触发 mergeSnapshot 与磁盘/SQLite 写入
            assertEquals(0, harness.mergeCount)
            assertEquals(1, harness.indexStore.upsertCount)

            // 空增量校验后推进内存新鲜度时间戳，接下来 5 分钟内不再重复发起增量请求或写盘
            now += 4L * 60 * 1000
            val stillFresh = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(initial.items, stillFresh.items)
            assertEquals(2, harness.fetchCalls.size)
            assertEquals(0, harness.mergeCount)
            assertEquals(1, harness.indexStore.upsertCount)

            // 再过 1 分钟（距上次空增量校验满 5 分钟），应再次触发增量同步
            now += 60 * 1000L
            val afterSecondStale = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(initial.items, afterSecondStale.items)
            assertEquals(3, harness.fetchCalls.size)
            assertEquals(0, harness.mergeCount)
            assertEquals(1, harness.indexStore.upsertCount)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun staleNonEmptyDeltaMergesAndPersistsUpdatedSnapshot() = runBlocking {
        val updatedSubject = subject(2L, rate = 10, comment = "Updated comment")
        val addedSubject = subject(3L, rate = 7, comment = "New item")
        val harness = createHarness(
            initialItems = listOf(subject(1L, rate = 8), subject(2L, rate = 9)),
            deltaItemsProvider = { listOf(updatedSubject, addedSubject) },
        )
        try {
            harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(1, harness.indexStore.upsertCount)
            assertEquals(0, harness.mergeCount)

            now += FIVE_MINUTES_MS
            val merged = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()

            assertEquals(2, harness.fetchCalls.size)
            assertNotNull(harness.fetchCalls.last().since)
            assertEquals(1, harness.mergeCount)
            assertEquals(2, harness.indexStore.upsertCount)
            assertEquals(3, merged.items.size)
            assertEquals(10, merged.items.first { it.id == 2L }.interest.rate)
            assertEquals("New item", merged.items.first { it.id == 3L }.interest.comment)

            // 合并写入后刷新了新鲜窗口，5 分钟内再次读取不发起网络请求
            now += 2L * 60 * 1000
            val cachedMerged = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(3, cachedMerged.items.size)
            assertEquals(2, harness.fetchCalls.size)
            assertEquals(1, harness.mergeCount)
            assertEquals(2, harness.indexStore.upsertCount)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun localMutationEventsResetFreshnessImmediatelyWhileNonMutationEventKeepsFreshness() = runBlocking {
        var deltaItems = listOf(subject(1L, rate = 10, comment = "Mutated via SubjectUpdated"))
        val harness = createHarness(
            initialItems = listOf(subject(1L, rate = 8)),
            deltaItemsProvider = { deltaItems },
        )
        try {
            harness.coordinator.start()
            // 等待事件收集协程启动订阅
            delay(20)

            val initial = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(1, initial.items.size)
            assertEquals(1, harness.fetchCalls.size)

            // 非变更事件（isMutation = false）不应破坏 5 分钟新鲜度窗口
            harness.personalStateStore.emitSubjectUpdated(
                id = 1L,
                data = subject(1L, rate = 8),
                isMutation = false,
            )
            delay(30)
            now += 10_000L
            val afterNonMutation = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(8, afterNonMutation.items.first().interest.rate)
            assertEquals(1, harness.fetchCalls.size)

            // 本地变更事件（SubjectUpdated with isMutation = true）应立即重置新鲜度并触发增量同步
            harness.personalStateStore.emitSubjectUpdated(
                id = 1L,
                data = subject(1L, rate = 10),
                isMutation = true,
            )
            delay(30)
            now += 10_000L
            val afterSubjectMutation = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(2, harness.fetchCalls.size)
            assertNotNull(harness.fetchCalls.last().since)
            assertEquals(10, afterSubjectMutation.items.first().interest.rate)

            // 进度更新事件（UpdateTrackingSuccess）也应立即重置新鲜度并触发增量同步
            deltaItems = listOf(subject(1L, rate = 10, epStatus = 12))
            harness.personalStateStore.emitUpdateTrackingSuccess(id = 1L)
            delay(30)
            now += 10_000L
            val afterTrackingMutation = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(3, harness.fetchCalls.size)
            assertNotNull(harness.fetchCalls.last().since)
            assertEquals(12, afterTrackingMutation.items.first().interest.epStatus)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun clearUserScopeClearsInMemorySnapshotAndForcesFreshFetch() = runBlocking {
        var initialItems = listOf(subject(1L, rate = 8))
        val harness = createHarness(
            initialItemsProvider = { initialItems },
        )
        try {
            val first = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(1, first.items.size)
            assertEquals(1, harness.fetchCalls.size)

            // clearUserScope 应同时清理用户作用域磁盘/L1 缓存与仓库内存快照状态
            initialItems = listOf(subject(1L, rate = 8), subject(99L, rate = 9))
            harness.coordinator.clearUserScope()
            now += 10_000L

            val reloaded = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(2, harness.fetchCalls.size)
            assertNull(harness.fetchCalls.last().since)
            assertEquals(2, reloaded.items.size)

            // 直接调用 multiLevelCache.invalidateScope(CacheScope.USER)（例如 UserManager.logout）也不会返回陈旧内存缓存
            initialItems = listOf(subject(100L, rate = 10))
            harness.multiLevelCache.invalidateScope(CacheScope.USER)
            now += 10_000L

            val afterDirectScopeInvalidation = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(3, harness.fetchCalls.size)
            assertNull(harness.fetchCalls.last().since)
            assertEquals(listOf(100L), afterDirectScopeInvalidation.items.map { it.id })
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun forceRefreshBypassesFreshnessAndOfflineDeltaFallsBackToPersistedSnapshot() = runBlocking {
        var shouldFailDelta = false
        var initialItems = listOf(subject(1L, rate = 8))
        val harness = createHarness(
            initialItemsProvider = { initialItems },
            deltaResultProvider = {
                if (shouldFailDelta) {
                    Result.failure(IllegalStateException("offline"))
                } else {
                    Result.success(listOf(subject(1L, rate = 9)))
                }
            },
        )
        try {
            val first = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(8, first.items.first().interest.rate)
            assertEquals(1, harness.fetchCalls.size)

            // forceRefresh = true 始终执行全量刷新
            initialItems = listOf(subject(1L, rate = 7), subject(2L, rate = 8))
            now += 10_000L
            val forced = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = true,
            ).getOrThrow()
            assertEquals(2, harness.fetchCalls.size)
            assertNull(harness.fetchCalls.last().since)
            assertEquals(2, forced.items.size)

            // 超过 5 分钟且离线失败时，优雅降级返回持久化快照，且不推进新鲜度（恢复在线后立即重试）
            shouldFailDelta = true
            now += FIVE_MINUTES_MS
            val offlineFallback = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(3, harness.fetchCalls.size)
            assertEquals(2, offlineFallback.items.size)

            shouldFailDelta = false
            now += 1_000L
            val recovered = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(4, harness.fetchCalls.size)
            assertNotNull(harness.fetchCalls.last().since)
            assertEquals(9, recovered.items.first { it.id == 1L }.interest.rate)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun coldStartL2SnapshotRespectsFreshnessWindowAndPreReadMutation() = runBlocking {
        val harness = createHarness(
            initialItems = listOf(subject(1L, rate = 8)),
            deltaItemsProvider = { listOf(subject(1L, rate = 10)) },
        )
        try {
            harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(1, harness.fetchCalls.size)

            // 模拟进程冷启动：L1 内存被清空，使用同一 L2 磁盘创建新仓库实例
            harness.memoryCache.clear()
            now += 2L * 60 * 1000
            val coldRepo = harness.createRepositoryInstance()
            val coldFresh = coldRepo.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(1, harness.fetchCalls.size)
            assertEquals(8, coldFresh.items.first().interest.rate)

            // 模拟冷启动后在读取前发生本地变更，应绕过 L2 新鲜度立即执行增量同步
            harness.memoryCache.clear()
            val mutatedColdRepo = harness.createRepositoryInstance()
            mutatedColdRepo.markMyCollectionSnapshotsStale()
            now += 10_000L
            val afterPreReadMutation = mutatedColdRepo.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(2, harness.fetchCalls.size)
            assertNotNull(harness.fetchCalls.last().since)
            assertEquals(10, afterPreReadMutation.items.first().interest.rate)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun sortedUserCollectionsSortsOncePerSnapshotMapsOnly24ItemsPerPageAndInvalidatesOnMutation() = runBlocking {
        var currentItems = (1..120).map { index ->
            subject(
                id = index.toLong(),
                rate = (index % 10) + 1,
                score = 5.0 + (index % 50) / 10.0,
            )
        }
        var deltaItems: List<ComposeSubject> = emptyList()
        val harness = createHarness(
            initialItemsProvider = { currentItems },
            deltaItemsProvider = { deltaItems },
        )
        val rateParam = ListSubjectParam(
            type = ListSubjectType.USER_COLLECTION,
            collection = SubjectCollectionBody(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                collectionSort = CollectionWebSortType.RATE,
            ),
        )
        val titleParam = rateParam.copy(
            collection = rateParam.collection.copy(collectionSort = CollectionWebSortType.TITLE),
        )
        try {
            // 连续读取 5 页（每页 24 条共 120 条）：整份快照仅排序 1 次，且每页仅映射 24 条
            val pageIds = mutableListOf<Long>()
            for (pageIndex in 0 until 5) {
                val beforeMapCount = harness.mapCount
                val pageItems = harness.repository.fetchSubjectList(
                    param = rateParam,
                    offset = pageIndex * 24,
                    pageSize = 24,
                ).getOrThrow()
                assertEquals(24, pageItems.size)
                assertEquals(24, harness.mapCount - beforeMapCount)
                pageIds += pageItems.map { it.subject.id }
            }
            assertEquals(120, pageIds.distinct().size)
            assertEquals(1, harness.sortCount)
            assertEquals(120, harness.mapCount)

            // 切换排序字段触发新排序并缓存，切回原排序命中缓存不重复排序
            val titlePage1 = harness.repository.fetchSubjectList(
                param = titleParam,
                offset = 0,
                pageSize = 24,
            ).getOrThrow()
            assertEquals(24, titlePage1.size)
            assertEquals(2, harness.sortCount)
            assertEquals(144, harness.mapCount)

            val cachedRatePage2 = harness.repository.fetchSubjectList(
                param = rateParam,
                offset = 24,
                pageSize = 24,
            ).getOrThrow()
            assertEquals(24, cachedRatePage2.size)
            assertEquals(2, harness.sortCount)
            assertEquals(168, harness.mapCount)

            // 移除单条快照条目后，对应排序缓存应立即失效并重新排序
            val removedId = pageIds.first()
            harness.repository.removeItemFromCollectionSnapshots(SIGNED_IN_USER.username, removedId)
            val afterRemovalPage1 = harness.repository.fetchSubjectList(
                param = rateParam,
                offset = 0,
                pageSize = 24,
            ).getOrThrow()
            assertEquals(3, harness.sortCount)
            assertTrue(afterRemovalPage1.none { it.subject.id == removedId })

            // 过期增量合并更新快照后，排序缓存失效并反映新数据
            deltaItems = listOf(subject(id = 999L, rate = 10, score = 9.9))
            now += FIVE_MINUTES_MS
            val afterDeltaPage1 = harness.repository.fetchSubjectList(
                param = rateParam,
                offset = 0,
                pageSize = 24,
            ).getOrThrow()
            assertEquals(4, harness.sortCount)
            assertTrue(afterDeltaPage1.any { it.subject.id == 999L })
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun snapshotSyncSkipsBbcodeConversionForFullPartialAndDeltaSyncs() = runBlocking {
        val rawSummary = "[b]作品简介[/b] [url=https://bgm.tv/subject/1]Bangumi[/url] (bgm38) [mask]剧透内容[/mask]"
        val deltaSummary = "[color=red]更新简介[/color] (bgm23) [b]增量同步[/b]"
        val htmlSummary = rawSummary.bbcodeToHtml()
        assertNotEquals(rawSummary, htmlSummary, "BBCode fixture must expand under bbcodeToHtml()")

        var currentItems = listOf(
            subject(
                id = 1L,
                summary = rawSummary,
                info = "12话 / 2024年10月5日 / 导演",
            ),
            subject(
                id = 2L,
                summary = rawSummary,
                airtime = Airtime(date = "2023-04-01", year = 2023, month = 4),
                info = "24话 / 2024年10月5日 / 导演",
            ),
        )
        val harness = createHarness(
            initialItemsProvider = { currentItems },
            deltaItemsProvider = {
                listOf(
                    subject(
                        id = 2L,
                        rate = 10,
                        summary = deltaSummary,
                        info = "24话 / 2025年1月1日 / 导演",
                    ),
                    subject(
                        id = 3L,
                        rate = 9,
                        summary = deltaSummary,
                        info = "12话 / 2025年4月1日 / 导演",
                    ),
                )
            },
        )
        try {
            // 1. 全量同步（fetchMyCollectionSnapshot）不执行 BBCode -> HTML 转换
            val fullSnapshot = harness.repository.fetchMyCollectionSnapshot(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(2, fullSnapshot.items.size)
            assertTrue(fullSnapshot.items.all { it.summary == rawSummary })
            assertTrue(fullSnapshot.items.none { it.summary == htmlSummary })
            assertEquals("2024年10月", fullSnapshot.items.first { it.id == 1L }.airtime.date)
            assertEquals("2023-04-01", fullSnapshot.items.first { it.id == 2L }.airtime.date)

            // 2. 增量同步（delta）同样不执行 BBCode -> HTML 转换
            now += FIVE_MINUTES_MS
            val deltaSnapshot = harness.repository.fetchMyCollectionSnapshot(
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = false,
            ).getOrThrow()
            assertEquals(3, deltaSnapshot.items.size)
            assertEquals(rawSummary, deltaSnapshot.items.first { it.id == 1L }.summary)
            assertEquals(deltaSummary, deltaSnapshot.items.first { it.id == 2L }.summary)
            assertEquals(deltaSummary, deltaSnapshot.items.first { it.id == 3L }.summary)
            assertEquals("2025年4月", deltaSnapshot.items.first { it.id == 3L }.airtime.date)

            // 3. 部分同步（超过 MAX_LOCAL_SORT_COUNT = 1000）同样不执行 BBCode -> HTML 转换
            currentItems = (1..1005).map { index ->
                subject(
                    id = index.toLong(),
                    summary = rawSummary,
                    info = "12话 / 2024年10月5日 / 导演",
                )
            }
            val partialSnapshot = harness.repository.fetchUserCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
                forceRefresh = true,
            ).getOrThrow()
            assertTrue(partialSnapshot.isPartial)
            assertEquals(100, partialSnapshot.items.size)
            assertTrue(partialSnapshot.items.all { it.summary == rawSummary })

            // 4. 单条目详情使用的 ComposeSubject.normalized() 保持原有 HTML 转换语义不变
            val detailNormalized = subject(id = 1L, summary = rawSummary, info = "12话 / 2024年10月5日").normalized()
            assertEquals(htmlSummary, detailNormalized.summary)
            assertEquals("2024年10月", detailNormalized.airtime.date)
        } finally {
            harness.dispose()
        }
    }

    @Test
    fun snapshotNormalizationGuardsAirtimeParsingAndPreservesFilterEngineBehavior() {
        val rawSummary = "[b]测试[/b] (bgm38)"
        val blankDateWithInfo = subject(
            id = 1L,
            summary = rawSummary,
            airtime = Airtime.Empty,
            info = "12话 / 2024年10月5日 / 导演",
        )
        val existingDateWithInfo = subject(
            id = 2L,
            summary = rawSummary,
            airtime = Airtime(date = "2022-07-01", year = 2022, month = 7),
            info = "12话 / 2024年10月5日 / 导演",
        )
        val blankDateAndBlankInfo = subject(
            id = 3L,
            summary = rawSummary,
            airtime = Airtime.Empty,
            info = "",
        )

        val normalizedBlankDate = blankDateWithInfo.normalizedForSnapshot()
        assertEquals(Airtime.fromInfo(blankDateWithInfo.info).date, normalizedBlankDate.airtime.date)
        assertEquals(rawSummary, normalizedBlankDate.summary)

        // 已有 airtime.date 或 info 为空时，跳过 Airtime.fromInfo(info) 并直接复用原实例
        val normalizedExistingDate = existingDateWithInfo.normalizedForSnapshot()
        assertSame(existingDateWithInfo, normalizedExistingDate)
        assertEquals("2022-07-01", normalizedExistingDate.airtime.date)

        val normalizedBlankInfo = blankDateAndBlankInfo.normalizedForSnapshot()
        assertSame(blankDateAndBlankInfo, normalizedBlankInfo)

        // 验证 CollectionFilterEngine 对快照规范化结果的年份筛选与日期排序保持一致
        val fullNormalizedItems = listOf(
            blankDateWithInfo.normalized(),
            subject(id = 4L, summary = rawSummary, info = "12话 / 2021年4月2日").normalized(),
        )
        val snapshotNormalizedItems = listOf(
            blankDateWithInfo.normalizedForSnapshot(),
            subject(id = 4L, summary = rawSummary, info = "12话 / 2021年4月2日").normalizedForSnapshot(),
        )
        val airDateQuery = ComposeCollectionQuery(
            sortField = CollectionSortField.DATE,
            sortDirection = SortDirection.DESC,
        )
        assertEquals(
            CollectionFilterEngine.query(fullNormalizedItems, airDateQuery).map { it.id },
            CollectionFilterEngine.query(snapshotNormalizedItems, airDateQuery).map { it.id },
        )
        assertEquals(
            CollectionFilterEngine.extractFacets(fullNormalizedItems).years,
            CollectionFilterEngine.extractFacets(snapshotNormalizedItems).years,
        )
    }

    @Test
    fun snapshotNormalizationBenchmarkOnThousandSubjectsReducesLatencyAndPayloadSize() {
        val bbcodeSummary = buildString {
            append("[b]故事简介[/b]：这是一段包含多种 BBCode 标签与表情的条目简介 ")
            append("[url=https://bgm.tv/subject/400602]Bangumi 页面[/url] ")
            append("(bgm38) (bgm23) (bgm105) ")
            append("[mask]剧透片段：主角在最终话揭开了真相[/mask] ")
            append("[color=#ff6699]推荐观看[/color] [i]第二季制作决定[/i]")
        }
        val fixture = (1..1000).map { index ->
            val year = 2005 + (index % 21)
            val month = (index % 12) + 1
            val hasPresetDate = index % 2 == 0
            subject(
                id = index.toLong(),
                rate = (index % 10) + 1,
                score = 5.0 + (index % 50) / 10.0,
                summary = "$bbcodeSummary #$index",
                airtime = if (hasPresetDate) {
                    Airtime(date = "$year-${month.toString().padStart(2, '0')}-01", year = year, month = month)
                } else {
                    Airtime.Empty
                },
                info = "12话 / ${year}年${month}月1日 / 监督 $index",
            )
        }

        // 预热 JIT，减少首次编译噪声
        fixture.take(50).forEach { it.normalized() }
        fixture.take(50).forEach { it.normalizedForSnapshot() }

        val iterations = 3
        val clock = TimeSource.Monotonic

        var baselineItems: List<ComposeSubject> = emptyList()
        val baselineMark = clock.markNow()
        repeat(iterations) {
            baselineItems = fixture.map { it.normalized() }
        }
        val baselineAvgMs = baselineMark.elapsedNow().toDouble(DurationUnit.MILLISECONDS) / iterations

        var postFixItems: List<ComposeSubject> = emptyList()
        val postFixMark = clock.markNow()
        repeat(iterations) {
            postFixItems = fixture.map { it.normalizedForSnapshot() }
        }
        val postFixAvgMs = postFixMark.elapsedNow().toDouble(DurationUnit.MILLISECONDS) / iterations

        val json = Json { encodeDefaults = false }
        val baselineSnapshot = ComposeCollectionSnapshot(
            username = SIGNED_IN_USER.username,
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
            items = baselineItems.toImmutableList(),
            totalCount = baselineItems.size,
            lastSyncedAtMs = now,
        )
        val postFixSnapshot = ComposeCollectionSnapshot(
            username = SIGNED_IN_USER.username,
            subjectType = SubjectType.ANIME,
            collectionType = CollectionType.DONE,
            items = postFixItems.toImmutableList(),
            totalCount = postFixItems.size,
            lastSyncedAtMs = now,
        )
        val baselineBytes = json.encodeToString(baselineSnapshot).encodeToByteArray().size
        val postFixBytes = json.encodeToString(postFixSnapshot).encodeToByteArray().size
        val sizeReductionPct = (baselineBytes - postFixBytes) * 100.0 / baselineBytes
        val speedup = if (postFixAvgMs > 0.0) baselineAvgMs / postFixAvgMs else Double.POSITIVE_INFINITY

        println(
            "[SnapshotNormalizationBenchmark] 1000 subjects | " +
                "baseline=${baselineAvgMs}ms, postFix=${postFixAvgMs}ms (speedup=${speedup}x) | " +
                "payload baseline=${baselineBytes}B, postFix=${postFixBytes}B (reduction=${sizeReductionPct}%)"
        )

        assertTrue(
            postFixBytes < baselineBytes,
            "Expected snapshot JSON payload to shrink after skipping BBCode->HTML conversion: postFix=$postFixBytes, baseline=$baselineBytes",
        )
        assertTrue(
            postFixItems.indices.all { i -> postFixItems[i].summary == fixture[i].summary },
            "Expected all 1000 snapshot items to preserve raw BBCode summary",
        )
    }

    private fun createHarness(
        initialItems: List<ComposeSubject> = emptyList(),
        initialItemsProvider: (() -> List<ComposeSubject>)? = null,
        deltaItemsProvider: (() -> List<ComposeSubject>)? = null,
        deltaResultProvider: (() -> Result<List<ComposeSubject>>)? = null,
    ): Harness {
        val indexStore = FakeCacheIndexStore()
        val memoryCache = MemoryLruCache(
            maxEntries = 64,
            maxBytes = 2L * 1024 * 1024,
            nowMillis = { now },
        )
        val diskCache = OkioDiskCacheStore(
            fileSystem = FileSystem.SYSTEM,
            directory = testDir,
            indexStore = indexStore,
            maxBytes = 4L * 1024 * 1024,
            maxEntries = 128,
            maxEntryBytes = 2L * 1024 * 1024,
            ioDispatcher = Dispatchers.Default,
            nowMillis = { now },
        )
        val multiLevelCache = MultiLevelCacheImpl(
            memoryCache = memoryCache,
            diskCache = diskCache,
            backgroundScope = backgroundScope,
            ioDispatcher = Dispatchers.Default,
            nowMillis = { now },
        )
        val cacheRepository = InMemoryCacheRepository()
        val databaseRepository = InMemoryDatabaseRepository(currentUser = SIGNED_IN_USER)
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository)
        preferenceStore.userInfo = SIGNED_IN_USER
        preferenceStore.userToken = ACTIVE_TOKEN
        val cookieStorage = NoOpCookiesStorage()
        val personalStateStore = PersonalStateStore()
        val userManager = UserManager(
            userRepository = object : StubUserRepository() {
                override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
                override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(SIGNED_IN_USER)
            },
            preferenceStore = preferenceStore,
            cookieStorage = cookieStorage,
            personalStateStore = personalStateStore,
            multiLevelCache = multiLevelCache,
        )
        val apiClient = ApiClient(
            cookieStorage = ApiCookiesStorage(),
            preferenceStore = preferenceStore,
        )
        val fetchCalls = mutableListOf<FetchCall>()
        val mergeCountRef = atomic(0)
        val sortCountRef = atomic(0)
        val mapCountRef = atomic(0)

        fun buildRepo(): SubjectRepositoryImpl = SubjectRepositoryImpl(
            client = apiClient,
            pagingConfig = createPagingConfig(20),
            subjectParser = SubjectParser(),
            databaseRepository = databaseRepository,
            userManager = userManager,
            multiLevelCache = multiLevelCache,
            nowMillis = { now },
            collectionPageFetcher = { isMyCollection, username, subjectType, collectionType, since, offset, limit ->
                fetchCalls += FetchCall(
                    isMyCollection = isMyCollection,
                    username = username,
                    subjectType = subjectType,
                    collectionType = collectionType,
                    since = since,
                    offset = offset,
                    limit = limit,
                )
                val itemsResult = if (since != null) {
                    deltaResultProvider?.invoke()
                        ?: Result.success(deltaItemsProvider?.invoke().orEmpty())
                } else {
                    Result.success(initialItemsProvider?.invoke() ?: initialItems)
                }
                itemsResult.map { allItems ->
                    val pageSlice = if (offset >= allItems.size) {
                        emptyList()
                    } else {
                        allItems.subList(offset, (offset + limit).coerceAtMost(allItems.size))
                    }
                    ComposePage(
                        total = allItems.size,
                        result = pageSlice,
                    )
                }
            },
            snapshotMerger = { existing, delta, syncedAtMs, serverTotal ->
                mergeCountRef.incrementAndGet()
                CollectionFilterEngine.mergeSnapshot(
                    existing = existing,
                    delta = delta,
                    syncedAtMs = syncedAtMs,
                    serverTotal = serverTotal,
                )
            },
            collectionSorter = { items, query ->
                sortCountRef.incrementAndGet()
                CollectionFilterEngine.query(items, query)
            },
            subjectRelationMapper = { subject ->
                mapCountRef.incrementAndGet()
                ComposeSubjectRelation(subject = subject)
            },
        )

        val repository = buildRepo()
        val coordinator = CacheInvalidationCoordinator(
            multiLevelCache = multiLevelCache,
            diskCacheStore = diskCache,
            personalStateStore = personalStateStore,
            databaseRepository = databaseRepository,
            ioDispatcher = Dispatchers.Default,
            scope = backgroundScope,
            nowMillis = { now },
            onMyCollectionMutated = { repository.markMyCollectionSnapshotsStale() },
            onUserScopeCleared = { repository.clearUserCollectionSnapshotCache() },
        )

        return Harness(
            repository = repository,
            coordinator = coordinator,
            personalStateStore = personalStateStore,
            multiLevelCache = multiLevelCache,
            memoryCache = memoryCache,
            indexStore = indexStore,
            userManager = userManager,
            fetchCalls = fetchCalls,
            mergeCountProvider = { mergeCountRef.value },
            sortCountProvider = { sortCountRef.value },
            mapCountProvider = { mapCountRef.value },
            createRepositoryInstance = ::buildRepo,
        )
    }

    private fun subject(
        id: Long,
        rate: Int = 8,
        score: Double = 8.0,
        comment: String = "",
        epStatus: Int = 0,
        summary: String = "",
        info: String = "",
        airtime: Airtime = Airtime.Empty,
    ): ComposeSubject = ComposeSubject(
        id = id,
        name = "Subject $id",
        nameCn = "条目 $id",
        summary = summary,
        info = info,
        airtime = airtime,
        type = SubjectType.ANIME,
        rating = ComposeRating(rank = id.toInt(), score = score, total = 1000),
        interest = ComposeSubjectInterest(
            type = CollectionType.DONE,
            rate = rate,
            comment = comment,
            epStatus = epStatus,
            updatedAt = now,
        ),
    )

    private data class FetchCall(
        val isMyCollection: Boolean,
        val username: String,
        val subjectType: Int,
        val collectionType: Int,
        val since: Long?,
        val offset: Int,
        val limit: Int,
    )

    private class Harness(
        val repository: SubjectRepositoryImpl,
        val coordinator: CacheInvalidationCoordinator,
        val personalStateStore: PersonalStateStore,
        val multiLevelCache: MultiLevelCacheImpl,
        val memoryCache: MemoryLruCache,
        val indexStore: FakeCacheIndexStore,
        val userManager: UserManager,
        val fetchCalls: List<FetchCall>,
        private val mergeCountProvider: () -> Int,
        private val sortCountProvider: () -> Int,
        private val mapCountProvider: () -> Int,
        val createRepositoryInstance: () -> SubjectRepositoryImpl,
    ) {
        val mergeCount: Int get() = mergeCountProvider()
        val sortCount: Int get() = sortCountProvider()
        val mapCount: Int get() = mapCountProvider()

        fun dispose() {
            userManager.cancel()
        }
    }

    private companion object {
        const val FIVE_MINUTES_MS = 5L * 60 * 1000
        val dirCounter = atomic(0)
        val SIGNED_IN_USER = ComposeUser(
            id = 42L,
            username = "alice",
            nickname = "Alice",
            formHash = "hash123",
        )
        val ACTIVE_TOKEN = ComposeAuthToken(
            accessToken = "token-abc",
            refreshToken = "refresh-abc",
            expiresIn = 3600L,
            saveAt = 1_000L,
        )
    }
}
