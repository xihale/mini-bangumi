package top.xihale.bangumi.mini.features.main.tab.tracking.page

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_rank_no
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_comment
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_discuss
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_review
import top.xihale.bangumi.mini.core_resource.resources.tracking_chap_all_completed
import top.xihale.bangumi.mini.core_resource.resources.tracking_doing_count
import top.xihale.bangumi.mini.core_resource.resources.tracking_ep_all_watched
import top.xihale.bangumi.mini.core_resource.resources.tracking_vol_all_read
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingEvent
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.resetSize
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.text.StarColor
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodeGrid
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectTrackingBar
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_TYPE_PROGRESS_SUBJECT_ITEM = "CONTENT_TYPE_PROGRESS_SUBJECT_ITEM"

@Composable
fun TrackingPageScreen(
    @SubjectType subjectType: Int,
    items: SerializeList<ComposeHomeProgress>,
    onUiEvent: (TrackingEvent.UI) -> Unit,
    onActionEvent: (TrackingEvent.Action) -> Unit,
    onLongClickSubject: (ComposeSubject) -> Unit = {},
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = rememberScrollUpLazyListState(),
        contentPadding = PaddingValues(vertical = ContentMarginHalf / 2)
    ) {
        items(
            items = items,
            key = { it.subject.id },
            contentType = { CONTENT_TYPE_PROGRESS_SUBJECT_ITEM }
        ) { item ->
            val onClickSubject = remember(item.subject.id, onUiEvent) {
                {
                    SharedTransitionOrigins.selectSubject(item.subject.id)
                    onUiEvent(TrackingEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id)))
                }
            }
            val onLongClickSubjectItem = remember(item, onLongClickSubject) {
                {
                    onLongClickSubject(
                        item.subject.copy(
                            interest = item.interest,
                            episodes = item.eps,
                        )
                    )
                }
            }
            val onClickSubjectComments = remember(item.subject.id, onUiEvent) {
                { onUiEvent(TrackingEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id, selectedTab = SubjectDetailTab.RANT))) }
            }
            val onClickCreateTopic = remember(item.subject.id, onUiEvent) {
                { onUiEvent(TrackingEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id, selectedTab = SubjectDetailTab.TOPIC))) }
            }
            val onClickCreateBlog = remember(item.subject.id, onUiEvent) {
                { onUiEvent(TrackingEvent.UI.OnNavScreen(Screen.SubjectDetail(item.subject.id, selectedTab = SubjectDetailTab.BLOG))) }
            }
            val onUpdateCollect = remember(item.subject, onActionEvent) {
                { param: CollectionSubjectParam ->
                    onActionEvent(TrackingEvent.Action.OnUpdateSubjectCollection(item.subject, param))
                }
            }
            val onUpdateProgress = remember(item.subject, onActionEvent) {
                { param: CollectionSubjectProgressParam ->
                    onActionEvent(TrackingEvent.Action.OnUpdateSubjectProgress(item.subject, param))
                }
            }
            val onUpdateEpisode = remember(item.subject, onActionEvent) {
                { eps: List<ComposeEpisode>, type: Int ->
                    onActionEvent(TrackingEvent.Action.OnUpdateEpisode(item.subject, eps, type))
                }
            }
            TrackingPageItem(
                item = item,
                subjectType = subjectType,
                onClickSubject = onClickSubject,
                onLongClickSubject = onLongClickSubjectItem,
                onClickSubjectComments = onClickSubjectComments,
                onClickCreateTopic = onClickCreateTopic,
                onClickCreateBlog = onClickCreateBlog,
                onClickEpisode = {},
                onUpdateCollect = onUpdateCollect,
                onUpdateProgress = onUpdateProgress,
                onUpdateEpisode = onUpdateEpisode,
            )
        }
    }
}

