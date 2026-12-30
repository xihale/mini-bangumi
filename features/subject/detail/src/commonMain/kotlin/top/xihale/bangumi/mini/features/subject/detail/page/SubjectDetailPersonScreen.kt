package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_subject_person_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_subject_person_title
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSubjectBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec

/**
 * 条目详情制作人员标签页。
 *
 * @param subjectId 条目 ID。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
fun SubjectDetailPersonScreen(
    subjectId: Long,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val emptySpec = remember {
        ZenEmptySpec(
            icon = Res.drawable.ic_person,
            titleRes = Res.string.empty_subject_person_title,
            subtitleRes = Res.string.empty_subject_person_subtitle,
            primaryAction = null,
        )
    }
    MonoPageRoute(
        param = remember(subjectId) {
            ListMonoParam(
                ui = PageUI(gridLayout = true),
                type = ListMonoType.SUBJECT_PERSON,
                subject = MonoSubjectBody(
                    subjectId = subjectId,
                    monoType = MonoType.PERSON,
                    personPosition = PersonType.UNKNOWN
                )
            )
        },
        emptySpec = emptySpec,
        onNavScreen = remember(onUiEvent) {
            { screen -> onUiEvent(SubjectDetailEvent.UI.OnNavScreen(screen)) }
        },
    )
}