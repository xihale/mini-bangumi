package top.xihale.bangumi.mini.shared.ui.component.dialog.comment

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.composer_action_emoji
import top.xihale.bangumi.mini.core_resource.resources.composer_action_keyboard
import top.xihale.bangumi.mini.core_resource.resources.global_preview
import kotlin.test.Test
import kotlin.test.assertEquals

class InputActionBarTest {

    @Test
    fun emojiToggleLabelSwitchesBetweenEmojiAndKeyboard() {
        assertEquals(
            Res.string.composer_action_emoji,
            resolveEmojiPanelActionLabel(showEmojiPanel = false),
        )
        assertEquals(
            Res.string.composer_action_keyboard,
            resolveEmojiPanelActionLabel(showEmojiPanel = true),
        )
    }

    @Test
    fun previewToggleLabelSwitchesBetweenPreviewAndKeyboard() {
        assertEquals(
            Res.string.global_preview,
            resolvePreviewPanelActionLabel(showPreviewPanel = false),
        )
        assertEquals(
            Res.string.composer_action_keyboard,
            resolvePreviewPanelActionLabel(showPreviewPanel = true),
        )
    }
}
