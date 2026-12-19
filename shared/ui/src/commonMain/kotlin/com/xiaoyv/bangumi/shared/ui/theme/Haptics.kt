package com.xiaoyv.bangumi.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 全局触觉反馈开关状态
 *
 * 为 `false` 时，[BgmHaptics] 所有语义方法均应静默跳过。
 */
val LocalHapticFeedbackEnabled = staticCompositionLocalOf { true }

/**
 * 语义触觉反馈接口
 *
 * 遵循 `DESIGN.md` 第 6 节：按交互语义而非震动强度调用。
 */
@Immutable
interface BgmHaptics {
    /**
     * 确认反馈，用于点格子「看过」、收藏或评分保存成功。
     */
    fun confirm()

    /**
     * 拒绝反馈，用于表单校验失败、操作被拦截或取消删除。
     */
    fun reject()

    /**
     * 开启反馈，用于开启开关或激活筛选条件。
     */
    fun toggleOn()

    /**
     * 关闭反馈，用于关闭开关或取消筛选条件。
     */
    fun toggleOff()

    /**
     * 分段刻度反馈，用于切换底部导航、Tab、分段控件或星期栏。
     */
    fun segmentTick()

    /**
     * 手势阈值激活反馈，用于滑动操作达到触发阈值。
     */
    fun gestureActivate()
}

/**
 * 创建与当前平台及全局开关绑定的 [BgmHaptics] 实例。
 */
@Composable
expect fun rememberBgmHaptics(): BgmHaptics
