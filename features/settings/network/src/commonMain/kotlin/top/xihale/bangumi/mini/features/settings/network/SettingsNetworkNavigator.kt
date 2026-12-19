package top.xihale.bangumi.mini.features.settings.network

import top.xihale.bangumi.mini.features.settings.network.business.SettingsNetworkViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val settingsNetworkModule = module {
    viewModelOf(::SettingsNetworkViewModel)

    navScope {
        navigation<Screen.SettingsNetwork> { key ->
            SettingsNetworkRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
