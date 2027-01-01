package top.xihale.bangumi.mini.features.main.tab.tracking.page

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_done
import top.xihale.bangumi.mini.core_resource.resources.ic_action_more_vert
import top.xihale.bangumi.mini.core_resource.resources.ic_align_top
import top.xihale.bangumi.mini.core_resource.resources.ic_collect_to
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_browse
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_schedule
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_unit_ep
import top.xihale.bangumi.mini.core_resource.resources.subject_book_progress_unit_vol
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_mark_played
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_pin
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_quick_collect
import top.xihale.bangumi.mini.core_resource.resources.tracking_action_unpin
import top.xihale.bangumi.mini.core_resource.resources.tracking_airing_today
import top.xihale.bangumi.mini.core_resource.resources.tracking_doing_count
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_all_action
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_all_subtitle
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_all_title
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_anime_action
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_anime_subtitle
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_anime_title
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_book_action
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_book_subtitle
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_book_title
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_game_action
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_game_subtitle
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_game_title
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_real_action
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_real_subtitle
import top.xihale.bangumi.mini.core_resource.resources.tracking_empty_real_title
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_empty
import top.xihale.bangumi.mini.core_resource.resources.tracking_filter_reset
import top.xihale.bangumi.mini.core_resource.resources.tracking_game_unrated
import top.xihale.bangumi.mini.core_resource.resources.tracking_game_user_rating
import top.xihale.bangumi.mini.core_resource.resources.tracking_increase_ep_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_increase_vol_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_more_actions_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_pinned_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_playing_count
import top.xihale.bangumi.mini.core_resource.resources.tracking_slide_hint_book
import top.xihale.bangumi.mini.core_resource.resources.tracking_slide_hint_dismiss_cd
import top.xihale.bangumi.mini.core_resource.resources.tracking_slide_hint_ep
import top.xihale.bangumi.mini.features.main.tab.tracking.business.ComposeTrackingCardProjection
import top.xihale.bangumi.mini.features.main.tab.tracking.business.TrackingEvent
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeRating
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectInterest
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodeGrid
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectQuickTrackingBar
import top.xihale.bangumi.mini.shared.ui.view.subject.buildBookSlideOptions
import top.xihale.bangumi.mini.shared.ui.view.subject.clampBookProgress
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenControlDefaults
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

private const val CONTENT_TYPE_PROGRESS_SUBJECT_ITEM = "CONTENT_TYPE_PROGRESS_SUBJECT_ITEM"
private const val TRACKING_EPISODE_COLLAPSED_ROWS = 2
private val TrackingItemSpacing = 24.dp
private val TrackingCoverWidth = 72.dp
private val TrackingEpisodeMinSize = 40.dp
private val TrackingEpisodeSpacing = 6.dp

/**
 * 追番页内容区的离散状态分桶，用于驱动 `Crossfade` 并在列表更新时保留滚动状态。
 */
internal enum class TrackingPageState {
    FILTER_EMPTY,
    CATEGORY_EMPTY,
    CONTENT,
}

/**
 * 根据追番列表是否为空及筛选状态解析页面展示分桶。
 *
 * @param isEmpty 当前追番列表是否为空。
 * @param hasActiveFilters 当前是否存在生效中的筛选条件。
 */
