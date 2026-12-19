@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.xiaoyv.bangumi.features.main.tab.home.page

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.calendar_today_title
import com.xiaoyv.bangumi.core_resource.resources.calendar_tomorrow_title
import com.xiaoyv.bangumi.core_resource.resources.global_rank
import com.xiaoyv.bangumi.core_resource.resources.subject_home_calendar
import com.xiaoyv.bangumi.features.main.tab.home.business.HomeEvent
import com.xiaoyv.bangumi.features.main.tab.home.business.HomeState
import com.xiaoyv.bangumi.shared.core.mvi.PageStatus
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.types.FeatureType
import com.xiaoyv.bangumi.shared.core.types.SubjectSortBrowserType
import com.xiaoyv.bangumi.shared.core.types.SubjectType
import com.xiaoyv.bangumi.shared.core.utils.clickWithoutRipped
import com.xiaoyv.bangumi.shared.data.manager.shared.currentSettings
import com.xiaoyv.bangumi.shared.core.utils.serialization.SerializeList
import com.xiaoyv.bangumi.shared.data.model.request.list.subject.SubjectBrowserBody
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeHomeSection
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeHomepageCard
import com.xiaoyv.bangumi.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import com.xiaoyv.bangumi.shared.ui.component.image.InfoImage
import com.xiaoyv.bangumi.shared.ui.component.layout.LocalCollapsingPullRefresh
import com.xiaoyv.bangumi.shared.ui.component.layout.adaptive.AdaptiveGrid
import com.xiaoyv.bangumi.shared.ui.component.layout.refresh.PullToRefreshBox
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpLazyListState
import com.xiaoyv.bangumi.shared.ui.component.space.LayoutGridWidth
import com.xiaoyv.bangumi.shared.ui.component.text.SectionTitle
import com.xiaoyv.bangumi.shared.ui.composition.TabTokens.mainHomeActions
import com.xiaoyv.bangumi.shared.ui.composition.TabTokens.resolveHomeActionColumns
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.view.subject.LocalSubjectQuickCollect
import com.xiaoyv.bangumi.shared.ui.view.subject.SubjectCardItem
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_TYPE_BANNER = "CONTENT_TYPE_BANNER"
private const val CONTENT_TYPE_ACTION = "CONTENT_TYPE_ACTION"
private const val CONTENT_TYPE_CALENDAR = "CONTENT_TYPE_CALENDAR"
private const val CONTENT_TYPE_CALENDAR_ITEM = "CONTENT_TYPE_CALENDAR_ITEM"
private const val CONTENT_TYPE_OVERVIEW = "CONTENT_TYPE_OVERVIEW"
private const val CONTENT_TYPE_OVERVIEW_ITEM = "CONTENT_TYPE_OVERVIEW_ITEM"


@Composable
fun HomeMainScreen(
    uiState: UiState<HomeState>,
    onUiEvent: (HomeEvent.UI) -> Unit,
    onActionEvent: (HomeEvent.Action) -> Unit,
) {
    var isRefreshing by rememberSaveable { mutableStateOf(false) }
    val pullRefreshState = rememberPullToRefreshState()

    LaunchedEffect(uiState.status) {
        if (uiState.status !is PageStatus.Loading) isRefreshing = false
    }

    val state = uiState.data
    PullToRefreshBox(
        modifier = Modifier.fillMaxSize(),
        state = pullRefreshState,
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            onActionEvent(HomeEvent.Action.OnRefresh(false))
        },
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
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            item(key = CONTENT_TYPE_BANNER, contentType = CONTENT_TYPE_BANNER) {
                HomeMainBanner(
                    hotSubjects = state.hotSubjects,
                    onUiEvent = onUiEvent,
                )
            }
            item(key = CONTENT_TYPE_ACTION, contentType = CONTENT_TYPE_ACTION) {
                HomeMainAction(onUiEvent = onUiEvent)
            }
            item(key = CONTENT_TYPE_CALENDAR, contentType = CONTENT_TYPE_CALENDAR) {
                HomeMainCalendar(
                    todayCalendar = state.todayCalendar,
                    todayTotal = state.todayTotal,
                    tomorrowCalendar = state.tomorrowCalendar,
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
    if (hotSubjects.isEmpty()) return
    val carouselState = rememberCarouselState { hotSubjects.size }
    HorizontalCenteredHeroCarousel(
        modifier = Modifier.fillMaxWidth()
            .padding(top = ContentMarginHalf)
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
        val quickCollect = LocalSubjectQuickCollect.current
        InfoImage(
            modifier = Modifier.fillMaxSize().maskClip(MaterialTheme.shapes.medium),
            model = subject.images.displayMediumImage,
            text = subject.displayName,
            textMaxLines = 1,
            textStyle = MaterialTheme.typography.bodySmall.copy(
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            ),
            textAutoSize = null,
            shape = MaterialTheme.shapes.medium,
            contentScale = ContentScale.Crop,
            onClick = {
                onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(subject.id)))
            },
            onLongClick = { quickCollect(subject) },
        )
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
                    MaterialTheme.shapes.medium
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

@Composable
fun HomeMainCalendar(
    todayCalendar: SerializeList<ComposeHomeSection>,
    todayTotal: Int,
    tomorrowCalendar: SerializeList<ComposeHomeSection>,
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            text = stringResource(Res.string.calendar_today_title),
            onClick = {
                onUiEvent(HomeEvent.UI.OnNavScreen(Screen.Calendar(true)))
            }
        )

        Text(
            modifier = Modifier.padding(horizontal = ContentMargin),
            text = stringResource(
                Res.string.subject_home_calendar,
                todayCalendar.size,
                todayTotal
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                SubjectCardItem(
                    modifier = Modifier.width(LayoutGridWidth),
                    display = remember(it.subject) { ComposeSubjectRelation(it.subject) },
                    maxLine = 1,
                    onClick = { onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id))) },
                )
            }
        }

        Spacer(modifier = Modifier.height(ContentMarginHalf))

        SectionTitle(
            modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            text = stringResource(Res.string.calendar_tomorrow_title),
            onClick = {
                onUiEvent(HomeEvent.UI.OnNavScreen(Screen.Calendar(false)))
            }
        )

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
                SubjectCardItem(
                    modifier = Modifier.width(LayoutGridWidth),
                    display = remember(it.subject) { ComposeSubjectRelation(it.subject) },
                    maxLine = 1,
                    onClick = { onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(it.subject.id))) },
                )
            }
        }
    }
}

@Composable
fun HomeMainOverview(
    entity: ComposeHomepageCard,
    onUiEvent: (HomeEvent.UI) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            modifier = Modifier.padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            text = entity.title,
            onClick = {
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
            }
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
                SubjectCardItem(
                    modifier = Modifier.width(LayoutGridWidth),
                    display = remember(it) { ComposeSubjectRelation(it) },
                    maxLine = 1,
                    onClick = { onUiEvent(HomeEvent.UI.OnNavScreen(Screen.SubjectDetail(it.id))) },
                )
            }
        }
    }
}
