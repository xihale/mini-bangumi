package top.xihale.bangumi.mini.features.main.tab.tracking.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.main.tab.tracking.page.trackingEmptyStateDestination
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
            subjectRepository = object : StubSubjectRepository() {
                override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
                    flowOf(Result.success(ComposeDoubanSuggest.Empty))
            },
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

    @Test
    fun dismissTrackingSlideHintPersistsAcrossViewModelInstances() = runBlocking {
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(ComposeHome()),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = createUserManager(
            userRepository = userRepository,
            personalStateStore = personalStateStore,
            initialUser = ComposeUser.Empty,
        )
        val subjectRepository = object : StubSubjectRepository() {
            override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
                flowOf(Result.success(ComposeDoubanSuggest.Empty))
        }
        val firstViewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = StubCollectionRepository(),
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition { firstViewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertFalse(firstViewModel.container.stateFlow.value.data.trackingSlideHintDismissed)
            assertFalse(userManager.settings.ui.trackingSlideHintDismissed)

            firstViewModel.onEvent(TrackingEvent.Action.OnDismissTrackingSlideHint)
            awaitCondition { firstViewModel.container.stateFlow.value.data.trackingSlideHintDismissed }
            assertTrue(userManager.settings.ui.trackingSlideHintDismissed)

            val relaunchedViewModel = TrackingViewModel(
                userRepository = userRepository,
                collectionRepository = StubCollectionRepository(),
                subjectRepository = subjectRepository,
                personalStateStore = personalStateStore,
                userManager = userManager,
            )
            awaitCondition { relaunchedViewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertTrue(relaunchedViewModel.container.stateFlow.value.data.trackingSlideHintDismissed)
        } finally {
            userManager.cancel()
        }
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
    ) : StubUserRepository() {
        var fetchHomeInfoCalls: Int = 0
            private set

        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> {
            fetchHomeInfoCalls += 1
            return homeResult
        }

        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())

        override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
    }
}
