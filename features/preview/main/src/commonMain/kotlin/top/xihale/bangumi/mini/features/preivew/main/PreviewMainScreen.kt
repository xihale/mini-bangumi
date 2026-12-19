package top.xihale.bangumi.mini.features.preivew.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImagePainter
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.CoilZoomState
import com.github.panpf.zoomimage.rememberCoilZoomState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_image
import top.xihale.bangumi.mini.core_resource.resources.ic_action_content_copy
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_action_share
import top.xihale.bangumi.mini.core_resource.resources.ic_format_link
import top.xihale.bangumi.mini.core_resource.resources.ic_save
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainEvent
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainMenu
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainSideEffect
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainState
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.BgmProgressIndicator
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.LocalOverlayDismissController
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign

private const val DISMISS_DURATION_MS = 200
private const val DISMISS_SCALE_TARGET = 0.80f
private const val DISMISS_DRAG_FRACTION_DIVISOR = 0.45f
private const val DISMISS_SECONDARY_FOLLOW = 0.15f
private const val DISMISS_FLING_DISTANCE_RATIO = 0.65f
private const val DISMISS_TOP_BAR_FADE_FACTOR = 3f
private const val ZOOM_SCALE_EPSILON = 1.02f
private const val AXIS_LOCK_RATIO = 1.1f

private val DismissDistanceThreshold = 110.dp
private val DismissVelocityThreshold = 850.dp
private val DismissEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

/**
 * 拖拽返回手势轴向。
 */
private enum class DismissAxis {
    Horizontal,
    Vertical,
}

/**
 * 图片预览路由入口。
 *
 * @param viewModel 预览页 ViewModel。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 跳转其他页面回调。
 */
