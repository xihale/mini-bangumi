package top.xihale.bangumi.mini.shared.ui.component.scroll

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt

/**
 * 触发沉浸隐藏所需累积的向下滚动距离阈值。
 */
private val ZenHideThreshold = 24.dp

/**
 * 触发沉浸恢复显示所需累积的向上滚动距离阈值（更短以提供灵敏的 Quick Return 体验）。
 */
private val ZenShowThreshold = 12.dp

/**
 * 非组合环境直接构造 [ZenChromeState] 时使用的默认临界阻尼弹簧参数。
 */
private val ZenChromeFallbackSpringSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/**
 * 标题栏内容淡出速率系数，使文字与图标在滑入状态栏区域前柔和消失。
 */
private const val ZEN_CONTENT_ALPHA_MULTIPLIER = 1.15f

/**
 * 标题栏折叠后保留在状态栏下方的底色遮罩最大不透明度。
 */
private const val ZEN_STATUS_BAR_SCRIM_ALPHA = 0.92f

/**
 * 独立状态栏保护遮罩在完全折叠时的纯色底罩不透明度。
 */
private const val ZEN_STATUS_BAR_OVERLAY_SOLID_ALPHA = 0.96f

/**
 * 独立状态栏保护遮罩下方渐变过渡区域在完全折叠时的起始不透明度。
 */
private const val ZEN_STATUS_BAR_OVERLAY_FADE_ALPHA = 0.85f

/**
 * 判定为完全隐藏的状态阈值，用于控制折叠态状态栏点击恢复手势。
 */
private const val ZEN_FULLY_COLLAPSED_THRESHOLD = 0.98f

/**
 * 沉浸式浏览（Zen Mode）导航栏与底栏联动控制器。
 *
 * 通过监听 [NestedScrollConnection.onPostScroll] 的实际消费位移（`consumed.y`）判断滚动意图，
 * 避免不可滚动短列表、下拉刷新与水平翻页误触发隐藏；动画进度通过 [collapseFraction] 暴露，
 * 推荐仅在 Layout / Draw 阶段读取以保持零重组。
 *
 * @param coroutineScope 执行显隐过渡动画的协程作用域。
 * @param density 屏幕密度，用于将滚动阈值转换为像素。
 * @param initialEnabled 初始是否启用沉浸式自动隐藏。
 * @param initialReducedMotion 初始是否启用系统减弱动态效果。
 * @param initialAnimationSpec 导航栏与底栏显隐过渡使用的动画规格。
 */
