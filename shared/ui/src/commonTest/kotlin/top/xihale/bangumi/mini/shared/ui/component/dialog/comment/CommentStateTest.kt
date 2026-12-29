package top.xihale.bangumi.mini.shared.ui.component.dialog.comment

import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommentStateTest {

    @Test
    fun hasUnsavedDraft_reflectsNonBlankCommentText() {
        assertFalse(CommentState().hasUnsavedDraft)
        assertFalse(CommentState(comment = TextFieldValue("   \n\t ")).hasUnsavedDraft)
        assertTrue(CommentState(comment = TextFieldValue("写一条评论")).hasUnsavedDraft)
    }
}
