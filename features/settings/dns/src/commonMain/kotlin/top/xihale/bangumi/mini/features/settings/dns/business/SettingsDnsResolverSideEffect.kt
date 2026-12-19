package top.xihale.bangumi.mini.features.settings.dns.business

sealed interface SettingsDnsResolverSideEffect {
    data object NavigateMain : SettingsDnsResolverSideEffect
}
