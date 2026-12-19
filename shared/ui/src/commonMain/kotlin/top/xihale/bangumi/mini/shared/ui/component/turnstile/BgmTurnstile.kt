package top.xihale.bangumi.mini.shared.ui.component.turnstile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_turnstile
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.libnative.sni.AntiSniWebProxy
import top.xihale.bangumi.mini.shared.ui.component.layout.state.BgmProgressIndicator
import top.xihale.bangumi.mini.shared.ui.kts.HideInPreview
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource

/**
 * 原生平台 Turnstile 人机验证 WebView。
 *
 * @param url 验证页面地址
 * @param callback 拦截的回调前缀，如 "bangumi://"
 * @param onToken 提取到 token 时的回调
 * @param modifier 修饰符
 */
@Composable
expect fun TurnstileWebView(
    url: String,
    callback: String,
    onToken: (String) -> Unit,
    modifier: Modifier = Modifier,
)

@Composable
fun BgmTurnstile(
    onToken: (String) -> Unit,
    modifier: Modifier = Modifier,
    refreshKey: Long = 0,
    url: String = WebConstant.URL_BGM_TURNSTILE,
    callback: String = "bangumi://"
) = HideInPreview {
    Column(modifier) {
        key(refreshKey) {
            val settings = currentSettings()

            DisposableEffect(settings) {
                val proxy = AntiSniWebProxy(
                    settings.network.configHosts,
                    settings.network.tlsFragmentationDomains,
                    connectTimeoutMillis = 10000,
                    headerTimeoutMillis = 10000,
                    errorHandler = {
                        debugLog { it.stackTraceToString() }
                    }
                )
                proxy.start()
                onDispose { proxy.close() }
            }

            Text(
                modifier = Modifier.padding(horizontal = ContentMarginHalf),
                text = stringResource(Res.string.global_turnstile),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Box(contentAlignment = Alignment.Center) {
                BgmProgressIndicator()

                TurnstileWebView(
                    url = url,
                    callback = callback,
                    onToken = onToken,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp),
                )
            }
        }
    }
}
