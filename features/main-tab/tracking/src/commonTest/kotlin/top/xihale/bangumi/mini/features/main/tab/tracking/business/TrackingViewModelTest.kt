package top.xihale.bangumi.mini.features.main.tab.tracking.business

import androidx.datastore.preferences.core.Preferences
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.KSerializer
import top.xihale.bangumi.mini.features.main.tab.tracking.page.trackingEmptyStateDestination
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.ReportType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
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
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.NextWebLoginParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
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
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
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
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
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
 * [TrackingViewModel] 游客登录态守卫、登录后自动刷新以及空态路由目标单元测试。
 */
class TrackingViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun guestSessionSkipsFetchUserHomeInfoAndAutoLoadsAfterLogin() = runBlocking {
        val sampleAnime = ComposeHomeProgress(
            subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "测试新番"),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(progress = persistentListOf(sampleAnime)),
            ),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = createUserManager(
            userRepository = userRepository,
            personalStateStore = personalStateStore,
            initialUser = ComposeUser.Empty,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = StubCollectionRepository(),
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            // 触发容器创建，游客态不应请求 fetchUserHomeInfo，并应退出 Loading
            awaitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertEquals(0, userRepository.fetchHomeInfoCalls)

            // 手动刷新与外部事件在未登录时也应跳过请求
            viewModel.onEvent(TrackingEvent.Action.OnRefresh(loading = true))
            personalStateStore.emitUpdateTrackingSuccess(id = 101L, source = "other")
            delay(100)
            assertEquals(0, userRepository.fetchHomeInfoCalls)
            assertEquals(PageStatus.Idle, viewModel.container.stateFlow.value.status)

            // 登录成功后应自动拉取追番进度
            userManager.login(
                userInfo = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
                token = ComposeAuthToken(accessToken = "token", refreshToken = "refresh", expiresIn = 3600L),
            )
            awaitCondition {
                viewModel.container.stateFlow.value.data.progressAnime.map { it.subject.id } == listOf(101L)
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)

            // 退出登录后应清空已缓存的追番进度
            userManager.logout()
            awaitCondition {
                viewModel.container.stateFlow.value.data.progressAnime.isEmpty()
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun emptyStateDestinationsMatchCategoryRoutes() {
        assertEquals(Screen.Calendar(true), trackingEmptyStateDestination(SubjectType.ANIME))
        assertEquals(
            Screen.SubjectBrowser(
                body = SubjectBrowserBody(
                    subjectType = SubjectType.BOOK,
                    sort = SubjectSortBrowserType.TRENDS,
                ),
            ),
            trackingEmptyStateDestination(SubjectType.BOOK),
        )
        assertEquals(
            Screen.SubjectBrowser(
                body = SubjectBrowserBody(
                    subjectType = SubjectType.REAL,
                    sort = SubjectSortBrowserType.TRENDS,
                ),
            ),
            trackingEmptyStateDestination(SubjectType.REAL),
        )
    }

    private suspend fun awaitCondition(
        timeoutMs: Long = 2_000L,
        predicate: () -> Boolean,
    ) {
        var elapsed = 0L
        while (!predicate() && elapsed < timeoutMs) {
            delay(20L)
            elapsed += 20L
        }
        assertTrue(predicate(), "Condition not satisfied within ${timeoutMs}ms")
    }

    private fun createUserManager(
        userRepository: UserRepository,
        personalStateStore: PersonalStateStore,
        initialUser: ComposeUser,
    ): UserManager {
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(initialUser),
        ).apply {
            userInfo = initialUser
        }
        return UserManager(
            userRepository = userRepository,
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = personalStateStore,
        )
    }

    private class RecordingUserRepository(
        private val homeResult: Result<ComposeHome>,
    ) : UserRepository {
        var fetchHomeInfoCalls: Int = 0
            private set

        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> {
            fetchHomeInfoCalls += 1
            return homeResult
        }

        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
        override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
        override fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long> = error("Unused")
        override fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String> = error("Unused")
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

    private class StubCollectionRepository : CollectionRepository {
        override fun fetchMyCollectionSubjectPager(
            @SubjectType subjectType: Int,
            @CollectionType type: Int,
            fetchEpisode: Boolean,
        ): MemoryPagingController<ComposeSubject, Long> = error("Unused")

        override suspend fun submitBookmarkOrCancelMono(
            monoId: Long,
            @MonoType type: Int,
            bookmarked: Boolean,
        ): Result<Boolean> = error("Unused")

        override suspend fun submitUpdateUserEpisode(
            subjectId: Long,
            episodes: List<ComposeEpisode>,
            @CollectionEpisodeType type: Int,
        ): Result<Unit> = error("Unused")

        override suspend fun submitUpdateSubjectCollection(
            subjectId: Long,
            update: CollectionSubjectParam,
        ): Result<Unit> = error("Unused")

        override suspend fun submitUpdateSubjectProgress(
            subjectId: Long,
            update: CollectionSubjectProgressParam,
        ): Result<Unit> = error("Unused")

        override suspend fun submitRemoveSubjectCollection(subjectId: Long): Result<Unit> = error("Unused")
    }

    private class StubSubjectRepository : SubjectRepository {
        override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
            flowOf(Result.success(ComposeDoubanSuggest.Empty))

        override fun fetchSubjectPager(param: ListSubjectParam): MemoryPagingController<ComposeSubjectRelation, Long> = error("Unused")
        override fun fetchSubjectCommentPager(subjectId: Long, @CollectionType collectionType: Int): MemoryPagingController<ComposeReply, Long> = error("Unused")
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
        override suspend fun invalidateCollectionSnapshot(username: String, @SubjectType subjectType: Int, @CollectionType collectionType: Int) = error("Unused")
        override suspend fun removeItemFromCollectionSnapshots(username: String, subjectId: Long) = error("Unused")
        override suspend fun fetchSearchSubjects(body: SubjectSearchBody, offset: Int, limit: Int): Result<ComposePage<ComposeSubjectRelation>> = error("Unused")
        override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchSearchSubjectTags(query: String, @SubjectType type: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun fetchBrowserSubjectTags(@SubjectType type: Int, page: Int): Result<List<ComposeTag>> = error("Unused")
        override suspend fun submitEpisodeCommentReaction(commentId: Long, value: String?): Result<Unit> = error("Unused")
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

    private class NoOpCookiesStorage : BaseCookiesStorage() {
        override fun storedCookieJsons(): List<String?> = emptyList()
        override fun inTransaction(block: () -> Unit) = block()
        override fun deleteCookie(name: String, domain: String, path: String?) = Unit
        override fun insertCookie(name: String, domain: String, path: String?, expires: Long?, cookieJson: String) = Unit
        override fun deleteExpiredCookies(timestamp: Long) = Unit
        override fun clearCookies() = Unit
    }

    private class NoOpMultiLevelCache : MultiLevelCache {
        override suspend fun <T : Any> get(key: String, options: CacheOptions, deserializer: (ByteArray) -> T): CacheResult<T>? = null
        override suspend fun <T : Any> put(key: String, value: T, options: CacheOptions, serializer: (T) -> ByteArray) = Unit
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
}
