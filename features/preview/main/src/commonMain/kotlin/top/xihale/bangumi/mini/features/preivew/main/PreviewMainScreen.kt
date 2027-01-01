package top.xihale.bangumi.mini.features.preivew.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationEndReason
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.lerp
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.CoilZoomState
import com.github.panpf.zoomimage.rememberCoilZoomState
import kotlinx.collections.immutable.PersistentList
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.error_network_timeout
import top.xihale.bangumi.mini.core_resource.resources.global_image
import top.xihale.bangumi.mini.core_resource.resources.global_open_browser
import top.xihale.bangumi.mini.core_resource.resources.ic_action_content_copy
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_action_share
import top.xihale.bangumi.mini.core_resource.resources.ic_broken_image
import top.xihale.bangumi.mini.core_resource.resources.ic_format_link
import top.xihale.bangumi.mini.core_resource.resources.ic_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.ic_refresh
import top.xihale.bangumi.mini.core_resource.resources.ic_save
import top.xihale.bangumi.mini.core_resource.resources.preview_image_full_load_failed
import top.xihale.bangumi.mini.core_resource.resources.preview_image_load_failed
import top.xihale.bangumi.mini.core_resource.resources.preview_image_retry
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainEvent
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainMenu
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainSideEffect
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainState
import top.xihale.bangumi.mini.features.preivew.main.business.PreviewMainViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.libnative.component.StatusBarIconAppearanceEffect
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.image.resolveImageMemoryCacheKey
import top.xihale.bangumi.mini.shared.ui.component.layout.state.BgmProgressIndicator
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.CONTAINER_TRANSFORM_DURATION_MS
import top.xihale.bangumi.mini.shared.ui.component.navigation.CONTAINER_TRANSFORM_EXIT_DURATION_MS
import top.xihale.bangumi.mini.shared.ui.component.navigation.LocalOverlayDismissController
import top.xihale.bangumi.mini.shared.ui.component.navigation.LocalSharedBoundsRegistry
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedSourceBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.ZenTransformEasing
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme
import top.xihale.bangumi.mini.shared.ui.theme.onPrimaryDark
import top.xihale.bangumi.mini.shared.ui.theme.onSurfaceDark
import top.xihale.bangumi.mini.shared.ui.theme.onSurfaceVariantDark
import top.xihale.bangumi.mini.shared.ui.theme.outlineVariantDark
import top.xihale.bangumi.mini.shared.ui.theme.primaryDark
import top.xihale.bangumi.mini.shared.ui.theme.surfaceContainerHighDark
import top.xihale.bangumi.mini.shared.ui.theme.surfaceContainerLowDark
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

private const val ZOOM_SCALE_EPSILON = 1.02f
private const val DISMISS_PROGRESS_DIVISOR = 0.55f
private const val DISMISS_MIN_SCALE = 0.80f
private const val DISMISS_FLING_DIRECTION_BLEND = 0.12f
private const val DISMISS_EXIT_TRAVEL_RATIO = 0.65f
private const val PREDICTIVE_BACK_MIN_SCALE = 0.90f
private const val PREDICTIVE_BACK_VISIBILITY_THRESHOLD = 0.005f
internal const val ORIGIN_EXPAND_EXIT_DURATION_MS = CONTAINER_TRANSFORM_EXIT_DURATION_MS
internal const val FALLBACK_FADE_DURATION_MS = CONTAINER_TRANSFORM_EXIT_DURATION_MS
private const val FALLBACK_MIN_SCALE = 0.92f
private const val ORIGIN_MIN_SCALE = 0.12f
private const val ORIGIN_ALPHA_RAMP = 0.28f
private const val TOP_BAR_FADE_FACTOR = 2.8f
private const val TOP_BAR_SCRIM_ALPHA = 0.45f
private const val VERTICAL_ENTRY_LOCK_RATIO = 1.05f

private val DismissDistanceThreshold = 96.dp
private val DismissVelocityThreshold = 680.dp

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
 * 图片预览页的动态效果策略。
 *
 * @param animationDisabled 是否禁用入场与退场过渡动画并瞬时切换。
 * @param useOriginTransform 是否启用基于来源矩形的空间展开与收拢动画。
 */
internal data class PreviewMotionPolicy(
    val animationDisabled: Boolean,
    val useOriginTransform: Boolean,
)

/**
 * 结合用户导航转场偏好与系统减弱动态效果状态解析图片预览页的动态策略。
 *
 * @param navigationAnimation 用户配置的页面转场动画模式。
 * @param reducedMotion 当前系统是否启用减弱动态效果。
 */
internal fun resolvePreviewMotionPolicy(
    @SettingNavigationAnimation navigationAnimation: Int,
    reducedMotion: Boolean,
): PreviewMotionPolicy = PreviewMotionPolicy(
    animationDisabled = reducedMotion || navigationAnimation == SettingNavigationAnimation.NONE,
    useOriginTransform = !reducedMotion && SettingNavigationAnimation.isContainerTransform(navigationAnimation),
)

/**
 * 非响应式预测性返回进度缓存，仅在 Draw 阶段（`graphicsLayer`）写入与手势回调中读取，
 * 避免系统返回进度更新时触发整页重组。
 */