@Composable
private fun TrackingPageItem(
    item: ComposeHomeProgress,
    onClickSubject: () -> Unit = {},
    onLongClickSubject: () -> Unit = {},
    onClickSubjectComments: () -> Unit = {},
    onClickCreateTopic: () -> Unit = {},
    onClickCreateBlog: () -> Unit = {},
    onClickEpisode: (ComposeEpisode) -> Unit = {},
    onUpdateEpisode: (List<ComposeEpisode>, Int) -> Unit = { _, _ -> },
    onUpdateProgress: (CollectionSubjectProgressParam) -> Unit = {},
    onUpdateCollect: (CollectionSubjectParam) -> Unit = {},
    subjectType: Int
) {
    val subject = item.subject

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMarginHalf, vertical = ContentMarginHalf / 2)
            .sharedContainerBounds(
                key = SharedTransitionKeys.subjectCard(subject.id),
                shape = MaterialTheme.shapes.large,
                enabled = subject.id > 0L,
            ),
        shape = MaterialTheme.shapes.large
    ) {
        ListItem(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClickSubject,
                    onLongClick = onLongClickSubject,
                )
                .padding(top = ContentMarginHalf / 2),
            leadingContent = {
                Box(
                    modifier = Modifier
                        .width(85.dp)
                        .aspectRatio(3 / 4f)
                ) {
                    StateImage(
                        modifier = Modifier
                            .matchParentSize()
                            .sharedCoverElement(
                                key = SharedTransitionKeys.subjectCover(subject.id),
                                enabled = subject.id > 0L,
                            ),
                        shape = MaterialTheme.shapes.small,
                        model = subject.images.displayMediumImage,
                    )

                    if (subject.rating.rank != 0) {
                        val rankNoPrefix = stringResource(Res.string.global_rank_no)
                        val rankBadgeText = remember(rankNoPrefix, subject.rating.rank) {
                            "$rankNoPrefix ${subject.rating.rank}"
                        }
                        Text(
                            modifier = Modifier
                                .padding(top = ContentMarginHalf)
                                .align(Alignment.TopStart)
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                    RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp),
                                )
                                .padding(ContentMarginHalf, 4.dp),
                            text = rankBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            },
            overlineContent = {
                val titleText = remember(subject.displayName, subject.rating.score) {
                    buildAnnotatedString {
                        append(subject.displayName)
                        if (subject.rating.score > 0) {
                            append(" ")
                            withStyle(SpanStyle(color = StarColor, fontWeight = FontWeight.Medium)) {
                                append(subject.rating.score.toFixed(1).toTrimString())
                            }
                        }
                    }
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            headlineContent = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = ContentMarginHalf / 2),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2)
                ) {
                    Text(
                        text = stringResource(Res.string.tracking_doing_count, subject.doing),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )

                    val doneActionText = CollectionType.string(subject.type, CollectionType.DONE)
                    val nextEp = item.interest.epStatus + 1
                    val nextVol = item.interest.volStatus + 1

                    val isEpCompleted = nextEp > subject.eps && subject.eps != 0
                    val isVolCompleted = nextVol > subject.volumes && subject.volumes != 0

                    // 动画或三次元
                    if (subject.type == SubjectType.ANIME || subject.type == SubjectType.REAL) {
                        val allWatchedText = stringResource(Res.string.tracking_ep_all_watched)
                        val epButtonText = remember(item.lastUnwatchedEp, allWatchedText, doneActionText) {
                            if (item.lastUnwatchedEp == ComposeEpisode.Empty) {
                                allWatchedText
                            } else {
                                "Ep.${item.lastUnwatchedEp.sortOrder.toTrimString()}$doneActionText"
                            }
                        }
                        SubjectTrackingBar(
                            modifier = Modifier.fillMaxWidth(),
                            status = item.interest.epStatus,
                            total = subject.eps,
                            button = epButtonText,
                            onClickIncrease = {
                                if (item.lastUnwatchedEp == ComposeEpisode.Empty) {
                                    onUpdateCollect(CollectionSubjectParam(type = CollectionType.DONE))
                                } else {
                                    onUpdateEpisode(listOf(item.lastUnwatchedEp), CollectionEpisodeType.DONE)
                                }
                            }
                        )
                    } else {
                        val allChapCompletedText = stringResource(Res.string.tracking_chap_all_completed)
                        val chapButtonText = remember(isEpCompleted, nextEp, allChapCompletedText, doneActionText) {
                            if (isEpCompleted) allChapCompletedText else "Chp.$nextEp$doneActionText"
                        }
                        val allVolReadText = stringResource(Res.string.tracking_vol_all_read)
                        val volButtonText = remember(isVolCompleted, nextVol, allVolReadText, doneActionText) {
                            if (isVolCompleted) allVolReadText else "Vol.$nextVol$doneActionText"
                        }
                        SubjectTrackingBar(
                            modifier = Modifier.fillMaxWidth(),
                            status = item.interest.epStatus,
                            total = subject.eps,
                            button = chapButtonText,
                            onInputChangeConfirm = {
                                onUpdateProgress(CollectionSubjectProgressParam(epStatus = it))
                            },
                            onClickIncrease = {
                                if (isEpCompleted) {
                                    onUpdateCollect(CollectionSubjectParam(type = CollectionType.DONE))
                                } else {
                                    onUpdateProgress(CollectionSubjectProgressParam(epStatus = nextEp))
                                }
                            }
                        )
                        SubjectTrackingBar(
                            modifier = Modifier.fillMaxWidth(),
                            status = item.interest.volStatus,
                            total = subject.volumes,
                            button = volButtonText,
                            onInputChangeConfirm = {
                                onUpdateProgress(CollectionSubjectProgressParam(volStatus = it))
                            },
                            onClickIncrease = {
                                if (isVolCompleted) {
                                    onUpdateCollect(CollectionSubjectParam(type = CollectionType.DONE))
                                } else {
                                    onUpdateProgress(CollectionSubjectProgressParam(volStatus = nextVol))
                                }
                            }
                        )
                    }
                }
            },
            supportingContent = {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .offset(x = (-4).dp),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                ) {
                    TextButton(
                        modifier = Modifier.resetSize(),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        onClick = onClickCreateTopic
                    ) {
                        Text(text = stringResource(Res.string.tracking_action_discuss))
                    }
                    TextButton(
                        modifier = Modifier.resetSize(),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        onClick = onClickSubjectComments,
                    ) {
                        Text(text = stringResource(Res.string.tracking_action_comment))
                    }
                    TextButton(
                        modifier = Modifier.resetSize(),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        onClick = onClickCreateBlog
                    ) {
                        Text(text = stringResource(Res.string.tracking_action_review))
                    }
                }
            }
        )

        if (subjectType != SubjectType.BOOK) EpisodeGrid(
            episodes = item.eps,
            maxRows = 1000,
            onEpisodeChange = onUpdateEpisode,
            onClickEpisode = onClickEpisode
        )
    }
}

