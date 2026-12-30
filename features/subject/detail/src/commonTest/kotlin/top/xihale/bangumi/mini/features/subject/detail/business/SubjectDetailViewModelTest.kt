package top.xihale.bangumi.mini.features.subject.detail.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.subject.detail.page.subjectDetailTagDestination
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.PreferenceStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRecommendation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryCacheRepository
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpCookiesStorage
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
import top.xihale.bangumi.mini.shared.test.fixtures.StubCollectionRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [SubjectDetailViewModel] 书籍阅读进度更新守卫、同步广播及收藏弹窗联动更新测试。
 */
class SubjectDetailViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun updateSubjectProgressRejectsUncollectedBook() = runBlocking {
        val uncollectedBook = ComposeSubject(
            id = 42L,
            type = SubjectType.BOOK,
            nameCn = "葬送的芙莉莲",
            eps = 120,
            volumes = 12,
            interest = ComposeSubjectInterest(type = CollectionType.UNKNOWN, epStatus = 0, volStatus = 0),
        )
        val subjectRepository = RecordingSubjectRepository(detail = uncollectedBook)
        val collectionRepository = RecordingCollectionRepository()
        val personalStateStore = PersonalStateStore()
        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) { viewModel.container.stateFlow.value.data.subject.id == 42L }

        viewModel.onEvent(
            SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                CollectionSubjectProgressParam(epStatus = 1),
            )
        )
        delay(100)

        assertEquals(0, collectionRepository.progressCalls.size)
    }

    @Test
    fun updateSubjectProgressUpdatesCollectedBookWithoutFetchingEpisodes() = runBlocking {
        val initialBook = ComposeSubject(
            id = 42L,
            type = SubjectType.BOOK,
            nameCn = "葬送的芙莉莲",
            eps = 120,
            volumes = 12,
            interest = ComposeSubjectInterest(type = CollectionType.DOING, epStatus = 42, volStatus = 5),
        )
        val updatedBook = initialBook.copy(
            interest = initialBook.interest.copy(epStatus = 43),
        )
        val subjectRepository = RecordingSubjectRepository(detail = initialBook)
        val collectionRepository = RecordingCollectionRepository()
        val personalStateStore = PersonalStateStore()
        val syncedEvents = mutableListOf<ComposeSubject>()
        val collectJob = launch {
            personalStateStore.onSubjectUpdated.collect { syncedEvents += it.data }
        }

        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) { viewModel.container.stateFlow.value.data.subject.interest.epStatus == 42 }
        delay(50)
        val episodeCallsBeforeProgress = subjectRepository.fetchAllEpisodesCalls

        subjectRepository.detail = updatedBook
        viewModel.onEvent(
            SubjectDetailEvent.Action.OnUpdateSubjectProgress(
                CollectionSubjectProgressParam(epStatus = 43),
            )
        )

        awaitCondition(timeoutMs = 3_000L) { viewModel.container.stateFlow.value.data.subject.interest.epStatus == 43 }
        awaitCondition(timeoutMs = 3_000L) { syncedEvents.any { it.interest.epStatus == 43 } }

        assertEquals(listOf(CollectionSubjectProgressParam(epStatus = 43)), collectionRepository.progressCalls)
        assertEquals(episodeCallsBeforeProgress, subjectRepository.fetchAllEpisodesCalls)
        collectJob.cancel()
    }

    @Test
    fun updateSubjectCollectionSubmitsCollectionThenProgressSequentially() = runBlocking {
        val initialBook = ComposeSubject(
            id = 42L,
            type = SubjectType.BOOK,
            nameCn = "葬送的芙莉莲",
            eps = 120,
            volumes = 12,
            interest = ComposeSubjectInterest(type = CollectionType.UNKNOWN, epStatus = 0, volStatus = 0),
        )
        val subjectRepository = RecordingSubjectRepository(detail = initialBook)
        val collectionRepository = RecordingCollectionRepository()
        val personalStateStore = PersonalStateStore()
        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) { viewModel.container.stateFlow.value.data.subject.id == 42L }

        viewModel.onEvent(
            SubjectDetailEvent.Action.OnUpdateSubjectCollection(
                update = CollectionSubjectParam(type = CollectionType.DOING, rate = 9),
                showLoadingDialog = false,
                progressUpdate = CollectionSubjectProgressParam(epStatus = 42, volStatus = 5),
            )
        )

        awaitCondition(timeoutMs = 3_000L) {
            val state = viewModel.container.stateFlow.value.data
            state.loading == LoadingState.NotLoading &&
                state.subject.interest.type == CollectionType.DOING &&
                state.subject.interest.epStatus == 42 &&
                state.subject.interest.volStatus == 5
        }

        assertEquals(listOf("collection", "progress"), collectionRepository.callOrder)
        assertEquals(9, viewModel.container.stateFlow.value.data.subject.interest.rate)
    }

    @Test
    fun updateSubjectCollectionPreservesCollectionOnProgressPartialFailure() = runBlocking {
        val initialBook = ComposeSubject(
            id = 42L,
            type = SubjectType.BOOK,
            nameCn = "葬送的芙莉莲",
            eps = 120,
            volumes = 12,
            interest = ComposeSubjectInterest(type = CollectionType.WISH, epStatus = 0, volStatus = 0),
        )
        val subjectRepository = RecordingSubjectRepository(detail = initialBook)
        val collectionRepository = RecordingCollectionRepository(
            progressResult = Result.failure(IllegalStateException("progress error")),
        )
        val personalStateStore = PersonalStateStore()
        val syncedEvents = mutableListOf<ComposeSubject>()
        val collectJob = launch {
            personalStateStore.onSubjectUpdated.collect { syncedEvents += it.data }
        }

        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) { viewModel.container.stateFlow.value.data.subject.id == 42L }

        viewModel.onEvent(
            SubjectDetailEvent.Action.OnUpdateSubjectCollection(
                update = CollectionSubjectParam(type = CollectionType.DOING, rate = 8),
                showLoadingDialog = false,
                progressUpdate = CollectionSubjectProgressParam(epStatus = 10),
            )
        )

        awaitCondition(timeoutMs = 3_000L) {
            val state = viewModel.container.stateFlow.value.data
            state.loading == LoadingState.NotLoading &&
                state.subject.interest.type == CollectionType.DOING
        }
        awaitCondition(timeoutMs = 3_000L) { syncedEvents.any { it.interest.type == CollectionType.DOING && it.interest.rate == 8 } }

        val finalInterest = viewModel.container.stateFlow.value.data.subject.interest
        assertEquals(CollectionType.DOING, finalInterest.type)
        assertEquals(8, finalInterest.rate)
        assertEquals(0, finalInterest.epStatus)
        collectJob.cancel()
    }

    @Test
    fun refreshPopulatesRecommendationsInBackground() = runBlocking {
        val detail = ComposeSubject(
            id = 42L,
            type = SubjectType.ANIME,
            nameCn = "葬送的芙莉莲",
        )
        val recommendations = listOf(
            ComposeSubjectRecommendation(
                subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "迷宫饭"),
                sim = 0.85,
                count = 42,
            ),
            ComposeSubjectRecommendation(
                subject = ComposeSubject(id = 102L, type = SubjectType.ANIME, nameCn = "药屋少女的呢喃"),
                sim = 0.78,
                count = 29,
            ),
        )
        val subjectRepository = RecordingSubjectRepository(
            detail = detail,
            recommendationsResult = Result.success(recommendations),
        )
        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = RecordingCollectionRepository(),
            personalStateStore = PersonalStateStore(),
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) {
            viewModel.container.stateFlow.value.data.recommendations.size == 2
        }

        val state = viewModel.container.stateFlow.value
        assertEquals(PageStatus.Idle, state.status)
        assertEquals(listOf(101L, 102L), state.data.recommendations.map { it.subject.id })
        assertEquals(listOf(42, 29), state.data.recommendations.map { it.count })
        assertTrue(subjectRepository.fetchRecommendationsCalls >= 1)
    }

    @Test
    fun recommendationFailureIsIsolatedFromPrimarySubjectDetail() = runBlocking {
        val detail = ComposeSubject(
            id = 42L,
            type = SubjectType.ANIME,
            nameCn = "葬送的芙莉莲",
        )
        val subjectRepository = RecordingSubjectRepository(
            detail = detail,
            recommendationsResult = Result.failure(IllegalStateException("recs unavailable")),
        )
        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = RecordingCollectionRepository(),
            personalStateStore = PersonalStateStore(),
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) {
            viewModel.container.stateFlow.value.data.subject.id == 42L &&
                subjectRepository.fetchRecommendationsCalls >= 1
        }
        delay(50)

        val state = viewModel.container.stateFlow.value
        assertEquals(PageStatus.Idle, state.status)
        assertEquals(42L, state.data.subject.id)
        assertEquals(emptyList(), state.data.recommendations)
    }

    @Test
    fun refreshBatchesSecondaryLoadsIntoAtMostThreeEmissionsWithoutBlockingPrimaryDetail() = runBlocking {
        val detail = ComposeSubject(
            id = 42L,
            type = SubjectType.ANIME,
            nameCn = "葬送的芙莉莲",
        )
        val primaryGate = CompletableDeferred<Unit>()
        val secondaryGate = CompletableDeferred<Unit>()
        val subjectRepository = RecordingSubjectRepository(
            detail = detail,
            episodesResult = Result.success(listOf(ComposeEpisode(id = 1001L, name = "EP 1"))),
            webInfoAndTagsResult = Result.success(
                ComposeSubjectWebInfo(shortInfo = "TV / 2023") to listOf(ComposeTag(name = "奇幻", count = 10)),
            ),
            charactersResult = Result.success(listOf(ComposeMonoDisplay(type = 1))),
            relatedResult = Result.success(
                listOf(ComposeSubjectRelation(subject = ComposeSubject(id = 3001L, nameCn = "原作漫画"))),
            ),
            recommendationsResult = Result.success(
                listOf(
                    ComposeSubjectRecommendation(
                        subject = ComposeSubject(id = 101L, type = SubjectType.ANIME, nameCn = "迷宫饭"),
                        sim = 0.85,
                        count = 42,
                    ),
                ),
            ),
            paradeResult = Result.success(
                ComposeParade(
                    litePoints = persistentListOf(ComposeParade.LitePoint(id = "p1", name = "地点 1")),
                ),
            ),
            previewResult = Result.success(
                ComposeDoubanPhoto(
                    doubanMediaId = "db-42",
                    doubanMediaType = "tv",
                    photos = persistentListOf(ComposeDoubanPhoto.Photo()),
                ),
            ),
            primaryGate = primaryGate,
            secondaryGate = secondaryGate,
        )
        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = RecordingCollectionRepository(),
            personalStateStore = PersonalStateStore(),
        )

        val emissions = mutableListOf<UiState<SubjectDetailState>>()
        val collectJob = launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
            viewModel.container.stateFlow.drop(1).collect { state ->
                synchronized(emissions) { emissions += state }
            }
        }

        // 放行主体接口，验证主体完成后立即退出 Loading，不等待次要接口
        primaryGate.complete(Unit)

        awaitCondition(timeoutMs = 3_000L) {
            synchronized(emissions) {
                emissions.any { it.status == PageStatus.Idle && it.data.subject.id == 42L }
            }
        }
        assertEquals(1, synchronized(emissions) { emissions.size })

        secondaryGate.complete(Unit)

        awaitCondition(timeoutMs = 3_000L) {
            val data = viewModel.container.stateFlow.value.data
            data.previewLoading == LoadingState.NotLoading &&
                data.subject.episodes.size == 1 &&
                data.subject.webInfo.shortInfo == "TV / 2023" &&
                data.myTags.size == 1 &&
                data.characters.size == 1 &&
                data.related.size == 1 &&
                data.recommendations.size == 1 &&
                data.parade.litePoints.size == 1 &&
                data.photo.doubanMediaId == "db-42"
        }
        delay(80)

        val totalEmissions = synchronized(emissions) { emissions.size }
        assertTrue(
            totalEmissions <= 3,
            "Expected at most 3 state emissions during initial load (core + batched secondary), got $totalEmissions",
        )
        collectJob.cancel()
    }

    @Test
    fun personalStateStoreSubjectUpdatedSkipsNoOpSelfEchoAndAppliesExternalChange() = runBlocking {
        val detail = ComposeSubject(
            id = 42L,
            type = SubjectType.ANIME,
            nameCn = "葬送的芙莉莲",
            interest = ComposeSubjectInterest(type = CollectionType.DOING, rate = 8),
        )
        val subjectRepository = RecordingSubjectRepository(
            detail = detail,
            episodesResult = Result.success(listOf(ComposeEpisode(id = 1001L, name = "EP 1"))),
            webInfoAndTagsResult = Result.success(
                ComposeSubjectWebInfo(shortInfo = "TV / 2023") to listOf(ComposeTag(name = "奇幻", count = 10)),
            ),
        )
        val personalStateStore = PersonalStateStore()
        val viewModel = createViewModel(
            subjectId = 42L,
            subjectRepository = subjectRepository,
            collectionRepository = RecordingCollectionRepository(),
            personalStateStore = personalStateStore,
        )

        viewModel.onEvent(SubjectDetailEvent.Action.OnRefresh(loading = false))
        awaitCondition(timeoutMs = 3_000L) {
            val data = viewModel.container.stateFlow.value.data
            data.subject.id == 42L &&
                data.subject.episodes.size == 1 &&
                data.subject.webInfo.shortInfo == "TV / 2023" &&
                data.previewLoading == LoadingState.NotLoading
        }
        delay(50)

        val emissionsAfterLoad = mutableListOf<UiState<SubjectDetailState>>()
        val collectJob = launch(Dispatchers.Unconfined, start = CoroutineStart.UNDISPATCHED) {
            viewModel.container.stateFlow.drop(1).collect { emissionsAfterLoad += it }
        }

        val settledSubject = viewModel.container.stateFlow.value.data.subject
        // 完全相同的自回显与缺少 episodes/webInfo 但合并后等价的事件都不应触发状态发射
        personalStateStore.emitSubjectUpdated(id = 42L, data = settledSubject, isMutation = true)
        personalStateStore.emitSubjectUpdated(
            id = 42L,
            data = settledSubject.copy(
                episodes = persistentListOf(),
                webInfo = ComposeSubjectWebInfo.Empty,
            ),
            isMutation = true,
        )
        delay(100)
        assertEquals(0, emissionsAfterLoad.size)

        // 真正的外部收藏状态变更仍应正常合并并保留本地 episodes/webInfo
        val externallyUpdated = settledSubject.copy(
            interest = settledSubject.interest.copy(type = CollectionType.DONE, rate = 10),
            episodes = persistentListOf(),
            webInfo = ComposeSubjectWebInfo.Empty,
        )
        personalStateStore.emitSubjectUpdated(id = 42L, data = externallyUpdated, isMutation = true)
        awaitCondition(timeoutMs = 3_000L) {
            viewModel.container.stateFlow.value.data.subject.interest.type == CollectionType.DONE
        }

        val finalSubject = viewModel.container.stateFlow.value.data.subject
        assertEquals(1, emissionsAfterLoad.size)
        assertEquals(10, finalSubject.interest.rate)
        assertEquals(1, finalSubject.episodes.size)
        assertEquals("TV / 2023", finalSubject.webInfo.shortInfo)
        collectJob.cancel()
    }

    @Test
    fun subjectDetailTagDestinationPreservesConcreteSubjectTypes() {
        val cases = listOf(
            SubjectType.BOOK to "轻小说",
            SubjectType.ANIME to "奇幻",
            SubjectType.MUSIC to "OST",
            SubjectType.GAME to "RPG",
            SubjectType.REAL to "日剧",
        )

        cases.forEach { (subjectType, tagName) ->
            val destination = subjectDetailTagDestination(
                subjectType = subjectType,
                tagName = tagName,
            )

            assertEquals(
                Screen.SubjectBrowser(
                    body = SubjectBrowserBody(
                        subjectType = subjectType,
                        sort = SubjectSortBrowserType.TRENDS,
                        tags = persistentListOf(tagName),
                    ),
                ),
                destination,
            )
            val searchBody = destination.body.toSearchBody()
            assertEquals(persistentListOf(subjectType), searchBody.filter.type)
            assertEquals(persistentListOf(tagName), searchBody.filter.tags)
        }
    }

    @Test
    fun subjectDetailTagDestinationFallsBackToAnimeForUnknownOrInvalidType() {
        val invalidTypes = listOf(SubjectType.UNKNOWN, 99, -1)

        invalidTypes.forEach { invalidType ->
            val destination = subjectDetailTagDestination(
                subjectType = invalidType,
                tagName = "科幻",
            )

            assertEquals(SubjectType.ANIME, destination.body.subjectType)
            assertEquals(SubjectSortBrowserType.TRENDS, destination.body.sort)
            assertEquals(persistentListOf("科幻"), destination.body.tags)
            val searchBody = destination.body.toSearchBody()
            assertEquals(persistentListOf(SubjectType.ANIME), searchBody.filter.type)
            assertEquals(persistentListOf("科幻"), searchBody.filter.tags)
        }
    }

    private fun createViewModel(
        subjectId: Long,
        subjectRepository: SubjectRepository,
        collectionRepository: CollectionRepository,
        personalStateStore: PersonalStateStore,
    ): SubjectDetailViewModel {
        val initialUser = ComposeUser(id = 1L, username = "tester")
        val preferenceStore = PreferenceStore(
            cacheRepository = InMemoryCacheRepository(),
            databaseRepository = InMemoryDatabaseRepository(initialUser),
        ).apply {
            userInfo = initialUser
        }
        val userManager = UserManager(
            userRepository = object : StubUserRepository() {
                override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = Result.success(ComposeHome())
                override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = Result.success(ComposeUnRead())
                override suspend fun fetchUserProfile(): Result<ComposeUser> = Result.success(ComposeUser.Empty)
            },
            preferenceStore = preferenceStore,
            cookieStorage = NoOpCookiesStorage(),
            multiLevelCache = NoOpMultiLevelCache(),
            personalStateStore = personalStateStore,
        )
        return SubjectDetailViewModel(
            args = Screen.SubjectDetail(subjectId = subjectId),
            subjectRepository = subjectRepository,
            multiLevelCache = NoOpMultiLevelCache(),
            collectionRepository = collectionRepository,
            personalStateStore = personalStateStore,
            userManager = userManager,
        )
    }

    private class RecordingCollectionRepository(
        private val collectionResult: Result<Unit> = Result.success(Unit),
        private val progressResult: Result<Unit> = Result.success(Unit),
    ) : StubCollectionRepository() {
        val callOrder = mutableListOf<String>()
        val progressCalls = mutableListOf<CollectionSubjectProgressParam>()

        override suspend fun submitUpdateSubjectCollection(
            subjectId: Long,
            update: CollectionSubjectParam,
        ): Result<Unit> {
            callOrder += "collection"
            return collectionResult
        }

        override suspend fun submitUpdateSubjectProgress(
            subjectId: Long,
            update: CollectionSubjectProgressParam,
        ): Result<Unit> {
            callOrder += "progress"
            progressCalls += update
            return progressResult
        }
    }

    private class RecordingSubjectRepository(
        var detail: ComposeSubject,
        var episodesResult: Result<List<ComposeEpisode>> = Result.success(emptyList()),
        var webInfoAndTagsResult: Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> =
            Result.success(ComposeSubjectWebInfo.Empty to emptyList()),
        var charactersResult: Result<List<ComposeMonoDisplay>> = Result.success(emptyList()),
        var relatedResult: Result<List<ComposeSubjectRelation>> = Result.success(emptyList()),
        var recommendationsResult: Result<List<ComposeSubjectRecommendation>> = Result.success(emptyList()),
        var paradeResult: Result<ComposeParade> = Result.success(ComposeParade.Empty),
        var previewResult: Result<ComposeDoubanPhoto> = Result.success(ComposeDoubanPhoto.Empty),
        var primaryGate: CompletableDeferred<Unit>? = null,
        var secondaryGate: CompletableDeferred<Unit>? = null,
    ) : StubSubjectRepository() {
        var fetchAllEpisodesCalls: Int = 0
            private set
        var fetchRecommendationsCalls: Int = 0
            private set

        override suspend fun fetchSubjectDetail(subjectId: Long): Result<ComposeSubject> {
            primaryGate?.await()
            return Result.success(detail)
        }

        override suspend fun fetchSubjectAllEpisodes(subjectId: Long, @EpisodeType type: Int?): Result<List<ComposeEpisode>> {
            secondaryGate?.await()
            fetchAllEpisodesCalls += 1
            return episodesResult
        }

        override suspend fun fetchSubjectWebInfoAndTags(subjectId: Long): Result<Pair<ComposeSubjectWebInfo, List<ComposeTag>>> {
            secondaryGate?.await()
            return webInfoAndTagsResult
        }

        override suspend fun fetchSubjectCharacter(subjectId: Long, type: Int?, offset: Int, limit: Int): Result<List<ComposeMonoDisplay>> {
            secondaryGate?.await()
            return charactersResult
        }

        override suspend fun fetchSubjectRelated(subjectId: Long): Result<List<ComposeSubjectRelation>> {
            secondaryGate?.await()
            return relatedResult
        }

        override suspend fun fetchSubjectRecommendations(
            subjectId: Long,
            offset: Int,
            limit: Int,
        ): Result<List<ComposeSubjectRecommendation>> {
            secondaryGate?.await()
            fetchRecommendationsCalls += 1
            return recommendationsResult
        }

        override suspend fun fetchSubjectParade(subjectId: Long): Result<ComposeParade> {
            secondaryGate?.await()
            return paradeResult
        }

        override suspend fun fetchSubjectPreview(subject: ComposeSubject): Result<ComposeDoubanPhoto> {
            secondaryGate?.await()
            return previewResult
        }

        override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> = flowOf(Result.success(ComposeDoubanSuggest.Empty))
    }
}
