@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package top.xihale.bangumi.mini.features.main.tab.home.page

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.calendar_today_title
import top.xihale.bangumi.mini.core_resource.resources.calendar_tomorrow_title
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_more
import top.xihale.bangumi.mini.core_resource.resources.global_rank
import top.xihale.bangumi.mini.core_resource.resources.subject_home_calendar
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeEvent
import top.xihale.bangumi.mini.features.main.tab.home.business.HomeState
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomepageCard
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.layout.LocalCollapsingPullRefresh
import top.xihale.bangumi.mini.shared.ui.component.layout.adaptive.AdaptiveGrid
import top.xihale.bangumi.mini.shared.ui.component.layout.refresh.PullToRefreshBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.RefreshErrorBanner
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectCardRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.resolveDismissedStateRefreshError
import top.xihale.bangumi.mini.shared.ui.component.layout.state.resolveVisibleStateRefreshError
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.SubjectPreviewSeed
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfBlack
import top.xihale.bangumi.mini.shared.ui.component.space.LayoutGridWidth
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.mainHomeActions
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.resolveHomeActionColumns
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectQuickCollectButton
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectCardItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionHeader
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_TYPE_REFRESH_ERROR = "CONTENT_TYPE_REFRESH_ERROR"
private const val CONTENT_TYPE_BANNER = "CONTENT_TYPE_BANNER"
private const val CONTENT_TYPE_ACTION = "CONTENT_TYPE_ACTION"
private const val CONTENT_TYPE_CALENDAR_TODAY = "CONTENT_TYPE_CALENDAR_TODAY"
private const val CONTENT_TYPE_CALENDAR_TOMORROW = "CONTENT_TYPE_CALENDAR_TOMORROW"
private const val CONTENT_TYPE_CALENDAR_ITEM = "CONTENT_TYPE_CALENDAR_ITEM"
private const val CONTENT_TYPE_OVERVIEW = "CONTENT_TYPE_OVERVIEW"
private const val CONTENT_TYPE_OVERVIEW_ITEM = "CONTENT_TYPE_OVERVIEW_ITEM"
private val BannerSkeletonWeights = listOf(0.55f, 1f, 1f, 0.55f)


@Composable
fun HomeMainScreen(
    uiState: UiState<HomeState>,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    var dismissedRefreshError by remember { mutableStateOf<PageStatus.Error?>(null) }
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(uiState.status, uiState.revision) {
        if (uiState.status !is PageStatus.Loading) isRefreshing = false
        dismissedRefreshError = resolveDismissedStateRefreshError(
            status = uiState.status,
            dismissedError = dismissedRefreshError,
        )
    }

    val state = uiState.data
    val visibleRefreshError = resolveVisibleStateRefreshError(
        status = uiState.status,
        hasContent = state.hasLocalContent,
        dismissedError = dismissedRefreshError,
    )
    val triggerPullRefresh = {
        dismissedRefreshError = null
        isRefreshing = true
        onActionEvent(HomeEvent.Action.OnRefresh(false))
    }

    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = triggerPullRefresh,
        enabled = LocalCollapsingPullRefresh.current,
        indicator = {
            Indicator(
                modifier = Modifier.align(Alignment.TopCenter),
                isRefreshing = isRefreshing,
                state = pullRefreshState,
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = rememberScrollUpLazyListState(),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            if (visibleRefreshError != null) {
                item(key = CONTENT_TYPE_REFRESH_ERROR, contentType = CONTENT_TYPE_REFRESH_ERROR) {
                    RefreshErrorBanner(
                        uiError = visibleRefreshError.uiError,
                        onRetry = triggerPullRefresh,
                        onDismiss = { dismissedRefreshError = visibleRefreshError },
                    )
                }
            }
            item(key = CONTENT_TYPE_BANNER, contentType = CONTENT_TYPE_BANNER) {
                HomeMainBanner(
                    hotSubjects = state.hotSubjects,
                    onUiEvent = onUiEvent,
                )
            }
            item(key = CONTENT_TYPE_ACTION, contentType = CONTENT_TYPE_ACTION) {
                HomeMainAction(onUiEvent = onUiEvent)
            }
            item(key = CONTENT_TYPE_CALENDAR_TODAY, contentType = CONTENT_TYPE_CALENDAR_TODAY) {
                HomeMainCalendarToday(
                    todayCalendar = state.todayCalendar,
                    todayTotal = state.todayTotal,
                    isEmpty = state.todayCalendar.isEmpty() && state.tomorrowCalendar.isEmpty(),
                    onUiEvent = onUiEvent,
                )
            }
            item(key = CONTENT_TYPE_CALENDAR_TOMORROW, contentType = CONTENT_TYPE_CALENDAR_TOMORROW) {
                HomeMainCalendarTomorrow(
                    tomorrowCalendar = state.tomorrowCalendar,
                    isEmpty = state.todayCalendar.isEmpty() && state.tomorrowCalendar.isEmpty(),
                    onUiEvent = onUiEvent,
                )
            }

            items(
                items = state.sections,
                contentType = { CONTENT_TYPE_OVERVIEW },
                key = { it.type }
            ) {
                HomeMainOverview(
                    entity = it,
                    onUiEvent = onUiEvent,
                )
            }
        }
    }
}

