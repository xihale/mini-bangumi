package top.xihale.bangumi.mini.features.mono.detail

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_image
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_add
import top.xihale.bangumi.mini.core_resource.resources.ic_action_bookmark_added
import top.xihale.bangumi.mini.core_resource.resources.ic_action_create
import top.xihale.bangumi.mini.core_resource.resources.subject_action_more
import top.xihale.bangumi.mini.features.index.page.dialog.IndexDialog
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailViewModel
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailAlbumScreen
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailCastsScreen
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailCollabsScreen
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailCollectionsScreen
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailIndexScreen
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailMainScreen
import top.xihale.bangumi.mini.features.mono.detail.page.MonoDetailWorksScreen
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.rememberInterceptEvent
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.core.types.IndexCatType
import top.xihale.bangumi.mini.shared.core.types.MonoDetailTab
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.libnative.component.StatusBarIconAppearanceEffect
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.image.ImageColorState
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.image.rememberImageColorState
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmCollapsingScaffold
import top.xihale.bangumi.mini.shared.ui.component.layout.rememberCollapsingScaffoldState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonChipRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSubjectCardRow
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.rememberMonoOriginTag
import top.xihale.bangumi.mini.shared.ui.component.navigation.rememberMonoPreviewSeed
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmTabHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.platform.component.image.BlurImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun MonoDetailRoute(
    viewModel: MonoDetailViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {

    }

    MonoDetailScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is MonoDetailEvent.UI.OnNavUp -> onNavUp()
                is MonoDetailEvent.UI.OnNavScreen -> onNavScreen(it.screen)
                else -> Unit
            }
        },
    )
}

