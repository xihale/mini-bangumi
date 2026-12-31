package top.xihale.bangumi.mini.shared.ui.theme

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Android 平台减弱动态效果状态观察器：
 * 同时读取 `ValueAnimator.areAnimatorsEnabled()` 与 `Settings.Global.ANIMATOR_DURATION_SCALE`，
 * 并通过 `ContentObserver` 与生命周期 `ON_RESUME` 实时响应系统设置变更，无需重启应用；
 * 若在预览或受限环境中无法读取系统设置，则回退至 Compose 协程上下文中的 [MotionDurationScale]。
 */
@Composable
actual fun rememberPlatformReducedMotion(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val fallbackScaleFactor = coroutineScope.coroutineContext[MotionDurationScale]?.scaleFactor

    var reducedMotion by remember(context, fallbackScaleFactor) {
        mutableStateOf(
            readAndroidReducedMotion(
                context = context,
                fallbackScaleFactor = fallbackScaleFactor,
            )
        )
    }

    DisposableEffect(context, lifecycleOwner, fallbackScaleFactor) {
        val refresh = {
            reducedMotion = readAndroidReducedMotion(
                context = context,
                fallbackScaleFactor = fallbackScaleFactor,
            )
        }
        refresh()

        val observer = runCatching {
            val contentObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    refresh()
                }
            }
            val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
            context.contentResolver.registerContentObserver(uri, false, contentObserver)
            contentObserver
        }.getOrNull()

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            if (observer != null) {
                runCatching {
                    context.contentResolver.unregisterContentObserver(observer)
                }
            }
        }
    }

    return reducedMotion
}

/**
 * 读取当前 Android 环境的减弱动态效果状态。
 *
 * @param context 用于访问 `ContentResolver` 的 Android 上下文。
 * @param fallbackScaleFactor 当系统设置不可读时使用的 Compose [MotionDurationScale] 缩放值。
 */
private fun readAndroidReducedMotion(
    context: Context,
    fallbackScaleFactor: Float?,
): Boolean {
    val animatorsEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    } else {
        true
    }
    val animatorDurationScale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrNull()

    return isReducedMotionFromScale(
        animatorDurationScale = animatorDurationScale,
        animatorsEnabled = animatorsEnabled,
        motionDurationScaleFactor = fallbackScaleFactor,
    )
}
