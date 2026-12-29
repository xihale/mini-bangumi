package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_subject_character_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_subject_character_title
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.features.mono.page.MonoPageRoute
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSubjectBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectCharacterRoleFilters

@Composable
fun SubjectDetailCharacterScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val emptySpec = remember {
        ZenEmptySpec(
            icon = Res.drawable.ic_person,
            titleRes = Res.string.empty_subject_character_title,
            subtitleRes = Res.string.empty_subject_character_subtitle,
            primaryAction = null,
        )
    }
    BgmChipHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = subjectCharacterRoleFilters,
        initialPage = 1
    ) {
        MonoPageRoute(
            param = remember {
                ListMonoParam(
                    ui = PageUI(gridLayout = true),
                    type = ListMonoType.SUBJECT_CHARACTER,
                    subject = MonoSubjectBody(
                        subjectId = state.id,
                        monoType = MonoType.CHARACTER,
                        monoVoiceType = subjectCharacterRoleFilters[it].type
                    )
                )
            },
            emptySpec = emptySpec,
            onNavScreen = { screen -> onUiEvent(SubjectDetailEvent.UI.OnNavScreen(screen)) },
        )
    }
}
