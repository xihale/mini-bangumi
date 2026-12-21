package top.xihale.bangumi.mini.shared.ui.platform.component.dialog

import androidx.compose.runtime.Composable

/**
 * 在弹窗、底部面板等独立窗口内保持系统状态栏隐藏，避免弹出时状态栏重新出现并引发背景布局抖动。
 */
@Composable
expect fun HideDialogStatusBar()