@Stable
class ZenChromeState(
    private val coroutineScope: CoroutineScope,
    private val density: Density,
    initialEnabled: Boolean = true,
    initialReducedMotion: Boolean = false,
    initialAnimationSpec: AnimationSpec<Float> = ZenChromeFallbackSpringSpec,
) {
    private val hideThresholdPx: Float
        get() = with(density) { ZenHideThreshold.toPx() }

    private val showThresholdPx: Float
        get() = with(density) { ZenShowThreshold.toPx() }

    private val animatable = Animatable(0f)
    private var animationJob: Job? = null
    private var targetCollapsed: Boolean = false
    private var accumulatedDeltaPx: Float = 0f
    private var reducedMotion: Boolean = initialReducedMotion
    private var animationSpec: AnimationSpec<Float> = initialAnimationSpec

    /**
     * 当前是否启用滑动自动隐藏。
     */
    var enabled by mutableStateOf(initialEnabled)
        internal set

    /**
     * 当前折叠进度：`0f` 表示全部显示，`1f` 表示全部隐藏。
     */
    var collapseFraction by mutableFloatStateOf(0f)
        private set

    /**
     * 供子级或底栏消费的隐藏状态判断。
     */
    val isHidden: Boolean
        get() = collapseFraction >= 0.5f

    /**
     * 供子级滑动容器挂载的嵌套滚动监听器。
     */
    val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            if (!enabled || (source != NestedScrollSource.UserInput && source != NestedScrollSource.SideEffect)) {
                return Offset.Zero
            }
            val dy = consumed.y
            if (dy == 0f) {
                return Offset.Zero
            }
            handleVerticalScroll(dy)
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            accumulatedDeltaPx = 0f
            return Velocity.Zero
        }
    }

    /**
     * 处理实际被内容列表消费的垂直滚动量。
     *
     * @param dy 垂直消费位移，负值表示向下浏览内容，正值表示向上回看内容。
     */
    private fun handleVerticalScroll(dy: Float) {
        if (dy < 0f) {
            if (accumulatedDeltaPx > 0f) {
                accumulatedDeltaPx = 0f
            }
            accumulatedDeltaPx += dy
            if (!targetCollapsed && accumulatedDeltaPx <= -hideThresholdPx) {
                accumulatedDeltaPx = 0f
                collapse()
            }
        } else if (dy > 0f) {
            if (accumulatedDeltaPx < 0f) {
                accumulatedDeltaPx = 0f
            }
            accumulatedDeltaPx += dy
            if (targetCollapsed && accumulatedDeltaPx >= showThresholdPx) {
                accumulatedDeltaPx = 0f
                expand()
            }
        }
    }

    /**
     * 更新是否启用自动隐藏；关闭时会立即恢复显示。
     *
     * @param value 目标启用状态。
     */
    internal fun updateEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value
        accumulatedDeltaPx = 0f
        if (!value) {
            expand()
        }
    }

    /**
     * 更新减弱动态效果开关与显隐过渡动画规格；若在动画途中开启减弱动态效果则立即落位。
     *
     * @param reducedMotion 是否启用系统减弱动态效果。
     * @param animationSpec 显隐过渡使用的动画规格。
     */
    internal fun updateMotion(
        reducedMotion: Boolean,
        animationSpec: AnimationSpec<Float>,
    ) {
        this.reducedMotion = reducedMotion
        this.animationSpec = animationSpec
        if (reducedMotion && animationJob?.isActive == true) {
            animateTo(collapsed = targetCollapsed)
        }
    }

    /**
     * 平滑隐藏导航栏与底栏。
     */
    fun collapse() {
        if (!enabled || targetCollapsed) return
        animateTo(collapsed = true)
    }

    /**
     * 平滑恢复显示导航栏与底栏。
     */
    fun expand() {
        if (!targetCollapsed && collapseFraction <= 0f) return
        animateTo(collapsed = false)
    }

    /**
     * 无动画直接恢复显示，常用于页面初始化或状态重置。
     */
    fun expandSnap() {
        targetCollapsed = false
        accumulatedDeltaPx = 0f
        animationJob?.cancel()
        animationJob = null
        collapseFraction = 0f
        coroutineScope.launch {
            animatable.snapTo(0f)
        }
    }

    private fun animateTo(collapsed: Boolean) {
        targetCollapsed = collapsed
        val targetValue = if (collapsed) 1f else 0f
        animationJob?.cancel()
        if (reducedMotion) {
            collapseFraction = targetValue
            animationJob = coroutineScope.launch {
                animatable.snapTo(targetValue)
            }
            return
        }
        val initialVelocity = animatable.velocity
        val spec = animationSpec
        animationJob = coroutineScope.launch {
            animatable.animateTo(
                targetValue = targetValue,
                animationSpec = spec,
                initialVelocity = initialVelocity,
            ) {
                collapseFraction = value
            }
        }
    }
}

/**
 * 当前作用域生效的 [ZenChromeState] 及其所有权标记。
 *
 * 仅在 [isOwner] 为 `true` 的最外层容器挂载 [NestedScrollConnection]，避免嵌套页面重复累计滚动量。
 *
 * @param state 生效的沉浸式状态控制器。
 * @param isOwner 当前组合节点是否为该控制器的拥有者。
 */
@Stable
data class ZenChromeScope(
    val state: ZenChromeState,
    val isOwner: Boolean,
)

/**
 * 当前作用域悬浮底部导航栏占用的安全内边距（不含系统导航栏本身）。
 */
