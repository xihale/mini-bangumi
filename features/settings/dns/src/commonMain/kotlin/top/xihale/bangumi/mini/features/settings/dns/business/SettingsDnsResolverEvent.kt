package top.xihale.bangumi.mini.features.settings.dns.business

sealed interface SettingsDnsResolverEvent {
    sealed interface Action : SettingsDnsResolverEvent {
        data object OnLaunch : Action
        data object OnRefresh : Action
        data object OnOptimizeCf : Action
    }
}
