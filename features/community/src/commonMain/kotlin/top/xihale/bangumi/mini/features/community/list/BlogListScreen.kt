package top.xihale.bangumi.mini.features.community.list

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_user_blog_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_user_blog_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_article
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectBlogItem

private const val CONTENT_TYPE_BLOG_LIST_ITEM = "CONTENT_TYPE_BLOG_LIST_ITEM"

/**
 * 解析日志点击目标路由，优先使用 [ComposeBlogDisplay.blog] 的正数 ID，否则回退至 [ComposeBlogDisplay.uniqueKey]。
 *
 * @param item 日志展示数据模型。
 */
internal fun blogListDestination(item: ComposeBlogDisplay): Screen.BlogDetail? {
    val blogId = if (item.blog.id > 0L) item.blog.id else item.uniqueKey
    return blogId.takeIf { it > 0L }?.let { Screen.BlogDetail(it) }
}

/**
 * 解析日志作者点击目标路由，仅在用户名非空时返回 [Screen.UserDetail]。
 *
 * @param user 日志作者信息。
 */
internal fun blogListUserDestination(user: ComposeUser): Screen.UserDetail? {
    return user.username.takeIf { it.isNotBlank() }?.let { Screen.UserDetail(it) }
}

/**
 * 可复用日志分页列表路由，供超展开频道日志、用户主页与个人中心共享。
 *
 * @param param 日志列表请求参数。
 * @param onNavScreen 路由跳转回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun BlogListRoute(
    param: ListBlogParam,
    onNavScreen: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) = HideInPreview {
    val viewModel = koinBlogListViewModel(param)
    val pagingItems = viewModel.blogs.collectAsLazyPagingItems()
    val onClickUser = remember(onNavScreen) {
        { user: ComposeUser ->
            blogListUserDestination(user)?.let(onNavScreen)
            Unit
        }
    }

    StateLazyColumn(
        modifier = modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        pagingItems = pagingItems,
        contentPadding = PaddingValues(
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        key = { item, index -> item.uniqueKey.takeIf { it > 0L } ?: "blog_$index" },
        contentType = { CONTENT_TYPE_BLOG_LIST_ITEM },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_article,
            titleRes = Res.string.empty_user_blog_title,
            subtitleRes = Res.string.empty_user_blog_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = {
            SkeletonList(
                count = 6,
                showDivider = false,
                mediaSize = 72.dp,
                lineCount = 3,
            )
        },
        itemContent = { item, _ ->
            val onClickBlog = remember(item, onNavScreen) {
                {
                    blogListDestination(item)?.let(onNavScreen)
                    Unit
                }
            }
            SubjectBlogItem(
                modifier = Modifier.fillMaxWidth(),
                item = item,
                onClickUser = onClickUser,
                onClick = onClickBlog,
            )
        },
    )
}
