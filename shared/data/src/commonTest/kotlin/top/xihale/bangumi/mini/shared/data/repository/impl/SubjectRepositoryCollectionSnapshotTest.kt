package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.datastore.preferences.core.Preferences
import io.ktor.http.Cookie
import io.ktor.http.Url
import kotlinx.atomicfu.atomic
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import okio.FileSystem
import okio.Path
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.ReportType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.defaultJson
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.api.client.cookie.ApiCookiesStorage
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.CacheEntryMeta
import top.xihale.bangumi.mini.shared.data.cache.CacheIndexStore
import top.xihale.bangumi.mini.shared.data.cache.CacheInvalidationCoordinator
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.MemoryLruCache
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCacheImpl
import top.xihale.bangumi.mini.shared.data.cache.OkioDiskCacheStore
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.collection.CollectionFilterEngine
import top.xihale.bangumi.mini.shared.data.model.request.bgm.NextWebLoginParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectCollectionBody
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserServicesEdit
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createPagingConfig
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

            // 显式失效快照后，排序缓存同步清理
            currentItems = (201..248).map { index -> subject(id = index.toLong(), rate = 9) }
            harness.repository.invalidateCollectionSnapshot(
                username = SIGNED_IN_USER.username,
                subjectType = SubjectType.ANIME,
                collectionType = CollectionType.DONE,
            )
            val afterInvalidatePage1 = harness.repository.fetchSubjectList(
                param = rateParam,
                offset = 0,
                pageSize = 24,
            ).getOrThrow()
            assertEquals(5, harness.sortCount)
            assertTrue(afterInvalidatePage1.all { it.subject.id in 201L..248L })
        } finally {
            harness.dispose()
        }
    }

    private fun createHarness(
        initialItems: List<ComposeSubject> = emptyList(),
        initialItemsProvider: (() -> List<ComposeSubject>)? = null,
        deltaItemsProvider: (() -> List<ComposeSubject>)? = null,
        deltaResultProvider: (() -> Result<List<ComposeSubject>>)? = null,
    ): Harness {
        val indexStore = CountingCacheIndexStore()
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
        val databaseRepository = InMemoryDatabaseRepository(SIGNED_IN_USER)
        val preferenceStore = PreferenceStore(cacheRepository, databaseRepository)
        preferenceStore.userInfo = SIGNED_IN_USER
        preferenceStore.userToken = ACTIVE_TOKEN
        val cookieStorage = FakeCookiesStorage()
        val personalStateStore = PersonalStateStore()
        val userManager = UserManager(
            userRepository = StubUserRepository(),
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
    ): ComposeSubject = ComposeSubject(
        id = id,
        name = "Subject $id",
        nameCn = "条目 $id",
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
        val indexStore: CountingCacheIndexStore,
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

    private class CountingCacheIndexStore : CacheIndexStore {
        private val mutex = Mutex()
        private val entries = mutableMapOf<String, CacheEntryMeta>()
        private val upserts = atomic(0)

        val upsertCount: Int get() = upserts.value

        override suspend fun upsert(meta: CacheEntryMeta) = mutex.withLock {
            upserts.incrementAndGet()
            entries[meta.key] = meta
        }

        override suspend fun get(key: String): CacheEntryMeta? = mutex.withLock {
            entries[key]
        }

        override suspend fun touchAccess(key: String, accessTime: Long) = mutex.withLock {
            entries[key]?.let { entries[key] = it.copy(lastAccessAt = accessTime) }
            Unit
        }

        override suspend fun touchAccessBatch(updates: List<Pair<String, Long>>) = mutex.withLock {
            for ((key, accessTime) in updates) {
                entries[key]?.let { entries[key] = it.copy(lastAccessAt = accessTime) }
            }
        }

        override suspend fun remove(key: String): CacheEntryMeta? = mutex.withLock {
            entries.remove(key)
        }

        override suspend fun removeAll(keys: Collection<String>): List<CacheEntryMeta> = mutex.withLock {
            keys.mapNotNull { entries.remove(it) }
        }

        override suspend fun removeByNamespace(@CacheNamespace namespace: String): List<CacheEntryMeta> =
            mutex.withLock {
                val removed = entries.values.filter { it.namespace == namespace }
                removed.forEach { entries.remove(it.key) }
                removed
            }

        override suspend fun removeByScope(@CacheScope scope: Int): List<CacheEntryMeta> =
            mutex.withLock {
                val removed = entries.values.filter { it.scope == scope }
                removed.forEach { entries.remove(it.key) }
                removed
            }

        override suspend fun removeByTag(tag: String): List<CacheEntryMeta> = mutex.withLock {
            val removed = entries.values.filter { CacheKey.hasTag(it.tags, tag) }
            removed.forEach { entries.remove(it.key) }
            removed
        }

        override suspend fun removeByPrefix(prefix: String): List<CacheEntryMeta> = mutex.withLock {
            val removed = entries.values.filter { it.key.startsWith(prefix) }
            removed.forEach { entries.remove(it.key) }
            removed
        }

        override suspend fun removeExpired(now: Long): List<CacheEntryMeta> = mutex.withLock {
            val removed = entries.values.filter { it.isExpired(now) }
            removed.forEach { entries.remove(it.key) }
            removed
        }

        override suspend fun keysByPrefix(prefix: String): List<String> = mutex.withLock {
            entries.keys.filter { it.startsWith(prefix) }
        }

        override suspend fun keysByTag(tag: String): List<String> = mutex.withLock {
            entries.values.filter { CacheKey.hasTag(it.tags, tag) }.map { it.key }
        }

        override suspend fun keysByNamespace(@CacheNamespace namespace: String): List<String> =
            mutex.withLock {
                entries.values.filter { it.namespace == namespace }.map { it.key }
            }

        override suspend fun keysByScope(@CacheScope scope: Int): List<String> = mutex.withLock {
            entries.values.filter { it.scope == scope }.map { it.key }
        }

        override suspend fun expiredKeys(now: Long): List<String> = mutex.withLock {
            entries.values.filter { it.isExpired(now) }.map { it.key }
        }

        override suspend fun leastRecentlyUsed(limit: Int): List<CacheEntryMeta> = mutex.withLock {
            entries.values.sortedBy { it.lastAccessAt }.take(limit)
        }

        override suspend fun allEntries(): List<CacheEntryMeta> = mutex.withLock {
            entries.values.toList()
        }

        override suspend fun allFileNames(): Set<String> = mutex.withLock {
            entries.values.map { it.fileName }.toSet()
        }

        override suspend fun totalBytes(): Long = mutex.withLock {
            entries.values.sumOf { it.sizeBytes }
        }

        override suspend fun entryCount(): Int = mutex.withLock {
            entries.size
        }

        override suspend fun clear(): List<CacheEntryMeta> = mutex.withLock {
            val all = entries.values.toList()
            entries.clear()
            all
        }
    }

    private class FakeCookiesStorage : BaseCookiesStorage() {
        override fun storedCookieJsons(): List<String?> = emptyList()
        override fun inTransaction(block: () -> Unit) = block()
        override fun deleteCookie(name: String, domain: String, path: String?) = Unit
        override fun insertCookie(name: String, domain: String, path: String?, expires: Long?, cookieJson: String) = Unit
        override fun deleteExpiredCookies(timestamp: Long) = Unit
        override fun clearCookies() = Unit
    }

    private class InMemoryCacheRepository : CacheRepository {
        private val store = mutableMapOf<Preferences.Key<*>, Any>()

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> readSync(key: Preferences.Key<T>): T? = store[key] as? T

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> readSync(key: Preferences.Key<T>, default: T): T =
            (store[key] as? T) ?: default

        override suspend fun <T : Any> read(key: Preferences.Key<T>): T? = readSync(key)

        override suspend fun <T : Any> write(key: Preferences.Key<T>, value: T): Result<Unit> {
            store[key] = value
            return Result.success(Unit)
        }

        override fun <T : Any> writeAsync(key: Preferences.Key<T>, value: T) {
            store[key] = value
        }
    }

    private class InMemoryDatabaseRepository(
        private var currentUser: ComposeUser,
    ) : DatabaseRepository {
        override suspend fun fetchCurrentUser(): ComposeUser = currentUser
        override suspend fun sendSaveUser(composeUser: ComposeUser) {
            currentUser = composeUser
        }

        override suspend fun getString(key: String, default: String): String = default
        override suspend fun getBoolean(key: String, default: Boolean): Boolean = default
        override suspend fun getLong(key: String, default: Long): Long = default
        override suspend fun getShort(key: String, default: Short): Short = default
        override suspend fun getInt(key: String, default: Int): Int = default
        override suspend fun getFloat(key: String, default: Float): Float = default
        override suspend fun <T> get(key: String, default: T, deserializable: KSerializer<T>): T = default
        override suspend fun put(key: String, value: String) = Unit
        override suspend fun put(key: String, value: Boolean) = Unit
        override suspend fun put(key: String, value: Long) = Unit
        override suspend fun put(key: String, value: Short) = Unit
        override suspend fun put(key: String, value: Int) = Unit
        override suspend fun put(key: String, value: Float) = Unit
        override suspend fun <T> put(key: String, data: T, serializable: KSerializer<T>) = Unit
        override suspend fun clearSubjectPreviewMappings() = Unit
        override suspend fun deleteExpiredSerializable(expireBeforeMs: Long) = Unit
        override suspend fun querySearchHistory(): List<String> = emptyList()
        override suspend fun saveSearchHistory(keyword: String, timestamp: Long) = Unit
        override suspend fun deleteSearchHistory(keyword: String) = Unit
        override suspend fun clearSearchHistory() = Unit
    }

    private class StubUserRepository : UserRepository {
        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
        override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(SIGNED_IN_USER)
        override fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long> = error("Unused")
        override fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String> = error("Unused")
        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = error("Unused")
        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = error("Unused")
        override suspend fun fetchSelfFriends(): Result<List<ComposeFriend>> = error("Unused")
        override suspend fun fetchUserList(param: ListUserParam): Result<List<ComposeUserDisplay>> = error("Unused")
        override suspend fun fetchUserListByPage(param: ListUserParam, offset: Int, limit: Int): ComposePage<ComposeUserDisplay> = error("Unused")
        override suspend fun fetchUserEditInfo(): Result<ResultZip2<ComposeUserEdit, ComposeUserServicesEdit>> = error("Unused")
        override suspend fun fetchUserPrivacy(): Result<ComposeUserPrivacy> = error("Unused")
        override suspend fun fetchUserNotify(unread: Boolean?): Result<List<ComposeNotice>> = error("Unused")
        override suspend fun fetchUserPmConversation(page: Int): Result<List<ComposePmConversation>> = error("Unused")
        override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> = error("Unused")
        override suspend fun fetchUserCollectionSubject(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType type: Int,
            offset: Int,
            limit: Int,
        ): Result<List<ComposeSubjectRelation>> = error("Unused")
        override suspend fun submitLogin(param: NextWebLoginParam): Result<ComposeUser> = error("Unused")
        override suspend fun submitUserPrivacy(privacy: UpdatePrivacyParam): Result<ComposeUserPrivacy> = error("Unused")
        override suspend fun submitRequestToken(formHash: String): Result<ComposeAuthToken> = error("Unused")
        override suspend fun submitUserInfoUpdate(
            avatarBytes: ByteArray,
            items: Map<String, String>,
            networkItems: SerializeMap<String, String>,
        ): Result<Unit> = error("Unused")
        override suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit> = error("Unused")
        override suspend fun submitMarkAllNotificationRead(): Result<Unit> = error("Unused")
        override suspend fun submitSendMessage(
            text: String,
            topic: String?,
            inputs: Map<String, String>,
        ): Result<Unit> = error("Unused")
        override suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit> = error("Unused")
        override suspend fun submitReport(
            id: Long,
            @ReportType type: Int,
            @ReportReason reason: Int,
            comment: String,
        ): Result<ComposeReportResult> = error("Unused")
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
