package top.xihale.bangumi.mini.shared.ui.component.dialog.subject

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.test.fixtures.StubSubjectRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * [SearchSubjectDialogViewModel] 防抖、状态流转、即时搜索、清空取消与错误重试单元测试。
 */
class SearchSubjectDialogViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rapidTypingCollapsesIntoSingleDebouncedRequest() = runBlocking {
        val repo = RecordingSubjectRepository { keyword ->
            Result.success(
                listOf(
                    ComposeSubjectRelation(
                        subject = ComposeSubject(id = 1L, name = keyword),
                    ),
                ),
            )
        }
        val viewModel = SearchSubjectDialogViewModel(repo)

        val steps = listOf("f", "fr", "fri", "frie", "frier")
        for (text in steps) {
            viewModel.onEvent(
                SearchSubjectDialogEvent.OnQueryChange(TextFieldValue(text, TextRange(text.length))),
            )
            delay(30)
        }

        // 输入立即同步到状态，且尚未触发防抖后的网络请求
        awaitCondition { viewModel.container.stateFlow.value.data.query.text == "frier" }
        assertTrue(repo.requestedKeywords.isEmpty())

        // 等待 300ms 防抖完成后仅触发一次请求
        awaitCondition {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Success
        }
        assertEquals(listOf("frier"), repo.requestedKeywords)
        assertEquals(1, viewModel.container.stateFlow.value.data.subjects.size)
        assertEquals(20, repo.lastPageSize)
    }

    @Test
    fun cursorSelectionAndImeCompositionDispatchZeroRequests() = runBlocking {
        val repo = RecordingSubjectRepository { keyword ->
            Result.success(
                listOf(
                    ComposeSubjectRelation(
                        subject = ComposeSubject(id = 42L, name = keyword),
                    ),
                ),
            )
        }
        val viewModel = SearchSubjectDialogViewModel(repo)

        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("frieren", TextRange(7))),
        )
        awaitCondition {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Success
        }
        assertEquals(listOf("frieren"), repo.requestedKeywords)

        // 光标移动、IME 组合态变化及首尾空白均不应触发额外请求
        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("frieren", TextRange(2))),
        )
        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(
                TextFieldValue("frieren", TextRange(7), composition = TextRange(0, 3)),
            ),
        )
        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("  frieren  ", TextRange(11))),
        )

        awaitCondition { viewModel.container.stateFlow.value.data.query.text == "  frieren  " }
        delay(SEARCH_SUBJECT_DEBOUNCE_MS + 100L)
        assertEquals(listOf("frieren"), repo.requestedKeywords)
    }

    @Test
    fun imeSearchTriggersImmediateRequestWithoutDebounce() = runBlocking {
        val repo = RecordingSubjectRepository { keyword ->
            Result.success(
                listOf(
                    ComposeSubjectRelation(
                        subject = ComposeSubject(id = 7L, name = keyword),
                    ),
                ),
            )
        }
        val viewModel = SearchSubjectDialogViewModel(repo)

        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("  eva  ", TextRange(7))),
        )
        viewModel.onEvent(SearchSubjectDialogEvent.OnSearch)

        // 无需等待 300ms 防抖即可立即完成请求
        awaitCondition(timeoutMs = 200L) {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Success
        }
        assertEquals(listOf("eva"), repo.requestedKeywords)

        // 超过防抖窗口后不会重复发请求
        delay(SEARCH_SUBJECT_DEBOUNCE_MS + 100L)
        assertEquals(listOf("eva"), repo.requestedKeywords)
    }

    @Test
    fun clearCancelsInFlightRequestAndResetsToIdle() = runBlocking {
        val requestStarted = CompletableDeferred<Unit>()
        val requestGate = CompletableDeferred<Result<List<ComposeSubjectRelation>>>()
        val repo = RecordingSubjectRepository { _ ->
            requestStarted.complete(Unit)
            requestGate.await()
        }
        val viewModel = SearchSubjectDialogViewModel(repo)

        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("clannad", TextRange(7))),
        )
        viewModel.onEvent(SearchSubjectDialogEvent.OnSearch)

        requestStarted.await()
        awaitCondition {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Loading
        }

        // 清空输入应取消进行中的请求并回到 Idle
        viewModel.onEvent(SearchSubjectDialogEvent.OnClear)
        awaitCondition {
            val data = viewModel.container.stateFlow.value.data
            data.status == SearchSubjectDialogStatus.Idle &&
                data.query.text.isEmpty() &&
                data.subjects.isEmpty()
        }

        // 即使上游延迟返回结果，状态也应保持 Idle
        requestGate.complete(
            Result.success(
                listOf(ComposeSubjectRelation(subject = ComposeSubject(id = 99L, name = "clannad"))),
            ),
        )
        delay(100)
        val finalState = viewModel.container.stateFlow.value.data
        assertEquals(SearchSubjectDialogStatus.Idle, finalState.status)
        assertTrue(finalState.subjects.isEmpty())
    }

    @Test
    fun emptyResultTransitionsToEmptyStatusWithKeyword() = runBlocking {
        val repo = RecordingSubjectRepository { Result.success(emptyList()) }
        val viewModel = SearchSubjectDialogViewModel(repo)

        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("no-match", TextRange(8))),
        )
        viewModel.onEvent(SearchSubjectDialogEvent.OnSearch)

        awaitCondition {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Empty("no-match")
        }
        assertTrue(viewModel.container.stateFlow.value.data.subjects.isEmpty())
    }

    @Test
    fun networkFailureClearsStaleResultsAndRetryReRunsSameQuery() = runBlocking {
        var shouldFail = false
        val repo = RecordingSubjectRepository { keyword ->
            if (shouldFail) {
                Result.failure(RuntimeException("Network error"))
            } else {
                Result.success(
                    listOf(
                        ComposeSubjectRelation(
                            subject = ComposeSubject(id = 100L, name = keyword),
                        ),
                    ),
                )
            }
        }
        val viewModel = SearchSubjectDialogViewModel(repo)

        // 先加载一次成功结果
        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("frieren", TextRange(7))),
        )
        viewModel.onEvent(SearchSubjectDialogEvent.OnSearch)
        awaitCondition {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Success
        }
        assertEquals(1, viewModel.container.stateFlow.value.data.subjects.size)

        // 下一次请求失败，必须清空旧结果并进入 Error 状态
        shouldFail = true
        viewModel.onEvent(
            SearchSubjectDialogEvent.OnQueryChange(TextFieldValue("steins", TextRange(6))),
        )
        viewModel.onEvent(SearchSubjectDialogEvent.OnSearch)
        awaitCondition {
            viewModel.container.stateFlow.value.data.status is SearchSubjectDialogStatus.Error
        }
        assertIs<SearchSubjectDialogStatus.Error>(viewModel.container.stateFlow.value.data.status)
        assertTrue(viewModel.container.stateFlow.value.data.subjects.isEmpty())

        // 点击重试应重新请求同一关键词并恢复成功结果
        shouldFail = false
        viewModel.onEvent(SearchSubjectDialogEvent.OnRetry)
        awaitCondition {
            viewModel.container.stateFlow.value.data.status == SearchSubjectDialogStatus.Success
        }
        assertEquals(listOf("frieren", "steins", "steins"), repo.requestedKeywords)
        assertEquals("steins", viewModel.container.stateFlow.value.data.subjects.single().name)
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

    private class RecordingSubjectRepository(
        private val handler: suspend (String) -> Result<List<ComposeSubjectRelation>>,
    ) : StubSubjectRepository() {
        val requestedKeywords = mutableListOf<String>()
        var lastPageSize: Int = -1

        override suspend fun fetchSubjectList(
            param: ListSubjectParam,
            offset: Int,
            pageSize: Int,
        ): Result<List<ComposeSubjectRelation>> {
            val keyword = param.search.keyword
            requestedKeywords.add(keyword)
            lastPageSize = pageSize
            return handler(keyword)
        }
    }
}
