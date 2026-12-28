package top.xihale.bangumi.mini.features.web

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_loading
import top.xihale.bangumi.mini.core_resource.resources.global_open_browser
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.ic_open_in_browser
import top.xihale.bangumi.mini.core_resource.resources.ic_refresh
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_http
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_http_reason
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_message
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_retry
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_ssl
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_title
import top.xihale.bangumi.mini.features.web.business.WebEvent
import top.xihale.bangumi.mini.features.web.business.WebLoadError
import top.xihale.bangumi.mini.features.web.business.WebSideEffect
import top.xihale.bangumi.mini.features.web.business.WebState
import top.xihale.bangumi.mini.features.web.business.WebViewModel
import top.xihale.bangumi.mini.features.web.internal.NativeWebView
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.ButtonType
import top.xihale.bangumi.mini.shared.ui.component.action.LocalActionHandler
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuActionButton
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenErrorState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.rememberButtonTypeMenu
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState

@Composable
fun WebRoute(
    viewModel: WebViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    var reloadKey by remember { mutableIntStateOf(0) }

    viewModel.collectBaseSideEffect {
        when (it) {
            is WebSideEffect.OnReload -> reloadKey++
            is WebSideEffect.OnNavUp -> onNavUp()
        }
    }

    WebScreen(
        uiState = baseState,
        reloadKey = reloadKey,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is WebEvent.UI.OnNavUp -> onNavUp()
                is WebEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun WebScreen(
    uiState: UiState<WebState>,
    reloadKey: Int,
    onUiEvent: (WebEvent.UI) -> Unit,
    onActionEvent: (WebEvent.Action) -> Unit,
) {
    val actionHandler = LocalActionHandler.current

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            BgmTopAppBar(
                title = uiState.data.displayTitleOrHost() ?: stringResource(Res.string.global_loading),
                onNavigationClick = { onUiEvent(WebEvent.UI.OnNavUp) },
                actions = {
                    IconButton(onClick = { onActionEvent(WebEvent.Action.OnReload) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_refresh),
                            contentDescription = stringResource(Res.string.global_refresh),
                        )
                    }
                    IconButton(onClick = { actionHandler.openInBrowser(uiState.data.url) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_open_in_browser),
                            contentDescription = stringResource(Res.string.global_open_browser),
                        )
                    }
                    DropMenuActionButton(
                        options = rememberButtonTypeMenu {
                            add(ButtonType.CopyLink)
                        }
                    ) { item ->
                        if (item.type == ButtonType.CopyLink) {
                            actionHandler.copyContent(uiState.data.url)
                        }
                    }
                },
            )
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = { loading -> onActionEvent(WebEvent.Action.OnRefresh(loading)) },
            uiState = uiState,
            loadingContent = { WebScreenSkeleton() },
        ) { state ->
            WebScreenContent(
                state = state,
                reloadKey = reloadKey,
                onActionEvent = onActionEvent,
            )
        }
    }
}

@Composable
private fun WebScreenContent(
    state: WebState,
    reloadKey: Int,
    onActionEvent: (WebEvent.Action) -> Unit,
) {
    val actionHandler = LocalActionHandler.current
    var progress by remember { mutableFloatStateOf(0f) }
    val loadError = state.loadError

    LaunchedEffect(reloadKey) {
        if (reloadKey > 0) {
            progress = 0f
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NativeWebView(
            url = state.url,
            cookies = state.cookies,
            reloadKey = reloadKey,
            modifier = Modifier.fillMaxSize(),
            onTitleChange = { title ->
                onActionEvent(WebEvent.Action.OnTitleChange(title))
            },
            onProgressChange = { newProgress ->
                progress = newProgress
            },
            onUrlChange = { currentUrl ->
                onActionEvent(WebEvent.Action.OnUrlChange(currentUrl))
            },
            onPageStarted = { startedUrl ->
                progress = 0f
                onActionEvent(WebEvent.Action.OnPageStarted(startedUrl))
            },
            onLoadError = { error ->
                progress = 1f
                onActionEvent(WebEvent.Action.OnLoadError(error))
            },
            onInterceptHttpUrl = { targetUrl ->
                actionHandler.openBgmLink(targetUrl, jumpWeb = false)
            },
            onHandleProtocol = { targetUrl ->
                onActionEvent(WebEvent.Action.OnHandleProtocol(targetUrl))
            },
            onPageFinished = { finishedUrl ->
                progress = 1f
                onActionEvent(WebEvent.Action.OnSyncWebCookieToApiStorge(finishedUrl))
            },
        )

        if (loadError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                ZenErrorState(
                    title = stringResource(Res.string.web_load_error_title),
                    message = formatWebLoadErrorMessage(loadError),
                    actionText = stringResource(Res.string.web_load_error_retry),
                    onRetry = { onActionEvent(WebEvent.Action.OnReload) },
                    secondaryActionText = stringResource(Res.string.global_open_browser),
                    onSecondaryAction = { actionHandler.openInBrowser(state.url) },
                )
            }
        }

        if (loadError == null && progress in 0f..<1f) {
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(),
            )
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                progress = { animatedProgress },
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
        }
    }
}

@Composable
private fun formatWebLoadErrorMessage(error: WebLoadError): String {
    return when (error) {
        is WebLoadError.Network -> error.description?.takeIf { it.isNotBlank() }
            ?: stringResource(Res.string.web_load_error_message)
        is WebLoadError.Http -> {
            val reason = error.reasonPhrase?.takeIf { it.isNotBlank() }
            if (reason != null) {
                stringResource(Res.string.web_load_error_http_reason, error.statusCode, reason)
            } else {
                stringResource(Res.string.web_load_error_http, error.statusCode)
            }
        }
        is WebLoadError.Ssl -> stringResource(Res.string.web_load_error_ssl)
    }
}

/**
 * 网页加载前的静态骨架屏，在异步读取 Cookie 期间替代默认全屏转圈指示器。
 */
@Composable
private fun WebScreenSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        SkeletonLine(height = 24.dp, fraction = 0.68f)
        SkeletonLine(height = 14.dp, fraction = 0.42f)
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            shape = MaterialTheme.shapes.small,
        )
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        repeat(3) {
            SkeletonLine(height = 14.dp, fraction = 1f)
            SkeletonLine(height = 14.dp, fraction = 0.94f)
            SkeletonLine(height = 14.dp, fraction = 0.72f)
            Spacer(modifier = Modifier.height(ContentMarginHalf))
        }
    }
}
