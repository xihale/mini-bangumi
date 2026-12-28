package top.xihale.bangumi.mini.features.settings.network.business

import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SettingsNetworkEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class SettingsNetworkEvent {
    sealed class UI : SettingsNetworkEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SettingsNetworkEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnUpdate(val settings: ComposeSetting.NetworkConfig) : Action()
        data class OnUpdateBgmHost(val host: String) : Action()
        data class OnUpdateNotify(val enabled: Boolean) : Action()
        data class OnUpdateChannel(@field:SettingUpdateChannel val channel: Int) : Action()
    }
}
