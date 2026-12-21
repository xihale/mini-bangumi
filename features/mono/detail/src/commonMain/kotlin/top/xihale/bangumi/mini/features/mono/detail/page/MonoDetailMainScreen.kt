package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_collabs
import top.xihale.bangumi.mini.core_resource.resources.global_detail
import top.xihale.bangumi.mini.core_resource.resources.global_no_summary
import top.xihale.bangumi.mini.core_resource.resources.global_related_index
import top.xihale.bangumi.mini.core_resource.resources.global_spit_out
import top.xihale.bangumi.mini.core_resource.resources.global_summary
import top.xihale.bangumi.mini.core_resource.resources.mono_recently_character
import top.xihale.bangumi.mini.core_resource.resources.mono_recently_work
import top.xihale.bangumi.mini.core_resource.resources.subject_action_more
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoDetailTab
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoCollab
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.layout.box.MaxHeightFadeBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.CommentNoDataTip
import top.xihale.bangumi.mini.shared.ui.component.layout.state.itemKey
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.comment.CommentReplyItem
import top.xihale.bangumi.mini.shared.ui.view.index.IndexCardItem
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectWorkItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionHeader
import org.jetbrains.compose.resources.stringResource

private const val ItemSummary = "KeySummary"
private const val ItemInfo = "KeyInfo"
private const val ItemPersonCharacter = "KeyPersonCharacter"
private const val ItemCharacterSubject = "KeyCharacterSubject"
private const val ItemCollab = "KeyCollab"
private const val ItemTitleCollab = "KeyTitleCollab"
private const val ItemIndex = "ItemIndex"
private const val ItemTitleComment = "TitleComment"
private const val ItemComment = "KeyComment"
private const val ItemTitleCharacterSubject = "KeyTitleCharacterSubject"
private const val ItemTitlePersonCharacter = "KeyTitlePersonCharacter"
private const val ItemNoMore = "KeyNoMore"

/**
 * 人物/角色详情概览页，以无边框 tonal 卡片展示简介、出演、作品、合作者与吐槽。
 *
 * @param state 人物/角色详情页面状态。
 * @param onUiEvent 页面导航与切换 Tab 等 UI 事件回调。
 * @param onActionEvent 评论互动等业务动作回调。
 */
@Composable
fun MonoDetailMainScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        contentPadding = PaddingValues(top = ContentMarginHalf, bottom = zenContentBottomPadding()),
    ) {
        itemKey(ItemSummary) {
            MonoDetailSummary(state, onUiEvent, onActionEvent)
        }
        itemKey(ItemInfo) {
            MonoDetailInfo(state, onUiEvent)
        }

        // 人员（CV）的最近出演角色
        if (state.casts.isNotEmpty()) {
            itemKey(ItemTitlePersonCharacter) {
                ZenSectionHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMargin, bottom = ContentMarginHalf),
                    title = stringResource(Res.string.mono_recently_character),
                    actionText = stringResource(Res.string.subject_action_more),
                    onActionClick = {
                        onUiEvent(MonoDetailEvent.UI.OnSelectedPageType(MonoDetailTab.CASTS))
                    }
                )
            }

            items(
                items = state.casts,
                key = { if (state.type == MonoType.CHARACTER) it.subject.id else it.mono.id },
                contentType = { ItemPersonCharacter }
            ) {
                MonoCastItem(it, state, onUiEvent)
            }
        }

        // 人物最近作品
        if (state.works.isNotEmpty()) {
            itemKey(ItemTitleCharacterSubject) {
                ZenSectionHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMargin, bottom = ContentMarginHalf),
                    title = stringResource(Res.string.mono_recently_work),
                    actionText = stringResource(Res.string.subject_action_more),
                    onActionClick = {
                        onUiEvent(MonoDetailEvent.UI.OnSelectedPageType(MonoDetailTab.WORKS))
                    }
                )
            }
            items(
                items = state.works,
                key = { it.subject.id },
                contentType = { ItemCharacterSubject }
            ) {
                val originTag = "mono_work_${state.id}"
                SubjectWorkItem(
                    modifier = Modifier
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf)
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(it.subject.id, originTag),
                            shape = MaterialTheme.shapes.small,
                            enabled = it.subject.id > 0L,
                        ),
                    display = it,
                    onClick = {
                        SharedTransitionOrigins.selectSubject(it.subject.id, originTag)
                        onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id)))
                    }
                )
            }
        }

        // 合作者
        if (state.mono.webInfo.collabs.isNotEmpty()) {
            itemKey(ItemTitleCollab) {
                ZenSectionHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMargin, bottom = ContentMarginHalf),
                    title = stringResource(Res.string.global_collabs),
                    actionText = stringResource(Res.string.subject_action_more),
                    onActionClick = {
                        onUiEvent(MonoDetailEvent.UI.OnSelectedPageType(MonoDetailTab.COLLABS))
                    }
                )
            }
            itemKey(ItemCollab) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = ContentMargin),
                    horizontalArrangement = Arrangement.spacedBy(ContentMargin)
                ) {
                    items(
                        state.mono.webInfo.collabs,
                        key = { it.id },
                        contentType = { "Collab" }
                    ) { collab ->
                        val originTag = "mono_collab_${state.id}"
                        MonoDetailCollabPreviewItem(
                            modifier = Modifier.sharedContainerBounds(
                                key = SharedTransitionKeys.monoCard(collab.id, MonoType.PERSON.toString(), originTag),
                                shape = MaterialTheme.shapes.small,
                                enabled = collab.id > 0L,
                            ),
                            avatarModifier = Modifier.sharedCoverElement(
                                key = SharedTransitionKeys.monoAvatar(collab.id, MonoType.PERSON.toString(), originTag),
                                enabled = collab.id > 0L,
                            ),
                            collab = collab,
                            onClick = {
                                SharedTransitionOrigins.selectMono(collab.id, MonoType.PERSON.toString(), originTag)
                                onUiEvent(
                                    MonoDetailEvent.UI.OnNavScreen(
                                        Screen.MonoDetail(collab.id, MonoType.PERSON)
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        // 目录
        itemKey(ItemIndex, visible = state.mono.webInfo.indexList.isNotEmpty()) {
            MonoDetailIndexList(state, onUiEvent)
        }

        // 评论
        if (state.comments.isNotEmpty()) {
            itemKey(ItemTitleComment) {
                ZenSectionHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = ContentMargin, bottom = ContentMarginHalf),
                    title = stringResource(Res.string.global_spit_out),
                )
            }
            itemsIndexed(
                items = state.comments,
                key = { index, item -> if (item.id != 0L) item.id else "comment_$index" },
                contentType = { _, _ -> ItemComment },
            ) { _, item ->
                ZenEditorialCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf / 2),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    CommentReplyItem(
                        modifier = Modifier.fillMaxWidth(),
                        item = item,
                        level = 0,
                        isLikeable = true,
                        onClickUser = { onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.UserDetail(it))) },
                        onClickReport = { },
                        onClickReaction = {
                            onActionEvent(MonoDetailEvent.Action.OnReactionClick(item, it))
                        }
                    )
                }
            }

            itemKey(ItemNoMore) {
                CommentNoDataTip(isEmpty = state.comments.isEmpty())
            }
        }
    }
}


