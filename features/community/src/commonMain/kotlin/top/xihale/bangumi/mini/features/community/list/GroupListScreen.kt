package top.xihale.bangumi.mini.features.community.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_group_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_group_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_group
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.group.GroupPageItem

private const val CONTENT_TYPE_GROUP_LIST_ITEM = "CONTENT_TYPE_GROUP_LIST_ITEM"

/**
 * 解析小组卡片点击目标路由，仅在小组唯一标识名非空时返回 [Screen.GroupDetail]。
 *
 * @param item 小组数据模型。
 */
internal fun groupListDestination(item: ComposeGroup): Screen.GroupDetail? {
    return item.name.takeIf { it.isNotBlank() }?.let { Screen.GroupDetail(it) }
}

/**
 * 可复用小组分页列表路由，供小组目录页、用户主页与个人中心共享。
 *
 * @param param 小组列表请求参数。
 * @param onNavScreen 路由跳转回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun GroupListRoute(
    param: ListGroupParam,
    onNavScreen: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) = HideInPreview {
    val viewModel = koinGroupListViewModel(param)
    val pagingItems = viewModel.groups.collectAsLazyPagingItems()
    val onClickGroup = remember(onNavScreen) {
        { item: ComposeGroup ->
            groupListDestination(item)?.let(onNavScreen)
            Unit
        }
    }

    StateLazyColumn(
        modifier = modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        pagingItems = pagingItems,
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        key = { item, index -> item.name.ifBlank { "group_${item.id}_$index" } },
        contentType = { CONTENT_TYPE_GROUP_LIST_ITEM },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_group,
            titleRes = Res.string.empty_group_title,
            subtitleRes = Res.string.empty_group_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = {
            SkeletonList(
                count = 8,
                showDivider = false,
                mediaSize = 48.dp,
                lineCount = 2,
            )
        },
        itemContent = { item, _ ->
            GroupPageItem(
                item = item,
                onClick = onClickGroup,
            )
        },
    )
}
