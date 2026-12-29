package top.xihale.bangumi.mini.shared.ui.component.dialog.subject

import androidx.compose.ui.text.input.TextFieldValue

/**
 * 条目搜索弹窗事件。
 */
sealed class SearchSubjectDialogEvent {
    /**
     * 更新搜索关键词。
     *
     * @param query 新的关键词
     */
    data class OnQueryChange(val query: TextFieldValue) : SearchSubjectDialogEvent()

    /**
     * 立即执行当前关键词搜索（例如点击键盘搜索键）。
     */
    data object OnSearch : SearchSubjectDialogEvent()

    /**
     * 清空当前搜索输入并重置状态。
     */
    data object OnClear : SearchSubjectDialogEvent()

    /**
     * 重试当前关键词搜索。
     */
    data object OnRetry : SearchSubjectDialogEvent()
}