@Composable
fun PreviewMainRoute(
    viewModel: PreviewMainViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val actionHandler = LocalActionHandler.current

    viewModel.collectBaseSideEffect { effect ->
        when (effect) {
            is PreviewMainSideEffect.OnShareMedia -> actionHandler.shareImage(effect.file)
            is PreviewMainSideEffect.OnCopyLink -> actionHandler.copyContent(effect.url)
            is PreviewMainSideEffect.OnOpenInBrowser -> actionHandler.openInBrowser(effect.url)
        }
    }

    PreviewMainScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is PreviewMainEvent.UI.OnNavUp -> onNavUp()
                is PreviewMainEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 图片预览主界面，支持：
 * - 单图左右滑动返回，多图（带左右翻页）上下滑动返回；
 * - 拖拽过程实时缩放图片并淡出黑色背景，透出底层页面；
 * - 长按弹出底部操作面板（保存、分享、设置壁纸、复制链接、在浏览器中打开）。
 *
 * @param uiState 页面 UI 状态。
 * @param onUiEvent 导航类 UI 事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun PreviewMainScreen(
    uiState: UiState<PreviewMainState>,
    onUiEvent: (PreviewMainEvent.UI) -> Unit,
    onActionEvent: (PreviewMainEvent.Action) -> Unit,
) {
    val overlayDismissController = LocalOverlayDismissController.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val actionSheetState = rememberSheetDialogState()

    val isPagerMode = uiState.data.items.size > 1
    val dismissAxis = if (isPagerMode) DismissAxis.Vertical else DismissAxis.Horizontal
    val currentZoomStateProvider = remember { mutableStateOf<() -> CoilZoomState?>({ null }) }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    var containerHeightPx by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var isDismissing by remember { mutableStateOf(false) }

    val dragOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val dismissProgress = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(1f) }

    val distanceThresholdPx = with(density) { DismissDistanceThreshold.toPx() }
    val velocityThresholdPx = with(density) { DismissVelocityThreshold.toPx() }

    val currentOnUiEvent by rememberUpdatedState(onUiEvent)
    val currentDismissAxis by rememberUpdatedState(dismissAxis)

    val containerDimPx = if (dismissAxis == DismissAxis.Horizontal) {
        containerWidthPx.toFloat()
    } else {
        containerHeightPx.toFloat()
    }
    val primaryOffset = if (dismissAxis == DismissAxis.Horizontal) {
        dragOffset.value.x
    } else {
        dragOffset.value.y
    }
    val dragFraction = if (containerDimPx > 0f) {
        (abs(primaryOffset) / (containerDimPx * DISMISS_DRAG_FRACTION_DIVISOR)).coerceIn(0f, 1f)
    } else {
        0f
    }
    val effectiveProgress = max(dragFraction, dismissProgress.value)
    val backdropAlpha = (1f - effectiveProgress).coerceIn(0f, 1f)
    val imageScale = lerp(1f, DISMISS_SCALE_TARGET, effectiveProgress)
    val topBarAlpha = if (isDragging || isDismissing) {
        (1f - effectiveProgress * DISMISS_TOP_BAR_FADE_FACTOR).coerceIn(0f, 1f)
    } else {
        1f
    }

    fun triggerDismiss(velocity: Float) {
        if (isDismissing) return
        isDismissing = true
        isDragging = false
        scope.launch {
            val currentOffset = dragOffset.value
            val primary = if (currentDismissAxis == DismissAxis.Horizontal) currentOffset.x else currentOffset.y
            val direction = when {
                primary != 0f -> sign(primary)
                velocity != 0f -> sign(velocity)
                else -> 1f
            }
            val dim = if (currentDismissAxis == DismissAxis.Horizontal) {
                containerWidthPx.toFloat()
            } else {
                containerHeightPx.toFloat()
            }.coerceAtLeast(distanceThresholdPx * 2f)
            val targetPrimary = direction * max(abs(primary), dim * DISMISS_FLING_DISTANCE_RATIO)
            val targetOffset = if (currentDismissAxis == DismissAxis.Horizontal) {
                Offset(targetPrimary, currentOffset.y)
            } else {
                Offset(currentOffset.x, targetPrimary)
            }

            dismissProgress.snapTo(dragFraction)
            coroutineScope {
                launch {
                    dragOffset.animateTo(
                        targetValue = targetOffset,
                        animationSpec = tween(DISMISS_DURATION_MS, easing = DismissEasing),
                    )
                }
                launch {
                    dismissProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(DISMISS_DURATION_MS, easing = FastOutLinearInEasing),
                    )
                }
                launch {
                    contentAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(DISMISS_DURATION_MS, easing = FastOutLinearInEasing),
                    )
                }
            }
            overlayDismissController?.skipExitAnimation()
            currentOnUiEvent(PreviewMainEvent.UI.OnNavUp)
        }
    }

    fun snapBack() {
        isDragging = false
        scope.launch {
            dragOffset.animateTo(
                targetValue = Offset.Zero,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                containerWidthPx = it.width
                containerHeightPx = it.height
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha }
                .background(Color.Black),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .swipeToDismiss(
                    axis = dismissAxis,
                    enabled = !isDismissing && !actionSheetState.showing,
                    isZoomed = { currentZoomStateProvider.value().isZoomed() },
                    onDragStart = { initialOffset ->
                        isDragging = true
                        scope.launch {
                            dragOffset.snapTo(initialOffset)
                        }
                    },
                    onDrag = { totalOffset ->
                        scope.launch {
                            dragOffset.snapTo(totalOffset)
                        }
                    },
                    onDragCancel = ::snapBack,
                    onDragEnd = { primaryVelocity ->
                        val offset = if (currentDismissAxis == DismissAxis.Horizontal) {
                            dragOffset.value.x
                        } else {
                            dragOffset.value.y
                        }
                        val shouldDismiss = abs(offset) > distanceThresholdPx ||
                            (abs(primaryVelocity) > velocityThresholdPx && sign(primaryVelocity) == sign(offset))
                        if (shouldDismiss) {
                            triggerDismiss(primaryVelocity)
                        } else {
                            snapBack()
                        }
                    },
                )
                .graphicsLayer {
                    val offset = dragOffset.value
                    if (currentDismissAxis == DismissAxis.Horizontal) {
                        translationX = offset.x
                        translationY = offset.y * DISMISS_SECONDARY_FOLLOW
                    } else {
                        translationY = offset.y
                        translationX = offset.x * DISMISS_SECONDARY_FOLLOW
                    }
                    scaleX = imageScale
                    scaleY = imageScale
                    alpha = contentAlpha.value
                },
        ) {
            StateLayout(
                modifier = Modifier.fillMaxSize(),
                onRefresh = { onActionEvent(PreviewMainEvent.Action.OnRefresh(it)) },
                uiState = uiState,
                loadingContent = { PreviewLoadingSkeleton() },
            ) { state ->
                PreviewMainScreenContent(
                    state = state,
                    onRegisterZoomStateProvider = { currentZoomStateProvider.value = it },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        actionSheetState.show()
                    },
                    onUiEvent = onUiEvent,
                    onActionEvent = onActionEvent,
                )
            }
        }

        PreviewTopBarOverlay(
            title = uiState.data.title,
            contextMenus = uiState.data.contextMenus,
            alpha = topBarAlpha,
            onOptionClick = { tab -> dispatchPreviewMenuAction(tab.type, onActionEvent) },
            onNavigationClick = { onUiEvent(PreviewMainEvent.UI.OnNavUp) },
        )
    }

    PreviewActionBottomSheet(
        state = actionSheetState,
        options = uiState.data.contextMenus,
        onOptionClick = { tab ->
            scope.launch { actionSheetState.dismissNow() }
            dispatchPreviewMenuAction(tab.type, onActionEvent)
        },
    )
}