val LocalZenBottomBarPadding = staticCompositionLocalOf { 0.dp }

/**
 * 悬浮胶囊底栏默认高度。
 */
val ZenFloatingBottomBarHeight: Dp = 64.dp

/**
 * 悬浮胶囊底栏距系统手势条的底部外边距。
 */
val ZenFloatingBottomBarMarginBottom: Dp = 14.dp

/**
 * 带悬浮操作按钮（56dp FAB）的可滚动列表底部额外避让间距，
 * 使列表最后一项右下角交互区域完整越过 FAB。
 */
val ZenFabBottomClearance: Dp = 76.dp

/**
 * 返回排除底部系统导航栏后的 [ScaffoldDefaults.contentWindowInsets]。
 *
 * 在由 [zenContentBottomPadding] 统一承担底部导航栏内边距的页面中，将其传入 Material 3
 * `Scaffold` 的 `contentWindowInsets`，可避免列表内容区与悬浮按钮重复叠加底部系统栏留白，
 * 同时保留顶部状态栏与横屏水平方向系统边距。
 */
@Composable
fun zenScaffoldContentWindowInsets(): WindowInsets {
    return ScaffoldDefaults.contentWindowInsets.exclude(
        WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
    )
}

/**
 * 计算全屏沉浸式可滚动列表的底部留白，使最后一项与悬浮按钮都能越过悬浮胶囊底栏。
 *
 * @param extra 额外的视觉呼吸间距，默认 `12.dp`。
 */
@Composable
fun zenContentBottomPadding(extra: Dp = 12.dp): Dp {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return LocalZenBottomBarPadding.current + navBarBottom + extra
}

/**
 * 计算带悬浮操作按钮（FAB）的全屏沉浸式可滚动列表底部留白，
 * 在系统导航栏与悬浮胶囊底栏的基础上叠加 [extra] 避让间距。
 *
 * @param extra 避让悬浮按钮所需的额外底部间距，默认 [ZenFabBottomClearance]（`76.dp`）。
 */
@Composable
fun zenFabContentBottomPadding(extra: Dp = ZenFabBottomClearance): Dp {
    return zenContentBottomPadding(extra = extra)
}

/**
 * 当前组合层级共享的沉浸式滚动控制器。
 */
val LocalZenChromeState = staticCompositionLocalOf<ZenChromeState?> { null }

/**
 * 创建并记住一个独立的 [ZenChromeState]。
 *
 * @param enabled 是否启用下滑自动隐藏。
 * @param reducedMotion 是否启用系统减弱动态效果，默认读取 [LocalReducedMotion]。
 * @param animationSpec 显隐过渡使用的动画规格，默认读取 `MaterialTheme.motionScheme.defaultSpatialSpec()`。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberZenChromeState(
    enabled: Boolean = true,
    reducedMotion: Boolean = LocalReducedMotion.current,
    animationSpec: AnimationSpec<Float> = MaterialTheme.motionScheme.defaultSpatialSpec(),
): ZenChromeState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val state = remember(scope, density) {
        ZenChromeState(
            coroutineScope = scope,
            density = density,
            initialEnabled = enabled,
            initialReducedMotion = reducedMotion,
            initialAnimationSpec = animationSpec,
        )
    }
    LaunchedEffect(state, enabled) {
        state.updateEnabled(enabled)
    }
    LaunchedEffect(state, reducedMotion, animationSpec) {
        state.updateMotion(
            reducedMotion = reducedMotion,
            animationSpec = animationSpec,
        )
    }
    return state
}

/**
 * 获取当前生效的沉浸式控制器；若父级已提供（例如 `MainScreen`）则复用父级实例且不重复挂载监听。
 *
 * @param enabled 当没有父级控制器时，用于初始化本地控制器的开关状态。
 */
@Composable
fun rememberEffectiveZenChromeState(enabled: Boolean = true): ZenChromeScope {
    val parentState = LocalZenChromeState.current
    if (parentState != null) {
        return remember(parentState) {
            ZenChromeScope(state = parentState, isOwner = false)
        }
    }
    val localState = rememberZenChromeState(enabled = enabled)
    return remember(localState) {
        ZenChromeScope(state = localState, isOwner = true)
    }
}