private class PredictiveBackProgressCache {
    var progress: Float = 0f
    var edge: Int = NavigationEvent.EDGE_NONE
}

/**
 * 图片预览主界面：
 * - 单图支持 **360° 自由二维拖拽**返回（任意斜向/上下/左右均可），同步缩放与淡出背景透出底层页面；
 * - 多图保留 [HorizontalPager] 左右翻页，纵向起手后同样进入自由二维拖拽返回；
 * - 拖拽位移直接写入同步状态并仅在 `graphicsLayer` 读取（零逐帧重组、零逐帧协程）；
 * - 释放回弹与飞出使用 Material 3 [MaterialTheme.motionScheme]；
 * - 系统边缘返回接入 [NavigationBackHandler] 无缝衔接进度动画，消除闪屏；
 * - 长按弹出无顶部拖拽条的 Material 3 原生 [BottomSheetDialog]（`ModalBottomSheet`）与 [ListItem]。
 *
 * @param uiState 页面 UI 状态。
 * @param onUiEvent 导航类 UI 事件回调。
 * @param onActionEvent 业务动作事件回调。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewMainScreen(
    uiState: UiState<PreviewMainState>,
    onUiEvent: (PreviewMainEvent.UI) -> Unit,
    onActionEvent: (PreviewMainEvent.Action) -> Unit,
) {
    val overlayDismissController = LocalOverlayDismissController.current
    val boundsRegistry = LocalSharedBoundsRegistry.current
    val appDarkTheme = currentInDarkTheme()
    val reducedMotion = LocalReducedMotion.current
    val navigationAnimation = currentSettings().ui.navigationAnimation
    val motionPolicy = resolvePreviewMotionPolicy(
        navigationAnimation = navigationAnimation,
        reducedMotion = reducedMotion,
    )
    val animationDisabled = motionPolicy.animationDisabled
    val useOriginTransform = motionPolicy.useOriginTransform
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val actionSheetState = rememberSheetDialogState()

    StatusBarIconAppearanceEffect(
        useLightIcons = true,
        restoreUseLightIcons = appDarkTheme,
    )

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var activePageIndex by remember(uiState.data.index) { mutableIntStateOf(uiState.data.index) }
    val activeImageUrl = uiState.data.items.getOrNull(activePageIndex)
        ?: uiState.data.items.firstOrNull()
    val activeSourceBounds = remember(boundsRegistry, activeImageUrl) {
        boundsRegistry.find(activeImageUrl?.let { SharedTransitionKeys.imageUrl(it) })
    }

    val expandAnim = remember { Animatable(if (animationDisabled) 1f else 0f) }
    var hasEntered by remember { mutableStateOf(animationDisabled) }
    var isDismissingOverlay by remember { mutableStateOf(false) }

    val backEventState = rememberNavigationEventState(NavigationEventInfo.None)
    val backExitAnim = remember { Animatable(0f) }
    val backCache = remember { PredictiveBackProgressCache() }
    val backSettleSpec = remember {
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
            visibilityThreshold = PREDICTIVE_BACK_VISIBILITY_THRESHOLD,
        )
    }
    var isBackAnimating by remember { mutableStateOf(false) }
    var backAnimProgress by remember { mutableFloatStateOf(0f) }
    var backAnimJob by remember { mutableStateOf<Job?>(null) }

    val effectiveBackProgress: () -> Float = remember(backEventState, backCache) {
        {
            if (isBackAnimating) {
                backAnimProgress
            } else {
                val inProgress = backEventState.transitionState as? NavigationEventTransitionState.InProgress
                if (inProgress != null) {
                    val progress = inProgress.latestEvent.progress.coerceIn(0f, 1f)
                    backCache.progress = progress
                    backCache.edge = inProgress.latestEvent.swipeEdge
                    progress
                } else {
                    0f
                }
            }
        }
    }

    NavigationBackHandler(
        state = backEventState,
        isBackEnabled = !actionSheetState.showing && !isBackAnimating && !isDismissingOverlay,
        onBackCancelled = {
            val startProgress = (backEventState.transitionState as? NavigationEventTransitionState.InProgress)
                ?.latestEvent?.progress?.coerceIn(0f, 1f) ?: backCache.progress
            if (animationDisabled || startProgress <= 0f) {
                backAnimJob?.cancel()
                backCache.progress = 0f
                backAnimProgress = 0f
                isBackAnimating = false
            } else {
                backAnimProgress = startProgress
                isBackAnimating = true
                backAnimJob?.cancel()
                backAnimJob = scope.launch {
                    backExitAnim.snapTo(startProgress)
                    backExitAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = backSettleSpec,
                    ) {
                        backAnimProgress = value
                    }
                    backCache.progress = 0f
                    backAnimProgress = 0f
                    isBackAnimating = false
                }
            }
        },
        onBackCompleted = {
            val startProgress = (backEventState.transitionState as? NavigationEventTransitionState.InProgress)
                ?.latestEvent?.progress?.coerceIn(0f, 1f) ?: backCache.progress
            if (animationDisabled || startProgress >= 0.99f) {
                backAnimJob?.cancel()
                backAnimProgress = 1f
                isBackAnimating = true
                overlayDismissController?.skipExitAnimation()
                onUiEvent(PreviewMainEvent.UI.OnNavUp)
                return@NavigationBackHandler
            }
            backAnimProgress = startProgress
            isBackAnimating = true
            backAnimJob?.cancel()
            backAnimJob = scope.launch {
                backExitAnim.snapTo(startProgress)
                backExitAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = backSettleSpec,
                ) {
                    backAnimProgress = value
                }
                overlayDismissController?.skipExitAnimation()
                onUiEvent(PreviewMainEvent.UI.OnNavUp)
            }
        },
    )

    val dismissByGesture = {
        overlayDismissController?.skipExitAnimation()
        onUiEvent(PreviewMainEvent.UI.OnNavUp)
    }

    val openActionSheet = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        actionSheetState.show()
    }

    val dragProgressRef = remember { mutableStateOf<() -> Float>({ 0f }) }
    val currentProgress: () -> Float = remember(effectiveBackProgress, expandAnim) {
        { maxOf(dragProgressRef.value(), effectiveBackProgress(), (1f - expandAnim.value).coerceIn(0f, 1f)) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it },
    ) {
        val density = LocalDensity.current
        val layoutWidthPx = with(density) { maxWidth.toPx().toInt() }
        val layoutHeightPx = with(density) { maxHeight.toPx().toInt() }
        val effectiveContainerSize = if (containerSize.width > 0 && containerSize.height > 0) {
            containerSize
        } else {
            IntSize(layoutWidthPx, layoutHeightPx)
        }
        val hasValidContainerSize = effectiveContainerSize.width > 0 && effectiveContainerSize.height > 0
        val canUseOrigin = useOriginTransform && activeSourceBounds.isUsableFor(effectiveContainerSize)
        val dynamicCornerShape = remember { DynamicRoundedCornerShape() }

        LaunchedEffect(animationDisabled, hasValidContainerSize) {
            if (!hasEntered) {
                if (animationDisabled) {
                    hasEntered = true
                    expandAnim.snapTo(1f)
                } else if (hasValidContainerSize) {
                    hasEntered = true
                    val canExpandFromOrigin = useOriginTransform && activeSourceBounds.isUsableFor(effectiveContainerSize)
                    val duration = if (canExpandFromOrigin) CONTAINER_TRANSFORM_DURATION_MS else FALLBACK_FADE_DURATION_MS
                    expandAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = duration, easing = ZenTransformEasing),
                    )
                }
            }
        }

        val requestAnimatedDismiss: () -> Unit = {
            if (!isDismissingOverlay && !isBackAnimating) {
                if (animationDisabled) {
                    overlayDismissController?.skipExitAnimation()
                    onUiEvent(PreviewMainEvent.UI.OnNavUp)
                } else {
                    isDismissingOverlay = true
                    val latestBounds = boundsRegistry.find(activeImageUrl?.let { SharedTransitionKeys.imageUrl(it) })
                    val canCollapseToOrigin = useOriginTransform && latestBounds.isUsableFor(effectiveContainerSize)
                    val baseDuration = if (canCollapseToOrigin) ORIGIN_EXPAND_EXIT_DURATION_MS else FALLBACK_FADE_DURATION_MS
                    val duration = resolveScaledExitDurationMs(baseDuration, expandAnim.value)
                    scope.launch {
                        if (duration > 0) {
                            expandAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = duration, easing = ZenTransformEasing),
                            )
                        } else {
                            expandAnim.snapTo(0f)
                        }
                        overlayDismissController?.skipExitAnimation()
                        onUiEvent(PreviewMainEvent.UI.OnNavUp)
                    }
                }
            }
        }

        // 黑色背景层：随原位展开、拖拽与边缘返回进度实时淡出，透出底层真实页面
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (1f - currentProgress()).coerceIn(0f, 1f) }
                .background(Color.Black),
        )

        // 内容层：显式透明容器色，避免遮挡底层页面
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val backProgress = effectiveBackProgress()
                    val expandProgress = expandAnim.value.coerceIn(0f, 1f)

                    if (backProgress > 0f) {
                        if (canUseOrigin && activeSourceBounds != null) {
                            val t = (1f - backProgress).coerceIn(0f, 1f)
                            val cw = effectiveContainerSize.width.toFloat()
                            val ch = effectiveContainerSize.height.toFloat()
                            val rect = activeSourceBounds.boundsInRoot
                            val startScale = maxOf(rect.width / cw, rect.height / ch).coerceIn(ORIGIN_MIN_SCALE, 1f)
                            val startTx = rect.center.x - cw / 2f
                            val startTy = rect.center.y - ch / 2f
                            val scale = lerp(startScale, 1f, t)
                            transformOrigin = TransformOrigin.Center
                            scaleX = scale
                            scaleY = scale
                            translationX = lerp(startTx, 0f, t)
                            translationY = lerp(startTy, 0f, t)
                            alpha = (t / ORIGIN_ALPHA_RAMP).coerceIn(0f, 1f)
                            if (activeSourceBounds.cornerRadiusPx > 0.5f && t < 0.99f) {
                                dynamicCornerShape.radiusPx = lerp(activeSourceBounds.cornerRadiusPx / startScale, 0f, t)
                                clip = true
                                shape = dynamicCornerShape
                            } else {
                                clip = false
                            }
                        } else {
                            val pivotX = when (backCache.edge) {
                                NavigationEvent.EDGE_LEFT -> 0.85f
                                NavigationEvent.EDGE_RIGHT -> 0.15f
                                else -> 0.5f
                            }
                            val scale = lerp(1f, PREDICTIVE_BACK_MIN_SCALE, backProgress)
                            transformOrigin = TransformOrigin(pivotX, 0.5f)
                            scaleX = scale
                            scaleY = scale
                            translationX = 0f
                            translationY = 0f
                            alpha = (1f - backProgress).coerceIn(0f, 1f)
                            clip = false
                        }
                    } else if (expandProgress < 0.999f) {
                        if (canUseOrigin && activeSourceBounds != null) {
                            val cw = effectiveContainerSize.width.toFloat()
                            val ch = effectiveContainerSize.height.toFloat()
                            val rect = activeSourceBounds.boundsInRoot
                            val startScale = maxOf(rect.width / cw, rect.height / ch).coerceIn(ORIGIN_MIN_SCALE, 1f)
                            val startTx = rect.center.x - cw / 2f
                            val startTy = rect.center.y - ch / 2f
                            val scale = lerp(startScale, 1f, expandProgress)
                            transformOrigin = TransformOrigin.Center
                            scaleX = scale
                            scaleY = scale
                            translationX = lerp(startTx, 0f, expandProgress)
                            translationY = lerp(startTy, 0f, expandProgress)
                            alpha = (expandProgress / ORIGIN_ALPHA_RAMP).coerceIn(0f, 1f)
                            if (activeSourceBounds.cornerRadiusPx > 0.5f) {
                                dynamicCornerShape.radiusPx = lerp(activeSourceBounds.cornerRadiusPx / startScale, 0f, expandProgress)
                                clip = true
                                shape = dynamicCornerShape
                            } else {
                                clip = false
                            }
                        } else {
                            val scale = lerp(FALLBACK_MIN_SCALE, 1f, expandProgress)
                            transformOrigin = TransformOrigin.Center
                            scaleX = scale
                            scaleY = scale
                            translationX = 0f
                            translationY = 0f
                            alpha = expandProgress
                            clip = false
                        }
                    } else {
                        transformOrigin = TransformOrigin.Center
                        scaleX = 1f
                        scaleY = 1f
                        translationX = 0f
                        translationY = 0f
                        alpha = 1f
                        clip = false
                    }
                },
            containerColor = Color.Transparent,
            onRefresh = { onActionEvent(PreviewMainEvent.Action.OnRefresh(it)) },
            uiState = uiState,
            loadingContent = { PreviewLoadingSkeleton() },
        ) { state ->
            PreviewMainScreenContent(
                state = state,
                gesturesEnabled = !actionSheetState.showing && !isBackAnimating && !isDismissingOverlay,
                onRegisterProgressProvider = { dragProgressRef.value = it },
                onActivePageChanged = { activePageIndex = it },
                onLongPress = openActionSheet,
                onTapDismiss = requestAnimatedDismiss,
                onDismissByGesture = dismissByGesture,
                onActionEvent = onActionEvent,
            )
        }

        PreviewTopBarOverlay(
            title = uiState.data.title,
            contextMenus = uiState.data.contextMenus,
            progressProvider = currentProgress,
            onOptionClick = { tab -> dispatchPreviewMenuAction(tab.type, onActionEvent) },
            onNavigationClick = requestAnimatedDismiss,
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
 * 预览内容区：
 * - 单图无横向翻页绑定，启用全向自由二维拖拽返回；
 * - 多图使用 [HorizontalPager] 横向翻页，纵向起手后进入自由二维拖拽返回。
 *
 * @param state 预览状态数据。
 * @param gesturesEnabled 是否允许拖拽返回手势。
 * @param onRegisterProgressProvider 注册当前拖拽进度读取器（0f..1f）。
 * @param onActivePageChanged 当前展示页码变更回调，用于实时更新原位回弹目标。
 * @param onLongPress 长按图片回调。
 * @param onTapDismiss 单击图片触发原位收拢关闭回调。
 * @param onDismissByGesture 拖拽返回触发回调。
 * @param onActionEvent 业务动作事件回调。
 */
