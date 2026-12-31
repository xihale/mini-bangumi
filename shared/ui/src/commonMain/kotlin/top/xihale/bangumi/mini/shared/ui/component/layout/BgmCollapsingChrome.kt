package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlin.coroutines.cancellation.CancellationException
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_back
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_back
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalHideNavIcon
import top.xihale.bangumi.mini.shared.libnative.component.StatusBarIconAppearanceEffect
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.image.ImageColorState
import top.xihale.bangumi.mini.shared.ui.theme.currentInDarkTheme

/**
 * 折叠顶栏渐变与图标对比度配置。
 *
 * @param scrimFadeStart 顶栏背景遮罩开始淡入的折叠进度阈值（0f~1f）。
 * @param titleFadeStart 顶栏标题开始淡入的折叠进度阈值（0f~1f）。
 * @param iconColorThreshold 顶栏图标从头部背景自适应色切换为 `onSurface` 的折叠进度阈值（0f~1f）。
 * @param actionIconAlpha 操作区图标透明度。
 */
@Immutable
data class BgmCollapsingTopAppBarStyle(
    val scrimFadeStart: Float,
    val titleFadeStart: Float,
    val iconColorThreshold: Float,
    val actionIconAlpha: Float,
)

/**
 * [BgmCollapsingTopAppBar] 的预设样式集合。
 */
object BgmCollapsingTopAppBarDefaults {
    /**
     * 适用于带模糊图片背景的详情页（如条目、人物、目录详情页）。
     */
    val ImageBackdrop = BgmCollapsingTopAppBarStyle(
        scrimFadeStart = 0f,
        titleFadeStart = 0f,
        iconColorThreshold = 0.5f,
        actionIconAlpha = 0.75f,
    )

    /**
     * 适用于纯 Surface 背景的个人中心与用户空间页面。
     */
    val SurfaceBackdrop = BgmCollapsingTopAppBarStyle(
        scrimFadeStart = 0.35f,
        titleFadeStart = 0.65f,
        iconColorThreshold = 0.5f,
        actionIconAlpha = 0.8f,
    )
}

/**
 * 当分页器切换到非首个标签页（`page != 0`）时自动折叠头部。
 *
 * 跳过初始页发射（`.drop(1)`），仅响应用户的实际切页行为。
 *
 * @param pagerState 页面对应的水平分页器状态。
 * @param collapsingState 折叠容器状态控制器。
 */
@Composable
fun CollapseOnNonInitialPageEffect(
    pagerState: PagerState,
    collapsingState: BgmCollapsingScaffoldState,
) {
    LaunchedEffect(pagerState, collapsingState) {
        snapshotFlow { pagerState.currentPage }
            .drop(1)
            .collectLatest { page ->
                if (page != 0) {
                    try {
                        collapsingState.collapse()
                    } catch (_: CancellationException) {
                        currentCoroutineContext().ensureActive()
                    }
                }
            }
    }
}

/**
 * 根据折叠进度与头部模糊背景图亮度动态切换系统状态栏图标明暗。
 *
 * @param collapsingState 折叠容器状态控制器。
 * @param imageColorState 头部模糊背景图亮度颜色状态。
 * @param collapseThreshold 判定头部已折叠并切回应用主题状态栏图标的进度阈值，默认 `0.5f`。
 */
@Composable
fun CollapsingHeaderStatusBarEffect(
    collapsingState: BgmCollapsingScaffoldState,
    imageColorState: ImageColorState,
    collapseThreshold: Float = 0.5f,
) {
    val appDarkTheme = currentInDarkTheme()
    val isHeaderCollapsed by remember(collapsingState, collapseThreshold) {
        derivedStateOf { collapsingState.progress > collapseThreshold }
    }
    val useLightStatusBarIcons = resolveCollapsingStatusBarLightIcons(
        isHeaderCollapsed = isHeaderCollapsed,
        appDarkTheme = appDarkTheme,
        headerContentColor = imageColorState.contentColor,
    )
    StatusBarIconAppearanceEffect(
        useLightIcons = useLightStatusBarIcons,
        restoreUseLightIcons = appDarkTheme,
    )
}

