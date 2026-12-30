package top.xihale.bangumi.mini.features.subject.detail.page.topic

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
import top.xihale.bangumi.mini.core_resource.resources.community_group_topic_empty
import top.xihale.bangumi.mini.core_resource.resources.empty_topic_subtitle
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.ic_action_topic
import top.xihale.bangumi.mini.core_resource.resources.publish_title_subject
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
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
import top.xihale.bangumi.mini.shared.ui.view.topic.TopicPageItem

private const val CONTENT_TYPE_SUBJECT_TOPIC_ITEM = "SubjectTopicItem"

/**
 * 解析条目发表讨论目标路由，仅在条目 ID 有效时返回 [Screen.PublishMain]。
 *
 * @param subjectId 条目 ID。
 */
internal fun subjectDetailTopicComposeDestination(subjectId: Long): Screen.PublishMain? {
    return subjectId.takeIf { it > 0L }?.let {
        Screen.PublishMain(
            type = PublishPostType.TOPIC_SUBJECT,
            publishAttachId = it.toString(),
        )
    }
}

/**
 * 解析条目讨论点击目标路由，仅在话题 ID 有效时返回 [Screen.TopicDetail]。
 *
 * @param item 条目讨论数据。
 */
internal fun subjectDetailTopicDestination(item: ComposeTopicDetail): Screen.TopicDetail? {
    return item.id.takeIf { it > 0L }?.let { Screen.TopicDetail(it, TopicType.TYPE_SUBJECT) }
}

/**
 * 解析用户点击目标路由，仅在用户名非空时返回 [Screen.UserDetail]。
 *
 * @param user 用户数据。
 */
internal fun subjectDetailTopicUserDestination(user: ComposeUser): Screen.UserDetail? {
    return user.username.takeIf { it.isNotBlank() }?.let { Screen.UserDetail(it) }
}

/**
 * 条目详情讨论话题标签页。
 *
 * @param subjectId 条目 ID。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
fun SubjectDetailTopicScreen(
    subjectId: Long,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val viewModel = koinSubjectDetailTopicViewModel(subjectId = subjectId)
    val topicPagingItems = viewModel.topics.collectAsLazyPagingItems()

    viewModel.collectBaseSideEffect {
    }

    SubjectDetailTopicListContent(
        subjectId = subjectId,
        topicPagingItems = topicPagingItems,
        onUiEvent = onUiEvent,
    )
}

/**
 * 条目讨论分页列表内容区域。
 *
 * @param subjectId 条目 ID。
 * @param topicPagingItems 讨论分页数据。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
private fun SubjectDetailTopicListContent(
    subjectId: Long,
    topicPagingItems: LazyPagingItems<ComposeTopicDetail>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    val onClickTopic = remember(onUiEvent) {
        { item: ComposeTopicDetail ->
            subjectDetailTopicDestination(item)?.let { destination ->
                onUiEvent(SubjectDetailEvent.UI.OnNavScreen(destination))
            }
            Unit
        }
    }
    val onClickUser = remember(onUiEvent) {
        { user: ComposeUser ->
            subjectDetailTopicUserDestination(user)?.let { destination ->
                onUiEvent(SubjectDetailEvent.UI.OnNavScreen(destination))
            }
            Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        StateLazyColumn(
            modifier = Modifier.fillMaxSize(),
            pagingItems = topicPagingItems,
            state = rememberScrollUpLazyListState(),
            userScrollEnabled = true,
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            key = { item, _ -> item.id },
            contentType = { _ -> CONTENT_TYPE_SUBJECT_TOPIC_ITEM },
            emptySpec = ZenEmptySpec(
                icon = Res.drawable.ic_action_topic,
                titleRes = Res.string.community_group_topic_empty,
                subtitleRes = Res.string.empty_topic_subtitle,
                primaryAction = ZenEmptyAction.refresh(),
            ),
            loadLayout = { SubjectDetailTopicSkeleton() },
            itemContent = { item, _ ->
                TopicPageItem(
                    modifier = Modifier.fillMaxWidth(),
                    item = item,
                    showMenu = false,
                    onClick = onClickTopic,
                    onClickUser = onClickUser,
                )
            },
        )

        subjectDetailTopicComposeDestination(subjectId)?.let { destination ->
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
                    contentDescription = stringResource(Res.string.publish_title_subject),
                )
            }
        }
    }
}

/**
 * 条目讨论列表首屏静态骨架占位。
 */
@Composable
private fun SubjectDetailTopicSkeleton() {
    SkeletonList(
        count = 8,
        showDivider = false,
        showMedia = true,
        mediaSize = 44.dp,
        lineCount = 3,
    )
}
