package top.xihale.bangumi.mini.features.settings

import top.xihale.bangumi.mini.features.settings.business.SplashViewModel
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val splashModule = module {
    viewModelOf(::SplashViewModel)

    navScope {
        navigation<Screen.Splash> { key ->
            SplashRoute(
                viewModel = koinViewModel(),
                onNavScreen = { navigator.navigate(it) },
            )
        }
    }
}
