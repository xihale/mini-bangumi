package top.xihale.bangumi.mini.features.user.business

import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.KSerializer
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
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeCollectionInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectStats
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserServicesEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserStats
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
 * [UserViewModel] 时光机按统计门控请求与分组构建逻辑单元测试。
 */
class UserViewModelTimeMachineTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun zeroCountsAcrossAllSubjectTypesTriggersZeroRequests() = runBlocking {
        val repository = RecordingUserRepository()
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "visitor_zero",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "visitor_zero",
                stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
            )

            viewModel.refreshTimeMachine(user)
            viewModel.timeMachineJob?.join()

            assertEquals(0, repository.recordedRequests.size)
            assertTrue(viewModel.container.stateFlow.value.data.timeMachine.isEmpty())
            assertEquals(0, cache.putCount)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun onlyWishOnHoldDroppedWithZeroCollectAndDoingTriggersZeroRequests() = runBlocking {
        val repository = RecordingUserRepository()
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "wish_only_user",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "wish_only_user",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(wish = 12, onHold = 3, dropped = 2, collect = 0, doing = 0),
                        book = ComposeCollectionInfo(wish = 4, collect = 0, doing = 0),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            assertEquals(0, repository.recordedRequests.size)
            assertTrue(sections.isEmpty())
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun onlyAnimeCollectPositiveTriggersSingleDoneRequest() = runBlocking {
        val animeSubject = ComposeSubject(id = 101L, name = "Frieren")
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = animeSubject))),
            ),
        )
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "anime_only",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "anime_only",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(collect = 5, doing = 0),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            assertEquals(
                listOf(CollectionRequest("anime_only", SubjectType.ANIME, CollectionType.DONE, 10)),
                repository.recordedRequests,
            )
            assertEquals(2, sections.size)
            assertEquals(SubjectType.ANIME.toString(), sections[0].key)
            assertEquals("section:${SubjectType.ANIME}", sections[0].header.title)
            assertEquals("label:${SubjectType.ANIME}:${CollectionType.DONE} 5", sections[0].header.subtitle)
            assertEquals("101", sections[1].key)
            assertEquals(animeSubject, sections[1].item)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun mixedNonZeroStatsFetchesOnlyPositivePairsPreservingOrderHeadersAndDeduplication() = runBlocking {
        val animeDone1 = ComposeSubject(id = 1001L, name = "Anime Done 1")
        val animeShared = ComposeSubject(id = 1002L, name = "Anime Shared")
        val animeDoing2 = ComposeSubject(id = 1003L, name = "Anime Doing 2")
        val gameDoing = ComposeSubject(id = 2001L, name = "Game Doing")
        val realDone = ComposeSubject(id = 3001L, name = "Real Done")

        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(
                    listOf(ComposeSubjectRelation(subject = animeDone1), ComposeSubjectRelation(subject = animeShared))
                ),
                (SubjectType.ANIME to CollectionType.DOING) to Result.success(
                    listOf(ComposeSubjectRelation(subject = animeShared), ComposeSubjectRelation(subject = animeDoing2))
                ),
                (SubjectType.GAME to CollectionType.DOING) to Result.success(
                    listOf(ComposeSubjectRelation(subject = gameDoing))
                ),
                (SubjectType.REAL to CollectionType.DONE) to Result.success(
                    listOf(ComposeSubjectRelation(subject = realDone))
                ),
            ),
        )
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "mixed_user",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "mixed_user",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(collect = 10, doing = 2),
                        book = ComposeCollectionInfo.Empty,
                        game = ComposeCollectionInfo(collect = 0, doing = 1, wish = 3),
                        music = ComposeCollectionInfo.Empty,
                        real = ComposeCollectionInfo(collect = 4, doing = 0, wish = 1, onHold = 2, dropped = 1),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            // 原本固定发起 10 次请求，按统计门控后仅发起 4 次非零 (subjectType, collectionType) 请求
            assertEquals(4, repository.recordedRequests.size)
            assertEquals(
                setOf(
                    SubjectType.ANIME to CollectionType.DONE,
                    SubjectType.ANIME to CollectionType.DOING,
                    SubjectType.GAME to CollectionType.DOING,
                    SubjectType.REAL to CollectionType.DONE,
                ),
                repository.recordedRequests.map { it.subjectType to it.collectionType }.toSet(),
            )

            // 保持 ANIME -> GAME -> REAL 的既定顺序，且重复条目 animeShared(1002) 仅保留一次
            assertEquals(
                listOf(
                    SubjectType.ANIME.toString(),
                    "1001",
                    "1002",
                    "1003",
                    SubjectType.GAME.toString(),
                    "2001",
                    SubjectType.REAL.toString(),
                    "3001",
                ),
                sections.map { it.key },
            )

            // 验证副标题顺序与拼接格式（doing、wish、collect、onHold、dropped）
            val realHeader = sections.first { it.key == SubjectType.REAL.toString() }.header
            assertEquals("section:${SubjectType.REAL}", realHeader.title)
            assertEquals(
                listOf(
                    "label:${SubjectType.REAL}:${CollectionType.WISH} 1",
                    "label:${SubjectType.REAL}:${CollectionType.DONE} 4",
                    "label:${SubjectType.REAL}:${CollectionType.ASIDE} 2",
                    "label:${SubjectType.REAL}:${CollectionType.DROP} 1",
                ).joinToString("、"),
                realHeader.subtitle,
            )
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun singleRequestFailureRecoversWithoutBlockingOtherSections() = runBlocking {
        val bookDone = ComposeSubject(id = 4001L, name = "Book Done")
        val animeDoing = ComposeSubject(id = 4002L, name = "Anime Doing")
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.failure(IllegalStateException("network timeout")),
                (SubjectType.ANIME to CollectionType.DOING) to Result.success(listOf(ComposeSubjectRelation(subject = animeDoing))),
                (SubjectType.BOOK to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = bookDone))),
            ),
        )
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "partial_fail",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "partial_fail",
                stats = ComposeUserStats(
                    subject = ComposeUserStats.Subject(
                        anime = ComposeCollectionInfo(collect = 3, doing = 1),
                        book = ComposeCollectionInfo(collect = 2, doing = 0),
                    ),
                ),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            assertEquals(3, repository.recordedRequests.size)
            assertEquals(
                listOf(
                    SubjectType.ANIME.toString(),
                    "4002",
                    SubjectType.BOOK.toString(),
                    "4001",
                ),
                sections.map { it.key },
            )
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun allFailedRequestsDoNotOverwriteCachedTimeMachine() = runBlocking {
        val cachedSubject = ComposeSubject(id = 5001L, name = "Cached Anime")
        val user = ComposeUser(
            username = "cached_user",
            stats = ComposeUserStats(
                subject = ComposeUserStats.Subject(
                    anime = ComposeCollectionInfo(collect = 1, doing = 0),
                ),
            ),
        )
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = cachedSubject))),
            ),
            userInfoResult = Result.success(user),
        )
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = null)
        try {
            val viewModel = createViewModel(
                targetUsername = "cached_user",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )

            // 首次刷新（由 init/refreshSync 触发）写入时光机数据并执行单次缓存写入
            awaitUntil {
                viewModel.container.stateFlow.value.data.timeMachine.isNotEmpty() && cache.putCount > 0
            }
            viewModel.timeMachineJob?.join()
            delay(20)
            val cachedSections = viewModel.container.stateFlow.value.data.timeMachine
            assertEquals(listOf(SubjectType.ANIME.toString(), "5001"), cachedSections.map { it.key })
            assertEquals(1, cache.putCount)

            // 第二次刷新全部网络失败时，保留既有 timeMachine 不被清空覆盖，也不再写入缓存
            val putsBeforeFailure = cache.putCount
            repository.responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.failure(IllegalStateException("offline")),
            )
            viewModel.refreshTimeMachine(user)
            viewModel.timeMachineJob?.join()

            assertEquals(cachedSections, viewModel.container.stateFlow.value.data.timeMachine)
            assertEquals(putsBeforeFailure, cache.putCount)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun selfProfileFallsBackToFetchingAllCategoriesToPreservePrivateCollections() = runBlocking {
        val privateAnime = ComposeSubject(id = 6001L, name = "Private Anime")
        val repository = RecordingUserRepository(
            responses = mapOf(
                (SubjectType.ANIME to CollectionType.DONE) to Result.success(listOf(ComposeSubjectRelation(subject = privateAnime))),
            ),
            userInfoResult = Result.failure(IllegalStateException("skip init")),
        )
        val cache = RecordingMultiLevelCache()
        val userManager = createUserManager(loggedInUsername = "myself")
        try {
            val viewModel = createViewModel(
                targetUsername = "myself",
                userRepository = repository,
                multiLevelCache = cache,
                userManager = userManager,
            )
            val user = ComposeUser(
                username = "myself",
                stats = ComposeUserStats(subject = ComposeUserStats.Subject.Empty),
            )

            val sections = viewModel.loadTimeMachineSections(user)

            // 本人主页回退全量拉取（5 分类 × 2 状态 = 10 次）以保留私密收藏
            assertEquals(10, repository.recordedRequests.size)
            assertEquals(listOf(SubjectType.ANIME.toString(), "6001"), sections.map { it.key })
            assertEquals("empty", sections[0].header.subtitle)
        } finally {
            userManager.cancel()
        }
    }

    private suspend fun awaitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        val deadline = kotlin.time.Clock.System.now().toEpochMilliseconds() + timeoutMs
        while (!predicate() && kotlin.time.Clock.System.now().toEpochMilliseconds() < deadline) {
            delay(10)
        }
    }

    private fun createViewModel(
        targetUsername: String,
        userRepository: UserRepository,
        multiLevelCache: MultiLevelCache,
        userManager: UserManager,
    ): UserViewModel = UserViewModel(
        args = Screen.UserDetail(username = targetUsername),
        multiLevelCache = multiLevelCache,
        userRepository = userRepository,
        subjectRepository = NoopSubjectRepository(),
        personalStateStore = PersonalStateStore(),
        userManager = userManager,
    ).apply {
        timeMachineStringResolver = FakeTimeMachineStringResolver
    }

    private fun createUserManager(loggedInUsername: String?): UserManager {
        val loggedInUser = if (loggedInUsername != null) {
            ComposeUser(id = 42L, username = loggedInUsername)
        } else {
            ComposeUser.Empty
        }
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(currentUser = loggedInUser),
        ).apply {
            userInfo = loggedInUser
            settings = ComposeSetting.Default.copy(
                ui = ComposeSetting.UIConfig.Default.copy(timeMachineGridLimit = 10),
            )
        }
        return UserManager(
            userRepository = RecordingUserRepository(),
            preferenceStore = preferenceStore,
            cookieStorage = NoopCookiesStorage(),
            multiLevelCache = RecordingMultiLevelCache(),
            personalStateStore = PersonalStateStore(),
        )
    }

    private data class CollectionRequest(
        val username: String,
        @SubjectType val subjectType: Int,
        @CollectionType val collectionType: Int,
        val limit: Int,
    )

    private object FakeTimeMachineStringResolver : TimeMachineStringResolver {
        override suspend fun collectionTypeLabel(
            @SubjectType subjectType: Int,
            @CollectionType collectionType: Int,
        ): String = "label:$subjectType:$collectionType"

        override suspend fun emptyCollectionLabel(): String = "empty"

        override suspend fun sectionTitle(@SubjectType subjectType: Int): String = "section:$subjectType"
    }

    private class RecordingUserRepository(
        var responses: Map<Pair<Int, Int>, Result<List<ComposeSubjectRelation>>> = emptyMap(),
        private val userInfoResult: Result<ComposeUser> = Result.success(ComposeUser.Empty),
    ) : UserRepository {
        private val mutex = Mutex()
        val recordedRequests = mutableListOf<CollectionRequest>()

        override suspend fun fetchUserCollectionSubject(
            username: String,
            @SubjectType subjectType: Int,
            @CollectionType type: Int,
            offset: Int,
            limit: Int,
        ): Result<List<ComposeSubjectRelation>> {
            mutex.withLock {
                recordedRequests += CollectionRequest(
                    username = username,
                    subjectType = subjectType,
                    collectionType = type,
                    limit = limit,
                )
            }
            return responses[subjectType to type] ?: Result.success(emptyList())
        }

        override fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long> = error("Unused")
        override fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String> = error("Unused")
        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = error("Unused")
        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = userInfoResult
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
        override suspend fun submitUserInfoUpdate(
            avatarBytes: ByteArray,
            items: Map<String, String>,
            networkItems: SerializeMap<String, String>,
        ): Result<Unit> = error("Unused")
        override suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit> = error("Unused")
        override suspend fun submitMarkAllNotificationRead(): Result<Unit> = error("Unused")
        override suspend fun submitSendMessage(text: String, topic: String?, inputs: Map<String, String>): Result<Unit> = error("Unused")
        override suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit> = error("Unused")
        override suspend fun submitReport(
            id: Long,
            @ReportType type: Int,
            @ReportReason reason: Int,
            comment: String,
        ): Result<ComposeReportResult> = error("Unused")
    }

    private class RecordingMultiLevelCache : MultiLevelCache {
        var putCount: Int = 0

        override suspend fun <T : Any> get(key: String, options: CacheOptions, deserializer: (ByteArray) -> T): CacheResult<T>? = null

        override suspend fun <T : Any> put(key: String, value: T, options: CacheOptions, serializer: (T) -> ByteArray) {
            putCount++
        }

        override suspend fun <T : Any> getOrFetch(
            key: String,
            options: CacheOptions,
            serializer: (T) -> ByteArray,
            deserializer: (ByteArray) -> T,
            fetcher: suspend () -> T,
        ): CacheResult<T> = error("Unused")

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

    private class NoopSubjectRepository : SubjectRepository {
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
        override suspend fun fetchMyCollectionSnapshot(@SubjectType subjectType: Int, @CollectionType collectionType: Int, forceRefresh: Boolean): Result<ComposeCollectionSnapshot> = error("Unused")
        override suspend fun fetchUserCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int, forceRefresh: Boolean): Result<ComposeCollectionSnapshot> = error("Unused")
        override suspend fun invalidateCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int) = Unit
        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = Unit
        override suspend fun fetchSearchSubjects(body: SubjectSearchBody, offset: Int, limit: Int): Result<ComposePage<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
    }
}
