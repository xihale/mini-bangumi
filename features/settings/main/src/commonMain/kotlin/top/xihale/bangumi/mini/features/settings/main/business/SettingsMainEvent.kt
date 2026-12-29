package top.xihale.bangumi.mini.features.settings.main.business

import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SettingsMainEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class SettingsMainEvent {
    sealed class UI : SettingsMainEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SettingsMainEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data object OnLogout : Action()
        data object OnCleanCache : Action()
        data class OnRefreshCacheDetail(val imageMemoryBytes: Long = 0L) : Action()
        data object OnCleanDataCache : Action()
        data object OnCleanHttpCache : Action()
        data object OnCleanDatabaseCache : Action()
        data class OnCleanNamespace(val namespace: String) : Action()
        data object OnFetchBangumiStatus : Action()
        data class OnUpdateNotify(val enabled: Boolean) : Action()
        data class OnUpdateChannel(@field:SettingUpdateChannel val channel: Int) : Action()
    }
}