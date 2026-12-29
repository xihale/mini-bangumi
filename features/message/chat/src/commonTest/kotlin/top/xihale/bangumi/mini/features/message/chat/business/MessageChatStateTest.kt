package top.xihale.bangumi.mini.features.message.chat.business

import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MessageChatStateTest {

    @Test
    fun hasUnsavedDraft_isFalseForDefaultAndBlankInputs() {
        assertFalse(MessageChatState().hasUnsavedDraft)
        assertFalse(
            MessageChatState(
                input = TextFieldValue("   \n\t  "),
                topicEnable = true,
                topic = TextFieldValue("   "),
            ).hasUnsavedDraft
        )
    }

    @Test
    fun hasUnsavedDraft_isTrueWhenInputIsNonBlank() {
        val state = MessageChatState(
            input = TextFieldValue("你好"),
            topicEnable = false,
            topic = TextFieldValue(),
        )

        assertTrue(state.hasUnsavedDraft)
    }

    @Test
    fun hasUnsavedDraft_onlyCountsTopicWhenTopicEnableIsTrue() {
        val disabledTopic = MessageChatState(
            input = TextFieldValue(),
            topicEnable = false,
            topic = TextFieldValue("讨论主题"),
        )
        assertFalse(disabledTopic.hasUnsavedDraft)

        val enabledTopic = disabledTopic.copy(topicEnable = true)
        assertTrue(enabledTopic.hasUnsavedDraft)
    }

    @Test
    fun hasUnsavedDraft_clearsAfterDraftsReset() {
        val dirty = MessageChatState(
            input = TextFieldValue("发送内容"),
            topicEnable = true,
            topic = TextFieldValue("标题"),
        )
        assertTrue(dirty.hasUnsavedDraft)

        val cleared = dirty.copy(
            input = TextFieldValue(),
            topic = TextFieldValue(),
        )
        assertFalse(cleared.hasUnsavedDraft)
    }
}