@Composable
fun HomeMainBanner(
    hotSubjects: SerializeList<ComposeSubjectRelation>,
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    if (hotSubjects.isEmpty()) {
        HomeMainBannerSkeleton()
        return
    }
    val carouselState = rememberCarouselState { hotSubjects.size }
    val quickCollect = LocalSubjectQuickCollect.current
    val heroShape = MaterialTheme.shapes.medium
    HorizontalCenteredHeroCarousel(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        state = carouselState,
        preferredItemWidth = LayoutGridWidth,
        itemSpacing = ContentMarginHalf,
        flingBehavior = CarouselDefaults.multiBrowseFlingBehavior(
            state = carouselState,
            snapAnimationSpec = spring(stiffness = Spring.StiffnessLow)
        ),
        contentPadding = PaddingValues(horizontal = ContentMargin),
    ) { index ->
        val subject = hotSubjects[index].subject
        val originTag = "home_banner_$index"
        InfoImage(
            modifier = Modifier
                .fillMaxSize()
                .sharedContainerBounds(
                    key = SharedTransitionKeys.subjectCard(subject.id, originTag),
                    shape = heroShape,
                    enabled = subject.id > 0L,
                )
                .maskClip(heroShape)
                .sharedCoverElement(
                    key = SharedTransitionKeys.subjectCover(subject.id, originTag),
                    shape = heroShape,
                    enabled = subject.id > 0L,
                ),
            model = subject.images.displayMediumImage,
            text = null,
            shape = heroShape,
            contentScale = ContentScale.Crop,
            onClick = remember(subject, originTag, onUiEvent) {
                {
                    SharedTransitionOrigins.selectSubject(
                        subjectId = subject.id,
                        originTag = originTag,
                        seed = SubjectPreviewSeed(
                            id = subject.id,
                            title = subject.displayName,
                            coverUrl = subject.images.displayMediumImage,
                            score = subject.rating.score.toFloat(),
                            rank = subject.rating.rank,
                        ),
                    )
                    onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(subject.id)))
                }
            },
            onLongClick = remember(subject, quickCollect) {
                { quickCollect(subject) }
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val maxSize = carouselItemDrawInfo.maxSize
                        val ratio = if (maxSize > 0f) carouselItemDrawInfo.size / maxSize else 1f
                        // 卡片被压缩至 72% 宽度以下时平滑淡出标题与快捷收藏图标，避免侧边窄卡片出现裁切
                        alpha = ((ratio - 0.56f) / 0.16f).coerceIn(0f, 1f)
                    }
                    .background(BrushVerticalTransparentToHalfBlack)
                    .padding(horizontal = ContentMarginHalf)
                    .padding(bottom = ContentMarginHalf, top = ContentMarginHalf * 3)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = subject.displayName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                SubjectQuickCollectButton(
                    subject = subject,
                    iconSize = 16.dp,
                    tint = Color.White.copy(alpha = 0.88f),
                )
            }
        }
    }
}

