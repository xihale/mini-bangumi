package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.index.page.page.IndexPageRoute
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.data.model.request.list.index.IndexRelatedBody
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam

/**
 * 条目详情关联目录标签页。
 *
 * @param subjectId 条目 ID。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
fun SubjectDetailIndexScreen(
    subjectId: Long,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    IndexPageRoute(
        param = remember(subjectId) {
            ListIndexParam(
                type = ListIndexType.SUBJECT_RELATED,
                related = IndexRelatedBody(subjectId = subjectId)
            )
        },
        onNavScreen = remember(onUiEvent) {
            { screen -> onUiEvent(SubjectDetailEvent.UI.OnNavScreen(screen)) }
        },
    )
}
