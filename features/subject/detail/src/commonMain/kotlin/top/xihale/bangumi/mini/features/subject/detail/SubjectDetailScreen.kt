package top.xihale.bangumi.mini.features.subject.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.round
import top.xihale.bangumi.mini.shared.libnative.component.StatusBarIconAppearanceEffect
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.core.utils.toFixed
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_empty
import top.xihale.bangumi.mini.core_resource.resources.global_image
import top.xihale.bangumi.mini.core_resource.resources.global_rank_no
import top.xihale.bangumi.mini.core_resource.resources.ic_add_index
import top.xihale.bangumi.mini.core_resource.resources.subject_action_more
import top.xihale.bangumi.mini.core_resource.resources.subject_locked
import top.xihale.bangumi.mini.core_resource.resources.type_score_1
import top.xihale.bangumi.mini.core_resource.resources.type_score_10
import top.xihale.bangumi.mini.core_resource.resources.type_score_2
import top.xihale.bangumi.mini.core_resource.resources.type_score_3
import top.xihale.bangumi.mini.core_resource.resources.type_score_4
import top.xihale.bangumi.mini.core_resource.resources.type_score_5
import top.xihale.bangumi.mini.core_resource.resources.type_score_6
import top.xihale.bangumi.mini.core_resource.resources.type_score_7
import top.xihale.bangumi.mini.core_resource.resources.type_score_8
import top.xihale.bangumi.mini.core_resource.resources.type_score_9
import top.xihale.bangumi.mini.features.index.page.dialog.IndexDialog
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailViewModel
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailCharacterScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailChartScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailEpisodeScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailIndexScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailMainScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailPersonScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailPreviewScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailRantScreen
import top.xihale.bangumi.mini.features.subject.detail.page.SubjectDetailRelatedScreen
import top.xihale.bangumi.mini.features.subject.detail.page.blog.SubjectDetailBlogScreen
import top.xihale.bangumi.mini.features.subject.detail.page.topic.SubjectDetailTopicScreen
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.rememberInterceptEvent
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.IndexCatType
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.image.ImageColorState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.image.rememberImageColorState
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectCardRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.rememberSubjectOriginTag
import top.xihale.bangumi.mini.shared.ui.component.navigation.rememberSubjectPreviewSeed
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.component.space.BrushVerticalTransparentToHalfRed
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.platform.component.image.BlurImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState


@Composable
fun SubjectDetailRoute(
    viewModel: SubjectDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {
    }

    SubjectDetailScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SubjectDetailEvent.UI.OnNavUp -> onNavUp()
                is SubjectDetailEvent.UI.OnNavScreen -> onNavScreen(it.screen)
                else -> Unit
            }
        }
    )
}