@Composable
private fun PreviewMainScreenContent(
    state: PreviewMainState,
    gesturesEnabled: Boolean,
    onRegisterProgressProvider: (() -> Float) -> Unit,
    onActivePageChanged: (Int) -> Unit,
    onLongPress: () -> Unit,
    onTapDismiss: () -> Unit,
    onDismissByGesture: () -> Unit,
    onActionEvent: (PreviewMainEvent.Action) -> Unit,
) {
    if (state.items.isEmpty()) return

    if (state.items.size == 1) {
        val zoomState = rememberCoilZoomState()
        val isZoomed by remember { derivedStateOf { zoomState.isZoomed() } }

        LaunchedEffect(Unit) {
            onActivePageChanged(0)
        }

        Free2dDismissContainer(
            requireVerticalStart = false,
            enabled = gesturesEnabled && !isZoomed,
            onRegisterProgressProvider = onRegisterProgressProvider,
            onDismiss = onDismissByGesture,
        ) {
            PreviewImagePage(
                model = state.items.first(),
                zoomState = zoomState,
                onTap = onTapDismiss,
                onLongPress = onLongPress,
                onOpenInBrowser = { onActionEvent(PreviewMainEvent.Action.OnOpenInBrowser) },
            )
        }
        return
    }

    val initialPage = state.index.coerceIn(0, state.items.lastIndex)
    val pagerState = rememberPagerState(initialPage = initialPage) { state.items.size }
    val zoomStates = remember { mutableStateMapOf<Int, CoilZoomState>() }
    val isCurrentPageZoomed by remember {
        derivedStateOf { zoomStates[pagerState.currentPage].isZoomed() }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            onActivePageChanged(page)
            onActionEvent(PreviewMainEvent.Action.OnPageSelected(page))
        }
    }

    Free2dDismissContainer(
        requireVerticalStart = true,
        enabled = gesturesEnabled && !isCurrentPageZoomed,
        onRegisterProgressProvider = onRegisterProgressProvider,
        onDismiss = onDismissByGesture,
    ) {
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
                onTap = onTapDismiss,
                onLongPress = onLongPress,
                onOpenInBrowser = { onActionEvent(PreviewMainEvent.Action.OnOpenInBrowser) },
            )
        }
    }
}

