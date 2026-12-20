package top.xihale.bangumi.mini.shared.core.types.settings

import androidx.annotation.IntDef
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_expand
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_fade
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_none
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_slide

/**
 * [SettingNavigationAnimation]
 *
 * @author why
 * @since 2025/1/16
 */
@IntDef(
    SettingNavigationAnimation.NONE,
    SettingNavigationAnimation.FADE,
    SettingNavigationAnimation.SLIDE,
    SettingNavigationAnimation.CONTAINER_TRANSFORM,
)
@Retention(AnnotationRetention.SOURCE)
annotation class SettingNavigationAnimation {
    companion object {
        const val NONE = 0
        const val FADE = 1
        const val SLIDE = 2
        const val CONTAINER_TRANSFORM = 3

        /**
         * 获取导航动画模式对应的展示文案资源。
         *
         * @param theme 导航动画模式值。
         */
        fun string(@SettingNavigationAnimation theme: Int) = when (theme) {
            FADE -> Res.string.settings_navigation_animation_fade
            SLIDE -> Res.string.settings_navigation_animation_slide
            CONTAINER_TRANSFORM -> Res.string.settings_navigation_animation_expand
            else -> Res.string.settings_navigation_animation_none
        }

        /**
         * 判断当前导航动画模式是否启用容器展开与共享元素转场。
         *
         * @param mode 导航动画模式值。
         */
        fun isContainerTransform(@SettingNavigationAnimation mode: Int): Boolean {
            return mode == CONTAINER_TRANSFORM
        }
    }
}
