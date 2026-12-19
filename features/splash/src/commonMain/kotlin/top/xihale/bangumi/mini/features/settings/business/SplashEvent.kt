package top.xihale.bangumi.mini.features.settings.business

sealed interface SplashEvent {
    sealed interface Action : SplashEvent {
        data object OnLaunch : Action
    }
}
