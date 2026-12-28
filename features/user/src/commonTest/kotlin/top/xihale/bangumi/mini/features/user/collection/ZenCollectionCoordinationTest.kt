package top.xihale.bangumi.mini.features.user.collection

import androidx.datastore.preferences.core.Preferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.features.user.business.TimeMachineStringResolver
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserViewModel
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.ReportType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.api.client.cookie.BaseCookiesStorage
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.CacheResult
import top.xihale.bangumi.mini.shared.data.cache.CacheStats
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.collection.ComposeCollectionSnapshot
import top.xihale.bangumi.mini.shared.data.model.request.bgm.NextWebLoginParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserServicesEdit
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.DatabaseRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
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
        val multiLevelCache = NoopMultiLevelCache()
        try {
            val viewModel = UserViewModel(
                args = Screen.UserDetail(username = "xihale"),
                multiLevelCache = multiLevelCache,
                userRepository = StubUserRepository(),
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
        val multiLevelCache = NoopMultiLevelCache()
        try {
            val viewModel = UserViewModel(
                args = Screen.UserDetail(username = "xihale"),
                multiLevelCache = multiLevelCache,
                userRepository = StubUserRepository(),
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
        val multiLevelCache = NoopMultiLevelCache()
        try {
            val viewModel = UserViewModel(
                args = Screen.UserDetail(username = "xihale"),
                multiLevelCache = multiLevelCache,
                userRepository = StubUserRepository(),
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

    private object FakeTimeMachineStringResolver : TimeMachineStringResolver {
        override suspend fun collectionTypeLabel(@SubjectType subjectType: Int, @CollectionType collectionType: Int): String =
            "label-$subjectType-$collectionType"

        override suspend fun emptyCollectionLabel(): String = "empty"

        override suspend fun sectionTitle(@SubjectType subjectType: Int): String = "section-$subjectType"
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
            userRepository = StubUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoopCookiesStorage(),
            multiLevelCache = NoopMultiLevelCache(),
            personalStateStore = personalStateStore,
        )
    }

    private class FakeCollectionSubjectRepository(
        private val snapshots: Map<Pair<Int, Int>, ComposeCollectionSnapshot>,
    ) : SubjectRepository {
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

    private class StubUserRepository : UserRepository {
        override suspend fun fetchUserCollectionSubject(username: String, @SubjectType subjectType: Int, @CollectionType type: Int, offset: Int, limit: Int): Result<List<ComposeSubjectRelation>> = Result.success(emptyList())
        override fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long> = error("Unused")
        override fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String> = error("Unused")
        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = error("Unused")
        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = Result.success(ComposeUser.Empty)
        override suspend fun fetchSelfFriends(): Result<List<ComposeFriend>> = error("Unused")
        override suspend fun fetchUserList(param: ListUserParam): Result<List<ComposeUserDisplay>> = error("Unused")
        override suspend fun fetchUserListByPage(param: ListUserParam, offset: Int, limit: Int): ComposePage<ComposeUserDisplay> = error("Unused")
        override suspend fun fetchUserProfile(): Result<ComposeUser> = error("Unused")
        override suspend fun fetchUserEditInfo(): Result<ResultZip2<ComposeUserEdit, ComposeUserServicesEdit>> = error("Unused")
        override suspend fun fetchUserPrivacy(): Result<ComposeUserPrivacy> = error("Unused")
        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = error("Unused")
        override suspend fun fetchUserNotify(unread: Boolean?): Result<List<ComposeNotice>> = error("Unused")
        override suspend fun fetchUserPmConversation(page: Int): Result<List<ComposePmConversation>> = error("Unused")
        override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> = error("Unused")
        override suspend fun submitLogin(param: NextWebLoginParam): Result<ComposeUser> = error("Unused")
        override suspend fun submitUserPrivacy(privacy: UpdatePrivacyParam): Result<ComposeUserPrivacy> = error("Unused")
        override suspend fun submitRequestToken(formHash: String): Result<ComposeAuthToken> = error("Unused")
        override suspend fun submitUserInfoUpdate(avatarBytes: ByteArray, items: Map<String, String>, networkItems: SerializeMap<String, String>): Result<Unit> = error("Unused")
        override suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit> = error("Unused")
        override suspend fun submitMarkAllNotificationRead(): Result<Unit> = error("Unused")
        override suspend fun submitSendMessage(text: String, topic: String?, inputs: Map<String, String>): Result<Unit> = error("Unused")
        override suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit> = error("Unused")
        override suspend fun submitReport(id: Long, @ReportType type: Int, @ReportReason reason: Int, comment: String): Result<ComposeReportResult> = error("Unused")
    }

    private class NoopMultiLevelCache : MultiLevelCache {
        override suspend fun <T : Any> get(key: String, options: CacheOptions, deserializer: (ByteArray) -> T): CacheResult<T>? = null
        override suspend fun <T : Any> put(key: String, value: T, options: CacheOptions, serializer: (T) -> ByteArray) = Unit
        override suspend fun <T : Any> getOrFetch(key: String, options: CacheOptions, serializer: (T) -> ByteArray, deserializer: (ByteArray) -> T, fetcher: suspend () -> T): CacheResult<T> = error("Unused")
        override suspend fun remove(key: String) = Unit
        override suspend fun invalidatePrefix(prefix: String) = Unit
        override suspend fun invalidateNamespace(@CacheNamespace namespace: String) = Unit
        override suspend fun invalidateScope(@CacheScope scope: Int) = Unit
        override suspend fun invalidateTag(tag: String) = Unit
        override suspend fun pruneExpired(): Int = 0
        override suspend fun clearAll(): Long = 0L
        override suspend fun stats(): CacheStats = CacheStats()
        override suspend fun diskSizeBytes(): Long = 0L
    }

    private class InMemoryCacheRepository : CacheRepository {
        private val store = mutableMapOf<Preferences.Key<*>, Any>()

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> readSync(key: Preferences.Key<T>): T? = store[key] as? T

        @Suppress("UNCHECKED_CAST")
        override fun <T : Any> readSync(key: Preferences.Key<T>, default: T): T = (store[key] as? T) ?: default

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
        private val currentUser: ComposeUser = ComposeUser.Empty,
    ) : DatabaseRepository {
        override suspend fun fetchCurrentUser(): ComposeUser = currentUser
        override suspend fun sendSaveUser(composeUser: ComposeUser) = Unit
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

    private class NoopCookiesStorage : BaseCookiesStorage() {
        override fun storedCookieJsons(): List<String?> = emptyList()
        override fun inTransaction(block: () -> Unit) = block()
        override fun deleteCookie(name: String, domain: String, path: String?) = Unit
        override fun insertCookie(name: String, domain: String, path: String?, expires: Long?, cookieJson: String) = Unit
        override fun deleteExpiredCookies(timestamp: Long) = Unit
        override fun clearCookies() = Unit
    }
}
