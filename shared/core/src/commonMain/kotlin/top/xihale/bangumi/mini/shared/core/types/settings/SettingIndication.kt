package top.xihale.bangumi.mini.shared.core.types.settings

import androidx.annotation.IntDef
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_indication
import top.xihale.bangumi.mini.core_resource.resources.settings_indication_fade
import top.xihale.bangumi.mini.core_resource.resources.settings_indication_ripped

@IntDef(
    SettingIndication.NONE,
    SettingIndication.FADE,
    SettingIndication.RIPPLE
)
@Retention(AnnotationRetention.SOURCE)
annotation class SettingIndication {
    companion object {
        const val NONE = 0
        const val RIPPLE = 1
        const val FADE = 2

        fun string(@SettingIndication theme: Int) = when (theme) {
            RIPPLE -> Res.string.settings_indication_ripped
            FADE -> Res.string.settings_indication_fade
            else -> Res.string.settings_indication
        }
    }
}