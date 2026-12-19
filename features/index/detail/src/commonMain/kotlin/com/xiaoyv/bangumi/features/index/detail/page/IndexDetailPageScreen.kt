package com.xiaoyv.bangumi.features.index.detail.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.index_detail_remove_related_confirm
import com.xiaoyv.bangumi.core_resource.resources.index_detail_remove_related_title
import com.xiaoyv.bangumi.shared.core.types.IndexCatType
import com.xiaoyv.bangumi.shared.core.types.MonoType
import com.xiaoyv.bangumi.shared.core.types.TopicType
import com.xiaoyv.bangumi.shared.data.constant.WebConstant
import com.xiaoyv.bangumi.shared.data.model.PreviewComposeIndexRelatedLazyItems
import com.xiaoyv.bangumi.shared.data.model.request.list.index.ListIndexRelatedParam
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeBlogDisplay
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeMonoDisplay
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeMonoInfo
import com.xiaoyv.bangumi.shared.data.model.response.bgm.index.ComposeIndexRelated
import com.xiaoyv.bangumi.shared.data.model.response.bgm.subject.ComposeSubject
import com.xiaoyv.bangumi.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.BgmAlertDialog
import com.xiaoyv.bangumi.shared.ui.component.dialog.alert.rememberAlertDialogState
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLazyColumn
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.kts.HideInPreview
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginGrid
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.theme.PreviewColumn
import com.xiaoyv.bangumi.shared.ui.view.episode.EpisodeItem
import com.xiaoyv.bangumi.shared.ui.view.index.IndexRelatedItem
import com.xiaoyv.bangumi.shared.ui.view.mono.MonoLineItem
import com.xiaoyv.bangumi.shared.ui.view.subject.SubjectBlogItem
import com.xiaoyv.bangumi.shared.ui.view.subject.SubjectLineItem
import com.xiaoyv.bangumi.shared.ui.view.topic.TopicPageItem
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
        state = com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpLazyListState(),
        modifier = Modifier.fillMaxSize(),
        pagingItems = pagingItems,
        key = { item, _ -> item.id },
        contentType = { pagingItems.peek(it)?.cat },
        contentPadding = PaddingValues(ContentMarginGrid),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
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
 * Renders the type-specific content of an index entry.
 *
 * Navigation remains owned by the feature while the surrounding shared component provides the
 * consistent index-entry visual treatment.
 *
 * @param item The collected entry to display.
 * @param onNavScreen Handles navigation initiated by the entry.
 */
@Composable
fun IndexPageItemContent(
    item: ComposeIndexRelated,
    onNavScreen: (Screen) -> Unit,
) {
    when (item.cat) {
        IndexCatType.SUBJECT -> {
            SubjectLineItem(
                modifier = Modifier.fillMaxWidth(),
                display = ComposeSubjectRelation(subject = item.subject),
                contentPadding = PaddingValues(ContentMargin),
                onClick = {
                    if (item.subject != ComposeSubject.Empty) {
                        onNavScreen(Screen.SubjectDetail(item.subject.id))
                    }
                }
            )
        }

        IndexCatType.CHARACTER -> {
            MonoLineItem(
                modifier = Modifier.fillMaxWidth(),
                item = ComposeMonoDisplay(
                    type = MonoType.CHARACTER,
                    info = ComposeMonoInfo(mono = item.character)
                ),
                showDivider = false,
                onClick = { id, type ->
                    onNavScreen(Screen.MonoDetail(id, type))
                }
            )
        }

        IndexCatType.PERSON -> {
            MonoLineItem(
                modifier = Modifier.fillMaxWidth(),
                item = ComposeMonoDisplay(
                    type = MonoType.PERSON,
                    info = ComposeMonoInfo(mono = item.person)
                ),
                showDivider = false,
                onClick = { id, type ->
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
                        onNavScreen(Screen.Web("${WebConstant.URL_BASE_WEB}ep/${item.episode.id}"))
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
                        onNavScreen(Screen.Web("${WebConstant.URL_BASE_WEB}blog/${item.blog.id}"))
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
                        onNavScreen(Screen.Web("${WebConstant.URL_BASE_WEB}group/topic/${item.groupTopic.id}"))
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
                        onNavScreen(Screen.Web("${WebConstant.URL_BASE_WEB}subject/topic/${item.subjectTopic.id}"))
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