@Composable
fun HomeMainAction(
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val settings = currentSettings()
    val actions = remember(settings.homeTab.homeActions) {
        val actionMap = mainHomeActions.associateBy { it.type }
        settings.homeTab.homeActions.mapNotNull { actionMap[it] }
    }

    if (actions.isEmpty()) return

    val columns = resolveHomeActionColumns(actions.size)
    val iconContainerSize = when {
        columns <= 3 -> 60.dp
        columns == 4 -> 56.dp
        else -> 48.dp
    }
    val iconSize = iconContainerSize / 2

    AdaptiveGrid(
        minColumnWidth = 48.dp,
        fixedColumnCount = columns,
        horizontalSpacing = ContentMarginHalf,
        verticalSpacing = ContentMarginHalf,
        modifier = Modifier
            .fillMaxWidth()
            .padding(ContentMargin),
    ) {
        actions.forEach {
            val label = stringResource(it.label)

            HomeActionItem(
                icon = it.icon,
                label = label,
                iconContainerSize = iconContainerSize,
                iconSize = iconSize,
                onClick = {
                    when (it.type) {
                        FeatureType.TYPE_SUBJECT_BROWSER -> onUiEvent(
                            HomeEvent.UI.OnNavScreen(Screen.SubjectBrowser())
                        )

                        FeatureType.TYPE_TAG -> onUiEvent(HomeEvent.UI.OnNavScreen(Screen.TagDetail()))
                        FeatureType.TYPE_SCHEDULE -> onUiEvent(
                            HomeEvent.UI.OnNavScreen(Screen.Calendar(true))
                        )

                        FeatureType.TYPE_RANK -> scope.launch {
                            onUiEvent(
                                HomeEvent.UI.OnNavScreen(
                                    Screen.SubjectBrowser(
                                        body = SubjectBrowserBody(
                                            sort = SubjectSortBrowserType.RANK,
                                            subjectType = SubjectType.ANIME,
                                            hideSortFilter = true
                                        ),
                                        title = getString(Res.string.global_rank),
                                    )
                                )
                            )
                        }

                        FeatureType.TYPE_TRACKING -> onUiEvent(HomeEvent.UI.OnNavScreen(Screen.Tracking))
                        FeatureType.TYPE_TIMELINE -> onUiEvent(HomeEvent.UI.OnNavScreen(Screen.Timeline))
                        FeatureType.TYPE_SMS -> onUiEvent(HomeEvent.UI.OnNavScreen(Screen.MessageMain))
                        else -> Unit
                    }
                },
            )
        }
    }
}


@Composable
private fun HomeActionItem(
    icon: DrawableResource,
    label: String,
    iconContainerSize: androidx.compose.ui.unit.Dp,
    iconSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickWithoutRipped(onClick = onClick)
            .padding(vertical = ContentMarginHalf),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Box(
            modifier = Modifier
                .size(iconContainerSize)
                .background(
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.shapes.medium,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 首页今日放送区块。与明日放送拆分为独立的 `LazyColumn` 项，避免滚动时在同一帧测量两个横向列表。
 *
 * @param todayCalendar 今日放送条目列表。
 * @param todayTotal 今日放送关注总人数。
 * @param isEmpty 今日与明日数据是否均为空（用于决定是否展示骨架占位）。
 * @param onUiEvent 首页界面事件回调。
 */
@Composable
private fun HomeMainCalendarToday(
    todayCalendar: SerializeList<ComposeHomeSection>,
    todayTotal: Int,
    isEmpty: Boolean,
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.calendar_today_title),
            actionText = stringResource(Res.string.global_all),
            onActionClick = remember(onUiEvent) {
                { onUiEvent(HomeEvent.UI.OnNavScreen(Screen.Calendar(true))) }
            },
        )

        if (isEmpty) {
            SkeletonBox(
                modifier = Modifier
                    .padding(horizontal = ContentMargin)
                    .width(168.dp)
                    .height(12.dp),
                shape = MaterialTheme.shapes.extraSmall,
            )
            SkeletonSubjectCardRow(
                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                spacing = ContentMargin,
            )
            return@Column
        }

        Text(
            modifier = Modifier.padding(horizontal = ContentMargin),
            text = stringResource(
                Res.string.subject_home_calendar,
                todayCalendar.size,
                todayTotal
            ),
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(ContentMargin, ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            items(
                items = todayCalendar,
                key = { it.subject.id },
                contentType = { CONTENT_TYPE_CALENDAR_ITEM }
            ) {
                val originTag = "home_today"
                SubjectCardItem(
                    modifier = Modifier
                        .width(LayoutGridWidth)
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(it.subject.id, originTag),
                            shape = MaterialTheme.shapes.medium,
                            enabled = it.subject.id > 0L,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(it.subject.id, originTag),
                        shape = MaterialTheme.shapes.medium,
                        enabled = it.subject.id > 0L,
                    ),
                    display = remember(it.subject) { ComposeSubjectRelation(it.subject) },
                    maxLine = 1,
                    onClick = remember(it.subject, originTag, onUiEvent) {
                        {
                            SharedTransitionOrigins.selectSubject(
                                subjectId = it.subject.id,
                                originTag = originTag,
                                seed = SubjectPreviewSeed(
                                    id = it.subject.id,
                                    title = it.subject.displayName,
                                    coverUrl = it.subject.images.displayMediumImage,
                                    score = it.subject.rating.score.toFloat(),
                                    rank = it.subject.rating.rank,
                                ),
                            )
                            onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id)))
                        }
                    },
                )
            }
        }
    }
}

/**
 * 首页明日放送区块。作为独立的 `LazyColumn` 项按需组合与回收，降低首页滑动首帧开销。
 *
 * @param tomorrowCalendar 明日放送条目列表。
 * @param isEmpty 今日与明日数据是否均为空（用于决定是否展示骨架占位）。
 * @param onUiEvent 首页界面事件回调。
 */
