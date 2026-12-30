package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_recommendation_subject_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_recommendation_subject_title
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
 * 条目详情相似推荐分页标签页，复用 [SubjectPageRoute] 以网格形式分页展示推荐条目。
 *
 * @param state 条目详情页面状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 条目详情业务动作回调。
 */
@Composable
fun SubjectDetailRecommendationScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val emptySpec = remember {
        ZenEmptySpec(
            icon = Res.drawable.ic_nav_browse,
            titleRes = Res.string.empty_recommendation_subject_title,
            subtitleRes = Res.string.empty_recommendation_subject_subtitle,
            primaryAction = null,
        )
    }
    SubjectPageRoute(
        param = remember(state.id) {
            ListSubjectParam(
                type = ListSubjectType.SUBJECT_RECOMMENDATION,
                ui = PageUI(gridLayout = true),
                related = SubjectRelatedBody(
                    subjectId = state.id,
                ),
            )
        },
        emptySpec = emptySpec,
        onNavScreen = {
            onUiEvent(SubjectDetailEvent.UI.OnNavScreen(it))
        },
    )
}