@Composable
private fun MonoDetailSummary(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_summary),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.mono.summary))) },
        )
        ZenEditorialCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            onClick = { onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.mono.summary))) },
        ) {
            MaxHeightFadeBox(
                modifier = Modifier.fillMaxWidth(),
                maxHeight = 260.dp,
            ) {
                BgmLinkedText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ContentMargin),
                    text = state.mono.summary.ifBlank { stringResource(Res.string.global_no_summary) },
                )
            }
        }
    }
}

@Composable
private fun MonoDetailInfo(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_detail),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = { onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.mono.webInfo.info))) },
        )
        ZenEditorialCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            onClick = { onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.PreviewText(state.mono.webInfo.info))) },
        ) {
            MaxHeightFadeBox(
                modifier = Modifier.fillMaxWidth(),
                maxHeight = 260.dp,
            ) {
                BgmLinkedText(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ContentMargin),
                    text = state.mono.webInfo.info.ifBlank { stringResource(Res.string.global_no_summary) },
                )
            }
        }
    }
}


@Composable
private fun MonoDetailIndexList(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.global_related_index),
            actionText = stringResource(Res.string.subject_action_more),
            onActionClick = {
                onUiEvent(MonoDetailEvent.UI.OnSelectedPageType(MonoDetailTab.INDEX))
            },
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            items(
                state.mono.webInfo.indexList,
                key = { it.id },
                contentType = { "Index" }
            ) {
                val originTag = "mono_idx_${state.id}"
                IndexCardItem(
                    modifier = Modifier
                        .width(180.dp)
                        .fillParentMaxHeight()
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.indexCard(it.id.toString(), originTag),
                            shape = MaterialTheme.shapes.medium,
                            enabled = it.id > 0L,
                        ),
                    item = it,
                    onClick = {
                        SharedTransitionOrigins.selectIndex(it.id.toString(), originTag)
                        onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.IndexDetail(it.id)))
                    }
                )
            }
        }
    }
}

@Composable
private fun MonoDetailCollabPreviewItem(
    collab: ComposeMonoCollab,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickWithoutRipped(onClick = onClick)
            .width(80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        InfoImage(
            modifier = Modifier
                .width(ContentCoverWidth)
                .then(avatarModifier),
            model = collab.images.displayMediumImage,
            onClick = onClick,
        )

        Text(
            modifier = Modifier.fillMaxWidth(),
            text = collab.name,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )

        if (collab.count.isNotBlank()) {
            Text(
                text = collab.count,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}


@Preview
@Composable
private fun PreviewMonoDetailMainScreen() {
    PreviewColumn {
        MonoDetailMainScreen(
            state = MonoDetailState(1),
            onUiEvent = {},
            onActionEvent = {},
        )
    }
}

