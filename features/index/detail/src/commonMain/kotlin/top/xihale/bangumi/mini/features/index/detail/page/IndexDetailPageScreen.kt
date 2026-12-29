package top.xihale.bangumi.mini.features.index.detail.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_index_detail_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_index_detail_title
import top.xihale.bangumi.mini.core_resource.resources.ic_action_checklist
import top.xihale.bangumi.mini.core_resource.resources.index_detail_remove_related_confirm
import top.xihale.bangumi.mini.core_resource.resources.index_detail_remove_related_title
import top.xihale.bangumi.mini.shared.core.types.IndexCatType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.PreviewComposeIndexRelatedLazyItems
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexRelatedParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndexRelated
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLazyColumn
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginGrid
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodeItem
import top.xihale.bangumi.mini.shared.ui.view.index.IndexRelatedItem
import top.xihale.bangumi.mini.shared.ui.view.mono.MonoLineItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectBlogItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectLineItem
import top.xihale.bangumi.mini.shared.ui.view.topic.TopicPageItem
import org.jetbrains.compose.resources.stringResource

/**
 * 渲染目录详情页中的某个分类分页列表。
 *
 * @param param 当前分类 tab 的查询参数
 * @param isOwner 当前登录用户是否为目录创建者
 * @param onRelatedRemoved 移除某条关联内容后的回调
 * @param onNavScreen 条目点击后的导航回调
 */
@Composable
fun IndexDetailPageScreen(
    param: ListIndexRelatedParam,
    isOwner: Boolean = false,
    onRelatedRemoved: () -> Unit = {},
    onNavScreen: (Screen) -> Unit,
) = HideInPreview {
    val viewModel = koinIndexDetailPageViewModel(param)
    val pagingItems = viewModel.indexRelated.collectAsLazyPagingItems()
    val deleteDialogState = rememberAlertDialogState()
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    viewModel.collectBaseSideEffect { }

    BgmAlertDialog(
        state = deleteDialogState,
        title = stringResource(Res.string.index_detail_remove_related_title),
        text = stringResource(Res.string.index_detail_remove_related_confirm),
        onConfirm = {
            val relatedId = pendingDeleteId ?: return@BgmAlertDialog
            pendingDeleteId = null
            viewModel.onEvent(IndexDetailPageEvent.OnRemoveRelated(relatedId, onRelatedRemoved))
        },
        onCancel = { pendingDeleteId = null },
    )

    IndexDetailPageScreenContent(
        pagingItems = pagingItems,
        isOwner = isOwner,
        onRemoveClick = { item ->
            pendingDeleteId = item.id
            deleteDialogState.show()
        },
        onNavScreen = onNavScreen,
    )
}

