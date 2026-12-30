package top.xihale.bangumi.mini.shared.ui.component.dialog.alert

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_unsaved_changes_desc
import top.xihale.bangumi.mini.core_resource.resources.global_unsaved_changes_discard
import top.xihale.bangumi.mini.core_resource.resources.global_unsaved_changes_title

/**
 * 未保存修改退出拦截状态机，统一协调顶部返回点击、系统返回手势与放弃确认弹窗。
 *
 * @param hasUnsavedChanges 读取当前页面是否存在未保存修改的回调。
 * @param onShowDialog 展示放弃确认弹窗的回调。
 * @param onDiscard 确认放弃修改并执行页面退出时的回调。
 */
@Stable
internal class UnsavedChangesBackGuardController(
    private val hasUnsavedChanges: () -> Boolean,
    private val onShowDialog: () -> Unit,
    private val onDiscard: () -> Unit,
) {
    /**
     * 请求退出当前页面。
     *
     * 若当前存在未保存修改则触发确认弹窗；否则直接执行退出回调。
     */
    fun requestExit() {
        if (hasUnsavedChanges()) {
            onShowDialog()
        } else {
            onDiscard()
        }
    }

    /**
     * 响应系统返回事件。
     *
     * 与顶部返回保持一致：有未保存修改时展示确认弹窗，否则直接退出。
     */
    fun onSystemBack() {
        requestExit()
    }

    /**
     * 用户在确认弹窗中选择放弃修改并离开。
     */
    fun confirmDiscard() {
        onDiscard()
    }
}

/**
 * 共享的未保存修改关闭拦截组件（不注册系统返回拦截，适用于自带 `onDismissRequest` 的弹窗与底部面板）。
 *
 * 结合 [BgmAlertDialog] 与 [UnsavedChangesBackGuardController]，在存在未保存修改时拦截关闭请求并弹出放弃确认弹窗；
 * 当表单或输入框干净时直接执行 [onDiscard]。
 *
 * @param hasUnsavedChanges 当前是否存在尚未保存的修改。
 * @param onDiscard 用户确认放弃修改或内容无修改时执行的关闭回调。
 * @param title 确认弹窗标题文案。
 * @param text 确认弹窗正文文案。
 * @param confirm 确认放弃按钮文案。
 * @param cancel 取消按钮文案，为空时不展示取消按钮。
 * @return 供弹窗 `onDismissRequest`、遮罩点击或取消按钮调用的关闭请求回调。
 */
@Composable
fun rememberUnsavedChangesDismissGuard(
    hasUnsavedChanges: Boolean,
    onDiscard: () -> Unit,
    title: String = stringResource(Res.string.global_unsaved_changes_title),
    text: String = stringResource(Res.string.global_unsaved_changes_desc),
    confirm: String = stringResource(Res.string.global_unsaved_changes_discard),
    cancel: String? = stringResource(Res.string.global_cancel),
): () -> Unit {
    val dialogState = rememberAlertDialogState()
    val latestHasUnsavedChanges by rememberUpdatedState(hasUnsavedChanges)
    val latestOnDiscard by rememberUpdatedState(onDiscard)

    val controller = remember(dialogState) {
        UnsavedChangesBackGuardController(
            hasUnsavedChanges = { latestHasUnsavedChanges },
            onShowDialog = { dialogState.show() },
            onDiscard = { latestOnDiscard() },
        )
    }

    BgmAlertDialog(
        state = dialogState,
        title = title,
        text = text,
        confirm = confirm,
        cancel = cancel,
        onConfirm = controller::confirmDiscard,
    )

    return controller::requestExit
}

/**
 * 共享的未保存修改返回拦截组件。
 *
 * 结合 [NavigationBackHandler] 与 [BgmAlertDialog]，在存在未保存修改时拦截系统返回与顶部返回按钮，
 * 弹出放弃确认弹窗；当页面干净时保持 [NavigationBackHandler] 禁用，不阻断 Android 预测性返回动画。
 *
 * @param hasUnsavedChanges 当前是否存在尚未保存的修改。
 * @param onDiscard 用户确认放弃修改或页面无修改时执行的退出回调。
 * @param title 确认弹窗标题文案。
 * @param text 确认弹窗正文文案。
 * @param confirm 确认放弃按钮文案。
 * @param cancel 取消按钮文案，为空时不展示取消按钮。
 * @return 供顶部返回按钮等 UI 事件调用的退出请求回调。
 */
@Composable
fun rememberUnsavedChangesBackGuard(
    hasUnsavedChanges: Boolean,
    onDiscard: () -> Unit,
    title: String = stringResource(Res.string.global_unsaved_changes_title),
    text: String = stringResource(Res.string.global_unsaved_changes_desc),
    confirm: String = stringResource(Res.string.global_unsaved_changes_discard),
    cancel: String? = stringResource(Res.string.global_cancel),
): () -> Unit {
    val requestExit = rememberUnsavedChangesDismissGuard(
        hasUnsavedChanges = hasUnsavedChanges,
        onDiscard = onDiscard,
        title = title,
        text = text,
        confirm = confirm,
        cancel = cancel,
    )

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = hasUnsavedChanges,
        onBackCompleted = requestExit,
    )

    return requestExit
}
