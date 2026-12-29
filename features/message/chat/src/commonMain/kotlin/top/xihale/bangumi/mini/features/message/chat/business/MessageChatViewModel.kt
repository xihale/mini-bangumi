package top.xihale.bangumi.mini.features.message.chat.business

import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.SingleFlightMutationGuard
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.core.utils.limit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmThread
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import kotlinx.coroutines.delay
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

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(5000.milliseconds)
                refresh(contentLoading = false)
            }
        }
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
}
