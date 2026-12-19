package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.OverlayScene
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

private const val OVERLAY_ENTER_DURATION = 220
private const val OVERLAY_EXIT_DURATION = 180
private val OverlayEnterEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

/**
 * 透明覆盖层关闭控制器，允许覆盖页在手势拖拽完成退出动画后跳过场景默认的淡出动画。
 */
@Stable
class OverlayDismissController {
    var alreadyDismissed: Boolean = false
        private set

    /**
     * 标记当前覆盖层已通过交互手势完成退出动画，导航退栈时无需重复执行退场动画。
     */
    fun skipExitAnimation() {
        alreadyDismissed = true
    }
}

/**
 * 当前透明覆盖层场景对应的 [OverlayDismissController]，非覆盖层场景下为 `null`。
 */
val LocalOverlayDismissController = staticCompositionLocalOf<OverlayDismissController?> { null }

/**
 * 透明覆盖层场景策略：让标记了 [overlay] 元数据的页面直接叠加渲染在底层页面之上，
 * 且不创建独立的 Android Dialog 窗口，从而在拖拽返回时实时透出底层页面并保持系统栏与手势一致。
 *
 * @param T 导航路由键类型。
 */
class TransparentOverlaySceneStrategy<T : Any> : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val lastEntry = entries.lastOrNull() ?: return null
        if (lastEntry.metadata[OVERLAY_KEY] != true) return null

        val previousEntries = entries.dropLast(1)
        return TransparentOverlayScene(
            key = lastEntry.contentKey,
            entry = lastEntry,
            previousEntries = previousEntries,
            overlaidEntries = previousEntries,
        )
    }

    companion object {
        private const val OVERLAY_KEY = "transparent_overlay"

        /**
         * 生成启用透明覆盖层渲染策略的路由元数据。
         */
        fun overlay(): Map<String, Any> = mapOf(OVERLAY_KEY to true)
    }
}

/**
 * 透明覆盖层 [OverlayScene] 实现。
 *
 * @param key 场景唯一标识。
 * @param entry 当前覆盖层页面条目。
 * @param previousEntries 回退时恢复的页面列表。
 * @param overlaidEntries 保持在底层渲染的页面列表。
 */
private class TransparentOverlayScene<T : Any>(
    override val key: Any,
    private val entry: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    override val overlaidEntries: List<NavEntry<T>>,
) : OverlayScene<T> {
    override val entries: List<NavEntry<T>> = listOf(entry)

    private val visibility = Animatable(0f)
    private val dismissController = OverlayDismissController()

    override val content: @Composable () -> Unit = {
        LaunchedEffect(Unit) {
            visibility.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = OVERLAY_ENTER_DURATION,
                    easing = OverlayEnterEasing,
                ),
            )
        }

        CompositionLocalProvider(LocalOverlayDismissController provides dismissController) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = visibility.value },
            ) {
                entry.Content()
            }
        }
    }

    override suspend fun onRemove() {
        if (!dismissController.alreadyDismissed) {
            visibility.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = OVERLAY_EXIT_DURATION,
                    easing = FastOutLinearInEasing,
                ),
            )
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TransparentOverlayScene<*>) return false
        return key == other.key &&
            entry == other.entry &&
            previousEntries == other.previousEntries &&
            overlaidEntries == other.overlaidEntries
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + entry.hashCode()
        result = 31 * result + previousEntries.hashCode()
        result = 31 * result + overlaidEntries.hashCode()
        return result
    }
}
