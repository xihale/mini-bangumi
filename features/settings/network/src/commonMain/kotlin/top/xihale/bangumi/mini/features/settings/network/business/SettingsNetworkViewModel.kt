package top.xihale.bangumi.mini.features.settings.network.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.settings_reboot_active
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting
import org.jetbrains.compose.resources.getString

/**
 * [SettingsNetworkViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SettingsNetworkViewModel(
    private val userManager: UserManager,
) : BaseViewModel<SettingsNetworkState, SettingsNetworkSideEffect, SettingsNetworkEvent.Action>() {

    override fun createInitialState() = SettingsNetworkState()

    override fun onEvent(event: SettingsNetworkEvent.Action) {
        when (event) {
            is SettingsNetworkEvent.Action.OnRefresh -> refresh(event.loading)
            is SettingsNetworkEvent.Action.OnUpdate -> onUpdateConfig(event.settings)
            is SettingsNetworkEvent.Action.OnUpdateBgmHost -> onUpdateBgmHost(event.host)
        }
    }


    private fun onUpdateConfig(settings: ComposeSetting.NetworkConfig) = intent {
        userManager.updateSettings {
            it.copy(network = settings)
        }

        postToast { getString(Res.string.settings_reboot_active) }
    }

    private fun onUpdateBgmHost(host: String) = intent {
        userManager.updateSettings {
            it.copy(network = it.network.copy(bgmHost = host))
        }
        userManager.logout()

        postToast { getString(Res.string.settings_reboot_active) }
    }
}
