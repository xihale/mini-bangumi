package top.xihale.bangumi.mini.features.user.business

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserStats
import top.xihale.bangumi.mini.shared.test.fixtures.NoOpMultiLevelCache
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
import kotlin.test.assertTrue

/**
 * 验证用户主页首屏仅通过 JSON 接口加载基础资料，并在切换到统计 Tab（`ProfileMenu.STATE`）时才按需拉取评分统计。
 */
class UserViewModelLazyRatingStatsTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialProfileLoadUsesJsonOnlyAndLazilyFetchesRatingStatsOnStateTab() = runBlocking {
        val baseUser = ComposeUser(
            id = 7L,
            username = "bob",
            nickname = "Bob",
            stats = ComposeUserStats(
                friend = 12,
                subject = ComposeUserStats.Subject.Empty,
                rating = ComposeUserStats.Rating.Empty,
            ),
        )
        val expectedRating = ComposeUserStats.Rating(
            all = ComposeUserStats.RatingInfo(
                averageScore = 7.85f,
                standardDeviation = 1.12f,
                ratingCount = 42,
                infos = persistentListOf(
                    ComposeUserStats.RatingItem(label = 10, count = 10, percent = 0.24f),
                ),
            ),
        )
        val repository = RecordingLazyUserRepository(
            userResult = Result.success(baseUser),
            ratingResultProvider = { Result.success(expectedRating) },
        )
        val userManager = TestUserManagerFactory.create(user = baseUser, userRepository = repository)
        val viewModel = UserViewModel(
            args = Screen.UserDetail(username = "bob"),
            multiLevelCache = NoOpMultiLevelCache(),
            userRepository = repository,
            subjectRepository = StubSubjectRepository(),
            collectionRepository = StubCollectionRepository(),
            personalStateStore = PersonalStateStore(),
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.user.username == "bob"
            }

            assertTrue(
                repository.fetchUserByUsernameCalls.contains("bob"),
                "Initial profile load must use fetchUserByUsername",
            )
            assertTrue(
                repository.fetchUserInfoCalls.isEmpty(),
                "Initial profile load must not call fetchUserInfo",
            )
            assertTrue(
                repository.fetchUserRatingStatsCalls.isEmpty(),
                "Initial profile load on default tab must not trigger fetchUserRatingStats",
            )

            // User navigates to ProfileMenu.STATE tab.
            viewModel.onEvent(UserEvent.Action.OnLoadRatingStats)
            viewModel.ratingStatsJob?.join()

            assertEquals(listOf("bob"), repository.fetchUserRatingStatsCalls)
            assertEquals(expectedRating, viewModel.container.stateFlow.value.data.user.stats.rating)

            // Repeated tab activation does not re-scrape while already loaded.
            viewModel.onEvent(UserEvent.Action.OnLoadRatingStats)
            viewModel.ratingStatsJob?.join()
            assertEquals(1, repository.fetchUserRatingStatsCalls.size)
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    @Test
    fun ratingStatsFailureDegradesCleanlyAndAllowsRetry() = runBlocking {
        val baseUser = ComposeUser(
            id = 8L,
            username = "carol",
            nickname = "Carol",
            stats = ComposeUserStats(friend = 5),
        )
        val recoveredRating = ComposeUserStats.Rating(
            all = ComposeUserStats.RatingInfo(averageScore = 8.1f, ratingCount = 15),
        )
        var shouldFail = true
        val repository = RecordingLazyUserRepository(
            userResult = Result.success(baseUser),
            ratingResultProvider = {
                if (shouldFail) {
                    Result.failure(ApiException("network error"))
                } else {
                    Result.success(recoveredRating)
                }
            },
        )
        val userManager = TestUserManagerFactory.create(user = baseUser, userRepository = repository)
        val viewModel = UserViewModel(
            args = Screen.UserDetail(username = "carol"),
            multiLevelCache = NoOpMultiLevelCache(),
            userRepository = repository,
            subjectRepository = StubSubjectRepository(),
            collectionRepository = StubCollectionRepository(),
            personalStateStore = PersonalStateStore(),
            userManager = userManager,
        )

        try {
            awaitCondition(pollMs = 20L) {
                viewModel.container.stateFlow.value.data.user.username == "carol"
            }

            // First attempt fails -> profile remains intact, rating stays Empty.
            viewModel.onEvent(UserEvent.Action.OnLoadRatingStats)
            viewModel.ratingStatsJob?.join()
            assertEquals(1, repository.fetchUserRatingStatsCalls.size)
            assertEquals("Carol", viewModel.container.stateFlow.value.data.user.nickname)
            assertEquals(ComposeUserStats.Rating.Empty, viewModel.container.stateFlow.value.data.user.stats.rating)

            // Subsequent visit to STATE tab retries and succeeds.
            shouldFail = false
            viewModel.onEvent(UserEvent.Action.OnLoadRatingStats)
            viewModel.ratingStatsJob?.join()
            assertEquals(2, repository.fetchUserRatingStatsCalls.size)
            assertEquals(recoveredRating, viewModel.container.stateFlow.value.data.user.stats.rating)
        } finally {
            viewModel.container.cancel()
            userManager.cancel()
        }
    }

    private class RecordingLazyUserRepository(
        private val userResult: Result<ComposeUser>,
        private val ratingResultProvider: () -> Result<ComposeUserStats.Rating>,
    ) : StubUserRepository() {
        val fetchUserInfoCalls = mutableListOf<String>()
        val fetchUserByUsernameCalls = mutableListOf<String>()
        val fetchUserRatingStatsCalls = mutableListOf<String>()

        override suspend fun fetchUserInfo(username: String): Result<ComposeUser> {
            fetchUserInfoCalls += username
            return userResult
        }

        override suspend fun fetchUserByUsername(username: String): Result<ComposeUser> {
            fetchUserByUsernameCalls += username
            return userResult
        }

        override suspend fun fetchUserRatingStats(username: String): Result<ComposeUserStats.Rating> {
            fetchUserRatingStatsCalls += username
            return ratingResultProvider()
        }

        override suspend fun fetchUserCollectionSubject(
            username: String,
            subjectType: Int,
            type: Int,
            offset: Int,
            limit: Int,
        ): Result<List<top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation>> =
            Result.success(emptyList())
    }
}