@Composable
private fun MonoDetailScreen(
    uiState: UiState<MonoDetailState>,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    val imageColorState = rememberImageColorState()
    val collapsingState = rememberCollapsingScaffoldState()
    val tabs = uiState.data.rememberTabs()
    val pagerState = rememberPagerState { tabs.size }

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
                        text = uiState.data.mono.displayName,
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
                        val actionHandler = LocalActionHandler.current
                        val sharedState = LocalSharedState.current
                        val sheetDialogState = rememberSheetDialogState()

                        IndexDialog(
                            state = sheetDialogState,
                            target = remember(mono) {
                                IndexCreateParam(
                                    cat = if (type == MonoType.PERSON) IndexCatType.PERSON else IndexCatType.CHARACTER,
                                    displayName = mono.displayName,
                                    sid = mono.id
                                )
                            }
                        )

                        IconButton(
                            onClick = {
                                onUiEvent(
                                    MonoDetailEvent.UI.OnNavScreen(
                                        Screen.PublishMain(
                                            type = if (type == MonoType.PERSON) PublishPostType.COMMENT_PERSON else PublishPostType.COMMENT_CHARACTER,
                                            publishAttachId = mono.id.toString()
                                        )
                                    )
                                )
                            }
                        ) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_action_create),
                                contentDescription = stringResource(Res.string.subject_action_more)
                            )
                        }


                        IconButton(onClick = { onActionEvent(MonoDetailEvent.Action.OnToggleBookmarkMono) }) {
                            Icon(
                                imageVector = if (mono.collectedAt > 0) vectorResource(Res.drawable.ic_action_bookmark_added) else vectorResource(Res.drawable.ic_action_bookmark_add),
                                contentDescription = stringResource(Res.string.global_image),
                                tint = if (mono.collectedAt > 0) MaterialTheme.semanticColors.starGold else LocalContentColor.current
                            )
                        }

                        DropMenuActionButton(
                            options = rememberButtonTypeMenu {
                                add(ButtonType.AddToIndex)
                                add(ButtonType.Share)
                                add(ButtonType.CopyLink)
                                add(ButtonType.OpenInBrowser)
                            }
                        ) { item ->
                            when (item.type) {
                                ButtonType.AddToIndex -> {
                                    if (sharedState.isLogin) sheetDialogState.show() else {
                                        onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.SignIn))
                                    }
                                }

                                ButtonType.Share -> actionHandler.shareContent(mono.shareUrl(type))
                                ButtonType.OpenInBrowser -> actionHandler.openInBrowser(mono.shareUrl(type))
                                ButtonType.CopyLink -> actionHandler.copyContent(mono.shareUrl(type))
                                else -> Unit
                            }
                        }
                    }
                },
                onNavigationClick = { onUiEvent(MonoDetailEvent.UI.OnNavUp) }
            )
        },
        collapse = {
            uiState.data.run {
                MonoDetailScreenHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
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
                onRefresh = { onActionEvent(MonoDetailEvent.Action.OnRefresh(it)) },
                uiState = uiState,
                loadingContent = { MonoDetailLoadingSkeleton() },
            ) { state ->
                MonoDetailScreenContent(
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
private fun MonoDetailScreenHeader(
    modifier: Modifier,
    insets: PaddingValues,
    state: MonoDetailState,
    imageColorState: ImageColorState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    val previewSeed = rememberMonoPreviewSeed(state.id, state.type.toString())
    val isSkeleton = state.mono == ComposeMono.Empty
    val seedCacheKey = previewSeed?.avatarUrl?.takeIf { it.isNotBlank() }
    val avatarModel = if (isSkeleton) {
        previewSeed?.avatarUrl.orEmpty()
    } else {
        state.mono.images.displayMediumImage.ifBlank { previewSeed?.avatarUrl.orEmpty() }
    }
    val displayName = state.mono.displayName.ifBlank { previewSeed?.name.orEmpty() }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val hasAvatar = avatarModel.isNotBlank()
    val targetScrimColor = if (imageColorState.contentColor == Color.White) {
        Color.Black
    } else {
        Color.White
    }
    val headerScrimColor by animateColorAsState(
        targetValue = if (hasAvatar) targetScrimColor else surfaceColor,
        animationSpec = tween(durationMillis = 220),
        label = "MonoHeaderScrim",
    )
    val headerContentColor by animateColorAsState(
        targetValue = imageColorState.contentColor,
        animationSpec = tween(durationMillis = 220),
        label = "MonoHeaderContentColor",
    )

    Box(modifier = modifier) {
        BlurImage(
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.FillBounds,
            model = avatarModel,
            contentDescription = displayName,
            placeholderMemoryCacheKey = seedCacheKey,
            onState = imageColorState.onImageState
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to headerScrimColor.copy(alpha = if (hasAvatar) 0.24f else 0f),
                        1f to headerScrimColor.copy(alpha = if (hasAvatar) 0.44f else 0f),
                    ),
                ),
        )

        CompositionLocalProvider(
            LocalContentColor provides headerContentColor
        ) {
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(insets)
            ) {
                val monoOriginalUrl = state.mono.images.displayOriginalUrl
                    .ifBlank { state.mono.images.displayLargeImage }
                    .ifBlank { previewSeed?.avatarUrl.orEmpty() }
                val monoShape = MaterialTheme.shapes.medium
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
                            key = SharedTransitionKeys.monoAvatar(state.id, state.type.toString(), rememberMonoOriginTag(state.id, state.type.toString())),
                            shape = monoShape,
                            enabled = state.id > 0L,
                        )
                        .clickable(enabled = monoOriginalUrl.isNotBlank()) {
                            onUiEvent(MonoDetailEvent.UI.OnNavScreen(Screen.PreviewMain(monoOriginalUrl)))
                        },
                ) {
                    StateImage(
                        modifier = Modifier.matchParentSize(),
                        shape = monoShape,
                        model = avatarModel,
                        alignment = Alignment.TopCenter,
                        contentDescription = stringResource(Res.string.global_image),
                        placeholderMemoryCacheKey = seedCacheKey,
                        sharedBoundsKey = monoOriginalUrl.takeIf { it.isNotBlank() },
                        trackImageSource = monoOriginalUrl.isNotBlank(),
                        sourceCornerRadius = 14.dp,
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
                    if (isSkeleton && displayName.isBlank()) {
                        Spacer(modifier = Modifier.height(ContentMarginHalf / 2))
                        SkeletonLine(height = 22.dp, fraction = 0.78f)
                        SkeletonLine(height = 16.dp, fraction = 0.54f)
                        SkeletonLine(height = 12.dp, fraction = 0.40f)
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            modifier = Modifier.basicMarquee(),
                            text = state.mono.name,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                        )

                        // 职业
                        Text(
                            text = "",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalContentColor.current.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.MiddleEllipsis,
                        )

                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoDetailScreenContent(
    state: MonoDetailState,
    pagerState: androidx.compose.foundation.pager.PagerState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    val tabs = state.rememberTabs()
    val scope = rememberCoroutineScope()

    BgmTabHorizontalPager(
        modifier = Modifier.fillMaxSize(),
        pagerState = pagerState,
        tabs = tabs,
    ) {
        when (tabs[it].type) {
            MonoDetailTab.OVERVIEW -> MonoDetailMainScreen(
                state = state,
                onUiEvent = rememberInterceptEvent(onUiEvent) { event ->
                    if (event is MonoDetailEvent.UI.OnSelectedPageType) {
                        scope.launch {
                            pagerState.animateScrollToPage(tabs.indexOfFirst { tab -> tab.type == event.page })
                        }
                    }
                    false
                },
                onActionEvent = onActionEvent
            )

            MonoDetailTab.WORKS -> MonoDetailWorksScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            MonoDetailTab.CASTS -> MonoDetailCastsScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            MonoDetailTab.COLLABS -> MonoDetailCollabsScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            MonoDetailTab.ALBUM -> MonoDetailAlbumScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            MonoDetailTab.COLLECTIONS -> MonoDetailCollectionsScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )

            MonoDetailTab.INDEX -> MonoDetailIndexScreen(
                state = state,
                onUiEvent = onUiEvent,
                onActionEvent = onActionEvent
            )
        }
    }
}

/**
 * 人物/角色详情页加载期间的静态骨架占位，匹配标签栏、简介、出演列表及关联卡片结构。
 */
@Composable
private fun MonoDetailLoadingSkeleton() {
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
                titleWidth = 64.dp,
                showTrailing = false,
                contentPadding = PaddingValues(0.dp),
            )
            SkeletonLine(height = 14.dp, fraction = 0.96f)
            SkeletonLine(height = 14.dp, fraction = 0.88f)
            SkeletonLine(height = 14.dp, fraction = 0.64f)
        }
        SkeletonSectionHeader(
            titleWidth = 88.dp,
            showTrailing = true,
            trailingWidth = 40.dp,
        )
        SkeletonList(
            count = 3,
            showDivider = false,
            showMedia = true,
            mediaSize = 56.dp,
            mediaShape = MaterialTheme.shapes.medium,
            lineCount = 3,
        )
        SkeletonSectionHeader(
            titleWidth = 88.dp,
            showTrailing = true,
            trailingWidth = 40.dp,
        )
        SkeletonSubjectCardRow(count = 4)
    }
}
