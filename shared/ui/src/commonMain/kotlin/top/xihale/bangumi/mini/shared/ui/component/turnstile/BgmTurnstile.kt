package top.xihale.bangumi.mini.shared.ui.component.turnstile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.global_turnstile
import top.xihale.bangumi.mini.core_resource.resources.ic_refresh
import top.xihale.bangumi.mini.core_resource.resources.turnstile_load_failed
import top.xihale.bangumi.mini.core_resource.resources.turnstile_retry
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.libnative.sni.AntiSniWebProxy
import top.xihale.bangumi.mini.shared.ui.component.layout.state.BgmProgressIndicator
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

internal const val TURNSTILE_LOAD_TIMEOUT_MILLIS = 15_000L

/**
 * Turnstile 人机验证加载状态机。
 */
@Immutable
internal sealed interface TurnstileLoadState {
    /**
     * 正在加载人机验证页面。
     */
    @Immutable
    data object Loading : TurnstileLoadState

    /**
     * 人机验证页面已就绪。
     */
    @Immutable
    data object Ready : TurnstileLoadState

    /**
     * 人机验证加载失败或超时。
     *
     * @param detail 平台层返回的可选错误详情，仅用于诊断
     */
    @Immutable
    data class Error(val detail: String? = null) : TurnstileLoadState
}

/**
 * 页面加载完成时的状态转移；已处于失败状态时不再被覆盖为就绪。
 *
 * @param current 当前状态
 */
internal fun reduceTurnstilePageFinished(current: TurnstileLoadState): TurnstileLoadState {
    return if (current is TurnstileLoadState.Loading) TurnstileLoadState.Ready else current
}

/**
 * 收到平台层加载错误时的状态转移。
 *
 * @param detail 平台层错误详情
 */
internal fun reduceTurnstileError(detail: String?): TurnstileLoadState {
    return TurnstileLoadState.Error(detail)
}

/**
 * 达到加载超时时的状态转移；仅当仍在加载中时进入失败态。
 *
 * @param current 当前状态
 */
internal fun reduceTurnstileTimeout(current: TurnstileLoadState): TurnstileLoadState {
    return if (current is TurnstileLoadState.Loading) TurnstileLoadState.Error() else current
}

/**
 * 收到验证 token 时的状态转移。
 *
 * @param current 当前状态
 * @param token 回调收到的 token
 */
internal fun reduceTurnstileTokenReceived(
    current: TurnstileLoadState,
    token: String,
): TurnstileLoadState {
    return if (token.isNotBlank()) TurnstileLoadState.Ready else current
}

/**
 * 判断当前是否应当组合并加载 [TurnstileWebView]。
 *
 * 仅在代理初始化完成（或已安全降级直连）且未处于错误状态时放行 WebView 挂载。
 *
 * @param loadState 当前页面加载状态
 * @param isProxyReady 代理启动或降级流程是否已结束
 */
internal fun shouldComposeTurnstileWebView(
    loadState: TurnstileLoadState,
    isProxyReady: Boolean,
): Boolean {
    return isProxyReady && loadState !is TurnstileLoadState.Error
}

/**
 * 在协程生命周期内启动 Turnstile 反 SNI 代理、放行 WebView 加载，并在退出时于非主线程释放资源。
 *
 * 当代理启动失败（例如设备不支持 `PROXY_OVERRIDE`）时，会记录异常并照常调用 [onProxyReady]
 * 放行 WebView 尝试直连；当协程被取消时，始终在 `NonCancellable + closeDispatcher` 中关闭代理。
 *
 * @param startProxy 挂起启动代理的函数
 * @param closeProxy 关闭代理的函数
 * @param onProxyReady 代理启动结束（成功或降级）后触发的就绪回调
 * @param onError 代理启动抛出非取消异常时的回调
 * @param closeDispatcher 关闭代理所用的调度器，默认 [Dispatchers.IO]
 */
internal suspend fun runTurnstileProxySession(
    startProxy: suspend () -> Int,
    closeProxy: () -> Unit,
    onProxyReady: () -> Unit,
    onError: (Throwable) -> Unit,
    closeDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    try {
        try {
            startProxy()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            onError(error)
        }
        onProxyReady()
        awaitCancellation()
    } finally {
        withContext(NonCancellable + closeDispatcher) {
            closeProxy()
        }
    }
}

