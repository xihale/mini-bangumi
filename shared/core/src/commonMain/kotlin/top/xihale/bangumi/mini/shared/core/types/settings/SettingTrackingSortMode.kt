package top.xihale.bangumi.mini.shared.core.types.settings

import androidx.annotation.IntDef
import org.jetbrains.compose.resources.StringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_on_air
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_progress
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_rating
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_recently_updated
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_title

/**
 * 追番进度页的持久化排序模式。
 */
@IntDef(
    SettingTrackingSortMode.ON_AIR,
    SettingTrackingSortMode.RECENTLY_UPDATED,
    SettingTrackingSortMode.PROGRESS,
    SettingTrackingSortMode.RATING,
    SettingTrackingSortMode.TITLE,
)
@Retention(AnnotationRetention.SOURCE)
annotation class SettingTrackingSortMode {
    companion object {
        const val ON_AIR = 0
        const val RECENTLY_UPDATED = 1
        const val PROGRESS = 2
        const val RATING = 3
        const val TITLE = 4

        /**
         * 将排序模式常量映射为对应的本地化文案资源。
         *
         * @param mode 排序模式值。
         */
        fun string(@SettingTrackingSortMode mode: Int): StringResource = when (mode) {
            ON_AIR -> Res.string.settings_tracking_sort_on_air
            RECENTLY_UPDATED -> Res.string.settings_tracking_sort_recently_updated
            PROGRESS -> Res.string.settings_tracking_sort_progress
            RATING -> Res.string.settings_tracking_sort_rating
            TITLE -> Res.string.settings_tracking_sort_title
            else -> Res.string.settings_tracking_sort_on_air
        }
    }
}