/**
 * 顶部透明操作栏及渐变遮罩，保证浅色图片上图标与页码清晰可见，拖拽时同步淡出。
 *
 * @param title 标题文本（多图模式下显示页码）。
 * @param contextMenus 右上角下拉菜单项。
 * @param alpha 当前透明度。
 * @param onOptionClick 菜单点击回调。
 * @param onNavigationClick 返回按钮点击回调。
 */
@Composable
private fun PreviewTopBarOverlay(
    title: String,
    contextMenus: kotlinx.collections.immutable.PersistentList<ComposeTextTab<Int>>,
    alpha: Float,
    onOptionClick: (ComposeTextTab<Int>) -> Unit,
    onNavigationClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alpha }
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent),
                ),
            ),
    ) {
        BgmTopAppBar(
            title = title,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                navigationIconContentColor = Color.White,
                titleContentColor = Color.White,
            ),
            actions = {
                DropMenuActionButton(
                    options = contextMenus,
                    imageTint = Color.White,
                    onOptionClick = onOptionClick,
                )
            },
            onNavigationClick = onNavigationClick,
        )
    }
}

/**
 * 图片预览加载占位骨架。
 */
@Composable
private fun PreviewLoadingSkeleton() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
            shape = MaterialTheme.shapes.extraSmall,
            color = Color.White.copy(alpha = 0.08f),
        )
    }
}

/**
 * 图片预览内容区：单图直接渲染以支持横向拖拽返回，多图使用 [HorizontalPager] 以支持左右翻页和纵向拖拽返回。
 *
 * @param state 预览状态数据。
 * @param onRegisterZoomStateProvider 注册获取当前显示页 [CoilZoomState] 的回调。
 * @param onLongPress 长按图片回调。
 * @param onUiEvent 导航类 UI 事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun PreviewMainScreenContent(
    state: PreviewMainState,
    onRegisterZoomStateProvider: (() -> CoilZoomState?) -> Unit,
    onLongPress: () -> Unit,
    onUiEvent: (PreviewMainEvent.UI) -> Unit,
    onActionEvent: (PreviewMainEvent.Action) -> Unit,
) {
    if (state.items.isEmpty()) return

    if (state.items.size == 1) {
        val zoomState = rememberCoilZoomState()
        DisposableEffect(zoomState) {
            onRegisterZoomStateProvider { zoomState }
            onDispose { onRegisterZoomStateProvider { null } }
        }
        PreviewImagePage(
            model = state.items.first(),
            zoomState = zoomState,
            onTap = { onUiEvent(PreviewMainEvent.UI.OnNavUp) },
            onLongPress = onLongPress,
        )
        return
    }

    val initialPage = state.index.coerceIn(0, state.items.lastIndex)
    val pagerState = rememberPagerState(initialPage = initialPage) {
        state.items.size
    }
    val zoomStates = remember { mutableStateMapOf<Int, CoilZoomState>() }

    DisposableEffect(pagerState) {
        onRegisterZoomStateProvider { zoomStates[pagerState.currentPage] }
        onDispose { onRegisterZoomStateProvider { null } }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .collect {
                onActionEvent(PreviewMainEvent.Action.OnPageSelected(it))
            }
    }

    HorizontalPager(
        modifier = Modifier.fillMaxSize(),
        state = pagerState,
    ) { page ->
        val zoomState = rememberCoilZoomState()
        DisposableEffect(page, zoomState) {
            zoomStates[page] = zoomState
            onDispose { zoomStates.remove(page) }
        }
        PreviewImagePage(
            model = state.items[page],
            zoomState = zoomState,
            onTap = { onUiEvent(PreviewMainEvent.UI.OnNavUp) },
            onLongPress = onLongPress,
        )
    }
}

/**
 * 单张可缩放图片页。
 *
 * @param model 图片 URL 或加载模型。
 * @param zoomState 缩放状态控制器。
 * @param onTap 单击回调。
 * @param onLongPress 长按回调。
 */