@Composable
private fun SubjectDetailScreen(
    uiState: UiState<SubjectDetailState>,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val tabs = uiState.data.rememberTabs()
    val imageColorState = rememberImageColorState()
    val collapsingState = rememberCollapsingScaffoldState()
    val initialPage = remember(tabs, uiState.data.selectedTab) {
        tabs.indexOfFirst { it.type == uiState.data.selectedTab }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage) { tabs.size }

    LaunchedEffect(pagerState, collapsingState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collect { page ->
                if (page != 0) {
                    collapsingState.collapse()
                }
            }
    }

    val appDarkTheme = currentInDarkTheme()
    val isHeaderCollapsed by remember(collapsingState) {
        derivedStateOf { collapsingState.progress > 0.5f }
    }
    val useLightStatusBarIcons = if (isHeaderCollapsed) {
        appDarkTheme
    } else {
        imageColorState.contentColor == Color.White
    }
    StatusBarIconAppearanceEffect(
        useLightIcons = useLightStatusBarIcons,
        restoreUseLightIcons = appDarkTheme,
    )

    BgmCollapsingScaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        collapsingState = collapsingState,
        topBar = { progressProvider ->
            val surfaceColor = MaterialTheme.colorScheme.surface
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            val isCollapsed by remember(progressProvider) {
                derivedStateOf { progressProvider() > 0.5f }
            }
            val iconColor = if (isCollapsed) onSurfaceColor else imageColorState.contentColor
            BgmTopAppBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val alpha = progressProvider().coerceIn(0f, 1f)
                        if (alpha > 0f) {
                            drawRect(color = surfaceColor, alpha = alpha)
                        }
                    },
                titleContent = {
                    Text(
                        modifier = Modifier.graphicsLayer {
                            alpha = progressProvider().coerceIn(0f, 1f)
                        },
                        text = uiState.data.subject.displayName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = onSurfaceColor,
                    navigationIconContentColor = iconColor,
                    actionIconContentColor = iconColor.copy(alpha = 0.75f)
                ),
                actions = {
                    uiState.data.run {
                        val sheetDialogState = rememberSheetDialogState()
                        val sharedState = LocalSharedState.current
                        val actionHandler = LocalActionHandler.current

                        IndexDialog(
                            state = sheetDialogState,
                            target = remember(subject.id, subject.displayName) {
                                IndexCreateParam(
                                    cat = IndexCatType.SUBJECT,
                                    displayName = subject.displayName,
                                    sid = subject.id
                                )
                            }
                        )

                        IconButton(
                            onClick = {
                                if (sharedState.isLogin) sheetDialogState.show() else {
                                    onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.SignIn))
                                }
                            }
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_add_index),
                                contentDescription = stringResource(Res.string.subject_action_more),
                            )
                        }

                        DropMenuActionButton(
                            options = rememberButtonTypeMenu {
                                add(ButtonType.Netabare)
                                add(ButtonType.Share)
                                add(ButtonType.CopyLink)
                                add(ButtonType.CopyName)
                                if (uiState.data.subject.nameCn.isNotBlank()) add(ButtonType.CopyNameCn)
                                add(ButtonType.OpenInBrowser)
                            }
                        ) { item ->
                            when (item.type) {
                                ButtonType.Netabare -> actionHandler.openInBrowser("https://netaba.re/subject/$id")
                                ButtonType.Share -> actionHandler.shareContent(subject.shareUrl)
                                ButtonType.OpenInBrowser -> actionHandler.openInBrowser(subject.shareUrl)
                                ButtonType.CopyLink -> actionHandler.copyContent(subject.shareUrl)
                                ButtonType.CopyName -> actionHandler.copyContent(subject.name)
                                ButtonType.CopyNameCn -> actionHandler.copyContent(subject.nameCn)
                                else -> Unit
                            }
                        }
                    }
                },
                onNavigationClick = { onUiEvent(SubjectDetailEvent.UI.OnNavUp) }
            )
        },
        collapse = {
            uiState.data.run {
                SubjectDetailScreenHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(292.dp)
                        .background(MaterialTheme.colorScheme.surface),
                    insets = it,
                    state = this,
                    imageColorState = imageColorState,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent
                )
            }
        },
        content = { _ ->
            StateLayout(
                modifier = Modifier.fillMaxSize(),
                onRefresh = { onActionEvent(SubjectDetailEvent.Action.OnRefresh(it)) },
                uiState = uiState,
                loadingContent = { SubjectDetailLoadingSkeleton() },
            ) { state ->
                SubjectDetailScreenContent(
                    state = state,
                    pagerState = pagerState,
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent
                )
            }
        }
    )
}

