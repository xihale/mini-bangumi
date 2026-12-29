package top.xihale.bangumi.mini.features.settings.dns

import top.xihale.bangumi.mini.features.settings.dns.business.SettingsDnsResolverViewModel
import org.koin.core.module.dsl.viewModelOf
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.navScope
import top.xihale.bangumi.mini.shared.ui.component.navigation.navigator
import org.koin.compose.viewmodel.koinViewModel
import org.koin.dsl.module
import org.koin.dsl.navigation3.navigation

val settingsDnsResolverModule = module {
    viewModelOf(::SettingsDnsResolverViewModel)

    navScope {
        navigation<Screen.DnsResolver> { key ->
            SettingsDnsResolverRoute(
                viewModel = koinViewModel(),
                fromSplash = key.fromSplash,
                onNavUp = { navigator.goBack() },
                onNavScreen = { navigator.navigate(it) },
            )
        }
    }
}