/**
 * 360° 自由二维拖拽返回容器（类似 Telegram / Google 相册 / Android 原生相片查看器）：
 * - 拖拽时同步写入 `rawDragOffset`（零逐帧协程），仅在 `graphicsLayer` 阶段读取（零逐帧重组）；
 * - 释放后使用 Material 3 [MaterialTheme.motionScheme] 执行平滑飞出淡出或无抖动弹簧复位；
 * - 多指触控、已放大平移、点击与长按均不会被抢占。
 *
 * @param requireVerticalStart 是否要求纵向起手才进入自由二维拖拽（多图翻页模式设为 `true`）。
 * @param enabled 是否启用拖拽返回手势。
 * @param onRegisterProgressProvider 注册当前拖拽进度读取器（0f..1f）。
 * @param onDismiss 退出动画完成回调。
 * @param content 预览内容。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Free2dDismissContainer(
    requireVerticalStart: Boolean,
    enabled: Boolean,
    onRegisterProgressProvider: (() -> Float) -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val distanceThresholdPx = with(density) { DismissDistanceThreshold.toPx() }
    val velocityThresholdPx = with(density) { DismissVelocityThreshold.toPx() }
    val defaultSpatialOffsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Offset>()
    val dismissOffsetSpec = remember {
        spring<Offset>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
            visibilityThreshold = Offset.VisibilityThreshold,
        )
    }
    val fastEffectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    var containerMinDimPx by remember { mutableFloatStateOf(0f) }
    var rawDragOffset by remember { mutableStateOf(Offset.Zero) }
    var dismissProgress by remember { mutableFloatStateOf(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    var resetJob by remember { mutableStateOf<Job?>(null) }

    val animOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val exitFadeAnim = remember { Animatable(0f) }

    val currentOffset: () -> Offset = remember {
        { rawDragOffset }
    }

    val currentProgress: () -> Float = remember {
        {
            if (isDismissing) {
                dismissProgress
            } else if (containerMinDimPx <= 0f) {
                0f
            } else {
                val offset = currentOffset()
                val dist = hypot(offset.x, offset.y)
                (dist / (containerMinDimPx * DISMISS_PROGRESS_DIVISOR)).coerceIn(0f, 1f)
            }
        }
    }

    DisposableEffect(currentProgress) {
        onRegisterProgressProvider(currentProgress)
        onDispose { onRegisterProgressProvider { 0f } }
    }

    val currentEnabled by rememberUpdatedState(enabled && !isDismissing)
    val currentRequireVertical by rememberUpdatedState(requireVerticalStart)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    fun animateReset(from: Offset, velocity: Offset = Offset.Zero) {
        resetJob?.cancel()
        rawDragOffset = from
        resetJob = scope.launch {
            animOffset.snapTo(from)
            val result = animOffset.animateTo(
                targetValue = Offset.Zero,
                animationSpec = defaultSpatialOffsetSpec,
                initialVelocity = velocity,
            ) {
                rawDragOffset = value
            }
            if (isActive && result.endReason == AnimationEndReason.Finished) {
                rawDragOffset = Offset.Zero
            }
        }
    }

    fun animateDismiss(from: Offset, velocity: Offset) {
        resetJob?.cancel()
        resetJob = null
        val startProgress = if (containerMinDimPx > 0f) {
            (hypot(from.x, from.y) / (containerMinDimPx * DISMISS_PROGRESS_DIVISOR)).coerceIn(0f, 1f)
        } else {
            0f
        }
        rawDragOffset = from
        dismissProgress = startProgress
        isDismissing = true
        val blendedDir = Offset(
            x = from.x + velocity.x * DISMISS_FLING_DIRECTION_BLEND,
            y = from.y + velocity.y * DISMISS_FLING_DIRECTION_BLEND,
        )
        val dirLen = hypot(blendedDir.x, blendedDir.y)
        val unitX = if (dirLen > 1f) blendedDir.x / dirLen else 0f
        val unitY = if (dirLen > 1f) blendedDir.y / dirLen else 1f
        val travel = containerMinDimPx.coerceAtLeast(distanceThresholdPx * 3f) * DISMISS_EXIT_TRAVEL_RATIO
        val targetOffset = Offset(from.x + unitX * travel, from.y + unitY * travel)

        scope.launch {
            animOffset.snapTo(from)
            exitFadeAnim.snapTo(startProgress)
            coroutineScope {
                launch {
                    animOffset.animateTo(
                        targetValue = targetOffset,
                        animationSpec = dismissOffsetSpec,
                        initialVelocity = velocity,
                    ) {
                        rawDragOffset = value
                    }
                }
                launch {
                    exitFadeAnim.animateTo(1f, animationSpec = fastEffectsSpec) {
                        dismissProgress = value
                    }
                }
            }
            currentOnDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                containerMinDimPx = min(size.width, size.height).toFloat()
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!currentEnabled) return@awaitEachGesture

                    val wasResetting = resetJob?.isActive == true
                    resetJob?.cancel()
                    resetJob = null

                    val startOffset = rawDragOffset
                    val isRegrab = wasResetting || startOffset != Offset.Zero
                    if (isRegrab) {
                        down.consume()
                    }

                    val pointerId = down.id
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var totalDrag = startOffset
                    var locked = isRegrab
                    var cancelled = false
                    val touchSlop = viewConfiguration.touchSlop

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        if (event.changes.count { it.pressed } > 1) {
                            cancelled = true
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            break
                        }

                        if (!locked) {
                            if (!currentEnabled || change.isConsumed) {
                                cancelled = true
                                break
                            }
                            val delta = change.positionChange()
                            totalDrag += delta
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (currentRequireVertical) {
                                if (abs(totalDrag.y) > touchSlop && abs(totalDrag.y) > abs(totalDrag.x) * VERTICAL_ENTRY_LOCK_RATIO) {
                                    locked = true
                                    totalDrag = subtractTouchSlop(totalDrag, touchSlop)
                                    rawDragOffset = totalDrag
                                    change.consume()
                                } else if (abs(totalDrag.x) > touchSlop && abs(totalDrag.x) > abs(totalDrag.y) * VERTICAL_ENTRY_LOCK_RATIO) {
                                    cancelled = true
                                    break
                                }
                            } else if (hypot(totalDrag.x, totalDrag.y) > touchSlop) {
                                locked = true
                                totalDrag = subtractTouchSlop(totalDrag, touchSlop)
                                rawDragOffset = totalDrag
                                change.consume()
                            }
                        } else {
                            val delta = change.positionChange()
                            totalDrag += delta
                            rawDragOffset = totalDrag
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                        }
                    }

                    if (locked) {
                        if (cancelled) {
                            animateReset(totalDrag, Offset.Zero)
                        } else {
                            val vel = velocityTracker.calculateVelocity()
                            val velocity = Offset(vel.x, vel.y)
                            val dist = hypot(totalDrag.x, totalDrag.y)
                            val velMag = hypot(velocity.x, velocity.y)
                            val dot = totalDrag.x * velocity.x + totalDrag.y * velocity.y
                            val radialVel = if (dist > 1f) dot / dist else velMag
                            val pullingBack = radialVel < -velocityThresholdPx * 0.5f
                            val shouldDismiss = !pullingBack && (dist > distanceThresholdPx || velMag > velocityThresholdPx)
                            if (shouldDismiss) {
                                animateDismiss(totalDrag, velocity)
                            } else {
                                animateReset(totalDrag, velocity)
                            }
                        }
                    }
                }
            }
            .graphicsLayer {
                val offset = currentOffset()
                val progress = currentProgress()
                val scale = lerp(1f, DISMISS_MIN_SCALE, progress)
                translationX = offset.x
                translationY = offset.y
                scaleX = scale
                scaleY = scale
                if (isDismissing) {
                    alpha = (1f - progress).coerceIn(0f, 1f)
                }
            },
    ) {
        content()
    }
}

/**
 * 顶部透明操作栏及渐变遮罩，随滑返进度在 `graphicsLayer` 内实时淡出。
 *
 * @param title 标题文本（多图模式下显示页码）。
 * @param contextMenus 右上角下拉菜单项。
 * @param progressProvider 当前滑动返回进度（0f..1f）。
 * @param onOptionClick 菜单点击回调。
 * @param onNavigationClick 返回按钮点击回调。
 */
