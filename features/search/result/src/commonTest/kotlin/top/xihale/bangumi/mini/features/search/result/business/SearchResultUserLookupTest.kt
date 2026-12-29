package top.xihale.bangumi.mini.features.search.result.business

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.types.SearchType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Clock

/**
 * 搜索结果页“用户”标签的懒加载、输入规范化、404 与重试行为单元测试。
 */
class SearchResultUserLookupTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateExposesSixTabsAndRemainsIdleWithoutUserApiCalls() = runBlocking {
        val repository = RecordingUserRepository { Result.success(sampleUser(it)) }
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "sai"),
            userRepository = repository,
        )

        val initialState = viewModel.container.stateFlow.value.data
        assertEquals(
            listOf(
                SearchType.SUBJECT,
                SearchType.CHARACTER,
                SearchType.PERSON,
                SearchType.INDEX,
                SearchType.TAG,
                SearchType.USER,
            ),
            initialState.tabs.map { it.type },
        )
        assertEquals(SearchResultUserLookupState.Idle, initialState.userLookupState)

        delay(50)
        assertEquals(emptyList(), repository.requestedUsernames)
    }

    @Test
    fun onLoadUserNormalizesLeadingAtPrefixAndMapsSuccessState() = runBlocking {
        val expectedUser = sampleUser("sai")
        val repository = RecordingUserRepository { Result.success(expectedUser) }
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "  @sai  "),
            userRepository = repository,
        )

        viewModel.onEvent(SearchResultEvent.Action.OnLoadUser)
        awaitCondition {
            viewModel.container.stateFlow.value.data.userLookupState is SearchResultUserLookupState.Found
        }

        val state = viewModel.container.stateFlow.value.data
        assertEquals(listOf("sai"), repository.requestedUsernames)
        val found = assertIs<SearchResultUserLookupState.Found>(state.userLookupState)
        assertEquals(expectedUser, found.user)

        // 同一关键词重复触发 OnLoadUser 不应重复发起网络请求
        viewModel.onEvent(SearchResultEvent.Action.OnLoadUser)
        delay(50)
        assertEquals(listOf("sai"), repository.requestedUsernames)
    }

    @Test
    fun onLoadUserAcceptsNumericUserId() = runBlocking {
        val expectedUser = sampleUser(username = "123456", id = 123456L)
        val repository = RecordingUserRepository { Result.success(expectedUser) }
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "123456"),
            userRepository = repository,
        )

        viewModel.onEvent(SearchResultEvent.Action.OnLoadUser)
        awaitCondition {
            viewModel.container.stateFlow.value.data.userLookupState is SearchResultUserLookupState.Found
        }

        assertEquals(listOf("123456"), repository.requestedUsernames)
        val found = assertIs<SearchResultUserLookupState.Found>(
            viewModel.container.stateFlow.value.data.userLookupState
        )
        assertEquals(expectedUser, found.user)
    }

    @Test
    fun invalidInputsRejectWithoutIssuingNetworkRequest() = runBlocking {
        val invalidQueries = listOf(
            "小鸟游六花",
            "foo bar",
            "   ",
            "@",
            "@@sai",
            "sai/profile",
        )

        invalidQueries.forEach { rawQuery ->
            assertNull(normalizeUserLookupQuery(rawQuery), "应拒绝非法用户名输入: $rawQuery")

            val repository = RecordingUserRepository { Result.success(sampleUser(it)) }
            val viewModel = SearchResultViewModel(
                args = Screen.SearchResult(query = rawQuery),
                userRepository = repository,
            )

            viewModel.onEvent(SearchResultEvent.Action.OnLoadUser)
            awaitCondition {
                viewModel.container.stateFlow.value.data.userLookupState is SearchResultUserLookupState.InvalidInput
            }

            assertEquals(emptyList(), repository.requestedUsernames)
            val invalidState = assertIs<SearchResultUserLookupState.InvalidInput>(
                viewModel.container.stateFlow.value.data.userLookupState
            )
            assertEquals(rawQuery, invalidState.rawQuery)
        }
    }

    @Test
    fun http404TransitionsToNotFoundState() = runBlocking {
        val repository = RecordingUserRepository {
            Result.failure(ApiHttpException(code = 404, errorMsg = "Not Found"))
        }
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "@ghost_user_404"),
            userRepository = repository,
        )

        viewModel.onEvent(SearchResultEvent.Action.OnLoadUser)
        awaitCondition {
            viewModel.container.stateFlow.value.data.userLookupState is SearchResultUserLookupState.NotFound
        }

        assertEquals(listOf("ghost_user_404"), repository.requestedUsernames)
        val notFound = assertIs<SearchResultUserLookupState.NotFound>(
            viewModel.container.stateFlow.value.data.userLookupState
        )
        assertEquals("ghost_user_404", notFound.username)
    }

    @Test
    fun networkErrorTransitionsToErrorAndRetryRecoversToFound() = runBlocking {
        var attempt = 0
        val expectedUser = sampleUser("sai")
        val repository = RecordingUserRepository {
            attempt += 1
            if (attempt == 1) {
                Result.failure(ApiHttpException(code = 502, errorMsg = "Bad Gateway"))
            } else {
                Result.success(expectedUser)
            }
        }
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "sai"),
            userRepository = repository,
        )

        viewModel.onEvent(SearchResultEvent.Action.OnLoadUser)
        awaitCondition {
            viewModel.container.stateFlow.value.data.userLookupState is SearchResultUserLookupState.Error
        }
        assertEquals(listOf("sai"), repository.requestedUsernames)

        viewModel.onEvent(SearchResultEvent.Action.OnRetryUser)
        awaitCondition {
            viewModel.container.stateFlow.value.data.userLookupState is SearchResultUserLookupState.Found
        }
        assertEquals(listOf("sai", "sai"), repository.requestedUsernames)
        val found = assertIs<SearchResultUserLookupState.Found>(
            viewModel.container.stateFlow.value.data.userLookupState
        )
        assertEquals(expectedUser, found.user)
    }

    private suspend fun awaitCondition(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        val start = Clock.System.now().toEpochMilliseconds()
        while (!predicate()) {
            if (Clock.System.now().toEpochMilliseconds() - start > timeoutMs) {
                error("Condition not met within ${timeoutMs}ms")
            }
            delay(10)
        }
    }

    private fun sampleUser(username: String, id: Long = 1L) = ComposeUser(
        id = id,
        avatar = ComposeImages.fromUrl("https://lain.bgm.tv/pic/user/m/000/00/00/1.jpg"),
        username = username,
        nickname = "Sai",
        sign = "Bangumi 番组计划",
    )

    private class RecordingUserRepository(
        private val onLookup: suspend (String) -> Result<ComposeUser>,
    ) : StubUserRepository() {
        val requestedUsernames = mutableListOf<String>()

        override suspend fun fetchUserByUsername(username: String): Result<ComposeUser> {
            requestedUsernames += username
            return onLookup(username)
        }
    }
}