@Composable
private fun SubjectDetailScreenHeader(
    modifier: Modifier,
    insets: PaddingValues,
    state: SubjectDetailState,
    imageColorState: ImageColorState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val previewSeed = rememberSubjectPreviewSeed(state.id)
    val isSkeleton = state.subject == ComposeSubject.Empty
    val seedCacheKey = previewSeed?.coverUrl?.takeIf { it.isNotBlank() }
    val coverModel = if (isSkeleton) {
        previewSeed?.coverUrl.orEmpty()
    } else {
        state.subject.images.displayMediumImage.ifBlank { previewSeed?.coverUrl.orEmpty() }
    }
    val previewOriginalUrl = state.subject.images.displayOriginalUrl
        .ifBlank { state.subject.images.displayLargeImage }
        .ifBlank { previewSeed?.coverUrl.orEmpty() }
    val displayTitle = state.subject.displayName.ifBlank { previewSeed?.title.orEmpty() }
    val displayRank = if (state.subject.rating.rank > 0) state.subject.rating.rank else previewSeed?.rank ?: 0
    val coverShape = MaterialTheme.shapes.medium
    val starColor = MaterialTheme.semanticColors.starGold

    Box(modifier = modifier) {
        BlurImage(
            modifier = Modifier.matchParentSize(),
            model = coverModel,
            contentScale = ContentScale.FillBounds,
            filterQuality = FilterQuality.Low,
            contentDescription = displayTitle,
            androidSampling = 2f,
            placeholderMemoryCacheKey = seedCacheKey,
            onState = imageColorState.onImageState
        )

        val surfaceColor = MaterialTheme.colorScheme.surface
        val hasCover = coverModel.isNotBlank()
        val targetScrimColor = if (imageColorState.contentColor == Color.White) {
            Color.Black
        } else {
            Color.White
        }
        val headerScrimColor by animateColorAsState(
            targetValue = if (hasCover) targetScrimColor else surfaceColor,
            animationSpec = tween(durationMillis = 220),
            label = "SubjectHeaderScrim",
        )
        val headerContentColor by animateColorAsState(
            targetValue = imageColorState.contentColor,
            animationSpec = tween(durationMillis = 220),
            label = "SubjectHeaderContentColor",
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to headerScrimColor.copy(alpha = if (hasCover) 0.28f else 0f),
                        0.6f to headerScrimColor.copy(alpha = if (hasCover) 0.44f else 0f),
                        1f to headerScrimColor.copy(alpha = if (hasCover) 0.56f else 0f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            surfaceColor,
                        ),
                    ),
                ),
        )

        CompositionLocalProvider(LocalContentColor provides headerContentColor) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(insets)
            ) {
                Box(
                    modifier = Modifier
                        .padding(
                            top = ContentMarginHalf,
                            bottom = ContentMargin,
                            start = ContentMargin,
                            end = ContentMarginHalf
                        )
                        .fillMaxHeight()
                        .aspectRatio(3 / 4f)
                        .sharedCoverElement(
                            key = SharedTransitionKeys.subjectCover(state.id, rememberSubjectOriginTag(state.id)),
                            shape = coverShape,
                            enabled = state.id > 0L,
                        )
                        .clickable(enabled = previewOriginalUrl.isNotBlank()) {
                            onUiEvent(SubjectDetailEvent.UI.OnNavScreen(Screen.PreviewMain(previewOriginalUrl)))
                        },
                ) {
                    StateImage(
                        modifier = Modifier.matchParentSize(),
                        shape = coverShape,
                        contentScale = ContentScale.Crop,
                        model = coverModel,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentDescription = stringResource(Res.string.global_image),
                        placeholderMemoryCacheKey = seedCacheKey,
                        sharedBoundsKey = previewOriginalUrl.takeIf { it.isNotBlank() },
                        trackImageSource = previewOriginalUrl.isNotBlank(),
                        sourceCornerRadius = 14.dp,
                    )

                    // 左上角简洁排名角标
                    if (!isSkeleton && displayRank > 0) {
                        Text(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = 10.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(
                                        topEnd = 4.dp,
                                        bottomEnd = 4.dp,
                                    ),
                                )
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            text = "${stringResource(Res.string.global_rank_no)} $displayRank",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                        )
                    }

                    // 锁定
                    if (state.subject.locked) Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(
                                BrushVerticalTransparentToHalfRed,
                                MaterialTheme.shapes.small.copy(
                                    topStart = CornerSize(0.dp),
                                    topEnd = CornerSize(0.dp)
                                )
                            )
                            .padding(bottom = ContentMarginHalf, top = ContentMargin * 2)
                            .padding(horizontal = ContentMarginHalf),
                        text = stringResource(Res.string.subject_locked),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onError,
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(
                            top = ContentMarginHalf,
                            bottom = ContentMargin,
                            start = ContentMarginHalf,
                            end = ContentMargin
                        ),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                ) {
                    if (isSkeleton && displayTitle.isBlank()) {
                        Spacer(modifier = Modifier.height(ContentMarginHalf / 2))
                        SkeletonLine(height = 22.dp, fraction = 0.82f)
                        SkeletonLine(height = 16.dp, fraction = 0.56f)
                        SkeletonLine(height = 12.dp, fraction = 0.42f)
                        Spacer(modifier = Modifier.weight(1f))
                        SkeletonBox(
                            modifier = Modifier
                                .height(32.dp)
                                .fillMaxWidth(0.32f),
                            shape = MaterialTheme.shapes.small,
                        )
                    } else {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isSkeleton && state.subject.name.isNotBlank()
                            && state.subject.displayName != state.subject.name
                        ) Text(
                            modifier = Modifier.basicMarquee(),
                            text = state.subject.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalContentColor.current.copy(alpha = 0.72f),
                            maxLines = 1,
                        )
                        if (isSkeleton) {
                            Spacer(modifier = Modifier.height(16.dp))
                        } else {
                            val metaBase = state.subject.rememberDisplayDateAndType()
                            if (metaBase.isNotBlank()) {
                                Text(
                                    text = metaBase,
                                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                                    color = LocalContentColor.current.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.MiddleEllipsis,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))

                        // 评分：醒目暖金等宽大字号数字配合轻量评级文案
                        if (!isSkeleton && state.subject.rating.score > 0) {
                            val scoreValueText = state.subject.rating.score.toFixed(1).toString()
                            val scoreLabelRes = when (round(state.subject.rating.score).toInt()) {
                                1 -> Res.string.type_score_1
                                2 -> Res.string.type_score_2
                                3 -> Res.string.type_score_3
                                4 -> Res.string.type_score_4
                                5 -> Res.string.type_score_5
                                6 -> Res.string.type_score_6
                                7 -> Res.string.type_score_7
                                8 -> Res.string.type_score_8
                                9 -> Res.string.type_score_9
                                10 -> Res.string.type_score_10
                                else -> Res.string.global_empty
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                            ) {
                                Text(
                                    text = scoreValueText,
                                    style = MaterialTheme.typography.displaySmall.tabularNums().copy(
                                        fontSize = 32.sp,
                                        lineHeight = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = starColor,
                                    maxLines = 1,
                                )
                                if (scoreLabelRes != Res.string.global_empty) {
                                    Text(
                                        modifier = Modifier.padding(bottom = 4.dp),
                                        text = stringResource(scoreLabelRes),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = starColor.copy(alpha = 0.9f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else if (isSkeleton && (previewSeed?.score ?: 0f) > 0f) {
                            Text(
                                text = (previewSeed?.score ?: 0f).toDouble().toFixed(1).toString(),
                                style = MaterialTheme.typography.displaySmall.tabularNums().copy(
                                    fontSize = 32.sp,
                                    lineHeight = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = starColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubjectDetailScreenContent(
    state: SubjectDetailState,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val tabs = state.rememberTabs()
    val scope = rememberCoroutineScope()

    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        pagerState = pagerState,
        tabs = tabs,
    ) {
        when (tabs[it].type) {
            SubjectDetailTab.OVERVIEW -> SubjectDetailMainScreen(
                state = state,
                onUiEvent = rememberInterceptEvent(onUiEvent) { event ->
                    if (event is SubjectDetailEvent.UI.OnSelectedPageType) {
                        val targetIndex = tabs.indexOfFirst { tab -> tab.type == event.tab }
                        if (targetIndex >= 0) {
                            scope.launch { pagerState.animateScrollToPage(targetIndex) }
                        }
                    }
                    false
                },
                onActionEvent = onActionEvent
            )

            SubjectDetailTab.PREVIEW -> SubjectDetailPreviewScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            SubjectDetailTab.RANT -> SubjectDetailRantScreen(
                subjectId = state.id,
                subjectType = state.subject.type,
                onUiEvent = onUiEvent,
            )

            SubjectDetailTab.TOPIC -> SubjectDetailTopicScreen(
                subjectId = state.id,
                onUiEvent = onUiEvent,
            )

            SubjectDetailTab.BLOG -> SubjectDetailBlogScreen(
                subjectId = state.id,
                onUiEvent = onUiEvent,
            )

            SubjectDetailTab.EPISODE -> SubjectDetailEpisodeScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            SubjectDetailTab.CHARACTER -> SubjectDetailCharacterScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            SubjectDetailTab.PERSON -> SubjectDetailPersonScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            SubjectDetailTab.CHART -> SubjectDetailChartScreen(
                state = state
            )

            SubjectDetailTab.INDEX -> SubjectDetailIndexScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            SubjectDetailTab.RELATED -> SubjectDetailRelatedScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )
        }
    }
}


/**
 * 条目详情页加载期间的静态骨架占位，与标签页及概览页各区块排版对齐。
 */
@Composable
private fun SubjectDetailLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = zenContentBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        SkeletonChipRow(
            count = 5,
            chipWidth = 56.dp,
            chipHeight = 28.dp,
            contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SkeletonSectionHeader(
                titleWidth = 72.dp,
                showTrailing = true,
                trailingWidth = 40.dp,
                contentPadding = PaddingValues(0.dp),
            )
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = MaterialTheme.shapes.small,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            SkeletonSectionHeader(
                titleWidth = 64.dp,
                showTrailing = false,
                contentPadding = PaddingValues(0.dp),
            )
            SkeletonLine(height = 14.dp, fraction = 0.96f)
            SkeletonLine(height = 14.dp, fraction = 0.90f)
            SkeletonLine(height = 14.dp, fraction = 0.68f)
        }
        SkeletonChipRow(
            count = 6,
            chipWidth = 58.dp,
            chipHeight = 28.dp,
        )
        SkeletonSectionHeader(
            titleWidth = 88.dp,
            showTrailing = true,
            trailingWidth = 40.dp,
        )
        SkeletonSubjectCardRow(count = 4)
    }
}

@Composable
@Preview
private fun PreviewSubjectDetailScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        SubjectDetailScreen(
            uiState = UiState(
                SubjectDetailState(1)
            ),
            onUiEvent = { },
            onActionEvent = {}
        )
    }
}
