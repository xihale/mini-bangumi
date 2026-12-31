package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class BgmCollapsingSlot {
    TOP_BAR,
    COLLAPSE,
    CONTENT,
    OVERLAY
}

@Stable
class BgmCollapsingScaffoldState(
    initialOffset: Float = 0f,
    initialOffsetLimit: Int = 0,
) {
    private val mutatorMutex = MutatorMutex()

    @Volatile
    private var activeAnimationJob: Job? = null

    var currentOffset by mutableFloatStateOf(initialOffset)
        internal set

    var offsetLimit by mutableIntStateOf(initialOffsetLimit)
        internal set

    val progress: Float
        get() = if (offsetLimit == 0) 0f
        else (abs(currentOffset) / abs(offsetLimit).toFloat()).coerceIn(0f, 1f)

    val isCollapsed: Boolean
        get() = offsetLimit < 0 && currentOffset <= offsetLimit.toFloat()

    val isExpanded: Boolean
        get() = currentOffset >= 0f

    internal suspend fun <R> animate(
        priority: MutatePriority = MutatePriority.Default,
        block: suspend () -> R,
    ): R = mutatorMutex.mutate(priority) {
        val currentJob = currentCoroutineContext()[Job]
        activeAnimationJob = currentJob
        try {
            block()
        } finally {
            if (activeAnimationJob === currentJob) {
                activeAnimationJob = null
            }
        }
    }

    internal fun cancelActiveAnimation() {
        activeAnimationJob?.cancel()
    }

    suspend fun collapse() {
        animate {
            val targetLimit = offsetLimit
            if (targetLimit < 0 && currentOffset > targetLimit.toFloat()) {
                AnimationState(initialValue = currentOffset).animateTo(
                    targetValue = targetLimit.toFloat(),
                ) {
                    val limit = offsetLimit
                    if (limit >= 0) {
                        cancelAnimation()
                    } else {
                        currentOffset = value.coerceIn(limit.toFloat(), 0f)
                    }
                }
            }
        }
    }

    suspend fun expand() {
        animate {
            val targetLimit = offsetLimit
            if (targetLimit < 0 && currentOffset < 0f) {
                AnimationState(initialValue = currentOffset).animateTo(
                    targetValue = 0f,
                ) {
                    val limit = offsetLimit
                    if (limit >= 0) {
                        cancelAnimation()
                    } else {
                        currentOffset = value.coerceIn(limit.toFloat(), 0f)
                    }
                }
            }
        }
    }

    fun expandSnap() {
        cancelActiveAnimation()
        currentOffset = 0f
    }

    internal fun onDragStarted() {
        cancelActiveAnimation()
    }

    internal fun dispatchDragDelta(delta: Float): Float {
        cancelActiveAnimation()
        val limit = offsetLimit
        if (limit >= 0 || delta == 0f) return 0f
        val oldOffset = currentOffset
        val newOffset = (oldOffset + delta).coerceIn(limit.toFloat(), 0f)
        currentOffset = newOffset
        return newOffset - oldOffset
    }

    internal fun consumePreScroll(delta: Float): Float {
        if (delta != 0f) {
            cancelActiveAnimation()
        }
        val limit = offsetLimit
        if (limit < 0 && delta < 0f && currentOffset > limit.toFloat()) {
            val oldOffset = currentOffset
            val newOffset = (oldOffset + delta).coerceAtLeast(limit.toFloat())
            currentOffset = newOffset
            return newOffset - oldOffset
        }
        return 0f
    }

    internal fun consumePostScroll(delta: Float): Float {
        if (delta != 0f) {
            cancelActiveAnimation()
        }
        val limit = offsetLimit
        if (limit < 0 && delta > 0f && currentOffset < 0f) {
            val oldOffset = currentOffset
            val newOffset = (oldOffset + delta).coerceAtMost(0f)
            currentOffset = newOffset
            return newOffset - oldOffset
        }
        return 0f
    }

    internal suspend fun performDecayFling(
        initialVelocity: Float,
        decaySpec: DecayAnimationSpec<Float>,
    ): Float {
        val initialLimit = offsetLimit
        if (initialLimit >= 0 || initialVelocity == 0f) return initialVelocity
        if (initialVelocity < 0f && currentOffset <= initialLimit.toFloat()) return initialVelocity
        if (initialVelocity > 0f && currentOffset >= 0f) return initialVelocity

        return animate {
            val currentLimit = offsetLimit
            if (currentLimit >= 0) return@animate initialVelocity
            if (initialVelocity < 0f && currentOffset <= currentLimit.toFloat()) return@animate initialVelocity
            if (initialVelocity > 0f && currentOffset >= 0f) return@animate initialVelocity

            val startOffset = currentOffset
            var lastValue = startOffset
            var remainingVelocity = initialVelocity
            var stoppedAtBound = false

            AnimationState(
                initialValue = startOffset,
                initialVelocity = initialVelocity,
            ).animateDecay(
                animationSpec = decaySpec,
            ) {
                val frameLimit = offsetLimit
                if (frameLimit >= 0) {
                    remainingVelocity = velocity
                    stoppedAtBound = true
                    cancelAnimation()
                    return@animateDecay
                }

                val delta = value - lastValue
                lastValue = value
                remainingVelocity = velocity

                val limitFloat = frameLimit.toFloat()
                val newOffset = (currentOffset + delta).coerceIn(limitFloat, 0f)
                currentOffset = newOffset

                val reachedBound = (initialVelocity < 0f && newOffset <= limitFloat) ||
                    (initialVelocity > 0f && newOffset >= 0f)
                if (reachedBound) {
                    stoppedAtBound = true
                    cancelAnimation()
                }
            }

            if (stoppedAtBound) remainingVelocity else 0f
        }
    }

    internal suspend fun consumePreFling(
        velocity: Float,
        decaySpec: DecayAnimationSpec<Float>,
    ): Float {
        val limit = offsetLimit
        if (limit < 0 && velocity < 0f && currentOffset > limit.toFloat()) {
            val remainingVelocity = performDecayFling(velocity, decaySpec)
            return velocity - remainingVelocity
        }
        return 0f
    }

    internal suspend fun consumePostFling(
        velocity: Float,
        decaySpec: DecayAnimationSpec<Float>,
    ): Float {
        val limit = offsetLimit
        if (limit < 0 && velocity > 0f && currentOffset < 0f) {
            val remainingVelocity = performDecayFling(velocity, decaySpec)
            return velocity - remainingVelocity
        }
        return 0f
    }

    companion object {
        val Saver: Saver<BgmCollapsingScaffoldState, *> = Saver(
            save = { listOf(it.currentOffset, it.offsetLimit) },
            restore = {
                val list = it as List<*>
                BgmCollapsingScaffoldState(
                    initialOffset = (list[0] as Number).toFloat(),
                    initialOffsetLimit = (list[1] as Number).toInt()
                )
            }
        )
    }
}

