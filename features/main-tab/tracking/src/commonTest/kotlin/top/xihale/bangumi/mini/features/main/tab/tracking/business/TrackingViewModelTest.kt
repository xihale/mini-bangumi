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
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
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
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser.Empty,
            userRepository = userRepository,
            personalStateStore = personalStateStore,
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
            awaitCondition(pollMs = 20L) { viewModel.container.stateFlow.value.status == PageStatus.Idle }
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
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressAnime.map { it.subject.id } == listOf(101L)
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)

            // 退出登录后应清空已缓存的追番进度
            userManager.logout()
            awaitCondition(pollMs = 20L) {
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
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser.Empty,
            userRepository = userRepository,
            personalStateStore = personalStateStore,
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
            awaitCondition(pollMs = 20L) { firstViewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertFalse(firstViewModel.container.stateFlow.value.data.trackingSlideHintDismissed)
            assertFalse(userManager.settings.ui.trackingSlideHintDismissed)

            firstViewModel.onEvent(TrackingEvent.Action.OnDismissTrackingSlideHint)
            awaitCondition(pollMs = 20L) { firstViewModel.container.stateFlow.value.data.trackingSlideHintDismissed }
            assertTrue(userManager.settings.ui.trackingSlideHintDismissed)

            val relaunchedViewModel = TrackingViewModel(
                userRepository = userRepository,
                collectionRepository = StubCollectionRepository(),
                subjectRepository = subjectRepository,
                personalStateStore = personalStateStore,
                userManager = userManager,
            )
            awaitCondition(pollMs = 20L) { relaunchedViewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertTrue(relaunchedViewModel.container.stateFlow.value.data.trackingSlideHintDismissed)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun sortModeAndDirectionReorderLocallyPersistAndMakeZeroExtraNetworkCalls() = runBlocking {
        val animeItems = listOf(
            ComposeHomeProgress(
                subject = ComposeSubject(
                    id = 1L,
                    type = SubjectType.ANIME,
                    name = "Charlie",
                    nameCn = "Charlie",
                    rating = ComposeRating(score = 7.0),
                ),
                interest = ComposeSubjectInterest(updatedAt = 100L, rate = 0),
                percent = 0.2,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(
                    id = 2L,
                    type = SubjectType.ANIME,
                    name = "Alpha",
                    nameCn = "Alpha",
                    rating = ComposeRating(score = 9.0),
                ),
                interest = ComposeSubjectInterest(updatedAt = 300L, rate = 0),
                percent = 0.8,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(
                    id = 3L,
                    type = SubjectType.ANIME,
                    name = "Bravo",
                    nameCn = "Bravo",
                    rating = ComposeRating(score = 8.0),
                ),
                interest = ComposeSubjectInterest(updatedAt = 200L, rate = 10),
                percent = 0.5,
            ),
        )
        val bookItems = listOf(
            ComposeHomeProgress(
                subject = ComposeSubject(id = 10L, type = SubjectType.BOOK, name = "Zebra", nameCn = "Zebra"),
                interest = ComposeSubjectInterest(updatedAt = 50L),
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(id = 11L, type = SubjectType.BOOK, name = "Apple", nameCn = "Apple"),
                interest = ComposeSubjectInterest(updatedAt = 500L),
            ),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(progress = persistentListOf(*(animeItems + bookItems).toTypedArray())),
            ),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val subjectRepository = object : StubSubjectRepository() {
            override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
                flowOf(Result.success(ComposeDoubanSuggest.Empty))
        }
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = StubCollectionRepository(),
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressAnime.size == 3 &&
                    viewModel.container.stateFlow.value.data.progressBook.size == 2
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)

            // 置顶条目 1 后，切换排序模式应始终保持置顶条目在最前
            viewModel.onEvent(TrackingEvent.Action.OnTogglePinSubject(1L))
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.pinnedSubjectIds == listOf(1L)
            }

            // 切换为评分排序：置顶 1 在最前，其余 3(用户评分 10) > 2(社区评分 9.0)
            viewModel.onEvent(TrackingEvent.Action.OnSelectSortMode(SettingTrackingSortMode.RATING))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.sortMode == SettingTrackingSortMode.RATING &&
                    data.progressAnime.map { it.subject.id } == listOf(1L, 3L, 2L)
            }
            assertEquals(SettingTrackingSortMode.RATING, userManager.settings.ui.trackingSortMode)
            assertEquals(1, userRepository.fetchHomeInfoCalls)

            // 翻转方向：置顶 1 仍在最前，其余 2 < 3
            viewModel.onEvent(TrackingEvent.Action.OnToggleSortDirection)
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.sortDesc &&
                    data.progressAnime.map { it.subject.id } == listOf(1L, 2L, 3L)
            }
            assertTrue(userManager.settings.ui.trackingDesc)
            assertEquals(1, userRepository.fetchHomeInfoCalls)

            // 外部设置页（SettingsUiScreen）更新排序模式与方向，TrackingViewModel 应自动同步并即时重排
            userManager.updateSettings { current ->
                current.copy(
                    ui = current.ui.copy(
                        trackingSortMode = SettingTrackingSortMode.TITLE,
                        trackingDesc = false,
                    ),
                )
            }
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.sortMode == SettingTrackingSortMode.TITLE &&
                    !data.sortDesc &&
                    data.progressAnime.map { it.subject.id } == listOf(1L, 2L, 3L) &&
                    data.progressBook.map { it.subject.id } == listOf(11L, 10L)
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)

            // 清空内联筛选不应重置排序模式
            viewModel.onEvent(TrackingEvent.Action.OnFilterQueryChange("Alpha"))
            viewModel.onEvent(TrackingEvent.Action.OnClearFilters)
            awaitCondition(pollMs = 20L) { viewModel.container.stateFlow.value.data.filterQuery.isEmpty() }
            assertEquals(SettingTrackingSortMode.TITLE, viewModel.container.stateFlow.value.data.sortMode)
            assertEquals(1, userRepository.fetchHomeInfoCalls)
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun onAirDescendingReversesUnpinnedItemsAndPreservesTieOrderOnPinToggle() = runBlocking {
        val animeItems = listOf(
            ComposeHomeProgress(
                subject = ComposeSubject(id = 1L, type = SubjectType.ANIME, nameCn = "普通A", weekday = 0),
                todayOnAir = false,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(id = 2L, type = SubjectType.ANIME, nameCn = "普通B", weekday = 0),
                todayOnAir = false,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(id = 3L, type = SubjectType.ANIME, nameCn = "今日放送", weekday = 0),
                todayOnAir = true,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(id = 4L, type = SubjectType.ANIME, nameCn = "普通C", weekday = 0),
                todayOnAir = false,
            ),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(progress = persistentListOf(*animeItems.toTypedArray())),
            ),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val subjectRepository = object : StubSubjectRepository() {
            override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
                flowOf(Result.success(ComposeDoubanSuggest.Empty))
        }
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = StubCollectionRepository(),
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            // 默认 ON_AIR 升序：今日放送 3 在最前，其余按原始顺序 1, 2, 4
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressAnime.map { it.subject.id } == listOf(3L, 1L, 2L, 4L)
            }

            // 切换为倒序：未置顶列表完全反转（4, 2, 1, 3）
            viewModel.onEvent(TrackingEvent.Action.OnToggleSortDirection)
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.sortDesc && data.progressAnime.map { it.subject.id } == listOf(4L, 2L, 1L, 3L)
            }

            // 置顶 1 后，平局条目 4 与 2 应保持倒序相对顺序（4 在 2 前），不被二次反转
            viewModel.onEvent(TrackingEvent.Action.OnTogglePinSubject(1L))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.pinnedSubjectIds == listOf(1L) &&
                    data.progressAnime.map { it.subject.id } == listOf(1L, 4L, 2L, 3L)
            }

            // 取消置顶 1 后，恢复完整倒序（4, 2, 1, 3）
            viewModel.onEvent(TrackingEvent.Action.OnTogglePinSubject(1L))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.pinnedSubjectIds.isEmpty() &&
                    data.progressAnime.map { it.subject.id } == listOf(4L, 2L, 1L, 3L)
            }
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun rapidSortAndPinChangesPreserveConcurrentFilterMutationsAndConvergeToLatestOrder() = runBlocking {
        val animeItems = listOf(
            ComposeHomeProgress(
                subject = ComposeSubject(id = 1L, type = SubjectType.ANIME, name = "Charlie", nameCn = "Charlie", rating = ComposeRating(score = 7.0)),
                interest = ComposeSubjectInterest(updatedAt = 100L),
                percent = 0.2,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(id = 2L, type = SubjectType.ANIME, name = "Alpha", nameCn = "Alpha", rating = ComposeRating(score = 9.0)),
                interest = ComposeSubjectInterest(updatedAt = 300L),
                percent = 0.8,
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(id = 3L, type = SubjectType.ANIME, name = "Bravo", nameCn = "Bravo", rating = ComposeRating(score = 8.0)),
                interest = ComposeSubjectInterest(updatedAt = 200L),
                percent = 0.5,
            ),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(ComposeHome(progress = persistentListOf(*animeItems.toTypedArray()))),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val subjectRepository = object : StubSubjectRepository() {
            override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
                flowOf(Result.success(ComposeDoubanSuggest.Empty))
        }
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = StubCollectionRepository(),
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressAnime.size == 3
            }

            // Fire rapid back-to-back sort mode, filter query, and pin events without awaiting intermediate states.
            viewModel.onEvent(TrackingEvent.Action.OnSelectSortMode(SettingTrackingSortMode.RATING))
            viewModel.onEvent(TrackingEvent.Action.OnFilterQueryChange("Alpha"))
            viewModel.onEvent(TrackingEvent.Action.OnSelectSortMode(SettingTrackingSortMode.TITLE))
            viewModel.onEvent(TrackingEvent.Action.OnTogglePinSubject(1L))

            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.sortMode == SettingTrackingSortMode.TITLE &&
                    data.pinnedSubjectIds == listOf(1L) &&
                    data.filterQuery == "Alpha" &&
                    data.progressAnime.map { it.subject.id } == listOf(1L, 2L, 3L)
            }
        } finally {
            userManager.cancel()
        }
    }

    @Test
    fun onLoadSubjectTagsSkipsPersonalTagScrapeUntilExplicitlyRequested() = runBlocking {
        val personalStateStore = PersonalStateStore()
        val userRepository = RecordingUserRepository(Result.success(ComposeHome.Empty))
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 1L, username = "alice"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val fetchDetailCalls = mutableListOf<Long>()
        val fetchMyTagsCalls = mutableListOf<Long>()
        val subjectRepository = object : StubSubjectRepository() {
            override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> {
                fetchDetailCalls += subjectId
                return Result.success(
                    ComposeSubject(
                        id = subjectId,
                        name = "Bocchi",
                        tags = persistentListOf(
                            top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag(name = "music", count = 50),
                        ),
                    ),
                )
            }

            override suspend fun fetchMySubjectTags(subjectId: Long): Result<List<top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag>> {
                fetchMyTagsCalls += subjectId
                return Result.success(
                    listOf(top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag(name = "personal-music")),
                )
            }
        }
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = StubCollectionRepository(),
            subjectRepository = subjectRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            viewModel.onEvent(TrackingEvent.Action.OnLoadSubjectTags(77L))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.editingSubjectId == 77L && data.editingCommonTags.map { it.name } == listOf("music")
            }

            assertEquals(listOf(77L), fetchDetailCalls)
            assertTrue(
                fetchMyTagsCalls.isEmpty(),
                "OnLoadSubjectTags must not eagerly call fetchMySubjectTags",
            )
            assertTrue(viewModel.container.stateFlow.value.data.editingMyTags.isEmpty())

            viewModel.onEvent(TrackingEvent.Action.OnLoadMySubjectTags(77L))
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.editingMyTags.map { it.name } == listOf("personal-music")
            }
            assertEquals(listOf(77L), fetchMyTagsCalls)
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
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
