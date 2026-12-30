package top.xihale.bangumi.mini.features.subject.detail.page.blog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_blog_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_blog_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_article
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.publish_title_blog
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectBlogItem

private const val CONTENT_TYPE_SUBJECT_BLOG_ITEM = "SubjectBlogItem"

/**
 * 解析条目发布日志目标路由，仅在条目详情已加载（ID 为正数）时返回 [Screen.PublishMain]。
 *
 * @param subject 当前条目数据。
 */
internal fun subjectDetailBlogComposeDestination(subject: ComposeSubject): Screen.PublishMain? {
    return subject.id.takeIf { it > 0L }?.let { id ->
        Screen.PublishMain(
            type = PublishPostType.BLOG,
            publishAttachId = id.toString(),
            attachSubjects = listOf(subject),
        )
    }
}

/**
 * 解析条目长评点击目标路由，优先使用正数 [ComposeBlogDisplay.blog] ID，否则回退至 [ComposeBlogDisplay.uniqueKey]。
 *
 * @param item 条目关联日志数据。
 */
internal fun subjectDetailBlogDestination(item: ComposeBlogDisplay): Screen.BlogDetail? {
    val blogId = if (item.blog.id > 0L) item.blog.id else item.uniqueKey
    return blogId.takeIf { it > 0L }?.let { Screen.BlogDetail(it) }
}

/**
 * 解析长评作者点击目标路由，仅在用户名非空时返回 [Screen.UserDetail]。
 *
 * @param user 作者信息。
 */
internal fun subjectDetailBlogUserDestination(user: ComposeUser): Screen.UserDetail? {
    return user.username.takeIf { it.isNotBlank() }?.let { Screen.UserDetail(it) }
}

/**
 * 条目详情长评（日志）标签页。
 *
 * @param subjectId 条目 ID。
 * @param subject 当前条目数据，用于在发表日志时自动关联条目。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
fun SubjectDetailBlogScreen(
    subjectId: Long,
    subject: ComposeSubject,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val viewModel = koinSubjectDetailBlogViewModel(subjectId = subjectId)
    val blogPagingItems = viewModel.blogs.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {
    }

    SubjectDetailBlogListContent(
        subject = subject,
        blogPagingItems = blogPagingItems,
        onUiEvent = onUiEvent,
    )
}

/**
 * 条目长评分页列表内容区域。
 *
 * @param subject 当前条目数据。
 * @param blogPagingItems 长评分页数据。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
private fun SubjectDetailBlogListContent(
    subject: ComposeSubject,
    blogPagingItems: LazyPagingItems<ComposeBlogDisplay>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val onClickUser = remember(onUiEvent) {
        { user: ComposeUser ->
            subjectDetailBlogUserDestination(user)?.let { destination ->
                onUiEvent(SubjectDetailEvent.UI.OnNavScreen(destination))
            }
            Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StateLazyColumn(
            modifier = Modifier.fillMaxSize(),
            pagingItems = blogPagingItems,
            state = rememberScrollUpLazyListState(),
            userScrollEnabled = true,
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            key = { item, _ -> item.uniqueKey },
            contentType = { _ -> CONTENT_TYPE_SUBJECT_BLOG_ITEM },
            emptySpec = ZenEmptySpec(
                icon = Res.drawable.ic_action_article,
                titleRes = Res.string.empty_blog_title,
                subtitleRes = Res.string.empty_blog_subtitle,
                primaryAction = ZenEmptyAction.refresh(),
            ),
            loadLayout = { SubjectDetailBlogSkeleton() },
            itemContent = { item, _ ->
                val onClickBlog = remember(item, onUiEvent) {
                    {
                        subjectDetailBlogDestination(item)?.let { destination ->
                            onUiEvent(SubjectDetailEvent.UI.OnNavScreen(destination))
                        }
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

        subjectDetailBlogComposeDestination(subject)?.let { destination ->
            FloatingActionButton(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = ContentMargin,
                        bottom = zenContentBottomPadding(extra = ContentMarginHalf),
                    ),
                shape = MaterialTheme.shapes.small,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = { onUiEvent(SubjectDetailEvent.UI.OnNavScreen(destination)) },
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_create),
                    contentDescription = stringResource(Res.string.publish_title_blog),
                )
            }
        }
    }
}

/**
 * 条目长评列表首屏静态骨架占位。
 */
@Composable
private fun SubjectDetailBlogSkeleton() {
    SkeletonList(
        count = 6,
        showDivider = false,
        showMedia = true,
        mediaSize = 72.dp,
        lineCount = 3,
    )
}
