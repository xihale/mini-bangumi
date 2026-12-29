package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_related_subject_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_related_subject_title
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_browse
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectRelatedBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec

/**
 * [SubjectDetailTopicScreen]
 *
 * @since 2025/5/11
 */
@Composable
fun SubjectDetailRelatedScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val emptySpec = remember {
        ZenEmptySpec(
            icon = Res.drawable.ic_nav_browse,
            titleRes = Res.string.empty_related_subject_title,
            subtitleRes = Res.string.empty_related_subject_subtitle,
            primaryAction = null,
        )
    }
    SubjectPageRoute(
        param = remember {
            ListSubjectParam(
                type = ListSubjectType.SUBJECT_RELATED,
                ui = PageUI(gridLayout = true),
                related = SubjectRelatedBody(
                    subjectId = state.id
                )
            )
        },
        emptySpec = emptySpec,
        onNavScreen = {
            onUiEvent(SubjectDetailEvent.UI.OnNavScreen(it))
        }
    )
}