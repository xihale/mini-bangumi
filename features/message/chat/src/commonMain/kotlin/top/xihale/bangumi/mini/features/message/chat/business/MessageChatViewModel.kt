package top.xihale.bangumi.mini.features.message.chat.business

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.SingleFlightMutationGuard
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.reduceStatus
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.limit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmThread
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.libnative.AppForegroundState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.syntax.Syntax
import kotlin.time.Duration.Companion.milliseconds

/**
 * [MessageChatViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class MessageChatViewModel(
    private val args: Screen.MessageChat,
    private val userRepository: UserRepository,
) : BaseViewModel<MessageChatState, MessageChatSideEffect, MessageChatEvent.Action>() {

    private val sendMessageGuard = SingleFlightMutationGuard()
    private val isPollingActive = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            combine(AppForegroundState.isForeground, isPollingActive) { isForeground, isScreenActive ->
                isForeground && isScreenActive
            }
                .distinctUntilChanged()
                .collectLatest { shouldPoll ->
                    if (!shouldPoll) return@collectLatest
                    var intervalMillis = POLL_INTERVAL_MILLIS
                    while (isActive) {
                        delay(intervalMillis.milliseconds)
                        val succeeded = pollMessagesOnce()
                        intervalMillis = if (succeeded) {
                            POLL_INTERVAL_MILLIS
                        } else {
                            (intervalMillis * 2).coerceAtMost(MAX_POLL_INTERVAL_MILLIS)
                        }
                    }
                }
        }
    }

    /**
     * 更新私信聊天页面是否处于前台活跃状态，用于控制静默轮询的启停。
     *
     * @param active 页面是否处于可见且恢复状态。
     */
    fun setPollingActive(active: Boolean) {
        isPollingActive.value = active
    }

    override fun initBaseState(): UiState<MessageChatState> = initBaseLoadingState()

    override fun createInitialState() = MessageChatState(nickname = args.nickname)

    override fun onEvent(event: MessageChatEvent.Action) {
        when (event) {
            is MessageChatEvent.Action.OnRefresh -> refresh(event.loading)
            is MessageChatEvent.Action.OnSendReply -> onSendMessage(event.text)
            is MessageChatEvent.Action.OnTextChange -> onTextChange(event.text)
            is MessageChatEvent.Action.OnEnableTopicInput -> onEnableTopicInput(event.enable)
            is MessageChatEvent.Action.OnThreadChange -> onThreadChange(event.thread)
            is MessageChatEvent.Action.OnTopicInputChange -> onTopicInputChange(event.text)
        }
    }


    override suspend fun Syntax<UiState<MessageChatState>, UiSideEffect<MessageChatSideEffect>>.refreshSync() {
        userRepository.fetchUserPmMessage(args.conversationId, state.data.thread.id)
            .onFailure { reduceError { it } }
            .onSuccess { reduceData { state.copy(message = it, thread = it.currentThread) } }
    }

    /**
     * 执行单次串行静默轮询请求，避免慢网环境下请求重叠或触发无意义的状态刷新。
     *
     * @return 本次轮询是否请求成功。
     */
    private suspend fun pollMessagesOnce(): Boolean {
        val requestedThreadId = container.stateFlow.value.data.thread.id
        val result = userRepository.fetchUserPmMessage(args.conversationId, requestedThreadId)
        result.onSuccess { latest ->
            val currentState = container.stateFlow.value
            val isStaleThread = requestedThreadId != 0L && currentState.data.thread.id != requestedThreadId
            val hasChanged = currentState.data.message != latest ||
                currentState.data.thread != latest.currentThread
            val needsErrorRecovery = currentState.status is PageStatus.Error
            if (!isStaleThread && (hasChanged || needsErrorRecovery)) {
                applyPolledMessage(requestedThreadId, latest).join()
            }
        }
        return result.isSuccess
    }

    /**
     * 将轮询结果合并到当前界面状态，仅在会话内容变化时更新数据且不递增 revision。
     *
     * @param requestedThreadId 发起轮询时所处的线程 ID，用于过滤切线程后的过期响应。
     * @param latest 服务端返回的最新私信详情。
     */
    private fun applyPolledMessage(
        requestedThreadId: Long,
        latest: ComposePmMessageDetail,
    ) = intent {
        if (requestedThreadId != 0L && state.data.thread.id != requestedThreadId) return@intent
        val hasChanged = state.data.message != latest || state.data.thread != latest.currentThread
        if (hasChanged) {
            reduceData { state.copy(message = latest, thread = latest.currentThread) }
        }
        if (state.status is PageStatus.Error) {
            reduceStatus { PageStatus.Idle }
        }
    }

    private fun onTopicInputChange(text: TextFieldValue) = intent {
        reduceData { state.copy(topic = text.limit(20)) }
    }

    private fun onEnableTopicInput(enable: Boolean) = intent {
        reduceData { state.copy(topicEnable = enable) }
    }

    private fun onTextChange(text: TextFieldValue) = intent {
        reduceData { state.copy(input = text.limit(1000)) }
    }

    private fun onThreadChange(thread: ComposePmThread) = intent {
        withActionLoading { userRepository.fetchUserPmMessage(args.conversationId, thread.id) }
            .onFailure { reduceError { it } }
            .onSuccess { reduceData { state.copy(message = it, thread = thread) } }
    }

    private fun onSendMessage(text: String) = intent {
        sendMessageGuard.runIfIdle {
            if (state.data.sending == LoadingState.Loading) return@runIfIdle

            val message = state.data.message
            val topic = if (state.data.topicEnable) state.data.topic.text else ""

            reduceData { state.copy(sending = LoadingState.Loading) }

            try {
                userRepository.submitSendMessage(text = text, topic = topic, inputs = message.inputs)
                    .onFailure { error ->
                        postToast { error.toUiError().resolve() }
                    }
                    .onSuccess {
                        reduceData {
                            state.copy(
                                input = TextFieldValue(),
                                topic = TextFieldValue(),
                            )
                        }
                        userRepository.fetchUserPmMessage(args.conversationId, state.data.thread.id)
                            .onFailure { refreshError ->
                                postToast { refreshError.toUiError().resolve() }
                            }
                            .onSuccess { latestMessage ->
                                reduceData {
                                    state.copy(message = latestMessage)
                                }
                            }
                    }
            } finally {
                reduceData { state.copy(sending = LoadingState.NotLoading) }
            }
        }
    }

    private companion object {
        const val POLL_INTERVAL_MILLIS = 5_000L
        const val MAX_POLL_INTERVAL_MILLIS = 60_000L
    }
}
