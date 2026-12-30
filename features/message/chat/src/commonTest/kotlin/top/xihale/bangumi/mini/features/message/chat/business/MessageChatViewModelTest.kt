package top.xihale.bangumi.mini.features.message.chat.business

import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmThread
import top.xihale.bangumi.mini.shared.libnative.AppForegroundState
import top.xihale.bangumi.mini.shared.test.fixtures.StubUserRepository
import top.xihale.bangumi.mini.shared.test.fixtures.awaitCondition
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
        AppForegroundState.setForeground(true)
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
            awaitCondition { viewModel.container.stateFlow.value.data.thread.id == 7L }

            viewModel.onEvent(MessageChatEvent.Action.OnEnableTopicInput(true))
            viewModel.onEvent(MessageChatEvent.Action.OnTopicInputChange(TextFieldValue("问候")))
            viewModel.onEvent(MessageChatEvent.Action.OnTextChange(TextFieldValue("你好")))
            awaitCondition {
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
            awaitCondition { viewModel.container.stateFlow.value.data.sending == LoadingState.NotLoading }
            awaitCondition { toasts.isNotEmpty() }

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
            awaitCondition { viewModel.container.stateFlow.value.data.thread.id == 9L }

            viewModel.onEvent(MessageChatEvent.Action.OnEnableTopicInput(true))
            viewModel.onEvent(MessageChatEvent.Action.OnTopicInputChange(TextFieldValue("主题")))
            viewModel.onEvent(MessageChatEvent.Action.OnTextChange(TextFieldValue("正文草稿")))
            awaitCondition { viewModel.container.stateFlow.value.data.input.text == "正文草稿" }

            viewModel.onEvent(MessageChatEvent.Action.OnSendReply("正文草稿"))
            awaitCondition { toasts.isNotEmpty() && viewModel.container.stateFlow.value.data.sending == LoadingState.NotLoading }

            val finalData = viewModel.container.stateFlow.value.data
            assertEquals("正文草稿", finalData.input.text)
            assertEquals("主题", finalData.topic.text)
            assertEquals(listOf("发送失败"), toasts)
        } finally {
            stateCollector.cancel()
            collector.cancel()
        }
    }

    private fun awaitOrbitCondition(predicate: () -> Boolean) {
        runBlocking {
            awaitCondition(predicate = predicate)
        }
    }

    @Test
    fun pollingPausesInBackgroundAndResumesAtFiveSecondCadenceInForeground() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var fetchCalls = 0
        val initialDetail = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 11L),
            messages = persistentListOf(ComposePmMessage(msgId = 1L, content = "hello")),
        )
        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> {
                fetchCalls += 1
                return Result.success(initialDetail)
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 21L, nickname = "Alice"),
            userRepository = repo,
        )
        val stateCollector = backgroundScope.launch { viewModel.container.stateFlow.collect {} }
        try {
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertEquals(1, fetchCalls)

            // 处于后台且页面活跃时，60 秒内应产生 0 次轮询请求（此前为每分钟 12 次）
            AppForegroundState.setForeground(false)
            viewModel.setPollingActive(true)
            advanceTimeBy(60_000L)
            runCurrent()
            assertEquals(1, fetchCalls)

            // 回到前台后恢复 5 秒周期轮询，60 秒内恰好触发 12 次轮询
            AppForegroundState.setForeground(true)
            advanceTimeBy(60_000L)
            runCurrent()
            assertEquals(13, fetchCalls)
        } finally {
            viewModel.setPollingActive(false)
            stateCollector.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun pollingPausesWhenScreenLeavesResumeAndCancelsInFlightRequest() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var fetchCalls = 0
        var inFlightCancelled = false
        val slowPollStarted = CompletableDeferred<Unit>()
        val initialDetail = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 12L),
        )
        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> {
                fetchCalls += 1
                if (fetchCalls == 1) return Result.success(initialDetail)
                slowPollStarted.complete(Unit)
                try {
                    delay(10_000L)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    inFlightCancelled = true
                    throw e
                }
                return Result.success(initialDetail)
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 22L, nickname = "Bob"),
            userRepository = repo,
        )
        val stateCollector = backgroundScope.launch { viewModel.container.stateFlow.collect {} }
        try {
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertEquals(1, fetchCalls)

            // 默认未激活轮询，60 秒内不触发任何轮询
            advanceTimeBy(60_000L)
            runCurrent()
            assertEquals(1, fetchCalls)

            // 页面恢复后在第 5 秒发起轮询；页面压入后台栈时应取消在途请求并停止后续轮询
            viewModel.setPollingActive(true)
            advanceTimeBy(5_000L)
            runCurrent()
            assertTrue(slowPollStarted.isCompleted)
            assertEquals(2, fetchCalls)

            viewModel.setPollingActive(false)
            runCurrent()
            assertTrue(inFlightCancelled)

            advanceTimeBy(60_000L)
            runCurrent()
            assertEquals(2, fetchCalls)
        } finally {
            viewModel.setPollingActive(false)
            stateCollector.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun slowPollRequestsAreSerializedWithoutOverlap() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var fetchCalls = 0
        var activeRequests = 0
        var maxConcurrentRequests = 0
        val pollStartTimes = mutableListOf<Long>()
        val initialDetail = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 13L),
        )
        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> {
                fetchCalls += 1
                if (fetchCalls == 1) return Result.success(initialDetail)
                activeRequests += 1
                if (activeRequests > maxConcurrentRequests) {
                    maxConcurrentRequests = activeRequests
                }
                pollStartTimes += testScheduler.currentTime
                try {
                    delay(8_000L)
                    return Result.success(initialDetail)
                } finally {
                    activeRequests -= 1
                }
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 23L, nickname = "Carol"),
            userRepository = repo,
        )
        val stateCollector = backgroundScope.launch { viewModel.container.stateFlow.collect {} }
        try {
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertEquals(1, fetchCalls)

            viewModel.setPollingActive(true)
            // 5s 发起第 1 次轮询 -> 13s 完成 -> 18s 发起第 2 次轮询 -> 26s 完成 -> 31s 发起第 3 次轮询
            advanceTimeBy(31_000L)
            runCurrent()

            assertEquals(1, maxConcurrentRequests)
            assertEquals(listOf(5_000L, 18_000L, 31_000L), pollStartTimes)
        } finally {
            viewModel.setPollingActive(false)
            stateCollector.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun pollingAppliesBoundedExponentialBackoffOnErrorsAndResetsOnSuccessOrForegroundReturn() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var fetchCalls = 0
        var shouldFailPoll = true
        val pollTimes = mutableListOf<Long>()
        val initialDetail = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 14L),
            messages = persistentListOf(ComposePmMessage(msgId = 1L, content = "initial")),
        )
        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> {
                fetchCalls += 1
                if (fetchCalls == 1) return Result.success(initialDetail)
                pollTimes += testScheduler.currentTime
                return if (shouldFailPoll) {
                    Result.failure(ApiException(message = "网络超时"))
                } else {
                    Result.success(initialDetail)
                }
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 24L, nickname = "Dave"),
            userRepository = repo,
        )
        val stateCollector = backgroundScope.launch { viewModel.container.stateFlow.collect {} }
        try {
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            assertEquals(PageStatus.Idle, viewModel.container.stateFlow.value.status)

            viewModel.setPollingActive(true)
            // 连续失败退避间隔：5s, 10s, 20s, 40s, 60s, 60s -> 累计时间点：5s, 15s, 35s, 75s, 135s, 195s
            advanceTimeBy(195_000L)
            runCurrent()

            assertEquals(listOf(5_000L, 15_000L, 35_000L, 75_000L, 135_000L, 195_000L), pollTimes)
            // 静默轮询失败时保持已有 Idle 内容可见，不切入 Error 状态
            assertEquals(PageStatus.Idle, viewModel.container.stateFlow.value.status)
            assertEquals(initialDetail, viewModel.container.stateFlow.value.data.message)

            // 切后台再回到前台，退避间隔重置为 5s
            AppForegroundState.setForeground(false)
            runCurrent()
            AppForegroundState.setForeground(true)
            advanceTimeBy(5_000L)
            runCurrent()
            assertEquals(200_000L, pollTimes.last())

            // 下一次退避为 10s，令其成功，随后间隔应重置为 5s
            shouldFailPoll = false
            advanceTimeBy(10_000L)
            runCurrent()
            assertEquals(210_000L, pollTimes.last())

            advanceTimeBy(5_000L)
            runCurrent()
            assertEquals(215_000L, pollTimes.last())
        } finally {
            viewModel.setPollingActive(false)
            stateCollector.cancel()
            viewModel.container.cancel()
        }
    }

    @Test
    fun pollingSkipsUnchangedStateUpdatesDoesNotBumpRevisionAndRecoversFromError() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        var fetchCalls = 0
        val detailV1 = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 15L),
            messages = persistentListOf(ComposePmMessage(msgId = 1L, content = "v1")),
        )
        val detailV2 = ComposePmMessageDetail(
            currentThread = ComposePmThread(id = 15L),
            messages = persistentListOf(
                ComposePmMessage(msgId = 1L, content = "v1"),
                ComposePmMessage(msgId = 2L, content = "v2"),
            ),
        )
        val repo = object : StubUserRepository() {
            override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> {
                fetchCalls += 1
                return when (fetchCalls) {
                    1 -> Result.failure(ApiException(message = "初始加载失败"))
                    2, 3, 4 -> Result.success(detailV1)
                    else -> Result.success(detailV2)
                }
            }
        }

        val viewModel = MessageChatViewModel(
            args = Screen.MessageChat(conversationId = 25L, nickname = "Eve"),
            userRepository = repo,
        )
        val observedStates = mutableListOf<UiState<MessageChatState>>()
        val stateCollector = backgroundScope.launch {
            viewModel.container.stateFlow.collect { observedStates += it }
        }
        try {
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.status is PageStatus.Error }

            viewModel.setPollingActive(true)
            // 第 1 次轮询成功：从 PageStatus.Error 恢复到 PageStatus.Idle 并填充 detailV1
            advanceTimeBy(5_000L)
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.status == PageStatus.Idle }
            runCurrent()
            val afterRecovery = viewModel.container.stateFlow.value
            assertEquals(PageStatus.Idle, afterRecovery.status)
            assertEquals(detailV1, afterRecovery.data.message)
            val revisionAfterRecovery = afterRecovery.revision
            val emissionsAfterRecovery = observedStates.size

            // 第 2、3 次轮询返回相同数据：不递增 revision，也不触发新的状态发射
            advanceTimeBy(10_000L)
            runCurrent()
            assertEquals(4, fetchCalls)
            assertEquals(revisionAfterRecovery, viewModel.container.stateFlow.value.revision)
            assertEquals(emissionsAfterRecovery, observedStates.size)

            // 第 4 次轮询返回新消息：更新 message 与 thread，但仍不递增 revision
            advanceTimeBy(5_000L)
            runCurrent()
            awaitOrbitCondition { viewModel.container.stateFlow.value.data.message == detailV2 }
            runCurrent()
            assertEquals(5, fetchCalls)
            val afterUpdate = viewModel.container.stateFlow.value
            assertEquals(detailV2, afterUpdate.data.message)
            assertEquals(revisionAfterRecovery, afterUpdate.revision)
            assertEquals(PageStatus.Idle, afterUpdate.status)
        } finally {
            viewModel.setPollingActive(false)
            stateCollector.cancel()
            viewModel.container.cancel()
        }
    }
}
