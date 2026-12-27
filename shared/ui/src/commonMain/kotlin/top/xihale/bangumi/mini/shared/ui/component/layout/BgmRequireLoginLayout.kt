package top.xihale.bangumi.mini.shared.ui.component.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_login
import top.xihale.bangumi.mini.core_resource.resources.global_refresh
import top.xihale.bangumi.mini.core_resource.resources.login_first
import top.xihale.bangumi.mini.core_resource.resources.login_need_refresh
import top.xihale.bangumi.mini.core_resource.resources.login_session_expired
import top.xihale.bangumi.mini.core_resource.resources.login_sign_in_again
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalSharedState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Navigator
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform

@Composable
inline fun BgmRequireLogin(
    modifier: Modifier = Modifier,
    enable: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (LocalSharedState.current.isLogin || !enable) {
        content()
    } else {
        BgmRequireLoginLayout(modifier)
    }
}

/**
 * 登录引导与会话过期提示布局。
 *
 * @param modifier 布局修饰符。
 * @param authExpired 是否因 HTTP 401 会话过期触发；为 `true` 时无论本地登录态是否陈旧都直接引导重新登录。
 * @param onRefresh 非过期场景下已登录时的刷新回调。
 */
@Composable
fun BgmRequireLoginLayout(
    modifier: Modifier = Modifier,
    authExpired: Boolean = false,
    onRefresh: () -> Unit = {},
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(ContentMargin, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val sharedState = LocalSharedState.current
        val shouldSignIn = authExpired || !sharedState.isLogin

        Text(
            text = stringResource(
                when {
                    authExpired -> Res.string.login_session_expired
                    sharedState.isLogin -> Res.string.login_need_refresh
                    else -> Res.string.login_first
                }
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FilledTonalButton(
            onClick = {
                if (shouldSignIn) {
                    KoinPlatform.getKoin().get<Navigator>().navigate(Screen.SignIn)
                } else {
                    onRefresh()
                }
            },
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 24.dp)
        ) {
            Text(
                text = stringResource(
                    when {
                        authExpired -> Res.string.login_sign_in_again
                        sharedState.isLogin -> Res.string.global_refresh
                        else -> Res.string.global_login
                    }
                )
            )
        }
    }
}