internal fun resolveTrackingPageState(
    isEmpty: Boolean,
    hasActiveFilters: Boolean,
): TrackingPageState = when {
    isEmpty && hasActiveFilters -> TrackingPageState.FILTER_EMPTY
    isEmpty -> TrackingPageState.CATEGORY_EMPTY
    else -> TrackingPageState.CONTENT
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TrackingPageScreen(
    @SubjectType subjectType: Int,
    items: SerializeList<ComposeHomeProgress>,
    onUiEvent: (TrackingEvent.UI) -> Unit,
    onActionEvent: (TrackingEvent.Action) -> Unit,
    cardProjections: ImmutableMap<Long, ComposeTrackingCardProjection> = persistentMapOf(),
    pinnedSubjectIds: Set<Long> = emptySet(),
    showSlideHint: Boolean = false,
    onDismissSlideHint: () -> Unit = {},
    hasActiveFilters: Boolean = false,
    onClearFilters: () -> Unit = {},
    onLongClickSubject: (ComposeSubject) -> Unit = {},
) {
    val pageState = resolveTrackingPageState(
        isEmpty = items.isEmpty(),
        hasActiveFilters = hasActiveFilters,
    )

    Crossfade(
        targetState = pageState,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "trackingPageState",
    ) { targetState ->
        when (targetState) {
            TrackingPageState.FILTER_EMPTY -> {
                TrackingFilterEmptyState(
                    onClearFilters = onClearFilters,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            TrackingPageState.CATEGORY_EMPTY -> {
                TrackingCategoryEmptyState(
                    subjectType = subjectType,
                    onAction = {
                        onUiEvent(TrackingEvent.UI.OnNavScreen(trackingEmptyStateDestination(subjectType)))
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            TrackingPageState.CONTENT -> {
                val onClickEpisode: (ComposeEpisode) -> Unit = remember(onUiEvent) {
                    { episode ->
                        trackingEpisodeDetailDestination(episode)?.let { destination ->
                            onUiEvent(TrackingEvent.UI.OnNavScreen(destination))
                        }
                    }
                }

                val slideHintIndex = remember(items) {
                    items.indexOfFirst { it.subject.type != SubjectType.GAME }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = rememberScrollUpLazyListState(),
                    contentPadding = PaddingValues(
                        start = ContentMargin,
                        end = ContentMargin,
                        top = ContentMargin,
                        bottom = zenContentBottomPadding(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(TrackingItemSpacing),
                ) {
                    itemsIndexed(
                        items = items,
                        key = { _, item -> item.subject.id },
                        contentType = { _, _ -> CONTENT_TYPE_PROGRESS_SUBJECT_ITEM }
                    ) { index, item ->
                        val isPinned = item.subject.id in pinnedSubjectIds
                        val onClickSubject = remember(item.subject, onUiEvent) {
                            {
                                SharedTransitionOrigins.selectSubject(
                                    subject = item.subject,
                                    coverUrl = item.subject.images.displaySmallImage,
                                )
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
                        val onTogglePin = remember(item.subject.id, onActionEvent) {
                            {
                                onActionEvent(TrackingEvent.Action.OnTogglePinSubject(item.subject.id))
                            }
                        }
                        val onScheduleEpisodeProgress = remember(item.subject, onActionEvent) {
                            { eps: List<ComposeEpisode>, targetLabel: String ->
                                onActionEvent(TrackingEvent.Action.OnScheduleEpisodeProgress(item.subject, eps, targetLabel))
                            }
                        }
                        val onScheduleSubjectProgress = remember(item.subject, onActionEvent) {
                            { param: CollectionSubjectProgressParam, targetLabel: String, isVolume: Boolean ->
                                onActionEvent(
                                    TrackingEvent.Action.OnScheduleSubjectProgress(
                                        subject = item.subject,
                                        param = param,
                                        targetLabel = targetLabel,
                                        isVolume = isVolume,
                                    )
                                )
                            }
                        }
                        val onUpdateEpisode = remember(item.subject, onActionEvent) {
                            { eps: List<ComposeEpisode>, type: Int ->
                                onActionEvent(TrackingEvent.Action.OnUpdateEpisode(item.subject, eps, type))
                            }
                        }
                        val onMarkSubjectDone = remember(item, onActionEvent) {
                            {
                                onActionEvent(
                                    TrackingEvent.Action.OnRequestMarkSubjectDone(
                                        subject = item.subject.copy(
                                            interest = item.interest,
                                            episodes = item.eps,
                                        ),
                                    )
                                )
                            }
                        }
                        TrackingPageItem(
                            modifier = Modifier.animateItem(),
                            item = item,
                            projection = cardProjections[item.subject.id] ?: ComposeTrackingCardProjection.Empty,
                            isPinned = isPinned,
                            showSlideHint = showSlideHint && slideHintIndex >= 0 && index == slideHintIndex,
                            onDismissSlideHint = onDismissSlideHint,
                            onTogglePin = onTogglePin,
                            onClickSubject = onClickSubject,
                            onLongClickSubject = onLongClickSubjectItem,
                            onClickEpisode = onClickEpisode,
                            onScheduleEpisodeProgress = onScheduleEpisodeProgress,
                            onScheduleSubjectProgress = onScheduleSubjectProgress,
                            onUpdateEpisode = onUpdateEpisode,
                            onMarkSubjectDone = onMarkSubjectDone,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 根据追番进度分类解析空态 CTA 的目标页面：动画跳转每日放送，全部、书籍、三次元与游戏跳转对应分类的条目浏览。
 */
internal fun trackingEmptyStateDestination(@SubjectType subjectType: Int): Screen = when (subjectType) {
    SubjectType.ANIME -> Screen.Calendar(true)
    else -> Screen.SubjectBrowser(
        body = SubjectBrowserBody(
            subjectType = subjectType,
            sort = SubjectSortBrowserType.TRENDS,
        ),
    )
}

/**
 * 根据剧集解析追番页剧集讨论详情的目标路由；无效剧集 ID 返回 null 以拦截跳转。
 *
 * @param episode 被点击的剧集数据。
 */
internal fun trackingEpisodeDetailDestination(episode: ComposeEpisode): Screen.EpisodeDetail? =
    if (episode.id > 0L) Screen.EpisodeDetail(episode.id) else null

private data class TrackingEmptyCopy(
    val title: org.jetbrains.compose.resources.StringResource,
    val subtitle: org.jetbrains.compose.resources.StringResource,
    val action: org.jetbrains.compose.resources.StringResource,
    val icon: org.jetbrains.compose.resources.DrawableResource,
)

/**
 * 某分类下尚无在看/在读条目时的引导空态，复用 [ZenEmptyState] 并提供直接跳转放送表或条目浏览的入口。
 *
 * @param subjectType 当前分页对应的条目分类。
 * @param onAction 点击主引导按钮的回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingCategoryEmptyState(
    @SubjectType subjectType: Int,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = when (subjectType) {
        SubjectType.UNKNOWN -> TrackingEmptyCopy(
            title = Res.string.tracking_empty_all_title,
            subtitle = Res.string.tracking_empty_all_subtitle,
            action = Res.string.tracking_empty_all_action,
            icon = Res.drawable.ic_nav_browse,
        )
        SubjectType.BOOK -> TrackingEmptyCopy(
            title = Res.string.tracking_empty_book_title,
            subtitle = Res.string.tracking_empty_book_subtitle,
            action = Res.string.tracking_empty_book_action,
            icon = Res.drawable.ic_nav_browse,
        )
        SubjectType.REAL -> TrackingEmptyCopy(
            title = Res.string.tracking_empty_real_title,
            subtitle = Res.string.tracking_empty_real_subtitle,
            action = Res.string.tracking_empty_real_action,
            icon = Res.drawable.ic_nav_browse,
        )
        SubjectType.GAME -> TrackingEmptyCopy(
            title = Res.string.tracking_empty_game_title,
            subtitle = Res.string.tracking_empty_game_subtitle,
            action = Res.string.tracking_empty_game_action,
            icon = Res.drawable.ic_nav_browse,
        )
        else -> TrackingEmptyCopy(
            title = Res.string.tracking_empty_anime_title,
            subtitle = Res.string.tracking_empty_anime_subtitle,
            action = Res.string.tracking_empty_anime_action,
            icon = Res.drawable.ic_nav_schedule,
        )
    }

    ZenEmptyState(
        title = stringResource(copy.title),
        subtitle = stringResource(copy.subtitle),
        icon = copy.icon,
        actionText = stringResource(copy.action),
        onAction = onAction,
        modifier = modifier.padding(bottom = zenContentBottomPadding()),
    )
}

/**
 * 筛选条件未命中任何条目时的空态提示，提供一键重置筛选按钮。
 *
 * @param onClearFilters 点击重置筛选按钮的回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingFilterEmptyState(
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(
            start = ContentMargin,
            end = ContentMargin,
            bottom = zenContentBottomPadding(),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(ContentMargin),
        ) {
            Text(
                text = stringResource(Res.string.tracking_filter_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onClearFilters) {
                Text(
                    text = stringResource(Res.string.tracking_filter_reset),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * 无边框开放画布上的单条追番进度条目，仅保留封面、标题、内联元数据、快速 `+` 进度条
 * 以及默认折叠为双行的剧集网格。
 *
 * @param item 当前追番进度条目数据。
 * @param projection 后台预计算的追番卡片投影。
 * @param isPinned 当前条目是否已置顶。
 * @param showSlideHint 是否在当前条目进度条下方展示一次性长按滑动提示。
 * @param onDismissSlideHint 关闭长按滑动提示或完成一次滑动选择后自动隐藏的回调。
 * @param onTogglePin 切换当前条目置顶状态的回调。
 * @param onClickSubject 点击条目封面或标题的回调。
 * @param onLongClickSubject 长按条目封面或标题的回调。
 * @param onClickEpisode 点击剧集格子的回调。
 * @param onUpdateEpisode 通过剧集格子直接更新剧集状态的回调。
 * @param onScheduleEpisodeProgress 通过 `+` 按钮或长按滑动预约提交剧集进度的回调。
 * @param onScheduleSubjectProgress 通过 `+` 按钮或长按滑动预约提交书籍章节/卷数进度的回调。
 * @param onMarkSubjectDone 全部进度完成后点击勾号按钮将条目移至已看的回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingPageItem(
    item: ComposeHomeProgress,
    modifier: Modifier = Modifier,
    projection: ComposeTrackingCardProjection = ComposeTrackingCardProjection.Empty,
    isPinned: Boolean = false,
    showSlideHint: Boolean = false,
    onDismissSlideHint: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    onClickSubject: () -> Unit = {},
    onLongClickSubject: () -> Unit = {},
    onClickEpisode: (ComposeEpisode) -> Unit = {},
    onUpdateEpisode: (List<ComposeEpisode>, Int) -> Unit = { _, _ -> },
    onScheduleEpisodeProgress: (List<ComposeEpisode>, String) -> Unit = { _, _ -> },
    onScheduleSubjectProgress: (CollectionSubjectProgressParam, String, Boolean) -> Unit = { _, _, _ -> },
    onMarkSubjectDone: () -> Unit = {},
) {
    val subject = item.subject
    val isEpisodic = subject.type == SubjectType.ANIME || subject.type == SubjectType.REAL

    Column(
        modifier = modifier
                   .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin),
            verticalAlignment = Alignment.Top,
        ) {
            ZenUnobstructedCover(
                modifier = Modifier
                    .width(TrackingCoverWidth)
                    .sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(subject.id),
                        enabled = subject.id > 0L,
                    )
                    .combinedClickable(
                        onClick = onClickSubject,
                        onLongClick = onLongClickSubject,
                    ),
                model = subject.images.displaySmallImage,
                contentDescription = subject.displayName,
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .combinedClickable(
                                onClick = onClickSubject,
                                onLongClick = onLongClickSubject,
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = subject.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TrackingMetadataLine(
                            subjectType = subject.type,
                            score = subject.rating.score,
                            rank = subject.rating.rank,
                            doingCount = subject.doing,
                            todayOnAir = item.todayOnAir && isEpisodic,
                            isPinned = isPinned,
                        )
                    }
                    TrackingCardOverflowButton(
                        isPinned = isPinned,
                        onTogglePin = onTogglePin,
                        onQuickCollect = onLongClickSubject,
                    )
                }

                when (subject.type) {
                    SubjectType.ANIME, SubjectType.REAL -> {
                        val unwatchedEps = projection.unwatchedEps
                        val airedCount = projection.airedMainCount
                        val slideOptions = projection.slideOptions
                        val canIncrease = unwatchedEps.isNotEmpty()
                        SubjectQuickTrackingBar(
                            modifier = Modifier.fillMaxWidth(),
                            status = item.interest.epStatus,
                            total = subject.eps,
                            airedCount = airedCount,
                            slideOptions = slideOptions,
                            canIncrease = canIncrease,
                            onClickComplete = onMarkSubjectDone,
                            increaseContentDescription = stringResource(Res.string.tracking_increase_ep_cd),
                            onClickIncrease = {
                                val firstEp = unwatchedEps.firstOrNull()
                                if (firstEp != null) {
                                    onScheduleEpisodeProgress(listOf(firstEp), firstEp.sortOrder.toTrimString())
                                }
                            },
                            onSelectOption = { option ->
                                val selectedEps = unwatchedEps.take(option.value)
                                if (selectedEps.isNotEmpty()) {
                                    onDismissSlideHint()
                                    onScheduleEpisodeProgress(selectedEps, option.label)
                                }
                            },
                        )
                    }

                    SubjectType.GAME -> {
                        TrackingGameCardActions(
                            interest = item.interest,
                            onQuickCollect = onLongClickSubject,
                            onMarkPlayed = onMarkSubjectDone,
                        )
                    }

                    else -> {
                        val epStatus = item.interest.epStatus
                        val nextEp = epStatus + 1
                        val epSlideOptions = remember(epStatus, subject.eps) {
                            buildBookSlideOptions(status = epStatus, total = subject.eps)
                        }
                        val canIncreaseEp = subject.eps == 0 || epStatus < subject.eps
                        SubjectQuickTrackingBar(
                            modifier = Modifier.fillMaxWidth(),
                            status = epStatus,
                            total = subject.eps,
                            slideOptions = epSlideOptions,
                            canIncrease = canIncreaseEp,
                            onClickComplete = onMarkSubjectDone,
                            prefixLabel = stringResource(Res.string.subject_book_progress_unit_ep),
                            increaseContentDescription = stringResource(Res.string.tracking_increase_ep_cd),
                            onInputChangeConfirm = { target ->
                                val safeTarget = clampBookProgress(target = target, total = subject.eps)
                                onScheduleSubjectProgress(
                                    CollectionSubjectProgressParam(epStatus = safeTarget),
                                    safeTarget.toString(),
                                    false,
                                )
                            },
                            onClickIncrease = {
                                if (canIncreaseEp) {
                                    onScheduleSubjectProgress(
                                        CollectionSubjectProgressParam(epStatus = nextEp),
                                        nextEp.toString(),
                                        false,
                                    )
                                }
                            },
                            onSelectOption = { option ->
                                onDismissSlideHint()
                                onScheduleSubjectProgress(
                                    CollectionSubjectProgressParam(epStatus = option.value),
                                    option.label,
                                    false,
                                )
                            },
                        )

                        val volStatus = item.interest.volStatus
                        val nextVol = volStatus + 1
                        val volSlideOptions = remember(volStatus, subject.volumes) {
                            buildBookSlideOptions(status = volStatus, total = subject.volumes)
                        }
                        val canIncreaseVol = subject.volumes == 0 || volStatus < subject.volumes
                        SubjectQuickTrackingBar(
                            modifier = Modifier.fillMaxWidth(),
                            status = volStatus,
                            total = subject.volumes,
                            slideOptions = volSlideOptions,
                            canIncrease = canIncreaseVol,
                            onClickComplete = onMarkSubjectDone,
                            prefixLabel = stringResource(Res.string.subject_book_progress_unit_vol),
                            increaseContentDescription = stringResource(Res.string.tracking_increase_vol_cd),
                            onInputChangeConfirm = { target ->
                                val safeTarget = clampBookProgress(target = target, total = subject.volumes)
                                onScheduleSubjectProgress(
                                    CollectionSubjectProgressParam(volStatus = safeTarget),
                                    safeTarget.toString(),
                                    true,
                                )
                            },
                            onClickIncrease = {
                                if (canIncreaseVol) {
                                    onScheduleSubjectProgress(
                                        CollectionSubjectProgressParam(volStatus = nextVol),
                                        nextVol.toString(),
                                        true,
                                    )
                                }
                            },
                            onSelectOption = { option ->
                                onDismissSlideHint()
                                onScheduleSubjectProgress(
                                    CollectionSubjectProgressParam(volStatus = option.value),
                                    option.label,
                                    true,
                                )
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSlideHint && subject.type != SubjectType.GAME,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            TrackingSlideHintPill(
                subjectType = subject.type,
                onDismiss = onDismissSlideHint,
            )
        }

        if (isEpisodic && item.eps.isNotEmpty()) {
            EpisodeGrid(
                episodes = item.eps,
                nextToWatchKey = projection.nextToWatchKey,
                minItemSize = TrackingEpisodeMinSize,
                maxRows = 1000,
                collapsedRows = TRACKING_EPISODE_COLLAPSED_ROWS,
                verticalSpacing = TrackingEpisodeSpacing,
                horizontalSpacing = TrackingEpisodeSpacing,
                onEpisodeChange = onUpdateEpisode,
                onClickEpisode = onClickEpisode,
                contentPadding = PaddingValues(top = 2.dp),
            )
        }
    }
}

/**
 * 非分集游戏条目的专属摘要与快捷操作区：展示个人评分或游玩状态、可选短评摘要，
 * 以及「修改收藏」与「标记玩过」两个 Zen 风格轻量操作按钮。
 *
 * @param interest 当前用户的游戏收藏状态。
 * @param onQuickCollect 打开快捷修改收藏弹窗的回调。
 * @param onMarkPlayed 将游戏直接标记为「玩过」（[CollectionType.DONE]）的回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingGameCardActions(
    interest: ComposeSubjectInterest,
    onQuickCollect: () -> Unit,
    onMarkPlayed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusType = interest.type.takeIf { it != CollectionType.UNKNOWN } ?: CollectionType.DOING
    val statusLabel = CollectionType.string(SubjectType.GAME, statusType)
    val ratingLabel = if (interest.rate > 0) {
        stringResource(Res.string.tracking_game_user_rating, interest.rate)
    } else {
        stringResource(Res.string.tracking_game_unrated)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Text(
                text = ratingLabel,
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                color = if (interest.rate > 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val trimmedComment = interest.comment.trim()
        if (trimmedComment.isNotEmpty()) {
            Text(
                text = trimmedComment,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onQuickCollect,
                shape = ZenControlDefaults.shape(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(ZenControlDefaults.BorderWidth, ZenControlDefaults.borderColor()),
            ) {
                Row(
                    modifier = Modifier
                        .height(ZenControlDefaults.Height)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_collect_to),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(Res.string.tracking_action_quick_collect),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }

            Surface(
                onClick = onMarkPlayed,
                shape = ZenControlDefaults.shape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                border = BorderStroke(ZenControlDefaults.BorderWidth, ZenControlDefaults.activeBorderColor()),
            ) {
                Row(
                    modifier = Modifier
                        .height(ZenControlDefaults.Height)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_action_done),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(Res.string.tracking_action_mark_played),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 追番进度首条进度条下方的一次性内联提示胶囊，引导用户长按 `+` 上下滑动批量推进进度。
 *
 * @param subjectType 当前条目类型，用于区分话数与书籍章节/卷数文案。
 * @param onDismiss 点击关闭按钮时的回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun TrackingSlideHintPill(
    @SubjectType subjectType: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hintText = stringResource(
        if (subjectType == SubjectType.BOOK) {
            Res.string.tracking_slide_hint_book
        } else {
            Res.string.tracking_slide_hint_ep
        },
    )
    val dismissCd = stringResource(Res.string.tracking_slide_hint_dismiss_cd)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = hintText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClickLabel = dismissCd,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(14.dp),
                imageVector = vectorResource(Res.drawable.ic_action_close),
                contentDescription = dismissCd,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 追番卡片右上角紧凑更多操作按钮，提供置顶/取消置顶与快捷修改收藏入口。
 *
 * @param isPinned 当前条目是否已置顶。
 * @param onTogglePin 切换置顶状态回调。
 * @param onQuickCollect 打开快捷修改收藏弹窗回调。
 */
@Composable
private fun TrackingCardOverflowButton(
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onQuickCollect: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable { expanded = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_action_more_vert),
                contentDescription = stringResource(Res.string.tracking_more_actions_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(
                            if (isPinned) Res.string.tracking_action_unpin else Res.string.tracking_action_pin,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_align_top),
                        contentDescription = null,
                        tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = {
                    expanded = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(Res.string.tracking_action_quick_collect),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_collect_to),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                },
                onClick = {
                    expanded = false
                    onQuickCollect()
                },
            )
        }
    }
}

/**
 * 单行轻量条目元数据，展示置顶标识、今日放送徽标以及评分、排名与在看人数。
 *
 * @param score 条目评分，大于 `0` 时显示。
 * @param rank 条目排名，非 `0` 时显示。
 * @param doingCount 在看人数。
 * @param todayOnAir 今日是否有新集放送。
 * @param isPinned 当前条目是否处于置顶状态。
 */
@Composable
private fun TrackingMetadataLine(
    @SubjectType subjectType: Int,
    score: Double,
    rank: Int,
    doingCount: Int,
    todayOnAir: Boolean = false,
    isPinned: Boolean = false,
) {
    val doingText = if (subjectType == SubjectType.GAME) {
        if (doingCount > 0) stringResource(Res.string.tracking_playing_count, doingCount) else ""
    } else {
        stringResource(Res.string.tracking_doing_count, doingCount)
    }
    val primaryTextColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val metaText = remember(score, rank, doingText, primaryTextColor, mutedColor) {
        buildAnnotatedString {
            var hasSegment = false
            if (score > 0) {
                withStyle(SpanStyle(color = primaryTextColor, fontWeight = FontWeight.Medium)) {
                    append("★ ${score.toFixed(1).toTrimString()}")
                }
                hasSegment = true
            }
            if (rank != 0) {
                if (hasSegment) {
                    withStyle(SpanStyle(color = mutedColor)) { append(" · ") }
                }
                withStyle(SpanStyle(color = mutedColor)) { append("#$rank") }
                hasSegment = true
            }
            if (doingText.isNotEmpty()) {
                if (hasSegment) {
                    withStyle(SpanStyle(color = mutedColor)) { append(" · ") }
                }
                withStyle(SpanStyle(color = mutedColor)) { append(doingText) }
            }
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isPinned) {
            Icon(
                imageVector = vectorResource(Res.drawable.ic_align_top),
                contentDescription = stringResource(Res.string.tracking_pinned_cd),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp),
            )
        }
        if (todayOnAir) {
            Text(
                text = stringResource(Res.string.tracking_airing_today),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        Text(
            modifier = Modifier.weight(1f, fill = false),
            text = metaText,
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
