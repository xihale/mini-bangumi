package top.xihale.bangumi.mini.features.user.collection

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.user.business.FakeTimeMachineStringResolver
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserViewModel
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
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
        val userManager = createUserManager(loggedInUsername = "xihale", personalStateStore = personalStateStore)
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
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.filteredItems.map { it.id } == listOf(1L, 2L)
            }

            // 连续快速输入关键词：UI 状态中的 query.keyword 必须立即更新，且前序在途检索任务必须被取消
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Cowboy")))
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.query.keyword == "Cowboy" &&
                    viewModel.collectionQueryJob != null
            }
            val firstJob = viewModel.collectionQueryJob

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("NonExistent")))
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.query.keyword == "NonExistent" &&
                    firstJob?.isCancelled == true &&
                    viewModel.collectionQueryJob != null &&
                    viewModel.collectionQueryJob !== firstJob
            }
            val secondJob = viewModel.collectionQueryJob

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Frieren")))
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.query.keyword == "Frieren" &&
                    secondJob?.isCancelled == true
            }

            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.filteredItems.map { it.id } == listOf(frieren.id)
            }
            // 等待可能的残留协程
            delay(30)
            val finalCollection = viewModel.container.stateFlow.value.data.collection
            assertEquals("Frieren", finalCollection.query.keyword)
            assertEquals(listOf(frieren.id), finalCollection.filteredItems.map { it.id })
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun subjectUpdateCancelsInFlightQueryAndIncrementallyUpdatesIndexAndFacets() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userManager = createUserManager(loggedInUsername = "xihale", personalStateStore = personalStateStore)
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
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.rawSnapshotItems.size == 2
            }

            // 启动一个防抖中的关键词检索，然后立即触发条目变更事件
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("二刷")))
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.query.keyword == "二刷" &&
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
            awaitUntil {
                val collection = viewModel.container.stateFlow.value.data.collection
                inFlightKeywordJob?.isCancelled == true &&
                    collection.filteredItems.map { it.id } == listOf(frieren.id) &&
                    collection.facets.tags.any { it.name == "二刷" && it.isUserTag }
            }

            assertTrue(inFlightKeywordJob?.isCancelled == true)
            val collection = viewModel.container.stateFlow.value.data.collection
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
        val userManager = createUserManager(loggedInUsername = "xihale", personalStateStore = personalStateStore)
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
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.filteredItems.map { it.id } == listOf(1L, 2L)
            }

            // 触发防抖检索后立即切换收藏状态维度
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeKeyword("Cowboy")))
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.query.keyword == "Cowboy" &&
                    viewModel.collectionQueryJob != null
            }
            val previousQueryJob = viewModel.collectionQueryJob

            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnChangeCollectionType(CollectionType.DOING)))
            val expectedDoingKey = ComposeZenCollectionState.snapshotKey("xihale", SubjectType.ANIME, CollectionType.DOING)
            awaitUntil {
                previousQueryJob?.isCancelled == true &&
                    viewModel.container.stateFlow.value.data.collection.loadedKey == expectedDoingKey
            }
            assertTrue(previousQueryJob?.isCancelled == true)

            // 清除关键词以查看 DOING 快照
            viewModel.onEvent(UserEvent.Action.OnCollectionAction(ZenCollectionAction.OnClearAllFilters))
            awaitUntil {
                viewModel.container.stateFlow.value.data.collection.filteredItems.map { it.id } == listOf(doingAnime.id)
            }

            val finalCollection = viewModel.container.stateFlow.value.data.collection
            assertEquals(CollectionType.DOING, finalCollection.collectionType)
            assertEquals(expectedDoingKey, finalCollection.loadedKey)
            assertEquals(listOf(doingAnime.id), finalCollection.filteredItems.map { it.id })
        } finally {
            userManager.cancel()
        }
    }

    private suspend fun awaitUntil(
        timeoutMs: Long = 2_000L,
        pollMs: Long = 5L,
        condition: () -> Boolean,
    ) {
        val deadline = kotlin.time.TimeSource.Monotonic.markNow()
        while (!condition()) {
            if (deadline.elapsedNow().inWholeMilliseconds >= timeoutMs) {
                throw AssertionError("Condition not met within ${timeoutMs}ms")
            }
            delay(pollMs)
        }
    }

    private fun createUserManager(
        loggedInUsername: String,
        personalStateStore: PersonalStateStore,
    ): UserManager {
        val loggedInUser = ComposeUser(id = 1L, username = loggedInUsername, nickname = loggedInUsername)
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(currentUser = loggedInUser),
        ).apply {
            userInfo = loggedInUser
            settings = ComposeSetting.Default
        }
        return UserManager(
            userRepository = createStubUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = personalStateStore,
        )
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
    }

    private class FakeCollectionSubjectRepository(
        private val snapshots: Map<Pair<Int, Int>, ComposeCollectionSnapshot>,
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

        override suspend fun invalidateCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int) = Unit
        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
    }
}