@Composable
private fun PreviewTopBarOverlay(
    title: String,
    contextMenus: PersistentList<ComposeTextTab<Int>>,
    progressProvider: () -> Float,
    onOptionClick: (ComposeTextTab<Int>) -> Unit,
    onNavigationClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = (1f - progressProvider() * TOP_BAR_FADE_FACTOR).coerceIn(0f, 1f)
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = TOP_BAR_SCRIM_ALPHA), Color.Transparent),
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
 * 单张可缩放图片页。
 *
 * 显式跟踪每页的加载、成功与失败状态，支持单页一键重试与外部浏览器兜底；
 * 当已缓存缩略图可见但原图加载失败时，保留缩略图画面并展示紧凑底部错误提示。
 *
 * @param model 图片 URL 或加载模型。
 * @param zoomState 缩放状态控制器。
 * @param onTap 单击回调。
 * @param onLongPress 长按回调。
 * @param onOpenInBrowser 点击“在浏览器中打开”回调。
 */
@Composable
private fun PreviewImagePage(
    model: String,
    zoomState: CoilZoomState,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onOpenInBrowser: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        val context = LocalPlatformContext.current
        val boundsRegistry = LocalSharedBoundsRegistry.current
        val trackedCacheKey = remember(boundsRegistry, model) {
            boundsRegistry.find(SharedTransitionKeys.imageUrl(model))?.memoryCacheKey
        }
        val placeholderKey = remember(trackedCacheKey, model) {
            trackedCacheKey ?: resolveImageMemoryCacheKey(model)
        }
        var retryAttempt by remember(model) { mutableIntStateOf(0) }
        var loadState by remember(model) {
            mutableStateOf<PreviewImageLoadState>(PreviewImageLoadState.Loading)
        }
        var cachedThumbnailPainter by remember(model) { mutableStateOf<Painter?>(null) }

        val request = remember(context, model, placeholderKey, retryAttempt) {
            buildPreviewImageRequest(
                context = context,
                model = model,
                placeholderKey = placeholderKey,
                retryAttempt = retryAttempt,
            )
        }

        val handleRetry = {
            loadState = PreviewImageLoadState.Loading
            retryAttempt += 1
        }

        CoilZoomAsyncImage(
            modifier = Modifier.fillMaxSize(),
            model = request,
            zoomState = zoomState,
            contentDescription = stringResource(Res.string.global_image),
            transform = { painterState ->
                when (painterState) {
                    is AsyncImagePainter.State.Loading -> {
                        if (painterState.painter != null) {
                            cachedThumbnailPainter = painterState.painter
                        }
                        painterState
                    }

                    is AsyncImagePainter.State.Error -> {
                        val fallbackPainter = painterState.painter ?: cachedThumbnailPainter
                        if (fallbackPainter != null && painterState.painter == null) {
                            painterState.copy(painter = fallbackPainter)
                        } else {
                            painterState
                        }
                    }

                    else -> painterState
                }
            },
            onState = { painterState ->
                loadState = resolvePreviewImageLoadState(painterState)
            },
            onTap = { onTap() },
            onLongPress = { onLongPress() },
        )

        if (shouldShowPreviewLoadingIndicator(loadState, trackedCacheKey, retryAttempt)) {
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

        val errorState = loadState as? PreviewImageLoadState.Error
        if (errorState != null) {
            if (cachedThumbnailPainter != null) {
                PreviewImageCompactErrorBanner(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = ContentMargin, vertical = ContentMargin),
                    uiError = errorState.uiError,
                    onRetry = handleRetry,
                    onOpenInBrowser = onOpenInBrowser,
                )
            } else {
                PreviewImageErrorCard(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                    uiError = errorState.uiError,
                    onRetry = handleRetry,
                    onOpenInBrowser = onOpenInBrowser,
                )
            }
        }
    }
}