@Composable
@Preview
private fun PreviewTrackingPageScreenContent() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        val dummyItems = persistentListOf(
            ComposeHomeProgress(
                subject = ComposeSubject(
                    id = 1,
                    nameCn = "测试动漫 1",
                    images = ComposeImages(common = "https://bgm.tv/img/no_icon_subject.png"),
                    rating = ComposeRating(score = 8.5, rank = 100),
                    doing = 1234,
                    type = SubjectType.ANIME,
                    eps = 24,
                    interest = ComposeSubjectInterest(epStatus = 12)
                ),
                lastUnwatchedEp = ComposeEpisode(sortOrder = 13.0)
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(
                    id = 2,
                    nameCn = "测试书籍 1",
                    images = ComposeImages(common = "https://bgm.tv/img/no_icon_subject.png"),
                    rating = ComposeRating(score = 7.2, rank = 500),
                    doing = 567,
                    type = SubjectType.BOOK,
                    eps = 50,
                    volumes = 5,
                    interest = ComposeSubjectInterest(epStatus = 10, volStatus = 1)
                )
            ),
            ComposeHomeProgress(
                subject = ComposeSubject(
                    id = 3,
                    nameCn = "测试游戏 1",
                    images = ComposeImages(common = "https://bgm.tv/img/no_icon_subject.png"),
                    rating = ComposeRating(score = 9.0, rank = 10),
                    doing = 8888,
                    type = SubjectType.GAME,
                    eps = 0,
                    interest = ComposeSubjectInterest(epStatus = 0)
                )
            )
        )

        TrackingPageScreen(
            subjectType = SubjectType.ANIME,
            items = dummyItems,
            onUiEvent = {},
            onActionEvent = {}
        )
    }
}
