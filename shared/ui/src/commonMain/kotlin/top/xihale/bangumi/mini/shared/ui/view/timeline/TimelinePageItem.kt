package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_horiz
import top.xihale.bangumi.mini.core_resource.resources.timeline_reply_cnt
import top.xihale.bangumi.mini.core_resource.resources.timeline_source_api
import top.xihale.bangumi.mini.core_resource.resources.timeline_source_mobile
import top.xihale.bangumi.mini.core_resource.resources.timeline_source_web
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.TimelineCat
import top.xihale.bangumi.mini.shared.core.types.TimelineStatusAction
import top.xihale.bangumi.mini.shared.core.types.TimelineSubjectAction
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.ui.kts.rememberRelativeTimeText
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimelineBatch
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimelineDaily
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimelineMemo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimelineSingle
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimelineSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.emoji.PopupReaction
import top.xihale.bangumi.mini.shared.ui.component.emoji.ReactionGroup
import top.xihale.bangumi.mini.shared.ui.component.emoji.rememberPopupReactionState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.component.text.BgmLinkedText
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenStatusPill
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
fun TimelinePageItem(
    modifier: Modifier,
    item: ComposeTimeline,
    onNavigate: (Screen) -> Unit,
    onReactionClick: (ComposeTimeline, ComposeReaction) -> Unit,
    onDeleteClick: (ComposeTimeline) -> Unit,
    enableDetailNavigation: Boolean = true,
) {
    val timelineOriginTag = "tl_status_${item.id}"
    val canOpenDetail = enableDetailNavigation &&
        item.cat == TimelineCat.STATUS &&
        item.type == TimelineStatusAction.COMMENT

    ZenEditorialCard(
        modifier = modifier.sharedContainerBounds(
            key = SharedTransitionKeys.timelineCard(item.id, timelineOriginTag),
            shape = MaterialTheme.shapes.large,
            enabled = canOpenDetail && item.id > 0L,
        ),
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = if (canOpenDetail) {
            {
                SharedTransitionOrigins.selectTimeline(item.id, timelineOriginTag)
                onNavigate(Screen.TimelineDetail(item))
            }
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StateImage(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickWithoutRipped { onNavigate(Screen.UserDetail(item.user.username)) },
                    shape = CircleShape,
                    model = item.user.avatar.displaySmallImage,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        modifier = Modifier.clickWithoutRipped { onNavigate(Screen.UserDetail(item.user.username)) },
                        text = item.user.nickname,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sourceLabel = when (item.source.name.trim().lowercase()) {
                        "" -> ""
                        "next", "web" -> stringResource(Res.string.timeline_source_web)
                        "api" -> stringResource(Res.string.timeline_source_api)
                        "mobile" -> stringResource(Res.string.timeline_source_mobile)
                        else -> item.source.name
                    }
                    val createdAgo = item.createdAt.rememberRelativeTimeText()
                    val subtitleText = remember(createdAgo, sourceLabel) {
                        buildString {
                            append(createdAgo)
                            if (sourceLabel.isNotBlank()) append(" · ").append(sourceLabel)
                        }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val selfTimeline = item.user.id == currentUser().id
                if (item.cat == TimelineCat.STATUS || selfTimeline) {
                    Box {
                        val reactionState = rememberPopupReactionState()
                        val isStatus = item.cat == TimelineCat.STATUS
                        val menuKey = (if (isStatus) 1 else 0) or (if (selfTimeline) 2 else 0)
                        if (reactionState.expanded) {
                            PopupReaction(state = reactionState) { onReactionClick(item, ComposeReaction(value = it)) }
                        }
                        DropMenuActionButton(
                            modifier = Modifier.size(32.dp),
                            imageVector = vectorResource(Res.drawable.ic_action_more_horiz),
                            imageTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            options = rememberButtonTypeMenu(key = menuKey) {
                                if (isStatus) add(ButtonType.Reaction)
                                if (selfTimeline) add(ButtonType.Delete)
                            },
                            onOptionClick = {
                                when (it.type) {
                                    ButtonType.Reaction -> reactionState.show()
                                    ButtonType.Delete -> onDeleteClick(item)
                                    else -> Unit
                                }
                            },
                        )
                    }
                }
            }

            if (item.cat == TimelineCat.STATUS && item.type == TimelineStatusAction.COMMENT) {
                BgmLinkedText(text = item.memo.status.tsukkomi)
            } else {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    text = item.rememberTimelineTitle(
                        onUserClickListener = { onNavigate(Screen.UserDetail(it.username)) },
                        onGroupClickListener = { onNavigate(Screen.GroupDetail(it.name)) },
                        onSubjectClickListener = { onNavigate(Screen.SubjectDetail(it.id)) },
                        onEpisodeClickListener = { onNavigate(Screen.EpisodeDetail(it.id)) },
                        onBlogClickListener = { onNavigate(Screen.BlogDetail(it.id)) },
                        onIndexClickListener = { onNavigate(Screen.IndexDetail(it.id)) },
                        onMonoClickListener = { mono, type -> onNavigate(Screen.MonoDetail(mono.id, type)) },
                    ),
                )
            }

            when (item.cat) {
                TimelineCat.SUBJECT -> TimelinePageItemSubject(item) { subject, originTag ->
                    SharedTransitionOrigins.selectSubject(
                        subject = subject,
                        originTag = originTag,
                        coverUrl = subject.images.displaySmallImage,
                    )
                    onNavigate(Screen.SubjectDetail(subject.id))
                }

                TimelineCat.PROGRESS if (item.memo.progress.single != ComposeTimelineSingle.Empty) -> {
                    val originTag = "tl_${item.id}_prog_s"
                    TimelinePageItemSubjectItem(
                        subject = item.memo.progress.single.subject,
                        originTag = originTag,
                    ) { subject ->
                        SharedTransitionOrigins.selectSubject(
                            subject = subject,
                            originTag = originTag,
                            coverUrl = subject.images.displaySmallImage,
                        )
                        onNavigate(Screen.SubjectDetail(subject.id))
                    }
                }

                TimelineCat.PROGRESS if (item.memo.progress.batch != ComposeTimelineBatch.Empty) -> {
                    val originTag = "tl_${item.id}_prog_b"
                    TimelinePageItemSubjectItem(
                        subject = item.memo.progress.batch.subject,
                        originTag = originTag,
                    ) { subject ->
                        SharedTransitionOrigins.selectSubject(
                            subject = subject,
                            originTag = originTag,
                            coverUrl = subject.images.displaySmallImage,
                        )
                        onNavigate(Screen.SubjectDetail(subject.id))
                    }
                }

                TimelineCat.WIKI -> {
                    val originTag = "tl_${item.id}_wiki"
                    TimelinePageItemSubjectItem(
                        subject = item.memo.wiki.subject,
                        originTag = originTag,
                    ) { subject ->
                        SharedTransitionOrigins.selectSubject(
                            subject = subject,
                            originTag = originTag,
                            coverUrl = subject.images.displaySmallImage,
                        )
                        onNavigate(Screen.SubjectDetail(subject.id))
                    }
                }

                TimelineCat.MONO -> TimelinePageItemMono(item) { mono, type, originTag ->
                    SharedTransitionOrigins.selectMono(
                        mono = mono,
                        type = type.toString(),
                        originTag = originTag,
                        avatarUrl = mono.images.displaySmallImage,
                    )
                    onNavigate(Screen.MonoDetail(mono.id, type))
                }

                TimelineCat.DAILY -> TimelinePageItemDaily(
                    item = item,
                    onClickGroup = { onNavigate(Screen.GroupDetail(it.name)) },
                    onClickUser = { onNavigate(Screen.UserDetail(it.username)) },
                )

                TimelineCat.BLOG -> TimelinePageItemBlog(
                    item = item,
                    onClick = { onNavigate(Screen.BlogDetail(it.id)) },
                )

                TimelineCat.INDEX -> TimelinePageItemIndex(
                    item = item,
                    originTag = "tl_idx_${item.id}",
                    onClick = {
                        SharedTransitionOrigins.selectIndex(it.id.toString(), "tl_idx_${item.id}")
                        onNavigate(Screen.IndexDetail(it.id))
                    },
                )
            }

            if (item.reactions.isNotEmpty() || item.replies > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    if (item.reactions.isNotEmpty()) {
                        ReactionGroup(
                            modifier = Modifier.weight(1f),
                            reactions = item.reactions,
                            onClick = { onReactionClick(item, it) },
                        )
                    } else {
                        Box(modifier = Modifier.weight(1f))
                    }
                    if (item.replies > 0) {
                        ZenStatusPill(
                            text = stringResource(Res.string.timeline_reply_cnt, item.replies),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        }
    }
}


@Preview
@Composable
private fun PreviewTimelinePageScreen() {
    PreviewColumn {
        TimelinePageItem(
            modifier = Modifier.fillMaxWidth(),
            item = ComposeTimeline(
                id = 0,
                type = TimelineSubjectAction.DROPPED,
                cat = TimelineCat.SUBJECT,
                user = ComposeUser(nickname = "Test"),
                memo = ComposeTimelineMemo(
                    daily = ComposeTimelineDaily(
                        users = persistentListOf(ComposeUser(nickname = "Test")),
                        groups = persistentListOf(ComposeGroup())
                    ),
                    subject = persistentListOf(
                        ComposeTimelineSubject(
                            subject = ComposeSubject(
                                name = "Subject",
                                info = "Test Info",
                                rating = ComposeRating(score = 9.9)
                            )
                        )
                    )
                ),
                batch = false,
            ),
            onNavigate = {},
            onDeleteClick = {},
            onReactionClick = { _, _ -> }
        )
    }
}