/**
 * 无缩略图缓存时的居中暗色错误卡片。
 *
 * 卡片自身吸收单击事件以避免误触底层单击关闭，同时不拦截拖拽与横向翻页手势。
 *
 * @param modifier 修饰符。
 * @param uiError 本地化错误信息。
 * @param onRetry 点击重试按钮回调。
 * @param onOpenInBrowser 点击在浏览器中打开按钮回调。
 */
@Composable
private fun PreviewImageErrorCard(
    modifier: Modifier = Modifier,
    uiError: UiError,
    onRetry: () -> Unit,
    onOpenInBrowser: () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        shape = RoundedCornerShape(32.dp),
        color = surfaceContainerLowDark.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, outlineVariantDark.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(surfaceContainerHighDark),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_broken_image),
                    contentDescription = null,
                    tint = onSurfaceVariantDark,
                    modifier = Modifier.size(32.dp),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = stringResource(Res.string.preview_image_load_failed),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = onSurfaceDark,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(ContentMarginHalf))

            Text(
                text = uiError.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceVariantDark,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryDark,
                    contentColor = onPrimaryDark,
                ),
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_refresh),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(ContentMarginHalf))
                Text(
                    text = stringResource(Res.string.preview_image_retry),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(ContentMarginHalf))

            TextButton(
                onClick = onOpenInBrowser,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = primaryDark,
                ),
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_open_in_browser),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(ContentMarginHalf))
                Text(
                    text = stringResource(Res.string.global_open_browser),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * 缩略图可见但原图加载失败时的底部紧凑错误提示条。
 *
 * 保持主体缩略图可见，并在底部提供明确的失败原因、重试与浏览器兜底操作。
 *
 * @param modifier 修饰符。
 * @param uiError 本地化错误信息。
 * @param onRetry 点击重试按钮回调。
 * @param onOpenInBrowser 点击在浏览器中打开按钮回调。
 */
@Composable
private fun PreviewImageCompactErrorBanner(
    modifier: Modifier = Modifier,
    uiError: UiError,
    onRetry: () -> Unit,
    onOpenInBrowser: () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        shape = RoundedCornerShape(24.dp),
        color = surfaceContainerLowDark.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, outlineVariantDark.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(surfaceContainerHighDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_broken_image),
                        contentDescription = null,
                        tint = onSurfaceVariantDark,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.preview_image_full_load_failed),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = uiError.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = onSurfaceVariantDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onOpenInBrowser,
                    shape = CircleShape,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = primaryDark,
                    ),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_open_in_browser),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.global_open_browser),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = onRetry,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryDark,
                        contentColor = onPrimaryDark,
                    ),
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_refresh),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(Res.string.preview_image_retry),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

