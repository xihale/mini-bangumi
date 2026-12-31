package top.xihale.bangumi.mini.shared.ui.component.layout.state

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_empty_comments_subtitle
import top.xihale.bangumi.mini.core_resource.resources.global_empty_comments_title
import top.xihale.bangumi.mini.core_resource.resources.global_empty_content
import top.xihale.bangumi.mini.core_resource.resources.global_error_dismiss
import top.xihale.bangumi.mini.core_resource.resources.global_error_retry_tap
import top.xihale.bangumi.mini.core_resource.resources.global_error_title
import top.xihale.bangumi.mini.core_resource.resources.global_no_more
import top.xihale.bangumi.mini.core_resource.resources.global_no_more_comments_subtitle
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_image
import top.xihale.bangumi.mini.core_resource.resources.ic_refresh
import top.xihale.bangumi.mini.shared.core.exception.ApiHttpException
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.ui.component.divider.BgmHorizontalDivider
import top.xihale.bangumi.mini.shared.ui.component.layout.BgmRequireLoginLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.LocalCollapsingPullRefresh
import top.xihale.bangumi.mini.shared.ui.component.layout.refresh.PullToRefreshBox
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * The state layout
 *
 * [StateLayout]
 *
 * @param loadingContent 可选的自定义加载骨架内容，为空时回退至默认 [StateLoadingLayout]。
 */
@Composable
fun <T> StateLayout(
    modifier: Modifier = Modifier,
    uiState: UiState<T>,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    enablePullRefresh: Boolean = false,
    onRefresh: (Boolean) -> Unit = {},
    pullRefreshIndicatorPaddingTop: Dp = 0.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    loadingContent: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.(T) -> Unit,
) {
    if (enablePullRefresh) {
        var isRefreshing by rememberSaveable { mutableStateOf(false) }
        var hasShownContent by rememberSaveable { mutableStateOf(uiState.status is PageStatus.Idle) }
        var dismissedRefreshError by remember { mutableStateOf<PageStatus.Error?>(null) }
        val pullRefreshState = rememberPullToRefreshState()
        val effectiveHasShownContent = hasShownContent || uiState.status is PageStatus.Idle

        LaunchedEffect(uiState.status, uiState.revision) {
            if (uiState.status is PageStatus.Idle) hasShownContent = true
            if (uiState.status !is PageStatus.Loading) isRefreshing = false
            dismissedRefreshError = resolveDismissedStateRefreshError(
                status = uiState.status,
                dismissedError = dismissedRefreshError,
            )
        }

        val visibleRefreshError = resolveVisibleStateRefreshError(
            status = uiState.status,
            hasContent = effectiveHasShownContent,
            dismissedError = dismissedRefreshError,
        )

        val triggerPullRefresh = {
            dismissedRefreshError = null
            isRefreshing = true
            onRefresh(false)
        }

        PullToRefreshBox(
            modifier = modifier,
            state = pullRefreshState,
            isRefreshing = isRefreshing,
            onRefresh = triggerPullRefresh,
            enabled = LocalCollapsingPullRefresh.current,
            indicator = {
                Indicator(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = pullRefreshIndicatorPaddingTop),
                    isRefreshing = isRefreshing,
                    state = pullRefreshState
                )
            }
        ) {
            StateLayoutImpl(
                modifier = Modifier.fillMaxSize(),
                uiState = uiState,
                isPullRefreshing = isRefreshing,
                enablePullRefresh = true,
                hasShownContent = effectiveHasShownContent,
                visibleRefreshError = visibleRefreshError,
                onRetryRefresh = triggerPullRefresh,
                onDismissRefreshError = { error -> dismissedRefreshError = error },
                containerColor = containerColor,
                contentAlignment = contentAlignment,
                propagateMinConstraints = propagateMinConstraints,
                onRefresh = onRefresh,
                loadingContent = loadingContent,
                content = content
            )
        }
    } else {
        StateLayoutImpl(
            modifier = modifier,
            uiState = uiState,
            containerColor = containerColor,
            contentAlignment = contentAlignment,
            propagateMinConstraints = propagateMinConstraints,
            onRefresh = onRefresh,
            loadingContent = loadingContent,
            content = content
        )
    }
}

