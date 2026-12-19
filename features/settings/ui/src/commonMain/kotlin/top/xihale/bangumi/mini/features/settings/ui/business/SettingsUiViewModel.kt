package top.xihale.bangumi.mini.features.settings.ui.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeSetting

/**
 * [SettingsUiViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class SettingsUiViewModel(
    private val userManager: UserManager,
) : BaseViewModel<SettingsUiState, SettingsUiSideEffect, SettingsUiEvent.Action>() {

    override fun createInitialState() = SettingsUiState()

    override fun onEvent(event: SettingsUiEvent.Action) {
        when (event) {
            is SettingsUiEvent.Action.OnRefresh -> refresh(event.loading)
            is SettingsUiEvent.Action.OnUpdate -> onUpdateConfig(event.settings)
        }
    }

    private fun onUpdateConfig(settings: ComposeSetting.UIConfig) = intent {
        userManager.updateSettings {
            it.copy(ui = settings)
        }
    }
}