@Composable
private fun HomeMainCalendarTomorrow(
    tomorrowCalendar: SerializeList<ComposeHomeSection>,
    isEmpty: Boolean,
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        ZenSectionHeader(
            title = stringResource(Res.string.calendar_tomorrow_title),
            actionText = stringResource(Res.string.global_all),
            onActionClick = remember(onUiEvent) {
                { onUiEvent(HomeEvent.UI.OnNavScreen(Screen.Calendar(false))) }
            },
        )

        if (isEmpty) {
            SkeletonSubjectCardRow(
                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                spacing = ContentMargin,
            )
            return@Column
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(ContentMargin, ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            items(
                tomorrowCalendar,
                key = { it.subject.id },
                contentType = { CONTENT_TYPE_CALENDAR_ITEM }
            ) {
                val originTag = "home_tomorrow"
                SubjectCardItem(
                    modifier = Modifier
                        .width(LayoutGridWidth)
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(it.subject.id, originTag),
                            shape = MaterialTheme.shapes.medium,
                            enabled = it.subject.id > 0L,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(it.subject.id, originTag),
                        shape = MaterialTheme.shapes.medium,
                        enabled = it.subject.id > 0L,
                    ),
                    display = remember(it.subject) { ComposeSubjectRelation(it.subject) },
                    maxLine = 1,
                    onClick = remember(it.subject, originTag, onUiEvent) {
                        {
                            SharedTransitionOrigins.selectSubject(
                                subjectId = it.subject.id,
                                originTag = originTag,
                                seed = SubjectPreviewSeed(
                                    id = it.subject.id,
                                    title = it.subject.displayName,
                                    coverUrl = it.subject.images.displayMediumImage,
                                    score = it.subject.rating.score.toFloat(),
                                    rank = it.subject.rating.rank,
                                ),
                            )
                            onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id)))
                        }
                    },
                )
            }
        }
    }
}

/**
 * 首页顶部轮播区的静态骨架占位，保持卡片高度、间距、圆角及居中轮播视觉节奏与 [HomeMainBanner] 一致。
 */
@Composable
private fun HomeMainBannerSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = ContentMarginHalf)
            .padding(horizontal = ContentMargin)
            .height(176.dp),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        BannerSkeletonWeights.forEachIndexed { index, weight ->
            Box(
                modifier = Modifier
                    .weight(weight)
                    .fillMaxHeight(),
            ) {
                SkeletonBox(
                    modifier = Modifier.fillMaxSize(),
                    shape = MaterialTheme.shapes.medium,
                )
                if (index == 1 || index == 2) {
                    SkeletonLine(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(ContentMarginHalf),
                        height = 12.dp,
                        fraction = 0.7f,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    )
                }
            }
        }
    }
}

@Composable
fun HomeMainOverview(
    entity: ComposeHomepageCard,
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        ZenSectionHeader(
            title = entity.title,
            actionText = stringResource(Res.string.global_more),
            onActionClick = {
                // 跳转注目的条目流量
                onUiEvent(
                    HomeEvent.UI.OnNavScreen(
                        Screen.SubjectBrowser(
                            body = SubjectBrowserBody(
                                subjectType = entity.type,
                                sort = SubjectSortBrowserType.TRENDS,
                                hideDateFilter = true
                            )
                        )
                    )
                )
            },
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(ContentMargin, ContentMarginHalf),
            horizontalArrangement = Arrangement.spacedBy(ContentMargin)
        ) {
            items(
                entity.subjects,
                key = { it.id },
                contentType = { CONTENT_TYPE_OVERVIEW_ITEM }
            ) {
                val originTag = "home_overview_${entity.type}"
                SubjectCardItem(
                    modifier = Modifier
                        .width(LayoutGridWidth)
                        .sharedContainerBounds(
                            key = SharedTransitionKeys.subjectCard(it.id, originTag),
                            shape = MaterialTheme.shapes.medium,
                            enabled = it.id > 0L,
                        ),
                    coverModifier = Modifier.sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(it.id, originTag),
                        shape = MaterialTheme.shapes.medium,
                        enabled = it.id > 0L,
                    ),
                    display = remember(it) { ComposeSubjectRelation(it) },
                    maxLine = 1,
                    onClick = remember(it, originTag, onUiEvent) {
                        {
                            SharedTransitionOrigins.selectSubject(
                                subjectId = it.id,
                                originTag = originTag,
                                seed = SubjectPreviewSeed(
                                    id = it.id,
                                    title = it.displayName,
                                    coverUrl = it.images.displayMediumImage,
                                    score = it.rating.score.toFloat(),
                                    rank = it.rating.rank,
                                ),
                            )
                            onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(it.id)))
                        }
                    },
                )
            }
        }
    }
}