@Composable
private fun PreviewImagePage(
    model: String,
    zoomState: CoilZoomState,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        var isLoading by remember { mutableStateOf(true) }

        CoilZoomAsyncImage(
            modifier = Modifier.fillMaxSize(),
            model = model,
            zoomState = zoomState,
            contentDescription = stringResource(Res.string.global_image),
            onState = { painterState ->
                isLoading = painterState is AsyncImagePainter.State.Loading
            },
            onTap = { onTap() },
            onLongPress = { onLongPress() },
        )

        if (isLoading) {
            BgmProgressIndicator(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(3.dp),
                strokeWidth = 2.dp,
            )
        }
    }
}

/**
 * 长按图片弹出的底部操作菜单。
 *
 * @param state 底部弹窗状态。
 * @param options 菜单选项列表。
 * @param onOptionClick 点击某个选项时的回调。
 */
@Composable
private fun PreviewActionBottomSheet(
    state: BottomSheetDialogState,
    options: kotlinx.collections.immutable.PersistentList<ComposeTextTab<Int>>,
    onOptionClick: (ComposeTextTab<Int>) -> Unit,
) {
    BottomSheetDialog(
        state = state,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = ContentMargin),
        ) {
            options.fastForEach { option ->
                PreviewActionSheetItem(
                    icon = previewMenuIcon(option.type),
                    label = option.displayText(),
                    onClick = { onOptionClick(option) },
                )
            }
        }
    }
}

/**
 * 底部操作菜单单行项。
 *
 * @param icon 选项图标资源。
 * @param label 选项文案。
 * @param onClick 点击回调。
 */
@Composable
private fun PreviewActionSheetItem(
    icon: DrawableResource,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ContentMargin, vertical = ContentMargin - ContentMarginHalf / 2),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier.size(22.dp),
            imageVector = vectorResource(icon),
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * 根据菜单类型获取对应图标资源。
 *
 * @param type [PreviewMainMenu] 标识。
 */
private fun previewMenuIcon(type: Int): DrawableResource = when (type) {
    PreviewMainMenu.SAVE -> Res.drawable.ic_save
    PreviewMainMenu.SHARE -> Res.drawable.ic_action_share
    PreviewMainMenu.SET_WALLPAPER -> Res.drawable.ic_action_image
    PreviewMainMenu.COPY_LINK -> Res.drawable.ic_action_content_copy
    PreviewMainMenu.OPEN_BROWSER -> Res.drawable.ic_format_link
    else -> Res.drawable.ic_action_image
}

/**
 * 派发预览菜单对应的业务事件。
 *
 * @param type [PreviewMainMenu] 标识。
 * @param onActionEvent 业务动作事件回调。
 */
