package top.xihale.bangumi.mini.features.user.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.features.timeline.page.TimelinePageRoute
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.TimelineTarget
import top.xihale.bangumi.mini.shared.core.types.list.ListTimelineType
import top.xihale.bangumi.mini.shared.data.model.request.list.timeline.ListTimelineParam
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.timelineCatTabs


/**
 * 用户主页中的时间线 Tab 页面，使用统一的 [BgmChipHorizontalPager] 胶囊标签切换动态分类。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
fun UserTimelineScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
) {
    BgmChipHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        tabs = timelineCatTabs
    ) {
        TimelinePageRoute(
            param = remember(it, state.username) {
                ListTimelineParam(
                    type = ListTimelineType.BROWSER,
                    timelineCat = timelineCatTabs[it].type,
                    timelineMode = TimelineTarget.USER,
                    username = state.username
                )
            },
            onNavScreen = { screen ->
                onUiEvent(UserEvent.UI.OnNavScreen(screen))
            }
        )
    }
}

