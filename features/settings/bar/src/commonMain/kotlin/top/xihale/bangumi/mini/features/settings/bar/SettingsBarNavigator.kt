package top.xihale.bangumi.mini.features.settings.bar

import top.xihale.bangumi.mini.features.settings.bar.business.SettingsBarViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val settingsBarModule = module {
    viewModelOf(::SettingsBarViewModel)

    navScope {
        navigation<Screen.SettingsBar> { key ->
            SettingsBarRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}
