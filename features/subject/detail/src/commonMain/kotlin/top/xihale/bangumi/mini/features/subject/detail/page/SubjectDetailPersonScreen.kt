package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSubjectBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI

@Composable
fun SubjectDetailPersonScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    MonoPageRoute(
        param = remember {
            ListMonoParam(
                ui = PageUI(gridLayout = true),
                type = ListMonoType.SUBJECT_PERSON,
                subject = MonoSubjectBody(
                    subjectId = state.id,
                    monoType = MonoType.PERSON,
                    personPosition = PersonType.UNKNOWN
                )
            )
        },
        onNavScreen = { screen -> onUiEvent(SubjectDetailEvent.UI.OnNavScreen(screen)) },
    )
}