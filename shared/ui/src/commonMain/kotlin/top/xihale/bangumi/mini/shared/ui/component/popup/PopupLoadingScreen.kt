package top.xihale.bangumi.mini.shared.ui.component.popup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import top.xihale.bangumi.mini.shared.ui.platform.component.dialog.HideDialogStatusBar

internal const val POPUP_LOADING_SHOW_DELAY_MS = 150L

/**
 * 同步加载弹窗的目标可见性：显示前延迟防抖，隐藏时立即清除可见状态。
 *
 * @param show 业务层请求的加载展示状态。
 * @param delayMillis 延迟展示时长（毫秒），用于过滤极短的请求闪烁。
 * @param onTargetVisibilityChange 更新弹窗过渡目标可见性的回调。
 */
internal suspend fun syncPopupLoadingVisibility(
    show: Boolean,
    delayMillis: Long = POPUP_LOADING_SHOW_DELAY_MS,
    onTargetVisibilityChange: (Boolean) -> Unit,
) {
    if (show) {
        delay(delayMillis)
        onTargetVisibilityChange(true)
    } else {
        onTargetVisibilityChange(false)
    }
}

/**
 * [PopupLoadingScreen]
 *
 * @param state 全局加载弹窗状态。
 * @author why
 * @since 9/21/24
 */
@Composable
fun PopupLoadingScreen(state: PopupLoadingState) {
    val show by state.isShowingFlow.collectAsStateWithLifecycle()
    val visibleState = remember { MutableTransitionState(false) }

    LaunchedEffect(show) {
        syncPopupLoadingVisibility(show = show) { targetVisible ->
            visibleState.targetState = targetVisible
        }
    }

    if (visibleState.currentState || visibleState.targetState) {
        Dialog(
            onDismissRequest = { state.dismiss() },
            properties = DialogProperties(
                dismissOnClickOutside = false,
                dismissOnBackPress = false,
            ),
        ) {
            HideDialogStatusBar()
            AnimatedVisibility(
                visibleState = visibleState,
                enter = fadeIn(tween(durationMillis = 150)),
                exit = fadeOut(tween(durationMillis = 120)),
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}