/**
 * 长按图片弹出的 Material 3 原生底部操作菜单（无顶部拖拽条，`ModalBottomSheet` + [ListItem]）。
 *
 * @param state 底部弹窗状态。
 * @param options 菜单选项列表。
 * @param onOptionClick 点击某个选项时的回调。
 */
@Composable
private fun PreviewActionBottomSheet(
    state: BottomSheetDialogState,
    options: PersistentList<ComposeTextTab<Int>>,
    onOptionClick: (ComposeTextTab<Int>) -> Unit,
) {
    BottomSheetDialog(
        state = state,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = ContentMarginHalf, bottom = ContentMargin),
        ) {
            options.fastForEach { option ->
                ListItem(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOptionClick(option) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        Icon(
                            imageVector = vectorResource(previewMenuIcon(option.type)),
                            contentDescription = null,
                        )
                    },
                ) {
                    Text(text = option.displayText())
                }
            }
        }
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
 * 可复用的动态圆角形状，在 `graphicsLayer` 动画帧中直接更新 [radiusPx] 以避免逐帧分配 `RoundedCornerShape`。
 */
internal class DynamicRoundedCornerShape : Shape {
    var radiusPx: Float = 0f

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val radius = radiusPx.coerceAtLeast(0f)
        if (radius <= 0f) {
            return Outline.Rectangle(size.toRect())
        }
        val clamped = min(radius, min(size.width, size.height) / 2f)
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(clamped, clamped),
            ),
        )
    }
}

