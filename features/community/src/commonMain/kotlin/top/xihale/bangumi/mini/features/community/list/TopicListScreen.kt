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
import top.xihale.bangumi.mini.core_resource.resources.community_group_topic_empty
import top.xihale.bangumi.mini.core_resource.resources.empty_rakuen_topic_subtitle
import top.xihale.bangumi.mini.core_resource.resources.ic_action_topic
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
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
import top.xihale.bangumi.mini.shared.ui.view.topic.TopicPageItem

private const val CONTENT_TYPE_TOPIC_LIST_ITEM = "CONTENT_TYPE_TOPIC_LIST_ITEM"

/**
 * 解析话题点击目标路由，根据条目自身 [ComposeTopicDetail.topicType] 或列表类型回退生成 [Screen.TopicDetail]。
 *
 * @param item 话题数据模型。
 * @param listType 当前列表类型，见 [ListTopicType]。
 */
internal fun topicListDestination(
    item: ComposeTopicDetail,
    @ListTopicType listType: Int,
): Screen.TopicDetail? {
    val topicId = item.id.takeIf { it > 0L } ?: return null
    val resolvedType = item.topicType.takeIf { it.isNotBlank() } ?: when (listType) {
        ListTopicType.GROUP_ALL, ListTopicType.GROUP_TARGET -> TopicType.TYPE_GROUP
        ListTopicType.SUBJECT_ALL, ListTopicType.SUBJECT_TARGET -> TopicType.TYPE_SUBJECT
        else -> return null
    }
    return Screen.TopicDetail(topicId = topicId, type = resolvedType)
}

/**
 * 可复用话题分页列表路由，供超展开小组话题与条目话题流共享。
 *
 * @param param 话题列表请求参数。
 * @param onNavScreen 路由跳转回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun TopicListRoute(
    param: ListTopicParam,
    onNavScreen: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) = HideInPreview {
    val viewModel = koinTopicListViewModel(param)
    val pagingItems = viewModel.topics.collectAsLazyPagingItems()
    val onClickTopic = remember(param.type, onNavScreen) {
        { item: ComposeTopicDetail ->
            topicListDestination(item, param.type)?.let(onNavScreen)
            Unit
        }
    }
    val onClickUser = remember(onNavScreen) {
        { user: ComposeUser ->
            user.username.takeIf { it.isNotBlank() }?.let { onNavScreen(Screen.UserDetail(it)) }
            Unit
        }
    }
    val onClickSubject = remember(onNavScreen) {
        { subject: ComposeSubject ->
            subject.id.takeIf { it > 0L }?.let { onNavScreen(Screen.SubjectDetail(it)) }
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
        key = { item, index -> item.id.takeIf { it > 0L } ?: "topic_$index" },
        contentType = { CONTENT_TYPE_TOPIC_LIST_ITEM },
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_topic,
            titleRes = Res.string.community_group_topic_empty,
            subtitleRes = Res.string.empty_rakuen_topic_subtitle,
            primaryAction = ZenEmptyAction.refresh(),
        ),
        loadLayout = {
            SkeletonList(
                count = 8,
                showDivider = false,
                mediaSize = 44.dp,
                lineCount = 2,
            )
        },
        itemContent = { item, _ ->
            TopicPageItem(
                modifier = Modifier.fillMaxWidth(),
                item = item,
                showMenu = false,
                onClick = onClickTopic,
                onClickUser = onClickUser,
                onClickSubject = onClickSubject,
            )
        },
    )
}
