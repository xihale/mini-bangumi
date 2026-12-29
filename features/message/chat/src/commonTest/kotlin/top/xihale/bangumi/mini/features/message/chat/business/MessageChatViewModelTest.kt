package top.xihale.bangumi.mini.features.message.chat.business

import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmThread
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * [MessageChatViewModel] 私信发送防重入与发送/刷新解耦单元测试。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MessageChatViewModelTest {

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun onSendMessageIgnoresConcurrentCallsAndClearsDraftEvenWhenRefreshFails() = runBlocking {
        val sendGate = CompletableDeferred<Result<Unit>>()
        val sendStarted = CompletableDeferred<Unit>()
        var sendCalls = 0
        var fetchCalls = 0
        val initialDetail = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 7L),
            inputs = persistentMapOf("formhash" to "abc"),
        )

        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(conversationId: Long, threadId: Long): Result<ComposePmMessageDetail> {
                fetchCalls += 1
                return if (fetchCalls == 1) {
                    Result.success(initialDetail)
                } else {
                    Result.failure(ApiException(message = "刷新会话失败"))
                }
            }

            override suspend fun submitSendMessage(
                text: String,
                topic: String?,
                inputs: Map<String, String>,
            ): Result<Unit> {
                sendCalls += 1
                sendStarted.complete(Unit)
                return sendGate.await()
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 12L, nickname = "Bob"),
            userRepository = repo,
        )
        val toasts = mutableListOf<String>()
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        val collector = launch {
            viewModel.container.sideEffectFlow.collect { effect ->
                if (effect is UiSideEffect.Toast) {
                    toasts += effect.message
                }
            }
        }
        try {
            awaitUntil { viewModel.container.stateFlow.value.data.thread.id == 7L }

            viewModel.onEvent(MessageChatEvent.Action.OnEnableTopicInput(true))
            viewModel.onEvent(MessageChatEvent.Action.OnTopicInputChange(TextFieldValue("问候")))
            viewModel.onEvent(MessageChatEvent.Action.OnTextChange(TextFieldValue("你好")))
            awaitUntil {
                val data = viewModel.container.stateFlow.value.data
                data.input.text == "你好" && data.topic.text == "问候"
            }

            // 连续触发多次发送，只应发出一次 submitSendMessage
            viewModel.onEvent(MessageChatEvent.Action.OnSendReply("你好"))
            sendStarted.await()
            assertEquals(LoadingState.Loading, viewModel.container.stateFlow.value.data.sending)

            viewModel.onEvent(MessageChatEvent.Action.OnSendReply("你好"))
            viewModel.onEvent(MessageChatEvent.Action.OnSendReply("你好"))
            delay(40)
            assertEquals(1, sendCalls)

            // 发送成功，但随后的 fetchUserPmMessage 失败
            sendGate.complete(Result.success(Unit))
            awaitUntil { viewModel.container.stateFlow.value.data.sending == LoadingState.NotLoading }
            awaitUntil { toasts.isNotEmpty() }

            val finalData = viewModel.container.stateFlow.value.data
            assertEquals(1, sendCalls)
            assertEquals("", finalData.input.text)
            assertEquals("", finalData.topic.text)
            assertEquals(LoadingState.NotLoading, finalData.sending)
            assertTrue(toasts.contains("刷新会话失败"))
        } finally {
            stateCollector.cancel()
            collector.cancel()
        }
    }

    @Test
    fun onSendMessagePreservesDraftWhenSubmitFails() = runBlocking {
        val initialDetail = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 9L),
            inputs = persistentMapOf("formhash" to "xyz"),
        )
        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(conversationId: Long, threadId: Long): Result<ComposePmMessageDetail> {
                return Result.success(initialDetail)
            }

            override suspend fun submitSendMessage(
                text: String,
                topic: String?,
                inputs: Map<String, String>,
            ): Result<Unit> {
                return Result.failure(ApiException(message = "发送失败"))
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 13L, nickname = "Carol"),
            userRepository = repo,
        )
        val toasts = mutableListOf<String>()
        val stateCollector = launch { viewModel.container.stateFlow.collect {} }
        val collector = launch {
            viewModel.container.sideEffectFlow.collect { effect ->
                if (effect is UiSideEffect.Toast) {
                    toasts += effect.message
                }
            }
        }
        try {
            awaitUntil { viewModel.container.stateFlow.value.data.thread.id == 9L }

            viewModel.onEvent(MessageChatEvent.Action.OnEnableTopicInput(true))
            viewModel.onEvent(MessageChatEvent.Action.OnTopicInputChange(TextFieldValue("主题")))
            viewModel.onEvent(MessageChatEvent.Action.OnTextChange(TextFieldValue("正文草稿")))
            awaitUntil { viewModel.container.stateFlow.value.data.input.text == "正文草稿" }

            viewModel.onEvent(MessageChatEvent.Action.OnSendReply("正文草稿"))
            awaitUntil { toasts.isNotEmpty() && viewModel.container.stateFlow.value.data.sending == LoadingState.NotLoading }

            val finalData = viewModel.container.stateFlow.value.data
            assertEquals("正文草稿", finalData.input.text)
            assertEquals("主题", finalData.topic.text)
            assertEquals(listOf("发送失败"), toasts)
        } finally {
            stateCollector.cancel()
            collector.cancel()
        }
    }

    private suspend fun awaitUntil(timeoutMs: Long = 2_000L, predicate: () -> Boolean) {
        withTimeout(timeoutMs) {
            while (!predicate()) {
                delay(10)
            }
        }
    }
}