/**
 * 原生平台 Turnstile 人机验证 WebView。
 *
 * @param url 验证页面地址
 * @param callback 拦截的回调前缀，如 "bangumi://"
 * @param onToken 提取到 token 时的回调
 * @param onPageFinished 主页面加载完成时的回调
 * @param onError 主页面加载失败时的回调
 * @param modifier 修饰符
 */
@Composable
expect fun TurnstileWebView(
    url: String,
    callback: String,
    onToken: (String) -> Unit,
    onPageFinished: () -> Unit = {},
    onError: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
)

/**
 * 带加载状态、超时检测与失败重试能力的 Turnstile 人机验证组件。
 *
 * @param onToken 提取到 token 或重试清空旧 token 时的回调
 * @param modifier 修饰符
 * @param refreshKey 外部触发刷新的键值
 * @param url 验证页面地址
 * @param callback 拦截的回调前缀，如 "bangumi://"
 */
@Composable
fun BgmTurnstile(
    onToken: (String) -> Unit,
    modifier: Modifier = Modifier,
    refreshKey: Long = 0,
    url: String = WebConstant.URL_BGM_TURNSTILE,
    callback: String = "bangumi://"
) = HideInPreview {
    val settings = currentSettings()
    val proxyHosts = settings.network.hosts
    val proxySniHosts = settings.network.sniHosts
    var isProxyReady by remember(proxyHosts, proxySniHosts) { mutableStateOf(false) }

    LaunchedEffect(proxyHosts, proxySniHosts) {
        val proxy = AntiSniWebProxy(
            initialHosts = settings.network.configHosts,
            tlsFragmentationDomains = settings.network.tlsFragmentationDomains,
            connectTimeoutMillis = 10000,
            headerTimeoutMillis = 10000,
            errorHandler = {
                debugLog { it.stackTraceToString() }
            }
        )
        runTurnstileProxySession(
            startProxy = { proxy.startAsync() },
            closeProxy = { proxy.close() },
            onProxyReady = { isProxyReady = true },
            onError = { error ->
                debugLog { error.stackTraceToString() }
            },
        )
    }

    var retryCount by remember(refreshKey) { mutableIntStateOf(0) }
    val onReload = {
        onToken("")
        retryCount += 1
    }

    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.global_turnstile),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            IconButton(
                modifier = Modifier.size(28.dp),
                onClick = onReload,
            ) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_refresh),
                    contentDescription = stringResource(Res.string.global_refresh),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        key(refreshKey, retryCount) {
            var loadState by remember { mutableStateOf<TurnstileLoadState>(TurnstileLoadState.Loading) }

            LaunchedEffect(loadState) {
                if (loadState is TurnstileLoadState.Loading) {
                    delay(TURNSTILE_LOAD_TIMEOUT_MILLIS)
                    loadState = reduceTurnstileTimeout(loadState)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (loadState) {
                    is TurnstileLoadState.Error -> {
                        TurnstileErrorCard(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = ContentMarginHalf),
                            onRetry = onReload,
                        )
                    }

                    TurnstileLoadState.Loading,
                    TurnstileLoadState.Ready -> {
                        if (loadState is TurnstileLoadState.Loading) {
                            BgmProgressIndicator()
                        }

                        if (shouldComposeTurnstileWebView(loadState, isProxyReady)) {
                            TurnstileWebView(
                                url = url,
                                callback = callback,
                                onToken = { token ->
                                    loadState = reduceTurnstileTokenReceived(loadState, token)
                                    onToken(token)
                                },
                                onPageFinished = {
                                    loadState = reduceTurnstilePageFinished(loadState)
                                },
                                onError = { detail ->
                                    loadState = reduceTurnstileError(detail)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Turnstile 验证加载失败时的内联恢复卡片。
 *
 * @param onRetry 点击重试按钮时的回调
 * @param modifier 修饰符
 */
@Composable
private fun TurnstileErrorCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.turnstile_load_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            FilledTonalButton(
                onClick = onRetry,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.turnstile_retry),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