/**
 * 沿当前拖拽向量方向扣除 `touchSlop`，避免全新拖拽跨过阈值锁定时画面发生瞬移跳变。
 *
 * @param drag 跨越触发阈值时的累计拖拽向量。
 * @param touchSlop 系统触摸滑动阈值（像素）。
 */
internal fun subtractTouchSlop(drag: Offset, touchSlop: Float): Offset {
    val magnitude = hypot(drag.x, drag.y)
    if (magnitude <= touchSlop || magnitude <= 0f) return Offset.Zero
    val scale = (magnitude - touchSlop) / magnitude
    return Offset(drag.x * scale, drag.y * scale)
}

/**
 * 按当前展开进度缩放退出动画时长，避免在展开尚未完成时触发关闭出现过慢拖尾。
 *
 * @param baseDurationMs 完全展开状态下的基准退出时长（毫秒）。
 * @param currentExpandProgress 当前展开进度（`0f..1f`）。
 */
internal fun resolveScaledExitDurationMs(
    baseDurationMs: Int,
    currentExpandProgress: Float,
): Int {
    val clamped = currentExpandProgress.coerceIn(0f, 1f)
    if (clamped <= 0.001f || baseDurationMs <= 0) return 0
    return (baseDurationMs * clamped).toInt().coerceAtLeast(1)
}

/**
 * 判断源缩略图边界在当前全屏容器尺寸下是否有效且位于可视区域内，
 * 避免对滚出屏幕或深链场景执行错误的原位展开。
 *
 * @param containerSize 当前预览容器的像素尺寸。
 */
private fun SharedSourceBounds?.isUsableFor(containerSize: IntSize): Boolean {
    if (this == null || !isValid) return false
    if (containerSize.width <= 0 || containerSize.height <= 0) return false
    val cw = containerSize.width.toFloat()
    val ch = containerSize.height.toFloat()
    val visibleHorizontally = boundsInRoot.right > 0f && boundsInRoot.left < cw
    val visibleVertically = boundsInRoot.bottom > 0f && boundsInRoot.top < ch
    return visibleHorizontally && visibleVertically
}

/**
 * 判断当前图片是否已被用户放大（仅在未放大状态下启用拖拽返回手势）。
 */
private fun CoilZoomState?.isZoomed(): Boolean {
    val state = this ?: return false
    return state.zoomable.userTransform.scaleX > ZOOM_SCALE_EPSILON ||
        state.zoomable.userTransform.scaleY > ZOOM_SCALE_EPSILON
}

@Composable
@Preview
private fun PreviewMainScreen() {
    PreviewColumn(modifier = Modifier.fillMaxSize()) {
        PreviewMainScreen(
            uiState = UiState(PreviewMainState(0, title = "1/1")),
            onUiEvent = {},
            onActionEvent = {},
        )
    }
}

@Composable
@Preview
private fun PreviewImageErrorCardPreview() {
    PreviewColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            PreviewImageErrorCard(
                modifier = Modifier.padding(horizontal = 24.dp),
                uiError = UiError.Resource(Res.string.error_network_timeout),
                onRetry = {},
                onOpenInBrowser = {},
            )
        }
    }
}

@Composable
@Preview
private fun PreviewImageCompactErrorBannerPreview() {
    PreviewColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            PreviewImageCompactErrorBanner(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(ContentMargin),
                uiError = UiError.Resource(Res.string.error_network_timeout),
                onRetry = {},
                onOpenInBrowser = {},
            )
        }
    }
}
