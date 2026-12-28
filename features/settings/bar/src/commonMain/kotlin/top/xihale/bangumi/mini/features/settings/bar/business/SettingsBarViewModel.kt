package top.xihale.bangumi.mini.features.settings.bar.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting

/**
 * [SettingsBarViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SettingsBarViewModel(
    private val userManager: UserManager,
) : BaseViewModel<SettingsBarState, SettingsBarSideEffect, SettingsBarEvent.Action>() {

    override fun createInitialState() = SettingsBarState()

    override fun onEvent(event: SettingsBarEvent.Action) {
        when (event) {
            is SettingsBarEvent.Action.OnRefresh -> refresh(event.loading)
            is SettingsBarEvent.Action.OnUpdate -> onUpdateConfig(event.settings)
        }
    }

    private fun onUpdateConfig(settings: ComposeSetting.HomeTabConfig) = intent {
        userManager.updateSettings {
            it.copy(homeTab = settings.copy(trackingTabDefaultMigratedV1 = true))
        }
    }
}