package top.xihale.bangumi.mini.features.settings.block

import top.xihale.bangumi.mini.features.settings.block.business.SettingsBlockViewModel
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val settingsBlockModule = module {
    viewModelOf(::SettingsBlockViewModel)

    navScope {
        navigation<Screen.SettingsBlock> { key ->
            SettingsBlockRoute(
                viewModel = koinViewModel { parametersOf(key) },
                onNavScreen = { navigator.navigate(it) },
                onNavUp = { navigator.goBack() }
            )
        }
    }
}