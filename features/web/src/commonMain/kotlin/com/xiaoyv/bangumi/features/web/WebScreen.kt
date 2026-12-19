package com.xiaoyv.bangumi.features.web

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.global_loading
import com.xiaoyv.bangumi.features.web.business.WebEvent
import com.xiaoyv.bangumi.features.web.business.WebSideEffect
import com.xiaoyv.bangumi.features.web.business.WebState
import com.xiaoyv.bangumi.features.web.business.WebViewModel
import com.xiaoyv.bangumi.features.web.internal.NativeWebView
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.ui.component.action.LocalActionHandler
import com.xiaoyv.bangumi.shared.ui.component.bar.BgmTopAppBar
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import org.jetbrains.compose.resources.stringResource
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
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = uiState.data.title ?: stringResource(Res.string.global_loading),
                onNavigationClick = { onUiEvent(WebEvent.UI.OnNavUp) }
            )
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = { loading -> onActionEvent(WebEvent.Action.OnRefresh(loading)) },
            uiState = uiState,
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

        if (progress in 0f..<1f) {
            val animatedProgress by animateFloatAsState(
                targetValue = progress,
                animationSpec = tween(),
            )
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                progress = { animatedProgress },
                strokeCap = StrokeCap.Butt,
                gapSize = 0.dp,
            )
        }
    }
}
