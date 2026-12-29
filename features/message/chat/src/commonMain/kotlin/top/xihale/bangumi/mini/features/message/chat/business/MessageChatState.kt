package top.xihale.bangumi.mini.features.message.chat.business

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmThread

/**
 * [MessageChatState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class MessageChatState(
    val nickname: String = "",
    val thread: ComposePmThread = ComposePmThread.Empty,
    val topic: TextFieldValue = TextFieldValue(),
    val topicEnable: Boolean = false,

    val input: TextFieldValue = TextFieldValue(),
    val sending: LoadingState = LoadingState.NotLoading,
    val message: ComposePmMessageDetail = ComposePmMessageDetail.Empty,
) {
    /**
     * 当前是否存在尚未发送的私信草稿（正文非空，或开启主题输入且主题非空）。
     */
    val hasUnsavedDraft: Boolean
        get() = input.text.isNotBlank() || (topicEnable && topic.text.isNotBlank())
}
