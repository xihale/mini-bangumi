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
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoSubjectBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectCharacterRoleFilters

/**
 * 条目详情角色标签页。
 *
 * @param subjectId 条目 ID。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
fun SubjectDetailCharacterScreen(
    subjectId: Long,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val emptySpec = remember {
        ZenEmptySpec(
            icon = Res.drawable.ic_person,
            titleRes = Res.string.empty_subject_character_title,
            subtitleRes = Res.string.empty_subject_character_subtitle,
            primaryAction = null,
        )
    }
    val onNavScreen = remember(onUiEvent) {
        { screen: top.xihale.bangumi.mini.shared.ui.component.navigation.Screen ->
            onUiEvent(SubjectDetailEvent.UI.OnNavScreen(screen))
        }
    }
    BgmChipHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = subjectCharacterRoleFilters,
        initialPage = 1
    ) {
        MonoPageRoute(
            param = remember(subjectId, it) {
                ListMonoParam(
                    ui = PageUI(gridLayout = true),
                    type = ListMonoType.SUBJECT_CHARACTER,
                    subject = MonoSubjectBody(
                        subjectId = subjectId,
                        monoType = MonoType.CHARACTER,
                        monoVoiceType = subjectCharacterRoleFilters[it].type
                    )
                )
            },
            emptySpec = emptySpec,
            onNavScreen = onNavScreen,
        )
    }
}