@Composable
fun rememberCollapsingScaffoldState(
    initialOffset: Float = 0f,
    initialOffsetLimit: Int = 0,
): BgmCollapsingScaffoldState {
    return rememberSaveable(saver = BgmCollapsingScaffoldState.Saver) {
        BgmCollapsingScaffoldState(initialOffset, initialOffsetLimit)
    }
}

@Composable
fun BgmCollapsingScaffold(
    modifier: Modifier = Modifier,
    state: ScrollState = rememberScrollState(),
    collapsingState: BgmCollapsingScaffoldState = rememberCollapsingScaffoldState(),
    windowInsets: WindowInsets = WindowInsets(0, 0, 0, 0),
    collapse: @Composable BoxScope.(pinPadding: PaddingValues) -> Unit,
    topBar: @Composable (BoxScope.(progress: () -> Float) -> Unit)? = null,
    overlay: @Composable (() -> Unit)? = null,
    content: @Composable BoxScope.(progress: () -> Float) -> Unit,
) {
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    var minHeightPx by rememberSaveable { mutableIntStateOf(0) }
    var maxHeightPx by rememberSaveable { mutableIntStateOf(0) }

    // Header 可以向上移动的最大距离 (负值)
    val calculatedOffsetLimit = -(maxHeightPx - minHeightPx).coerceAtLeast(0)
    SideEffect {
        collapsingState.offsetLimit = calculatedOffsetLimit
    }

    val offsetLimit = collapsingState.offsetLimit

    // 当 Header 测量完成 (maxHeightPx > 0 且 offsetLimit < 0) 且 offsetLimit 发生变化时进行边界校准
    LaunchedEffect(maxHeightPx, offsetLimit) {
        if (maxHeightPx > 0 && offsetLimit < 0) {
            collapsingState.currentOffset = collapsingState.currentOffset.coerceIn(offsetLimit.toFloat(), 0f)
        }
    }

    // 真实物理衰减惯性滚动 (Fling Momentum)
    val decaySpec = remember(density) { splineBasedDecay<Float>(density) }

    // 进度计算使用 Lambda 闭包与 derivedStateOf
    val scrollProgressLambda: () -> Float = remember(collapsingState) {
        return@remember { collapsingState.progress }
    }

    // 计算是否完全展开到最顶端
    val isAtTop by remember(collapsingState) {
        derivedStateOf { collapsingState.isExpanded }
    }

    // 统一 NestedScrollConnection 滚动手势控制器
    val nestedScrollConnection = remember(collapsingState, decaySpec) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 上滑 (delta < 0)：优先折叠 Header
                val consumed = collapsingState.consumePreScroll(available.y)
                return if (consumed != 0f) Offset(0f, consumed) else Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // 下滑 (delta > 0)：子列表滚到最顶端后，剩余下滑量展开 Header
                val consumedByHeader = collapsingState.consumePostScroll(available.y)
                return if (consumedByHeader != 0f) Offset(0f, consumedByHeader) else Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                // 上滑惯性：若 Header 未完全收起，优先惯性折叠 Header
                val consumed = collapsingState.consumePreFling(available.y, decaySpec)
                return if (consumed != 0f) Velocity(0f, consumed) else Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // 下滑惯性：Content 滚动到顶后剩余的惯性，拉出 Header
                val consumedByHeader = collapsingState.consumePostFling(available.y, decaySpec)
                return if (consumedByHeader != 0f) Velocity(0f, consumedByHeader) else Velocity.Zero
            }
        }
    }

    // TopBar 专用的直接拖拽 Modifier (带真实物理惯性)
    val topBarDragModifier = Modifier
        .fillMaxWidth()
        .draggable(
            orientation = Orientation.Vertical,
            state = rememberDraggableState { delta ->
                collapsingState.dispatchDragDelta(delta)
            },
            onDragStarted = {
                collapsingState.onDragStarted()
            },
            onDragStopped = { velocity ->
                if (collapsingState.offsetLimit < 0 && velocity != 0f) {
                    coroutineScope.launch {
                        collapsingState.performDecayFling(velocity, decaySpec)
                    }
                }
            }
        )

    // Content 专用的拖拽 Modifier (保证不可滚动/短内容拖拽时也可以折叠展开 Header，带真实物理惯性)
    val contentDragModifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.surface)
        .draggable(
            orientation = Orientation.Vertical,
            state = rememberDraggableState { delta ->
                collapsingState.dispatchDragDelta(delta)
            },
            onDragStarted = {
                collapsingState.onDragStarted()
            },
            onDragStopped = { velocity ->
                if (collapsingState.offsetLimit < 0 && velocity != 0f) {
                    coroutineScope.launch {
                        collapsingState.performDecayFling(velocity, decaySpec)
                    }
                }
            }
        )

    SubcomposeLayout(
        modifier = modifier
            .windowInsetsPadding(windowInsets)
            .nestedScroll(nestedScrollConnection)
    ) { constraints ->
        val topBarPlaceable = subcompose(BgmCollapsingSlot.TOP_BAR) {
            if (topBar != null) {
                Box(modifier = topBarDragModifier) {
                    topBar(scrollProgressLambda)
                }
            }
        }.firstOrNull()?.measure(constraints.copy(minHeight = 0))

        val measuredMinHeight = topBarPlaceable?.height ?: 0
        if (minHeightPx != measuredMinHeight) {
            minHeightPx = measuredMinHeight
        }
        val pinPadding = with(density) { PaddingValues(top = minHeightPx.toDp()) }

        val collapsePlaceable = subcompose(BgmCollapsingSlot.COLLAPSE) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(state)
            ) {
                collapse(pinPadding)
            }
        }.firstOrNull()?.measure(constraints.copy(minHeight = 0, maxHeight = 262142))

        val measuredMaxHeight = collapsePlaceable?.height ?: 0
        if (maxHeightPx != measuredMaxHeight) {
            maxHeightPx = measuredMaxHeight
        }

        // --- 测量 Content 区域 ---
        val contentConstraints = constraints.copy(minHeight = 0)
        val contentPlaceable = subcompose(BgmCollapsingSlot.CONTENT) {
            CompositionLocalProvider(LocalCollapsingPullRefresh provides isAtTop) {
                Box(modifier = contentDragModifier) {
                    content(scrollProgressLambda)
                }
            }
        }.first().measure(contentConstraints.copy(maxHeight = contentConstraints.maxHeight - minHeightPx))

        // --- 测量 Overlay ---
        val overlayPlaceable = subcompose(BgmCollapsingSlot.OVERLAY) {
            if (overlay != null) overlay()
        }.firstOrNull()?.measure(constraints)

        // --- 布局 (Layout) ---
        layout(constraints.maxWidth, constraints.maxHeight) {
            val currentOffsetPx = collapsingState.currentOffset.roundToInt()

            // Content: 位于 Header 底部，随 offset 移动
            contentPlaceable.placeRelative(
                x = 0,
                y = maxHeightPx + currentOffsetPx
            )

            // Collapse: 始终从 0 开始，随 offset 移动，实现折叠效果
            collapsePlaceable?.placeRelative(
                x = 0,
                y = currentOffsetPx
            )

            // TopBar: 固定不动
            topBarPlaceable?.placeRelative(x = 0, y = 0)

            // Overlay
            overlayPlaceable?.placeRelative(x = 0, y = 0)
        }
    }
}
