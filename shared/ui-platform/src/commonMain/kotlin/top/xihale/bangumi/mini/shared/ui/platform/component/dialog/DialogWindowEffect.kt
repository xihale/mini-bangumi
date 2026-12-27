package top.xihale.bangumi.mini.shared.ui.platform.component.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/**
 * 当前作用域是否启用了“隐藏状态栏”设置，默认不隐藏。
 */
val LocalHideStatusBar = compositionLocalOf { false }

/**
 * 在弹窗、底部面板等独立窗口内同步系统状态栏显示状态，避免弹出时状态栏与主窗口不一致。
 */
@Composable
expect fun HideDialogStatusBar()
