package top.xihale.bangumi.mini.features.main.tab.tracking.business

import androidx.lifecycle.viewModelScope
import kotlin.test.assertNull
import kotlin.test.assertNotNull
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.main.tab.tracking.page.trackingEmptyStateDestination
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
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
                    subjectType = SubjectType.UNKNOWN,
                    sort = SubjectSortBrowserType.TRENDS,
                ),
            ),
            trackingEmptyStateDestination(SubjectType.UNKNOWN),
        )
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
        assertEquals(
            Screen.SubjectBrowser(
                body = SubjectBrowserBody(
                    subjectType = SubjectType.GAME,
                    sort = SubjectSortBrowserType.TRENDS,
                ),
            ),
            trackingEmptyStateDestination(SubjectType.GAME),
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

    @Test
    fun fiveTabsPopulateAllAndGameAndRespectShowGameInAllSetting() = runBlocking {
        val anime = ComposeHomeProgress(
            subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "新番A"),
            interest = ComposeSubjectInterest(type = CollectionType.DOING, updatedAt = 200L),
        )
        val book = ComposeHomeProgress(
            subject = ComposeSubject(id = 201L, type = SubjectType.BOOK, nameCn = "漫画B"),
            interest = ComposeSubjectInterest(type = CollectionType.DOING, updatedAt = 100L),
        )
        val real = ComposeHomeProgress(
            subject = ComposeSubject(id = 301L, type = SubjectType.REAL, nameCn = "日剧C"),
            interest = ComposeSubjectInterest(type = CollectionType.DOING, updatedAt = 150L),
        )
        val music = ComposeHomeProgress(
            subject = ComposeSubject(id = 401L, type = SubjectType.MUSIC, nameCn = "专辑M"),
            interest = ComposeSubjectInterest(type = CollectionType.DOING, updatedAt = 50L),
        )
        val game = ComposeSubject(
            id = 501L,
            type = SubjectType.GAME,
            nameCn = "艾尔登法环",
            rating = ComposeRating(score = 9.2),
            interest = ComposeSubjectInterest(
                type = CollectionType.DOING,
                rate = 9,
                comment = "神作",
                updatedAt = 300L,
            ),
        )

        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(progress = persistentListOf(anime, book, real, music)),
            ),
        )
        val collectionRepository = RecordingGameCollectionRepository(
            initialGames = listOf(game),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.progressGame.size == 1 && data.progressAll.size == 4
            }
            val initial = viewModel.container.stateFlow.value.data
            assertEquals(
                listOf(
                    SubjectType.UNKNOWN,
                    SubjectType.ANIME,
                    SubjectType.BOOK,
                    SubjectType.REAL,
                    SubjectType.GAME,
                ),
                initial.tabs.map { it.type },
            )
            assertEquals(listOf(101L), initial.progressAnime.map { it.subject.id })
            assertEquals(listOf(201L), initial.progressBook.map { it.subject.id })
            assertEquals(listOf(301L), initial.progressReal.map { it.subject.id })
            assertEquals(listOf(501L), initial.progressGame.map { it.subject.id })
            assertEquals(9, initial.progressGame.first().interest.rate)
            assertEquals("神作", initial.progressGame.first().interest.comment)
            assertTrue(initial.progressGame.first().eps.isEmpty())
            assertEquals(listOf(101L, 201L, 301L, 501L), initial.progressAll.map { it.subject.id })
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)

            // 置顶游戏应同步排在 All 与 Game 列表首位
            viewModel.onEvent(TrackingEvent.Action.OnTogglePinSubject(501L))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.pinnedSubjectIds == listOf(501L) &&
                    data.progressAll.firstOrNull()?.subject?.id == 501L &&
                    data.progressGame.firstOrNull()?.subject?.id == 501L
            }

            // 关闭「全部页包含游戏」应在本地即时从 All 移除游戏，保留 Game 分页且不额外请求网络
            userManager.updateSettings { current ->
                current.copy(ui = current.ui.copy(trackingShowGameInAll = false))
            }
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                !data.showGameInAll &&
                    data.progressAll.map { it.subject.id } == listOf(101L, 201L, 301L) &&
                    data.progressGame.map { it.subject.id } == listOf(501L)
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)

            // 重新开启后游戏恢复出现在 All 分页（且仍保持置顶首位）
            userManager.updateSettings { current ->
                current.copy(ui = current.ui.copy(trackingShowGameInAll = true))
            }
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.showGameInAll &&
                    data.progressAll.map { it.subject.id } == listOf(501L, 101L, 201L, 301L)
            }

            // 退出登录后清空全部五个列表与顺序缓存
            userManager.logout()
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.progressAll.isEmpty() &&
                    data.progressGame.isEmpty() &&
                    data.allOrder.isEmpty() &&
                    data.gameOrder.isEmpty()
            }
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun gameCollectionFetchFailureDoesNotBlockHomeProgress() = runBlocking {
        val anime = ComposeHomeProgress(
            subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "新番A"),
        )
        val book = ComposeHomeProgress(
            subject = ComposeSubject(id = 201L, type = SubjectType.BOOK, nameCn = "漫画B"),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(progress = persistentListOf(anime, book)),
            ),
        )
        val failingCollectionRepository = object : StubCollectionRepository() {
            override suspend fun fetchMyDoingGameCollections(
                pageSize: Int,
                maxItems: Int,
            ): Result<List<ComposeSubject>> = Result.failure(IllegalStateException("game api down"))
        }
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = failingCollectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.status == PageStatus.Idle &&
                    viewModel.container.stateFlow.value.data.progressAnime.size == 1
            }
            val data = viewModel.container.stateFlow.value.data
            assertEquals(listOf(101L), data.progressAnime.map { it.subject.id })
            assertEquals(listOf(201L), data.progressBook.map { it.subject.id })
            assertTrue(data.progressGame.isEmpty())
            assertEquals(listOf(101L, 201L), data.progressAll.map { it.subject.id })
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun markingGameAsPlayedUpdatesGameAndAllTabsAndEmitsPersonalState() = runBlocking {
        val anime = ComposeHomeProgress(
            subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "新番A"),
        )
        val game = ComposeSubject(
            id = 501L,
            type = SubjectType.GAME,
            nameCn = "塞尔达传说",
            interest = ComposeSubjectInterest(type = CollectionType.DOING, rate = 10),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(ComposeHome(progress = persistentListOf(anime))),
        )
        val collectionRepository = RecordingGameCollectionRepository(initialGames = listOf(game))
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val emittedSubjectUpdates = mutableListOf<Pair<Long, Int>>()
        val collectorJob = launch {
            personalStateStore.onSubjectUpdated.collect { event ->
                emittedSubjectUpdates += event.id to event.data.interest.type
            }
        }
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id } == listOf(501L)
            }

            viewModel.onEvent(
                TrackingEvent.Action.OnUpdateSubjectCollection(
                    subject = game,
                    param = CollectionSubjectParam(type = CollectionType.DONE),
                ),
            )
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.progressGame.isEmpty() &&
                    data.progressAll.map { it.subject.id } == listOf(101L) &&
                    emittedSubjectUpdates.any { it == (501L to CollectionType.DONE) }
            }
            assertEquals(listOf<Pair<Long, Int?>>(501L to CollectionType.DONE), collectionRepository.updatedCollections)
        } finally {
            collectorJob.cancel()
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class RecordingGameCollectionRepository(
        initialGames: List<ComposeSubject>,
    ) : StubCollectionRepository() {
        private val activeGames = initialGames.toMutableList()
        var fetchDoingGamesCalls: Int = 0
            private set
        val updatedCollections = mutableListOf<Pair<Long, Int?>>()

        fun replaceActiveGames(games: List<ComposeSubject>) {
            activeGames.clear()
            activeGames.addAll(games)
        }

        override suspend fun fetchMyDoingGameCollections(
            pageSize: Int,
            maxItems: Int,
        ): Result<List<ComposeSubject>> {
            fetchDoingGamesCalls += 1
            return Result.success(activeGames.toList())
        }

        override suspend fun submitUpdateUserEpisode(
            subjectId: Long,
            episodes: List<ComposeEpisode>,
            @CollectionEpisodeType type: Int,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun submitUpdateSubjectProgress(
            subjectId: Long,
            update: CollectionSubjectProgressParam,
        ): Result<Unit> = Result.success(Unit)

        override suspend fun submitUpdateSubjectCollection(
            subjectId: Long,
            update: CollectionSubjectParam,
        ): Result<Unit> {
            updatedCollections += subjectId to update.type
            if (update.type != null && update.type != CollectionType.DOING) {
                activeGames.removeAll { it.id == subjectId }
            } else {
                val index = activeGames.indexOfFirst { it.id == subjectId }
                if (index >= 0) {
                    val current = activeGames[index]
                    activeGames[index] = current.copy(interest = current.interest.updateFrom(update))
                }
            }
            return Result.success(Unit)
        }
    }

    @Test
    fun requestMarkSubjectDoneOpensCompletionDialogWithoutDirectCollectionMutation() = runBlocking {
        val sampleSubject = ComposeSubject(
            id = 501L,
            type = SubjectType.ANIME,
            nameCn = "待标记完成番剧",
            eps = 12,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 11),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(
                    progress = persistentListOf(
                        ComposeHomeProgress(
                            subject = sampleSubject,
                            interest = sampleSubject.interest,
                        ),
                    ),
                ),
            ),
        )
        val collectionRepository = RecordingCollectionRepository()
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
        val emittedEffects = mutableListOf<TrackingSideEffect>()
        val effectJob = launch(Dispatchers.Default) {
            viewModel.container.sideEffectFlow.collect { sideEffect ->
                if (sideEffect is UiSideEffect.Wrapped) {
                    emittedEffects += sideEffect.effect
                }
            }
        }

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressAnime.size == 1
            }

            viewModel.onEvent(TrackingEvent.Action.OnRequestMarkSubjectDone(sampleSubject))
            awaitCondition(pollMs = 20L) {
                emittedEffects.any { it is TrackingSideEffect.OpenCompletionDialog && it.subject.id == 501L }
            }

            assertTrue(collectionRepository.collectionCalls.isEmpty())
            assertEquals(1, emittedEffects.count { it is TrackingSideEffect.OpenCompletionDialog })
        } finally {
            effectJob.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
            delay(20L)
        }
    }

    @Test
    fun finalEpisodeScheduleOpensCompletionDialogAfterUndoWindowAndSkipsWhenUndone() = runBlocking {
        val ep1 = ComposeEpisode(
            id = 6001L,
            subjectId = 601L,
            sortOrder = 1.0,
            episodeType = EpisodeType.TYPE_MAIN,
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
        )
        val ep2 = ComposeEpisode(
            id = 6002L,
            subjectId = 601L,
            sortOrder = 2.0,
            episodeType = EpisodeType.TYPE_MAIN,
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
        )
        val subject = ComposeSubject(
            id = 601L,
            type = SubjectType.ANIME,
            nameCn = "两集完结番剧",
            eps = 2,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 1),
        )
        val homeProgress = ComposeHomeProgress(
            subject = subject,
            interest = subject.interest,
            lastUnwatchedEp = ep2,
            eps = persistentListOf(ep1, ep2),
        )
        val collectionRepository = RecordingCollectionRepository()
        val userRepository = RecordingUserRepository(
            homeResultProvider = {
                val committed = collectionRepository.episodeCalls.isNotEmpty()
                val updatedEp2 = if (committed) {
                    ep2.copy(collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE))
                } else {
                    ep2
                }
                val updatedSubject = if (committed) {
                    subject.copy(interest = subject.interest.copy(epStatus = 2))
                } else {
                    subject
                }
                Result.success(
                    ComposeHome(
                        progress = persistentListOf(
                            homeProgress.copy(
                                subject = updatedSubject,
                                interest = updatedSubject.interest,
                                lastUnwatchedEp = if (committed) ComposeEpisode.Empty else updatedEp2,
                                eps = persistentListOf(ep1, updatedEp2),
                            ),
                        ),
                    ),
                )
            },
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
        val emittedEffects = mutableListOf<TrackingSideEffect>()
        val effectJob = launch(Dispatchers.Default) {
            viewModel.container.sideEffectFlow.collect { sideEffect ->
                if (sideEffect is UiSideEffect.Wrapped) {
                    emittedEffects += sideEffect.effect
                }
            }
        }

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressAnime.size == 1
            }

            // 第一次推进到最终话但在撤销窗口内撤销：不应提交网络也不应弹出完成弹窗
            viewModel.onEvent(
                TrackingEvent.Action.OnScheduleEpisodeProgress(
                    subject = subject,
                    episodes = listOf(ep2),
                    targetLabel = "2",
                ),
            )
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.pendingUndo != null
            }
            val pendingUndoId = viewModel.container.stateFlow.value.data.pendingUndo!!.id
            assertTrue(emittedEffects.isEmpty())

            viewModel.onEvent(TrackingEvent.Action.OnUndoPendingProgress(pendingUndoId))
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.pendingUndo == null
            }
            delay(200L)
            assertTrue(collectionRepository.episodeCalls.isEmpty())
            assertTrue(emittedEffects.isEmpty())

            // 第二次推进到最终话且不撤销：撤销窗口结束后提交成功并弹出完成弹窗
            viewModel.onEvent(
                TrackingEvent.Action.OnScheduleEpisodeProgress(
                    subject = subject,
                    episodes = listOf(ep2),
                    targetLabel = "2",
                ),
            )
            awaitCondition(timeoutMs = 6000L, pollMs = 50L) {
                collectionRepository.episodeCalls.size == 1 &&
                    emittedEffects.any { it is TrackingSideEffect.OpenCompletionDialog && it.subject.id == 601L }
            }
            assertEquals(listOf(6002L), collectionRepository.episodeCalls.single().second.map { it.id })
        } finally {
            effectJob.cancel()
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
            delay(20L)
        }
    }

    @Test
    fun nonGameUpdatesReuseCachedDoingGamesWhileGameUpdatesAndFullRefreshesRefetch() = runBlocking {
        val ep1 = ComposeEpisode(
            id = 7001L,
            subjectId = 101L,
            sortOrder = 1.0,
            episodeType = EpisodeType.TYPE_MAIN,
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
        )
        val anime = ComposeSubject(
            id = 101L,
            type = SubjectType.ANIME,
            nameCn = "测试动画",
            eps = 12,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 0),
        )
        val book = ComposeSubject(
            id = 201L,
            type = SubjectType.BOOK,
            nameCn = "测试书籍",
            eps = 20,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 3),
        )
        val game = ComposeSubject(
            id = 501L,
            type = SubjectType.GAME,
            nameCn = "测试游戏",
            interest = ComposeSubjectInterest(type = CollectionType.DOING, rate = 8),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(
                    progress = persistentListOf(
                        ComposeHomeProgress(
                            subject = anime,
                            interest = anime.interest,
                            eps = persistentListOf(ep1),
                        ),
                        ComposeHomeProgress(
                            subject = book,
                            interest = book.interest,
                        ),
                    ),
                ),
            ),
        )
        val collectionRepository = RecordingGameCollectionRepository(initialGames = listOf(game))
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id } == listOf(501L)
            }
            assertEquals(1, userRepository.fetchHomeInfoCalls)
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)

            // 1. 动画单集更新：刷新首页，不重新拉取在玩游戏
            viewModel.onEvent(
                TrackingEvent.Action.OnUpdateEpisode(
                    subject = anime,
                    eps = listOf(ep1),
                    type = CollectionEpisodeType.DONE,
                ),
            )
            awaitCondition(pollMs = 20L) { userRepository.fetchHomeInfoCalls == 2 }
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)
            assertEquals(listOf(501L), viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id })

            // 2. 书籍进度更新：刷新首页，不重新拉取在玩游戏
            viewModel.onEvent(
                TrackingEvent.Action.OnUpdateSubjectProgress(
                    subject = book,
                    param = CollectionSubjectProgressParam(epStatus = 4),
                ),
            )
            awaitCondition(pollMs = 20L) { userRepository.fetchHomeInfoCalls == 3 }
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)
            assertEquals(listOf(501L), viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id })

            // 3. 动画收藏更新：刷新首页，不重新拉取在玩游戏
            viewModel.onEvent(
                TrackingEvent.Action.OnUpdateSubjectCollection(
                    subject = anime,
                    param = CollectionSubjectParam(type = CollectionType.DOING, rate = 9),
                ),
            )
            awaitCondition(pollMs = 20L) { userRepository.fetchHomeInfoCalls == 4 }
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)
            assertEquals(listOf(501L), viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id })

            // 4. 延迟提交（动画剧集批次）：通过切换至书籍延迟提交触发立即落盘，同样跳过在玩游戏拉取
            viewModel.onEvent(
                TrackingEvent.Action.OnScheduleEpisodeProgress(
                    subject = anime,
                    episodes = listOf(ep1),
                    targetLabel = "1",
                ),
            )
            awaitCondition(pollMs = 20L) { viewModel.container.stateFlow.value.data.pendingUndo?.subjectId == 101L }
            viewModel.onEvent(
                TrackingEvent.Action.OnScheduleSubjectProgress(
                    subject = book,
                    param = CollectionSubjectProgressParam(epStatus = 5),
                    targetLabel = "5",
                    isVolume = false,
                ),
            )
            awaitCondition(pollMs = 20L) { userRepository.fetchHomeInfoCalls == 5 }
            val bookUndoId = viewModel.container.stateFlow.value.data.pendingUndo?.id
            if (bookUndoId != null) {
                viewModel.onEvent(TrackingEvent.Action.OnUndoPendingProgress(bookUndoId))
                awaitCondition(pollMs = 20L) { viewModel.container.stateFlow.value.data.pendingUndo == null }
            }
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)

            // 5. 游戏收藏更新：必须重新拉取在玩游戏
            viewModel.onEvent(
                TrackingEvent.Action.OnUpdateSubjectCollection(
                    subject = game,
                    param = CollectionSubjectParam(type = CollectionType.DONE),
                ),
            )
            awaitCondition(pollMs = 20L) {
                userRepository.fetchHomeInfoCalls == 6 &&
                    viewModel.container.stateFlow.value.data.progressGame.isEmpty()
            }
            assertEquals(2, collectionRepository.fetchDoingGamesCalls)

            // 6. 下拉全量刷新：重新拉取在玩游戏
            viewModel.onEvent(TrackingEvent.Action.OnRefresh(loading = false))
            awaitCondition(pollMs = 20L) { userRepository.fetchHomeInfoCalls == 7 }
            assertEquals(3, collectionRepository.fetchDoingGamesCalls)

            // 7. 外部页面触发 updateTrackingSuccess：重新拉取在玩游戏
            personalStateStore.emitUpdateTrackingSuccess(id = 501L, source = "detail_page")
            awaitCondition(pollMs = 20L) { userRepository.fetchHomeInfoCalls == 8 }
            assertEquals(4, collectionRepository.fetchDoingGamesCalls)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
            delay(20L)
        }
    }

    @Test
    fun logoutClearsCachedDoingGamesSoSubsequentLoginFetchesFreshGames() = runBlocking {
        val anime = ComposeHomeProgress(
            subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "新番A"),
        )
        val firstGame = ComposeSubject(
            id = 501L,
            type = SubjectType.GAME,
            nameCn = "旧账号游戏",
            interest = ComposeSubjectInterest(type = CollectionType.DOING),
        )
        val secondGame = ComposeSubject(
            id = 502L,
            type = SubjectType.GAME,
            nameCn = "新账号游戏",
            interest = ComposeSubjectInterest(type = CollectionType.DOING),
        )
        val userRepository = RecordingUserRepository(
            homeResult = Result.success(ComposeHome(progress = persistentListOf(anime))),
        )
        val collectionRepository = RecordingGameCollectionRepository(initialGames = listOf(firstGame))
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = collectionRepository,
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id } == listOf(501L)
            }
            assertEquals(1, collectionRepository.fetchDoingGamesCalls)

            userManager.logout()
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressGame.isEmpty()
            }

            collectionRepository.replaceActiveGames(listOf(secondGame))
            userManager.login(
                userInfo = ComposeUser(id = 8L, username = "tester2", nickname = "Tester2"),
                token = ComposeAuthToken(accessToken = "token2", refreshToken = "refresh2", expiresIn = 3600L),
            )
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.progressGame.map { it.subject.id } == listOf(502L)
            }
            assertEquals(2, collectionRepository.fetchDoingGamesCalls)
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
            delay(20L)
        }
    }


    @Test
    fun precomputedProjectionsAndFilteredTabsUpdateOnFiltersAndOptimisticUpdates() = runBlocking {
        val ep1 = ComposeEpisode(
            id = 7001L,
            subjectId = 701L,
            sortOrder = 1.0,
            episodeType = EpisodeType.TYPE_MAIN,
            airdate = "2020-01-01",
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
        )
        val ep2 = ComposeEpisode(
            id = 7002L,
            subjectId = 701L,
            sortOrder = 2.0,
            episodeType = EpisodeType.TYPE_MAIN,
            airdate = "2020-01-08",
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
        )
        val ep3 = ComposeEpisode(
            id = 7003L,
            subjectId = 701L,
            sortOrder = 3.0,
            episodeType = EpisodeType.TYPE_MAIN,
            airdate = "2099-01-01",
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.UNKNOWN),
        )
        val subjectWithUnwatched = ComposeSubject(
            id = 701L,
            type = SubjectType.ANIME,
            name = "Frieren",
            nameCn = "葬送的芙莉莲",
            eps = 3,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 1),
        )
        val subjectCaughtUp = ComposeSubject(
            id = 702L,
            type = SubjectType.ANIME,
            name = "Bocchi",
            nameCn = "孤独摇滚",
            eps = 1,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 1),
        )
        val caughtUpEp = ComposeEpisode(
            id = 7101L,
            subjectId = 702L,
            sortOrder = 1.0,
            episodeType = EpisodeType.TYPE_MAIN,
            airdate = "2020-01-01",
            collection = ComposeEpisode.EpCollection(status = CollectionEpisodeType.DONE),
        )
        val bookSubject = ComposeSubject(
            id = 703L,
            type = SubjectType.BOOK,
            name = "Dungeon Meshi",
            nameCn = "迷宫饭",
        )

        val userRepository = RecordingUserRepository(
            homeResult = Result.success(
                ComposeHome(
                    progress = persistentListOf(
                        ComposeHomeProgress(
                            subject = subjectWithUnwatched,
                            interest = subjectWithUnwatched.interest,
                            todayOnAir = true,
                            eps = persistentListOf(ep3, ep1, ep2),
                        ),
                        ComposeHomeProgress(
                            subject = subjectCaughtUp,
                            interest = subjectCaughtUp.interest,
                            todayOnAir = false,
                            eps = persistentListOf(caughtUpEp),
                        ),
                        ComposeHomeProgress(
                            subject = bookSubject,
                            interest = bookSubject.interest,
                        ),
                    ),
                ),
            ),
        )
        val personalStateStore = PersonalStateStore()
        val userManager = TestUserManagerFactory.create(
            user = ComposeUser(id = 7L, username = "tester", nickname = "Tester"),
            userRepository = userRepository,
            personalStateStore = personalStateStore,
        )
        val viewModel = TrackingViewModel(
            userRepository = userRepository,
            collectionRepository = RecordingCollectionRepository(),
            subjectRepository = StubSubjectRepository(),
            personalStateStore = personalStateStore,
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.filteredAnime.size == 2 && data.cardProjections.size == 2
            }

            val initialData = viewModel.container.stateFlow.value.data
            val initialProjection = assertNotNull(initialData.cardProjections[701L])
            assertEquals(listOf(7002L, 7003L), initialProjection.unwatchedEps.map { it.id })
            assertEquals(2, initialProjection.airedMainCount)
            assertTrue(initialProjection.hasUnwatchedAired)
            assertEquals("7002", initialProjection.nextToWatchKey)
            assertEquals(listOf("3", "2"), initialProjection.slideOptions.map { it.label })

            val caughtUpProjection = assertNotNull(initialData.cardProjections[702L])
            assertTrue(caughtUpProjection.unwatchedEps.isEmpty())
            assertEquals(1, caughtUpProjection.airedMainCount)
            assertFalse(caughtUpProjection.hasUnwatchedAired)
            assertNull(caughtUpProjection.nextToWatchKey)

            // 开启「有未看已播」筛选：仅保留 701，书籍分页不受影响
            viewModel.onEvent(TrackingEvent.Action.OnToggleFilterHasUnwatchedAired)
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.filterHasUnwatchedAired &&
                    data.filteredAnime.map { it.subject.id } == listOf(701L) &&
                    data.filteredAll.map { it.subject.id } == listOf(701L) &&
                    data.filteredBook.map { it.subject.id } == listOf(703L)
            }

            // 乐观标记第 2 话（最后一集已播未看剧集）为已看：投影与预过滤列表应立即更新
            viewModel.onEvent(
                TrackingEvent.Action.OnScheduleEpisodeProgress(
                    subject = subjectWithUnwatched,
                    episodes = listOf(ep2),
                    targetLabel = "2",
                ),
            )
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                val updatedProjection = data.cardProjections[701L]
                data.pendingUndo != null &&
                    updatedProjection != null &&
                    !updatedProjection.hasUnwatchedAired &&
                    updatedProjection.nextToWatchKey == null &&
                    data.filteredAnime.isEmpty()
            }
            val optimisticData = viewModel.container.stateFlow.value.data
            val optimisticProjection = assertNotNull(optimisticData.cardProjections[701L])
            assertEquals(listOf(7003L), optimisticProjection.unwatchedEps.map { it.id })
            assertEquals(2, optimisticProjection.airedMainCount)
            assertFalse(optimisticProjection.hasUnwatchedAired)
            assertNull(optimisticProjection.nextToWatchKey)
            assertEquals(listOf("3"), optimisticProjection.slideOptions.map { it.label })

            // 撤销乐观更新：投影与预过滤列表应立即回滚
            val undoId = optimisticData.pendingUndo!!.id
            viewModel.onEvent(TrackingEvent.Action.OnUndoPendingProgress(undoId))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                val restored = data.cardProjections[701L]
                data.pendingUndo == null &&
                    restored != null &&
                    restored.hasUnwatchedAired &&
                    restored.nextToWatchKey == "7002" &&
                    data.filteredAnime.map { it.subject.id } == listOf(701L)
            }

            // 标题筛选 + 清空筛选
            viewModel.onEvent(TrackingEvent.Action.OnFilterQueryChange("迷宫"))
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                data.filteredAnime.isEmpty() && data.filteredBook.map { it.subject.id } == listOf(703L)
            }

            viewModel.onEvent(TrackingEvent.Action.OnClearFilters)
            awaitCondition(pollMs = 20L) {
                val data = viewModel.container.stateFlow.value.data
                !data.hasActiveFilters &&
                    data.filteredAnime.map { it.subject.id } == listOf(701L, 702L) &&
                    data.filteredAll.size == 3
            }
        } finally {
            viewModel.viewModelScope.cancel()
            viewModel.container.cancel()
            userManager.cancel()
            delay(20L)
        }
    }

    private class RecordingCollectionRepository : StubCollectionRepository() {
        val episodeCalls = mutableListOf<Triple<Long, List<ComposeEpisode>, Int>>()
        val collectionCalls = mutableListOf<Pair<Long, CollectionSubjectParam>>()
        val progressCalls = mutableListOf<Pair<Long, CollectionSubjectProgressParam>>()

        override suspend fun submitUpdateUserEpisode(
            subjectId: Long,
            episodes: List<ComposeEpisode>,
            @CollectionEpisodeType type: Int,
        ): Result<Unit> {
            episodeCalls += Triple(subjectId, episodes, type)
            return Result.success(Unit)
        }

        override suspend fun submitUpdateSubjectCollection(
            subjectId: Long,
            update: CollectionSubjectParam,
        ): Result<Unit> {
            collectionCalls += subjectId to update
            return Result.success(Unit)
        }

        override suspend fun submitUpdateSubjectProgress(
            subjectId: Long,
            update: CollectionSubjectProgressParam,
        ): Result<Unit> {
            progressCalls += subjectId to update
            return Result.success(Unit)
        }
    }

    private class RecordingUserRepository(
        private val homeResultProvider: () -> Result<ComposeHome>,
    ) : StubUserRepository() {
        constructor(homeResult: Result<ComposeHome>) : this({ homeResult })

        var fetchHomeInfoCalls: Int = 0
            private set

        override suspend fun fetchUserHomeInfo(): Result<ComposeHome> {
            fetchHomeInfoCalls += 1
            return homeResultProvider()
        }

        override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())

        override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
    }
}
