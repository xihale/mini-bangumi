package com.xiaoyv.bangumi.shared.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Android 平台 [BgmHaptics] 实现。
 *
 * @param view 触发系统触觉反馈的宿主视图
 * @param enabled 是否允许触发触觉反馈
 */
private class AndroidBgmHaptics(
    private val view: View,
    private val enabled: Boolean,
) : BgmHaptics {
    override fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        perform(constant)
    }

    override fun reject() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        perform(constant)
    }

    override fun toggleOn() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.TOGGLE_ON
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    override fun toggleOff() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.TOGGLE_OFF
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    override fun segmentTick() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        perform(constant)
    }

    override fun gestureActivate() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        perform(constant)
    }

    private fun perform(constant: Int) {
        if (!enabled) return
        view.performHapticFeedback(constant)
    }
}

/**
 * 创建与 Android 宿主 [View] 及 [LocalHapticFeedbackEnabled] 绑定的 [BgmHaptics]。
 */
@Composable
actual fun rememberBgmHaptics(): BgmHaptics {
    val view = LocalView.current
    val enabled = LocalHapticFeedbackEnabled.current
    return remember(view, enabled) { AndroidBgmHaptics(view, enabled) }
}