/**
 * 适配 [BgmCollapsingScaffold] 的渐变折叠顶栏。
 *
 * 在 `drawBehind` 与 `graphicsLayer` 阶段读取 [progressProvider]，避免滚动过程中触发顶栏重组。
 *
 * @param title 顶栏单行省略标题文本。
 * @param progressProvider 折叠进度提供器（0f 表示完全展开，1f 表示完全折叠）。
 * @param modifier 顶栏布局修饰符。
 * @param imageColorState 可选的头部模糊背景图颜色状态；传入后图标颜色在未折叠时跟随图片对比色，折叠后切换为 `onSurface`。
 * @param style 顶栏渐变阈值与图标透明度预设，默认根据 [imageColorState] 自动选择图片背景或 Surface 背景预设。
 * @param expandedHeight 顶栏展开高度。
 * @param onNavigationClick 默认返回按钮点击回调。
 * @param navigationIcon 自定义导航图标槽位，默认遵循 [LocalHideNavIcon] 显示返回箭头。
 * @param actions 顶栏右侧操作按钮槽位。
 */
@Composable
fun BgmCollapsingTopAppBar(
    title: String,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
    imageColorState: ImageColorState? = null,
    style: BgmCollapsingTopAppBarStyle = if (imageColorState != null) {
        BgmCollapsingTopAppBarDefaults.ImageBackdrop
    } else {
        BgmCollapsingTopAppBarDefaults.SurfaceBackdrop
    },
    expandedHeight: Dp = TopAppBarDefaults.TopAppBarExpandedHeight,
    onNavigationClick: () -> Unit = {},
    navigationIcon: (@Composable () -> Unit)? = if (LocalHideNavIcon.current) null else {
        {
            IconButton(onClick = onNavigationClick) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_arrow_back),
                    contentDescription = stringResource(Res.string.global_back),
                )
            }
        }
    },
    actions: @Composable RowScope.() -> Unit = {},
) {
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val iconColor = if (imageColorState != null) {
        val interpolatedColor by remember(progressProvider, onSurfaceColor, imageColorState) {
            derivedStateOf {
                resolveCollapsingTopAppBarIconColor(
                    progress = progressProvider(),
                    onSurfaceColor = onSurfaceColor,
                    headerContentColor = imageColorState.contentColor,
                )
            }
        }
        interpolatedColor
    } else {
        onSurfaceColor
    }

    BgmTopAppBar(
        modifier = modifier.drawBehind {
            val alpha = calculateFadeAlpha(
                progress = progressProvider(),
                fadeStart = style.scrimFadeStart,
            )
            if (alpha > 0f) {
                drawRect(color = surfaceColor, alpha = alpha)
            }
        },
        titleContent = {
            Text(
                modifier = Modifier.graphicsLayer {
                    alpha = calculateFadeAlpha(
                        progress = progressProvider(),
                        fadeStart = style.titleFadeStart,
                    )
                },
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        expandedHeight = expandedHeight,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = onSurfaceColor,
            navigationIconContentColor = iconColor,
            actionIconContentColor = iconColor.copy(alpha = style.actionIconAlpha),
        ),
        navigationIcon = navigationIcon,
        actions = actions,
        onNavigationClick = onNavigationClick,
    )
}

internal fun calculateFadeAlpha(
    progress: Float,
    fadeStart: Float,
): Float = when {
    fadeStart <= 0f -> progress.coerceIn(0f, 1f)
    fadeStart >= 1f -> if (progress >= 1f) 1f else 0f
    else -> ((progress - fadeStart) / (1f - fadeStart)).coerceIn(0f, 1f)
}

internal fun resolveCollapsingStatusBarLightIcons(
    isHeaderCollapsed: Boolean,
    appDarkTheme: Boolean,
    headerContentColor: Color,
): Boolean = if (isHeaderCollapsed) {
    appDarkTheme
} else {
    headerContentColor == Color.White
}

internal fun resolveCollapsingTopAppBarIconColor(
    progress: Float,
    onSurfaceColor: Color,
    headerContentColor: Color?,
): Color = if (headerContentColor == null) {
    onSurfaceColor
} else {
    lerp(
        start = headerContentColor,
        stop = onSurfaceColor,
        fraction = progress.coerceIn(0f, 1f),
    )
}
