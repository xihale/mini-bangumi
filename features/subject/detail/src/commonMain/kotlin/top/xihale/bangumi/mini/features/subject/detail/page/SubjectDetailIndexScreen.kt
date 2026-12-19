package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.index.page.page.IndexPageRoute
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.data.model.request.list.index.IndexRelatedBody
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam

@Composable
fun SubjectDetailIndexScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    IndexPageRoute(
        param = remember(state.id) {
            ListIndexParam(
                type = ListIndexType.SUBJECT_RELATED,
                related = IndexRelatedBody(subjectId = state.id)
            )
        },
        onNavScreen = { screen -> onUiEvent(SubjectDetailEvent.UI.OnNavScreen(screen)) },
    )
}
