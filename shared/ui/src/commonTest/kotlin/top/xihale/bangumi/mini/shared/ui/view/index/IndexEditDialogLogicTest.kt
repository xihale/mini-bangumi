package top.xihale.bangumi.mini.shared.ui.view.index

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IndexEditDialogLogicTest {

    @Test
    fun hasUnsavedIndexChanges_isFalseWhenMatchingInitialValues() {
        assertFalse(
            hasUnsavedIndexChanges(
                initialTitle = "",
                initialDesc = "",
                initialPrivate = false,
                title = "",
                desc = "",
                isPrivate = false,
            )
        )
        assertFalse(
            hasUnsavedIndexChanges(
                initialTitle = "年度精选",
                initialDesc = "个人推荐目录",
                initialPrivate = true,
                title = "年度精选",
                desc = "个人推荐目录",
                isPrivate = true,
            )
        )
    }

    @Test
    fun hasUnsavedIndexChanges_detectsTitleDescAndPrivacyEdits() {
        assertTrue(
            hasUnsavedIndexChanges(
                initialTitle = "年度精选",
                initialDesc = "个人推荐目录",
                initialPrivate = false,
                title = "年度精选 2026",
                desc = "个人推荐目录",
                isPrivate = false,
            )
        )
        assertTrue(
            hasUnsavedIndexChanges(
                initialTitle = "年度精选",
                initialDesc = "个人推荐目录",
                initialPrivate = false,
                title = "年度精选",
                desc = "补充简介",
                isPrivate = false,
            )
        )
        assertTrue(
            hasUnsavedIndexChanges(
                initialTitle = "年度精选",
                initialDesc = "个人推荐目录",
                initialPrivate = false,
                title = "年度精选",
                desc = "个人推荐目录",
                isPrivate = true,
            )
        )
    }

    @Test
    fun canDismissIndexEditDialog_blocksDismissalWhileSubmitting() {
        assertTrue(canDismissIndexEditDialog(submitting = false))
        assertFalse(canDismissIndexEditDialog(submitting = true))
    }
}
