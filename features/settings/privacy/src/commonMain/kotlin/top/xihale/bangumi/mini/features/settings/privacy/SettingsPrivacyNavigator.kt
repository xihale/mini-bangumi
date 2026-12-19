package top.xihale.bangumi.mini.features.settings.privacy

import top.xihale.bangumi.mini.features.settings.privacy.business.SettingsPrivacyViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val settingsPrivacyModule = module {
    viewModelOf(::SettingsPrivacyViewModel)

    navScope {
        navigation<Screen.SettingsPrivacy> { key ->
            SettingsPrivacyRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
