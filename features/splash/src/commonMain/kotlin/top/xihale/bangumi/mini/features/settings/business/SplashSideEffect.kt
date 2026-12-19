package top.xihale.bangumi.mini.features.settings.business

import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

sealed interface SplashSideEffect {
    data class Navigate(val screen: Screen) : SplashSideEffect
}
