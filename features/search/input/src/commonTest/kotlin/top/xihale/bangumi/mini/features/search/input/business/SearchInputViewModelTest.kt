package top.xihale.bangumi.mini.features.search.input.business

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanSuggest
import top.xihale.bangumi.mini.shared.test.fixtures.InMemoryDatabaseRepository
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * [SearchInputViewModel] 搜索历史仓储委托与空白输入防抖查库单元测试。
 */
class SearchInputViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blankToBlankQueryChangeSkipsRedundantHistoryRead() = runBlocking {
        val db = InMemoryDatabaseRepository(initialHistories = listOf("eva", "clannad"))
        val viewModel = SearchInputViewModel(
            args = Screen.SearchInput(query = ""),
            subjectRepository = suggestionSubjectRepository(),
            databaseRepository = db,
        )

        // 触发容器初始化并等待首次加载完成
        awaitCondition { viewModel.container.stateFlow.value.data.histories == listOf("eva", "clannad") }
        val initialQueryCount = db.queryCount

        // 空白 -> 空白（如光标移动或输入空格）不应重复查询历史
        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("", TextRange(0))))
        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("   ", TextRange(3))))
        delay(50)
        assertEquals(initialQueryCount, db.queryCount)

        // 输入非空内容再清空，应当触发一次历史刷新
        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("k-on", TextRange(4))))
        awaitCondition { viewModel.container.stateFlow.value.data.query.text == "k-on" }
        assertEquals(initialQueryCount, db.queryCount)

        viewModel.onEvent(SearchInputEvent.Action.OnQueryChange(TextFieldValue("", TextRange(0))))
        awaitCondition { db.queryCount == initialQueryCount + 1 }
        assertEquals(initialQueryCount + 1, db.queryCount)
    }

    @Test
    fun searchDeleteAndClearDelegateToDatabaseRepository() = runBlocking {
        val db = InMemoryDatabaseRepository(initialHistories = listOf("eva", "clannad"))
        val viewModel = SearchInputViewModel(
            args = Screen.SearchInput(query = "steins;gate"),
            subjectRepository = suggestionSubjectRepository(),
            databaseRepository = db,
        )

        awaitCondition { viewModel.container.stateFlow.value.data.histories == listOf("eva", "clannad") }

        viewModel.onEvent(SearchInputEvent.Action.OnDeleteHistory("eva"))
        awaitCondition { viewModel.container.stateFlow.value.data.histories == listOf("clannad") }
        assertEquals(listOf("eva"), db.deletedKeywords)

        viewModel.onEvent(SearchInputEvent.Action.OnClearHistory)
        awaitCondition { viewModel.container.stateFlow.value.data.histories.isEmpty() }
        assertEquals(1, db.clearCount)

        viewModel.onEvent(SearchInputEvent.Action.OnSearch)
        awaitCondition { db.savedKeywords == listOf("steins;gate") }
        assertEquals(listOf("steins;gate"), db.savedKeywords)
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

    private fun suggestionSubjectRepository() = object : StubSubjectRepository() {
        override fun fetchSearchSuggestion(query: String): Flow<Result<ComposeDoubanSuggest>> =
            flowOf(Result.success(ComposeDoubanSuggest.Empty))
    }
}