internal enum class StateLayoutBucket {
    LOADING,
    ERROR,
    CONTENT,
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun <T> StateLayoutImpl(
    modifier: Modifier = Modifier,
    uiState: UiState<T>,
    isPullRefreshing: Boolean = false,
    enablePullRefresh: Boolean = false,
    hasShownContent: Boolean = false,
    visibleRefreshError: PageStatus.Error? = null,
    onRetryRefresh: () -> Unit = {},
    onDismissRefreshError: (PageStatus.Error) -> Unit = {},
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentAlignment: Alignment = Alignment.TopStart,
    propagateMinConstraints: Boolean = false,
    onRefresh: (Boolean) -> Unit = {},
    loadingContent: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.(T) -> Unit,
) {
    val status = uiState.status
    val bucket = resolveStateLayoutBucket(
        status = status,
        isPullRefreshing = isPullRefreshing,
        enablePullRefresh = enablePullRefresh,
        hasShownContent = hasShownContent,
    )
    Crossfade(
        targetState = bucket,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "StateLayoutTransition",
    ) { targetBucket ->
        when (targetBucket) {
            StateLayoutBucket.LOADING -> {
                if (loadingContent != null) {
                    Box(
                        modifier = Modifier
                            .background(containerColor)
                            .then(modifier),
                        contentAlignment = contentAlignment,
                        propagateMinConstraints = propagateMinConstraints,
                        content = loadingContent
                    )
                } else {
                    StateLoadingLayout()
                }
            }

            StateLayoutBucket.ERROR -> {
                val errorStatus = status as? PageStatus.Error
                StateErrorLayout(
                    message = errorStatus?.message.orEmpty(),
                    uiError = errorStatus?.uiError,
                    throwable = errorStatus?.throwable,
                    onRefresh = onRefresh
                )
            }

            StateLayoutBucket.CONTENT -> if (enablePullRefresh) {
                Column(
                    modifier = Modifier
                        .background(containerColor)
                        .then(modifier),
                ) {
                    AnimatedRefreshErrorBannerSlot(
                        visibleError = visibleRefreshError,
                    ) { error ->
                        RefreshErrorBanner(
                            uiError = error.uiError,
                            onRetry = onRetryRefresh,
                            onDismiss = { onDismissRefreshError(error) },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = contentAlignment,
                        propagateMinConstraints = propagateMinConstraints,
                    ) {
                        content(uiState.data)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .background(containerColor)
                        .then(modifier),
                    contentAlignment = contentAlignment,
                    propagateMinConstraints = propagateMinConstraints
                ) {
                    content(uiState.data)
                }
            }
        }
    }
}

@Composable
fun StateLoadingLayout(bias: Float = 0.4f) {
    val clampedBias = bias.coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .heightIn(min = 400.dp)
            .background(MaterialTheme.colorScheme.surface),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(clampedBias))
        BgmProgressIndicator()
        Spacer(modifier = Modifier.weight(1f - clampedBias))
    }
}


internal val DefaultStateLayoutMinHeight: Dp = 240.dp

/**
 * 空态操作按钮配置模型。
 *
 * @param text 按钮显示文案；为空时回退至 [textRes]。
 * @param textRes 按钮本地化文案资源。
 * @param onClick 点击按钮触发的回调；为空且 [bindRefresh] 为 `true` 时，由容器绑定默认刷新回调。
 * @param bindRefresh 当 [onClick] 为空时是否自动绑定容器的默认刷新动作。
 */
@Immutable
data class ZenEmptyAction(
    val text: String? = null,
    val textRes: StringResource? = null,
    val onClick: (() -> Unit)? = null,
    val bindRefresh: Boolean = false,
) {
    companion object {
        /**
         * 创建绑定容器默认刷新动作的操作按钮配置。
         *
         * @param textRes 刷新按钮文案资源，默认为 [Res.string.global_refresh]。
         */
        fun refresh(textRes: StringResource = Res.string.global_refresh): ZenEmptyAction =
            ZenEmptyAction(textRes = textRes, bindRefresh = true)
    }
}

/**
 * 业务语义化空态规格模型，用于描述不同分页页面的图标、主副标题以及主次操作按钮。
 *
 * @param icon 中心圆形徽章内展示的矢量图标资源。
 * @param title 主标题文案；为空时回退至 [titleRes]。
 * @param titleRes 主标题本地化文案资源。
 * @param subtitle 可选补充说明文案；为空时回退至 [subtitleRes]。
 * @param subtitleRes 可选补充说明本地化文案资源。
 * @param primaryAction 可选主操作按钮（以 [FilledTonalButton] 样式渲染）。
 * @param secondaryAction 可选次级操作按钮（以 [TextButton] 样式渲染）。
 */
@Immutable
data class ZenEmptySpec(
    val icon: DrawableResource = Res.drawable.ic_action_image,
    val title: String? = null,
    val titleRes: StringResource = Res.string.global_empty_content,
    val subtitle: String? = null,
    val subtitleRes: StringResource? = null,
    val primaryAction: ZenEmptyAction? = ZenEmptyAction.refresh(),
    val secondaryAction: ZenEmptyAction? = null,
)

/**
 * 解析后的空态操作按钮数据，供渲染层与单元测试复用。
 *
 * @param text 已解析的按钮文案。
 * @param onClick 已绑定的按钮点击回调。
 */
internal data class ResolvedZenEmptyAction(
    val text: String,
    val onClick: () -> Unit,
)

/**
 * 解析生效的 [ZenEmptySpec]；调用方未提供时回退至默认规格。
 *
 * @param emptySpec 调用方传入的可选空态规格。
 */
internal fun resolveEffectiveEmptySpec(emptySpec: ZenEmptySpec?): ZenEmptySpec =
    emptySpec ?: ZenEmptySpec()

/**
 * 根据 [ZenEmptyAction] 与容器默认刷新回调解析最终可渲染的操作按钮；文案为空或无有效回调时返回 `null`。
 *
 * @param action 空态操作按钮配置。
 * @param resolvedText 已解析的按钮展示文案。
 * @param onRefresh 容器默认刷新回调。
 */
internal fun resolveZenEmptyAction(
    action: ZenEmptyAction?,
    resolvedText: String?,
    onRefresh: (() -> Unit)?,
): ResolvedZenEmptyAction? {
    if (action == null) return null
    val label = resolvedText?.takeIf { it.isNotBlank() } ?: return null
    val callback = action.onClick ?: if (action.bindRefresh) onRefresh else null
    if (callback == null) return null
    return ResolvedZenEmptyAction(text = label, onClick = callback)
}

/**
 * 统一的 Zen 空态视图，包含柔和色调图标、标题、可选副标题与主次操作按钮。
 *
 * @param title 主提示文案。
 * @param modifier 外部修饰符。
 * @param subtitle 可选补充说明文案。
 * @param icon 可选中心图标资源。
 * @param actionText 主操作按钮文案；与 [onAction] 同时非空时显示。
 * @param onAction 点击主操作按钮回调。
 * @param secondaryActionText 可选次级操作按钮文案；与 [onSecondaryAction] 同时非空时显示。
 * @param onSecondaryAction 点击次级操作按钮回调。
 */
@Composable
fun ZenEmptyState(
    title: String = stringResource(Res.string.global_empty_content),
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: DrawableResource = Res.drawable.ic_action_image,
    actionText: String? = stringResource(Res.string.global_refresh),
    onAction: (() -> Unit)? = null,
    secondaryActionText: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin * 2, vertical = ContentMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(26.dp),
                imageVector = vectorResource(icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(ContentMarginHalf / 2))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val hasPrimary = !actionText.isNullOrBlank() && onAction != null
        val hasSecondary = !secondaryActionText.isNullOrBlank() && onSecondaryAction != null
        if (hasPrimary || hasSecondary) {
            Spacer(modifier = Modifier.height(ContentMarginHalf))
            if (hasPrimary) {
                FilledTonalButton(
                    onClick = onAction,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (hasSecondary) {
                TextButton(
                    onClick = onSecondaryAction,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = secondaryActionText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/**
 * 统一的 Zen 错误态视图，采用错误语义图标与胶囊重试按钮。
 *
 * @param message 错误详情文案。
 * @param onRetry 点击重试回调。
 * @param modifier 外部修饰符。
 * @param title 错误主标题。
 * @param actionText 重试按钮文案。
 * @param secondaryActionText 可选次级操作按钮文案（例如在浏览器中打开）。
 * @param onSecondaryAction 可选次级操作回调。
 */
@Composable
fun ZenErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = stringResource(Res.string.global_error_title),
    actionText: String = stringResource(Res.string.global_refresh),
    secondaryActionText: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin * 2, vertical = ContentMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                modifier = Modifier.size(26.dp),
                imageVector = vectorResource(Res.drawable.ic_refresh),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        Spacer(modifier = Modifier.height(ContentMarginHalf / 2))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (message.isNotBlank()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        if (!secondaryActionText.isNullOrBlank() && onSecondaryAction != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(ContentMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onRetry,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                FilledTonalButton(
                    onClick = onSecondaryAction,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = secondaryActionText,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        } else {
            Button(
                onClick = onRetry,
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * 统一的列表空态占位容器，支持通过 [ZenEmptySpec] 定制语义化图标、文案及主次操作按钮。
 *
 * @param onRefresh 默认刷新回调，供未指定自定义回调的刷新操作绑定。
 * @param emptySpec 可选语义化空态规格；为空时使用默认空态配置。
 * @param minHeight 最小占位高度，默认采用紧凑高度 [DefaultStateLayoutMinHeight] 以适配带多行筛选头的页面。
 */
@Composable
fun StateEmptyLayout(
    onRefresh: () -> Unit,
    emptySpec: ZenEmptySpec? = null,
    minHeight: Dp = DefaultStateLayoutMinHeight,
) {
    val effectiveSpec = resolveEffectiveEmptySpec(emptySpec)
    val resolvedTitle = effectiveSpec.title ?: stringResource(effectiveSpec.titleRes)
    val resolvedSubtitle = effectiveSpec.subtitle ?: effectiveSpec.subtitleRes?.let { stringResource(it) }
    val primaryText = effectiveSpec.primaryAction?.let { action ->
        action.text ?: action.textRes?.let { stringResource(it) }
    }
    val secondaryText = effectiveSpec.secondaryAction?.let { action ->
        action.text ?: action.textRes?.let { stringResource(it) }
    }
    val resolvedPrimary = resolveZenEmptyAction(
        action = effectiveSpec.primaryAction,
        resolvedText = primaryText,
        onRefresh = onRefresh,
    )
    val resolvedSecondary = resolveZenEmptyAction(
        action = effectiveSpec.secondaryAction,
        resolvedText = secondaryText,
        onRefresh = onRefresh,
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .heightIn(min = minHeight)
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        ZenEmptyState(
            title = resolvedTitle,
            subtitle = resolvedSubtitle,
            icon = effectiveSpec.icon,
            actionText = resolvedPrimary?.text,
            onAction = resolvedPrimary?.onClick,
            secondaryActionText = resolvedSecondary?.text,
            onSecondaryAction = resolvedSecondary?.onClick,
        )
    }
}

/**
 * 统一的错误态占位容器，支持 401 鉴权过期跳转与紧凑自适应最小高度。
 *
 * @param message 自定义错误文案。
 * @param uiError 结构化错误描述对象。
 * @param throwable 捕获的异常对象。
 * @param bias 垂直居中偏置比例。
 * @param minHeight 最小占位高度，默认采用紧凑高度 [DefaultStateLayoutMinHeight]。
 * @param onRefresh 点击重试时的回调。
 */
@Composable
fun StateErrorLayout(
    message: String = "",
    uiError: UiError? = null,
    throwable: Throwable? = null,
    bias: Float = 0.4f,
    minHeight: Dp = DefaultStateLayoutMinHeight,
    onRefresh: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .heightIn(min = minHeight)
            .background(MaterialTheme.colorScheme.surface),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val clampedBias = bias.coerceIn(0f, 1f)

        Spacer(modifier = Modifier.weight(clampedBias))

        if (throwable is ApiHttpException && throwable.code == 401) {
            BgmRequireLoginLayout(
                modifier = Modifier.fillMaxSize(),
                authExpired = true,
                onRefresh = { onRefresh(true) },
            )
        } else {
            val resolvedError = uiError ?: remember(throwable) { throwable.toUiError() }
            ZenErrorState(
                message = message.ifBlank { resolvedError.asString() },
                onRetry = { onRefresh(true) },
            )
        }

        Spacer(modifier = Modifier.weight(1f - clampedBias))
    }
}

@Composable
fun PagingAppendErrorLayout(
    throwable: Throwable,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiError = remember(throwable) { throwable.toUiError() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = ContentMargin),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f))
                .clickable(onClick = onRetry)
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            text = stringResource(Res.string.global_error_retry_tap, uiError.asString()),
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 已有缓存或已加载内容时，刷新失败展示的顶部内联错误提示条，支持一键重试或关闭当前提示。
 *
 * @param uiError 结构化错误描述对象。
 * @param onRetry 点击重试按钮触发的回调。
 * @param onDismiss 点击关闭按钮隐藏当前错误提示的回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun RefreshErrorBanner(
    uiError: UiError,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMarginHalf, vertical = ContentMarginHalf),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ContentMargin,
                    top = ContentMarginHalf,
                    end = ContentMarginHalf,
                    bottom = ContentMarginHalf,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = uiError.asString(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                contentPadding = PaddingValues(horizontal = ContentMarginHalf, vertical = 0.dp),
            ) {
                Text(
                    text = stringResource(Res.string.global_refresh),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            IconButton(
                modifier = Modifier.size(32.dp),
                onClick = onDismiss,
            ) {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_close),
                    contentDescription = stringResource(Res.string.global_error_dismiss),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

/**
 * 分页列表已有缓存内容时，刷新失败展示的顶部内联错误提示条，支持一键重试或关闭当前提示。
 *
 * @param throwable 刷新失败抛出的异常对象。
 * @param onRetry 点击重试按钮触发的回调。
 * @param onDismiss 点击关闭按钮隐藏当前错误提示的回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun PagingRefreshErrorBanner(
    throwable: Throwable,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiError = remember(throwable) { throwable.toUiError() }
    RefreshErrorBanner(
        uiError = uiError,
        onRetry = onRetry,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

/**
 * 计算刷新错误横幅在退场动画期间应保留渲染的错误负载，避免横幅折叠完成前内容先变空白。
 *
 * @param E 错误负载类型。
 * @param visibleError 当前需要展示的错误实例；为 `null` 时表示正在隐藏或已隐藏。
 * @param previousDisplayedError 上一次保留的非空错误实例。
 */
internal fun <E : Any> resolveDisplayedRefreshError(
    visibleError: E?,
    previousDisplayedError: E?,
): E? = visibleError ?: previousDisplayedError

/**
 * 带原位展开/折叠动效的刷新错误横幅插槽，使用 [MaterialTheme.motionScheme] 的 `fastEffectsSpec()`，
 * 并在退场期间保留最后一次非空错误负载，避免折叠完成前内容闪烁为空。
 *
 * @param E 错误负载类型。
 * @param visibleError 当前需要展示的错误实例，为 `null` 时执行平滑折叠退场。
 * @param modifier 外部修饰符。
 * @param content 横幅实际渲染内容。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <E : Any> AnimatedRefreshErrorBannerSlot(
    visibleError: E?,
    modifier: Modifier = Modifier,
    content: @Composable (E) -> Unit,
) {
    val transitionState = remember { MutableTransitionState(visibleError != null) }
    var displayedError by remember { mutableStateOf(visibleError) }

    transitionState.targetState = visibleError != null
    displayedError = resolveDisplayedRefreshError(
        visibleError = visibleError,
        previousDisplayedError = displayedError,
    )

    LaunchedEffect(visibleError, transitionState.isIdle, transitionState.currentState) {
        if (visibleError == null && transitionState.isIdle && !transitionState.currentState) {
            displayedError = null
        }
    }

    AnimatedRefreshErrorBannerContent(
        visibleState = transitionState,
        displayedError = displayedError,
        modifier = modifier,
        content = content,
    )
}

/**
 * 基于外部托管 [MutableTransitionState] 的刷新错误横幅动画容器，供非分页与分页容器共享一致的
 * `fastEffectsSpec()` 淡入淡出与垂直展开/折叠曲线。
 *
 * @param E 错误负载类型。
 * @param visibleState 控制横幅显隐与动画生命周期的可变过渡状态。
 * @param displayedError 当前渲染使用的非空错误负载（退场期间保留最后一次非空值）。
 * @param modifier 外部修饰符。
 * @param content 横幅实际渲染内容。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun <E : Any> AnimatedRefreshErrorBannerContent(
    visibleState: MutableTransitionState<Boolean>,
    displayedError: E?,
    modifier: Modifier = Modifier,
    content: @Composable (E) -> Unit,
) {
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val sizeSpec = MaterialTheme.motionScheme.fastEffectsSpec<IntSize>()

    AnimatedVisibility(
        visibleState = visibleState,
        modifier = modifier,
        enter = fadeIn(animationSpec = fadeSpec) + expandVertically(animationSpec = sizeSpec),
        exit = fadeOut(animationSpec = fadeSpec) + shrinkVertically(animationSpec = sizeSpec),
        label = "RefreshErrorBannerVisibility",
    ) {
        displayedError?.let { error ->
            content(error)
        }
    }
}

/**
 * 计算 [StateLayout] 当前应渲染的视图桶，在开启下拉刷新且已展示过内容时保留内容视图而不回退至全屏错误页。
 *
 * @param status 当前页面级 [PageStatus]。
 * @param isPullRefreshing 当前是否处于下拉刷新进行中。
 * @param enablePullRefresh 是否启用了下拉刷新能力。
 * @param hasShownContent 页面是否已经成功展示过内容。
 */
internal fun resolveStateLayoutBucket(
    status: PageStatus,
    isPullRefreshing: Boolean,
    enablePullRefresh: Boolean,
    hasShownContent: Boolean,
): StateLayoutBucket = when (status) {
    PageStatus.Loading if !isPullRefreshing -> StateLayoutBucket.LOADING
    is PageStatus.Error if !(enablePullRefresh && hasShownContent) -> StateLayoutBucket.ERROR
    else -> StateLayoutBucket.CONTENT
}

/**
 * 在页面状态离开 [PageStatus.Error] 时自动重置已关闭的刷新错误实例记录。
 *
 * @param status 当前页面级 [PageStatus]。
 * @param dismissedError 用户此前手动关闭的刷新错误实例。
 */
fun resolveDismissedStateRefreshError(
    status: PageStatus,
    dismissedError: PageStatus.Error?,
): PageStatus.Error? = if (status is PageStatus.Error) dismissedError else null

/**
 * 计算非分页页面当前应展示在顶部的内联刷新错误实例；无已展示内容或该错误实例已被关闭时返回空。
 *
 * @param status 当前页面级 [PageStatus]。
 * @param hasContent 当前是否已有可保留展示的内容。
 * @param dismissedError 用户此前手动关闭的刷新错误实例。
 */
fun resolveVisibleStateRefreshError(
    status: PageStatus,
    hasContent: Boolean,
    dismissedError: PageStatus.Error?,
): PageStatus.Error? {
    if (!hasContent) return null
    val errorStatus = status as? PageStatus.Error ?: return null
    return if (dismissedError === errorStatus) null else errorStatus
}

/**
 * 根据分页刷新状态与当前列表条目数计算下拉刷新指示器的目标状态。
 *
 * @param refreshState 当前分页刷新 [LoadState]。
 * @param itemCount 当前已缓存展示的列表条目数。
 * @param currentRefreshing 当前刷新指示器状态。
 */
internal fun resolvePagingRefreshingState(
    refreshState: LoadState,
    itemCount: Int,
    currentRefreshing: Boolean,
): Boolean = when (refreshState) {
    is LoadState.Loading if itemCount > 0 -> true
    is LoadState.Error -> false
    is LoadState.NotLoading -> false
    else -> currentRefreshing
}

/**
 * 在分页刷新状态离开 [LoadState.Error] 时自动重置已关闭的错误实例记录。
 *
 * @param refreshState 当前分页刷新 [LoadState]。
 * @param dismissedError 用户此前手动关闭的刷新错误实例。
 */
internal fun resolveDismissedRefreshError(
    refreshState: LoadState,
    dismissedError: LoadState.Error?,
): LoadState.Error? = if (refreshState is LoadState.Error) dismissedError else null

/**
 * 计算当前应展示在列表顶部的内联刷新错误实例；无缓存数据或该错误实例已被关闭时返回空。
 *
 * @param refreshState 当前分页刷新 [LoadState]。
 * @param itemCount 当前已缓存展示的列表条目数。
 * @param dismissedError 用户此前手动关闭的刷新错误实例。
 */
internal fun resolveVisibleRefreshError(
    refreshState: LoadState,
    itemCount: Int,
    dismissedError: LoadState.Error?,
): LoadState.Error? {
    if (itemCount <= 0) return null
    val errorState = refreshState as? LoadState.Error ?: return null
    return if (dismissedError === errorState) null else errorState
}

@Composable
fun CommentNoDataTip(
    isEmpty: Boolean,
    modifier: Modifier = Modifier
) {
    val title = stringResource(
        if (isEmpty) Res.string.global_empty_comments_title
        else Res.string.global_no_more
    )
    val subtitle = stringResource(
        if (isEmpty) Res.string.global_empty_comments_subtitle
        else Res.string.global_no_more_comments_subtitle
    )

    if (!isEmpty) BgmHorizontalDivider()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .let { if (isEmpty) it.height(400.dp) else it.padding(bottom = 200.dp) }
            .padding(horizontal = ContentMargin),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf, Alignment.CenterVertically)
    ) {
        if (isEmpty) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.fillMaxWidth(0.82f)
            )
        } else {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin, vertical = 24.dp),
                text = title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
