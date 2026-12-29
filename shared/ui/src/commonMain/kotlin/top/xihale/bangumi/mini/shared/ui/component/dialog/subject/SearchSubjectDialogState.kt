package top.xihale.bangumi.mini.shared.ui.component.dialog.subject

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * 条目搜索弹窗的请求与展示状态。
 */
@Immutable
sealed interface SearchSubjectDialogStatus {
    /**
     * 初始空闲引导态（尚未输入有效关键词或已清空）。
     */
    @Immutable
    data object Idle : SearchSubjectDialogStatus

    /**
     * 搜索请求进行中。
     */
    @Immutable
    data object Loading : SearchSubjectDialogStatus

    /**
     * 搜索完成且存在结果。
     */
    @Immutable
    data object Success : SearchSubjectDialogStatus

    /**
     * 搜索完成但无匹配结果。
     *
     * @param keyword 本次搜索的关键词
     */
    @Immutable
    data class Empty(val keyword: String) : SearchSubjectDialogStatus

    /**
     * 搜索失败的错误态。
     *
     * @param error 可展示的强类型错误信息
     */
    @Immutable
    data class Error(val error: UiError) : SearchSubjectDialogStatus
}

/**
 * 条目搜索弹窗的状态。
 *
 * @param query 当前输入的搜索关键词
 * @param subjects 搜索到的条目列表
 * @param status 当前搜索请求与展示状态
 */
@Immutable
data class SearchSubjectDialogState(
    val query: TextFieldValue = TextFieldValue(),
    val subjects: SerializeList<ComposeSubject> = persistentListOf(),
    val status: SearchSubjectDialogStatus = SearchSubjectDialogStatus.Idle,
)
