package top.xihale.bangumi.mini.features.settings.privacy.business

import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * [SettingsPrivacyEvent]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class SettingsPrivacyEvent {
    sealed class UI : SettingsPrivacyEvent() {
        data object OnNavUp : UI()
        data class OnNavScreen(val screen: Screen) : UI()
    }

    sealed class Action : SettingsPrivacyEvent() {
        data class OnRefresh(val loading: Boolean) : Action()
        data class OnUpdatePrivacy(val privacy: ComposeUserPrivacy) : Action()
    }
}