/**
 * 仅在当前节点拥有控制器时挂载嵌套滚动监听，避免主框架与子 Tab 重复触发。
 *
 * @param scope 当前作用域的沉浸式控制器封装。
 */
fun Modifier.zenScrollSource(scope: ZenChromeScope): Modifier {
    return if (scope.isOwner) {
        this.nestedScroll(scope.state.nestedScrollConnection)
    } else {
        this
    }
}

/**
 * 可随 [ZenChromeState] 平滑向上收起并淡出的顶部栏容器。
 *
 * 动画进度仅在 Layout 与 Draw 阶段读取，避免逐帧重组。
 * 当 [preserveStatusBarInset] 为 `true` 时，收起后会保留状态栏高度并绘制半透明底色遮罩，
 * 确保系统时间与图标清晰可读；点击遮罩区域可快速唤回导航栏。
 *
 * @param modifier 外部修饰符。
 * @param state 沉浸式滚动控制器；为空时回退至普通静态容器。
 * @param preserveStatusBarInset 是否保留顶部系统状态栏高度并绘制遮罩。
 * @param windowInsets 需要保留的系统边距，默认取可见状态栏顶部与水平边距。
 * @param content 需要随滚动收起的顶部栏内容。
 */
@Composable
fun ZenCollapsibleHeader(
    modifier: Modifier = Modifier,
    state: ZenChromeState? = LocalZenChromeState.current,
    preserveStatusBarInset: Boolean = true,
    windowInsets: WindowInsets = WindowInsets.statusBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
    content: @Composable () -> Unit,
) {
    if (state == null) {
        Box(modifier = modifier) { content() }
        return
    }

    val density = LocalDensity.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val statusBarTopPx = if (preserveStatusBarInset) windowInsets.getTop(density) else 0
    val statusBarTopDp = with(density) { statusBarTopPx.toDp() }
    val isFullyCollapsed by remember(state) {
        derivedStateOf { state.collapseFraction >= ZEN_FULLY_COLLAPSED_THRESHOLD }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minHeight = 0))
                    val fullHeight = placeable.height
                    val minHeight = statusBarTopPx.coerceAtMost(fullHeight)
                    val fraction = state.collapseFraction.coerceIn(0f, 1f)
                    val visibleHeight = (minHeight + (fullHeight - minHeight) * (1f - fraction)).roundToInt()
                    val collapsedOffset = fullHeight - visibleHeight

                    layout(placeable.width, visibleHeight) {
                        placeable.placeRelative(0, -collapsedOffset)
                    }
                }
                .graphicsLayer {
                    val fraction = state.collapseFraction.coerceIn(0f, 1f)
                    alpha = (1f - fraction * ZEN_CONTENT_ALPHA_MULTIPLIER).coerceIn(0f, 1f)
                },
            content = { content() },
        )

        if (preserveStatusBarInset && statusBarTopPx > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(statusBarTopDp)
                    .drawBehind {
                        val fraction = state.collapseFraction.coerceIn(0f, 1f)
                        if (fraction > 0f) {
                            drawRect(
                                color = surfaceColor,
                                alpha = ZEN_STATUS_BAR_SCRIM_ALPHA * fraction,
                            )
                        }
                    }
                    .then(
                        if (isFullyCollapsed) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = state::expand,
                            )
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}

/**
 * 计算独立状态栏保护遮罩纯色区域的不透明度。
 *
 * @param collapseFraction 当前沉浸式折叠进度，函数内部会钳制到 `0f..1f`。
 */
internal fun zenStatusBarSolidScrimAlpha(collapseFraction: Float): Float {
    return ZEN_STATUS_BAR_OVERLAY_SOLID_ALPHA * collapseFraction.coerceIn(0f, 1f)
}

/**
 * 计算独立状态栏保护遮罩下方渐变过渡区域的起始不透明度。
 *
 * @param collapseFraction 当前沉浸式折叠进度，函数内部会钳制到 `0f..1f`。
 */
