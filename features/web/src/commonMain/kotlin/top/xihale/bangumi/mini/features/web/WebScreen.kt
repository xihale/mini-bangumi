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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_loading
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.ic_refresh
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_message
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_retry
import top.xihale.bangumi.mini.core_resource.resources.web_load_error_title
import top.xihale.bangumi.mini.features.web.business.WebEvent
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
                title = uiState.data.title ?: stringResource(Res.string.global_loading),
                onNavigationClick = { onUiEvent(WebEvent.UI.OnNavUp) },
                actions = {
                    IconButton(onClick = { onActionEvent(WebEvent.Action.OnReload) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_refresh),
                            contentDescription = stringResource(Res.string.global_refresh),
                        )
                    }
                    DropMenuActionButton(
                        options = rememberButtonTypeMenu {
                            add(ButtonType.CopyLink)
                            add(ButtonType.OpenInBrowser)
                        }
                    ) { item ->
                        val currentUrl = uiState.data.url
                        when (item.type) {
                            ButtonType.CopyLink -> actionHandler.copyContent(currentUrl)
                            ButtonType.OpenInBrowser -> actionHandler.openInBrowser(currentUrl)
                            else -> Unit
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
    var hasLoadError by remember { mutableStateOf(false) }
    var loadErrorDescription by remember { mutableStateOf<String?>(null) }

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
            onPageStarted = {
                hasLoadError = false
                loadErrorDescription = null
            },
            onLoadError = { description ->
                hasLoadError = true
                loadErrorDescription = description
            },
            onInterceptHttpUrl = { targetUrl ->
                actionHandler.openBgmLink(targetUrl, jumpWeb = false)
            },
            onHandleProtocol = { targetUrl ->
                onActionEvent(WebEvent.Action.OnHandleProtocol(targetUrl))
            },
            onPageFinished = { finishedUrl ->
                onActionEvent(WebEvent.Action.OnSyncWebCookieToApiStorge(finishedUrl))
            },
        )

        if (hasLoadError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                ZenErrorState(
                    title = stringResource(Res.string.web_load_error_title),
                    message = loadErrorDescription ?: stringResource(Res.string.web_load_error_message),
                    actionText = stringResource(Res.string.web_load_error_retry),
                    onRetry = {
                        hasLoadError = false
                        loadErrorDescription = null
                        onActionEvent(WebEvent.Action.OnReload)
                    },
                )
            }
        }

        if (!hasLoadError && progress in 0f..<1f) {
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