@Composable
private fun IndexDetailPageScreenContent(
    pagingItems: LazyPagingItems<ComposeIndexRelated>,
    isOwner: Boolean = false,
    onRemoveClick: (ComposeIndexRelated) -> Unit = {},
    onNavScreen: (Screen) -> Unit,
) {
    StateLazyColumn(
        state = rememberScrollUpLazyListState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        key = { item, _ -> item.id },
        contentType = { pagingItems.peek(it)?.cat },
        contentPadding = PaddingValues(
            start = ContentMarginGrid,
            end = ContentMarginGrid,
            top = ContentMarginGrid,
            bottom = zenContentBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        emptySpec = ZenEmptySpec(
            icon = Res.drawable.ic_action_checklist,
            titleRes = Res.string.empty_index_detail_title,
            subtitleRes = Res.string.empty_index_detail_subtitle,
            primaryAction = null,
        ),
        loadLayout = {
            SkeletonList(
                count = 7,
                showDivider = false,
                mediaSize = 64.dp,
                mediaShape = MaterialTheme.shapes.medium,
                lineCount = 3,
                itemContentPadding = PaddingValues(
                    horizontal = ContentMarginHalf,
                    vertical = ContentMarginHalf + 4.dp,
                ),
            )
        },
    ) { item, _ ->
        IndexPageItem(
            item = item,
            onRemoveClick = if (isOwner) ({ onRemoveClick(item) }) else null,
            onNavScreen = onNavScreen,
        )
    }
}

@Composable
private fun IndexPageItem(
    item: ComposeIndexRelated,
    onRemoveClick: (() -> Unit)? = null,
    onNavScreen: (Screen) -> Unit,
) {
    IndexRelatedItem(
        comment = item.comment,
        onRemoveClick = onRemoveClick,
    ) {
        IndexPageItemContent(item, onNavScreen)
    }
}

/**
 * 渲染目录关联项对应的具体业务卡片内容。
 *
 * 导航回调仍由特性模块持有，外层共享组件负责统一的目录项视觉风格。
 *
 * @param item 待展示的目录关联条目。
 * @param onNavScreen 条目点击后的导航回调。
 */
@Composable
fun IndexPageItemContent(
    item: ComposeIndexRelated,
    onNavScreen: (Screen) -> Unit,
) {
    when (item.cat) {
        IndexCatType.SUBJECT -> {
            val originTag = "idx_sub_${item.id}"
            SubjectLineItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedContainerBounds(
                        key = SharedTransitionKeys.subjectCard(item.subject.id, originTag),
                        shape = MaterialTheme.shapes.small,
                        enabled = item.subject.id > 0L,
                    ),
                coverModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(item.subject.id, originTag),
                    enabled = item.subject.id > 0L,
                ),
                display = ComposeSubjectRelation(subject = item.subject),
                contentPadding = PaddingValues(ContentMargin),
                onClick = {
                    if (item.subject != ComposeSubject.Empty) {
                        SharedTransitionOrigins.selectSubject(item.subject.id, originTag)
                        onNavScreen(Screen.SubjectDetail(item.subject.id))
                    }
                }
            )
        }

        IndexCatType.CHARACTER -> {
            val originTag = "idx_char_${item.id}"
            MonoLineItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedContainerBounds(
                        key = SharedTransitionKeys.monoCard(item.character.id, MonoType.CHARACTER.toString(), originTag),
                        shape = MaterialTheme.shapes.small,
                        enabled = item.character.id > 0L,
                    ),
                avatarModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.monoAvatar(item.character.id, MonoType.CHARACTER.toString(), originTag),
                    enabled = item.character.id > 0L,
                ),
                item = ComposeMonoDisplay(
                    type = MonoType.CHARACTER,
                    info = ComposeMonoInfo(mono = item.character)
                ),
                showDivider = false,
                onClick = { id, type ->
                    SharedTransitionOrigins.selectMono(id, type.toString(), originTag)
                    onNavScreen(Screen.MonoDetail(id, type))
                }
            )
        }

        IndexCatType.PERSON -> {
            val originTag = "idx_person_${item.id}"
            MonoLineItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedContainerBounds(
                        key = SharedTransitionKeys.monoCard(item.person.id, MonoType.PERSON.toString(), originTag),
                        shape = MaterialTheme.shapes.small,
                        enabled = item.person.id > 0L,
                    ),
                avatarModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.monoAvatar(item.person.id, MonoType.PERSON.toString(), originTag),
                    enabled = item.person.id > 0L,
                ),
                item = ComposeMonoDisplay(
                    type = MonoType.PERSON,
                    info = ComposeMonoInfo(mono = item.person)
                ),
                showDivider = false,
                onClick = { id, type ->
                    SharedTransitionOrigins.selectMono(id, type.toString(), originTag)
                    onNavScreen(Screen.MonoDetail(id, type))
                }
            )
        }

        IndexCatType.EP -> {
            EpisodeItem(
                modifier = Modifier.fillMaxWidth(),
                subjectType = item.type,
                item = item.episode,
                contentPadding = PaddingValues(ContentMargin),
                onClick = {
                    if (item.episode.id > 0L) {
                        onNavScreen(Screen.EpisodeDetail(item.episode.id))
                    }
                }
            )
        }

        IndexCatType.BLOG -> {
            SubjectBlogItem(
                modifier = Modifier.fillMaxWidth(),
                item = ComposeBlogDisplay(
                    blog = item.blog,
                    user = item.blog.user,
                ),
                onClick = {
                    if (item.blog.id > 0L) {
                        onNavScreen(Screen.BlogDetail(item.blog.id))
                    }
                },
                onClickUser = {
                    if (item.blog.user.username.isNotBlank()) {
                        onNavScreen(Screen.UserDetail(item.blog.user.username))
                    }
                }
            )
        }

        IndexCatType.GROUP_TOPIC -> {
            TopicPageItem(
                modifier = Modifier.fillMaxWidth(),
                showMenu = false,
                item = item.groupTopic.copy(topicType = TopicType.TYPE_GROUP),
                onClick = {
                    if (item.groupTopic.id > 0L) {
                        onNavScreen(Screen.TopicDetail(item.groupTopic.id, TopicType.TYPE_GROUP))
                    }
                }
            )
        }

        IndexCatType.SUBJECT_TOPIC -> {
            TopicPageItem(
                modifier = Modifier.fillMaxWidth(),
                showMenu = false,
                item = item.subjectTopic.copy(topicType = TopicType.TYPE_SUBJECT),
                onClick = {
                    if (item.subjectTopic.id > 0L) {
                        onNavScreen(Screen.TopicDetail(item.subjectTopic.id, TopicType.TYPE_SUBJECT))
                    }
                }
            )
        }
    }
}

@Composable
@Preview
private fun PreviewIndexDetailPageScreenContent() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        IndexDetailPageScreenContent(
            pagingItems = PreviewComposeIndexRelatedLazyItems.collectAsLazyPagingItems(),
            onNavScreen = {

            }
        )
    }
}