private fun dispatchPreviewMenuAction(
    type: Int,
    onActionEvent: (PreviewMainEvent.Action) -> Unit,
) {
    when (type) {
        PreviewMainMenu.SAVE -> onActionEvent(PreviewMainEvent.Action.OnSaveMedia)
        PreviewMainMenu.SHARE -> onActionEvent(PreviewMainEvent.Action.OnShareMedia)
        PreviewMainMenu.SET_WALLPAPER -> onActionEvent(PreviewMainEvent.Action.OnSetWallpaper)
        PreviewMainMenu.COPY_LINK -> onActionEvent(PreviewMainEvent.Action.OnCopyLink)
        PreviewMainMenu.OPEN_BROWSER -> onActionEvent(PreviewMainEvent.Action.OnOpenInBrowser)
    }
}

/**
 * 判断当前图片是否已被用户放大（仅在未放大状态下允许拖拽返回，避免与缩放平移手势冲突）。
 */
private fun CoilZoomState?.isZoomed(): Boolean {
    val state = this ?: return false
    return state.zoomable.userTransform.scaleX > ZOOM_SCALE_EPSILON ||
        state.zoomable.userTransform.scaleY > ZOOM_SCALE_EPSILON
}

/**
 * 为图片预览容器添加指定轴向的拖拽返回手势识别：
 * 在 `PointerEventPass.Main` 阶段运行，不抢占子节点的双指缩放、已放大平移、点击、长按及非返回轴向的翻页手势。
 *
 * @param axis 触发返回的拖拽轴向。
 * @param enabled 是否启用拖拽返回。
 * @param isZoomed 当前图片是否处于放大状态。
 * @param onDragStart 开始锁定返回手势回调，传入初始位移。
 * @param onDrag 拖拽增量回调。
 * @param onDragCancel 拖拽被中断（如多指缩放）回调。
 * @param onDragEnd 拖拽结束回调，传入返回轴向速度。
 */
@Composable
private fun Modifier.swipeToDismiss(
    axis: DismissAxis,
    enabled: Boolean,
    isZoomed: () -> Boolean,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragCancel: () -> Unit,
    onDragEnd: (Float) -> Unit,
): Modifier {
    val currentAxis by rememberUpdatedState(axis)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentIsZoomed by rememberUpdatedState(isZoomed)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (!currentEnabled || currentIsZoomed()) return@awaitEachGesture

            val pointerId = down.id
            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            var totalDrag = Offset.Zero
            var locked = false
            var cancelled = false
            val touchSlop = viewConfiguration.touchSlop

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val pressedCount = event.changes.count { it.pressed }
                if (pressedCount > 1) {
                    cancelled = true
                    break
                }

                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                if (!change.pressed) {
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    break
                }

                if (!locked) {
                    if (!currentEnabled || change.isConsumed || currentIsZoomed()) {
                        cancelled = true
                        break
                    }
                    val delta = change.positionChange()
                    totalDrag += delta
                    velocityTracker.addPosition(change.uptimeMillis, change.position)

                    val primary = if (currentAxis == DismissAxis.Horizontal) abs(totalDrag.x) else abs(totalDrag.y)
                    val secondary = if (currentAxis == DismissAxis.Horizontal) abs(totalDrag.y) else abs(totalDrag.x)

                    if (primary > touchSlop && primary > secondary * AXIS_LOCK_RATIO) {
                        locked = true
                        change.consume()
                        currentOnDragStart(totalDrag)
                    } else if (secondary > touchSlop && secondary > primary * AXIS_LOCK_RATIO) {
                        cancelled = true
                        break
                    }
                } else {
                    val delta = change.positionChange()
                    totalDrag += delta
                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                    change.consume()
                    currentOnDrag(totalDrag)
                }
            }

            if (locked) {
                if (cancelled) {
                    currentOnDragCancel()
                } else {
                    val velocity = velocityTracker.calculateVelocity()
                    val primaryVelocity = if (currentAxis == DismissAxis.Horizontal) velocity.x else velocity.y
                    currentOnDragEnd(primaryVelocity)
                }
            }
        }
    }
}

@Composable
@Preview
private fun PreviewMainScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        PreviewMainScreen(
            uiState = UiState(PreviewMainState(0, title = "1/1")),
            onUiEvent = { },
            onActionEvent = {},
        )
    }
}