internal fun zenStatusBarFadeScrimAlpha(collapseFraction: Float): Float {
    return ZEN_STATUS_BAR_OVERLAY_FADE_ALPHA * collapseFraction.coerceIn(0f, 1f)
}

/**
 * 计算悬浮按钮随沉浸式折叠进度向下隐藏的垂直位移像素。
 *
 * @param collapseFraction 当前沉浸式折叠进度，函数内部会钳制到 `0f..1f`。
 * @param hideTravelPx 完全折叠时向下位移的最大像素距离。
 */
internal fun zenCollapsibleFabTranslationY(
    collapseFraction: Float,
    hideTravelPx: Float,
): Float {
    return collapseFraction.coerceIn(0f, 1f) * hideTravelPx
}

/**
 * 计算悬浮按钮随沉浸式折叠进度淡出的不透明度。
 *
 * @param collapseFraction 当前沉浸式折叠进度，函数内部会钳制到 `0f..1f`。
 */
internal fun zenCollapsibleFabAlpha(collapseFraction: Float): Float {
    val progress = collapseFraction.coerceIn(0f, 1f)
    return (1f - progress * ZEN_CONTENT_ALPHA_MULTIPLIER).coerceIn(0f, 1f)
}

/**
 * 沉浸式折叠态下的顶部双层状态栏保护遮罩（状态栏纯色遮罩 + 下方垂直渐变缓冲）。
 *
 * 动画进度仅在 `drawBehind` 阶段读取以保持零重组；当 [chromeState] 为 `null` 时不输出任何覆盖层。
 *
 * @param chromeState 沉浸式滚动控制器，默认读取 [LocalZenChromeState]。
 * @param modifier 外部修饰符（例如 `Modifier.align(Alignment.TopStart)`）。
 * @param surfaceColor 遮罩底色，默认取 [MaterialTheme.colorScheme.surface]。
 * @param fadeHeight 状态栏下方垂直渐变缓冲高度，默认取 [ContentMarginHalf]。
 */
@Composable
fun ZenStatusBarScrim(
    chromeState: ZenChromeState? = LocalZenChromeState.current,
    modifier: Modifier = Modifier,
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
    fadeHeight: Dp = ContentMarginHalf,
) {
    if (chromeState == null) return

    val fadeBrush = remember(surfaceColor) {
        Brush.verticalGradient(
            colors = listOf(
                surfaceColor,
                Color.Transparent,
            ),
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .drawBehind {
                    val alpha = zenStatusBarSolidScrimAlpha(chromeState.collapseFraction)
                    if (alpha > 0f) {
                        drawRect(color = surfaceColor, alpha = alpha)
                    }
                },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(fadeHeight)
                .drawBehind {
                    val alpha = zenStatusBarFadeScrimAlpha(chromeState.collapseFraction)
                    if (alpha > 0f) {
                        drawRect(
                            brush = fadeBrush,
                            alpha = alpha,
                        )
                    }
                },
        )
    }
}

/**
 * 使悬浮按钮随 [ZenChromeState] 的折叠进度平滑下移并淡出。
 *
 * 动画进度仅在 `graphicsLayer` 阶段读取以保持零重组；当 [chromeState] 为 `null` 时原样返回。
 *
 * @param chromeState 沉浸式滚动控制器；为空时不做位移和透明度变换。
 * @param hideTravel 完全折叠时向下移动的距离，默认 `48.dp`。
 */
fun Modifier.zenCollapsibleFab(
    chromeState: ZenChromeState?,
    hideTravel: Dp = 48.dp,
): Modifier {
    if (chromeState == null) return this
    return this.graphicsLayer {
        val progress = chromeState.collapseFraction
        translationY = zenCollapsibleFabTranslationY(
            collapseFraction = progress,
            hideTravelPx = hideTravel.toPx(),
        )
        alpha = zenCollapsibleFabAlpha(collapseFraction = progress)
    }
}
