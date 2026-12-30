package top.xihale.bangumi.mini.features.search.result.page

import androidx.paging.PagingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultViewModel
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.TopicSearchBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryOffsetLimitPagingController
import top.xihale.bangumi.mini.shared.test.fixtures.StubTopicRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * 搜索结果页“讨论”标签参数更新、分页 ViewModel 与点击路由校验测试。
 */
class SearchResultTopicTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onUpdateSearchTopicParamUpdatesSortAndExactMatchAndChangesUniqueKey() = runBlocking {
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "eva"),
            userRepository = StubUserRepository(),
        )
        try {
            val initialParam = viewModel.container.stateFlow.value.data.topicParam
            assertEquals(ListTopicType.SEARCH, initialParam.type)
            assertEquals("eva", initialParam.search.keyword)
            assertEquals("time_date", initialParam.search.order)
            assertFalse(initialParam.search.exact)

            viewModel.onEvent(
                SearchResultEvent.Action.OnUpdateSearchTopicParam(
                    body = initialParam.search.copy(order = ""),
                )
            )
            awaitCondition {
                viewModel.container.stateFlow.value.data.topicParam.search.order == ""
            }
            val sortedParam = viewModel.container.stateFlow.value.data.topicParam
            assertEquals("", sortedParam.search.order)
            assertFalse(sortedParam.search.exact)
            assertNotEquals(initialParam.uniqueKey, sortedParam.uniqueKey)

            viewModel.onEvent(
                SearchResultEvent.Action.OnUpdateSearchTopicParam(
                    body = sortedParam.search.copy(exact = true),
                )
            )
            awaitCondition {
                viewModel.container.stateFlow.value.data.topicParam.search.exact
            }
            val exactParam = viewModel.container.stateFlow.value.data.topicParam
            assertEquals("", exactParam.search.order)
            assertTrue(exactParam.search.exact)
            assertNotEquals(sortedParam.uniqueKey, exactParam.uniqueKey)
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun onUpdateLayoutUpdatesShowSummaryWhilePreservingSearchBody() = runBlocking {
        val viewModel = SearchResultViewModel(
            args = Screen.SearchResult(query = "bangumi"),
            userRepository = StubUserRepository(),
        )
        try {
            val initialParam = viewModel.container.stateFlow.value.data.topicParam
            assertFalse(initialParam.ui.showSummary)

            viewModel.onEvent(
                SearchResultEvent.Action.OnUpdateLayout(
                    ui = initialParam.ui.copy(showSummary = true),
                )
            )
            awaitCondition {
                viewModel.container.stateFlow.value.data.topicParam.ui.showSummary
            }

            val updatedParam = viewModel.container.stateFlow.value.data.topicParam
            assertTrue(updatedParam.ui.showSummary)
            assertEquals(initialParam.search, updatedParam.search)

            viewModel.onEvent(
                SearchResultEvent.Action.OnUpdateLayout(
                    ui = updatedParam.ui.copy(showSummary = false),
                )
            )
            awaitCondition {
                !viewModel.container.stateFlow.value.data.topicParam.ui.showSummary
            }
            assertFalse(viewModel.container.stateFlow.value.data.topicParam.ui.showSummary)
        } finally {
            viewModel.container.cancel()
        }
    }

    @Test
    fun topicViewModelForwardsSearchParamToRepository() {
        val repository = RecordingTopicRepository()
        val param = ListTopicParam(
            type = ListTopicType.SEARCH,
            search = TopicSearchBody(
                keyword = "clannad",
                exact = true,
                order = "",
            ),
        )

        SearchResultTopicViewModel(
            topicRepository = repository,
            param = param,
        )

        assertEquals(listOf(param), repository.recordedParams)
    }

    @Test
    fun topicDestinationReturnsTopicDetailForPositiveIdOnly() {
        assertEquals(
            Screen.TopicDetail(4200L, TopicType.TYPE_GROUP),
            searchResultTopicDestination(
                ComposeTopicDetail(id = 4200L, topicType = TopicType.TYPE_GROUP),
            ),
        )
        assertNull(
            searchResultTopicDestination(
                ComposeTopicDetail(id = 0L, topicType = TopicType.TYPE_GROUP),
            ),
        )
        assertNull(
            searchResultTopicDestination(
                ComposeTopicDetail(id = -1L, topicType = TopicType.TYPE_GROUP),
            ),
        )
    }

    @Test
    fun topicUserDestinationRequiresNonBlankUsername() {
        assertEquals(
            Screen.UserDetail("sai"),
            searchResultTopicUserDestination(ComposeUser(username = "sai")),
        )
        assertNull(searchResultTopicUserDestination(ComposeUser(username = "")))
        assertNull(searchResultTopicUserDestination(ComposeUser(username = "   ")))
    }

    private class RecordingTopicRepository : StubTopicRepository() {
        val recordedParams = mutableListOf<ListTopicParam>()

        override fun fetchTopicPager(param: ListTopicParam): MemoryPagingController<ComposeTopicDetail, Long> {
            recordedParams += param
            return createMemoryOffsetLimitPagingController(
                pagingConfig = PagingConfig(pageSize = 20),
                idSelector = { it.id },
                onLoadData = { emptyList() },
            )
        }
    }
}
