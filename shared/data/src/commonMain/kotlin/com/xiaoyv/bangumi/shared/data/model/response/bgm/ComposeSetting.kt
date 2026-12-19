@file:Suppress("SpellCheckingInspection")

package com.xiaoyv.bangumi.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import com.xiaoyv.bangumi.shared.core.types.FeatureType
import com.xiaoyv.bangumi.shared.core.types.settings.SettingBottomBarAppearance
import com.xiaoyv.bangumi.shared.core.types.settings.SettingIndication
import com.xiaoyv.bangumi.shared.core.types.settings.SettingNavigationAnimation
import com.xiaoyv.bangumi.shared.core.types.settings.SettingTheme
import com.xiaoyv.bangumi.shared.core.types.settings.SettingUpdateChannel
import com.xiaoyv.bangumi.shared.core.utils.serialization.SerializeList
import com.xiaoyv.bangumi.shared.core.utils.serialization.SerializeMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class ComposeSetting(
    @SerialName("ui") val ui: UIConfig = UIConfig.Default,
    @SerialName("homeTab") val homeTab: HomeTabConfig = HomeTabConfig.Default,
    @SerialName("network") val network: NetworkConfig = NetworkConfig.Default,
) {

    @Serializable
    @Immutable
    data class UIConfig(
        @field:SettingTheme
        @SerialName("theme") val theme: Int = SettingTheme.SYSTEM,

        @SerialName("filterDeleteComment") val filterDeleteComment: Boolean = false,
        @SerialName("filterBlockUserComment") val filterBlockUserComment: Boolean = false,
        @SerialName("forceOpenUrlInBrowser") val forceOpenUrlInBrowser: Boolean = false,
        @SerialName("cacheState") val cacheState: Boolean = true,
        @SerialName("topAppBarScrollUp") val topAppBarScrollUp: Boolean = true,

        @SerialName("trackingDesc") val trackingDesc: Boolean = false,

        @field:SettingIndication
        @SerialName("indication")
        val indication: Int = SettingIndication.RIPPLE,

        @field:SettingNavigationAnimation
        @SerialName("navigationAnimation") val navigationAnimation: Int = SettingNavigationAnimation.SLIDE,

        @SerialName("timeMachineGridLimit") val timeMachineGridLimit: Int = 10,
        @SerialName("trackingGridLineLimit") val trackingGridLineLimit: Int = 4,
    ) {
        companion object {
            val Default = UIConfig()
        }
    }

    @Serializable
    @Immutable
    data class HomeTabConfig(
        @field:SettingBottomBarAppearance
        @SerialName("appearance") val appearance: Int = SettingBottomBarAppearance.MATERIAL3,
        @SerialName("defaultSelected") val defaultSelected: Int = 0,
        @SerialName("tab1") @field:FeatureType val tab1: String = FeatureType.TYPE_HOME,
        @SerialName("tab2") @field:FeatureType val tab2: String = FeatureType.TYPE_TIMELINE,
        @SerialName("tab3") @field:FeatureType val tab3: String = FeatureType.TYPE_SUBJECT_BROWSER,
        @SerialName("tab4") @field:FeatureType val tab4: String = FeatureType.TYPE_UNSET,
        @SerialName("tab5") @field:FeatureType val tab5: String = FeatureType.TYPE_PROFILE,
        @SerialName("homeActions") val homeActions: SerializeList<String> = DefaultHomeActions,
        @SerialName("homeActionColumns") val homeActionColumns: Int = DefaultHomeActionColumns,
    ) {
        companion object {
            /**
             * 首页快捷入口默认每行列数
             */
            const val DefaultHomeActionColumns: Int = 4

            /**
             * 首页快捷入口默认展示项
             */
            val DefaultHomeActions: SerializeList<String> = persistentListOf(
                FeatureType.TYPE_RANK,
                FeatureType.TYPE_TRACKING,
                FeatureType.TYPE_SCHEDULE,
                FeatureType.TYPE_TAG,
            )

            val Default = HomeTabConfig()
        }
    }

    @Serializable
    @Immutable
    data class NetworkConfig(
        @SerialName("bgmHost") val bgmHost: String = "https://bgm.tv/",
        @SerialName("updateChannel") @field:SettingUpdateChannel val updateChannel: Int = SettingUpdateChannel.RELEASE,
        @SerialName("updateNotify") val updateNotify: Boolean = true,
        @SerialName("connectTimeoutMillis") val connectTimeoutMillis: Long = 15_000,
        @SerialName("socketTimeoutMillis") val socketTimeoutMillis: Long = 15_000,
        @SerialName("hosts") val hosts: SerializeMap<String, List<String>> = DefaultHosts,
        @SerialName("sniHosts") val sniHosts: SerializeMap<String, List<String>> = DefaultSniHosts,
        @SerialName("sniHostsUpdatedAt") val sniHostsUpdatedAt: Long = 0L,
        @SerialName("cfBestSummary") val cfBestSummary: String = "",
        @SerialName("customResolve") val customResolve: Boolean = true,

        @SerialName("pixivImageHost") val pixivImageHost: String = "https://xget.xiaoyv.com.cn/pximg/",
        @SerialName("pixivClientId") val pixivClientId: String = "MOBrBDS8blbauoSck0ZfDbtuzpyT",
        @SerialName("pixivClientSecret") val pixivClientSecret: String = "lsACyCD94FhDUtGTXi3QzcFE2uU1hqtDaKeqrdwj",
        @SerialName("pixivVersion") val pixivVersion: String = "6.141.1",
        @SerialName("pixivTimeHashSecret") val pixivTimeHashSecret: String = "28c1fdd170a5204386cb1313c7077b34f83e4aaf4aa829ce78c231e05b0bae2c",

        @SerialName("douBanUA") val douBanUA: String = "api-client/1 com.douban.frodo/7.65.0(277) Android/33 product/coral vendor/Google model/Pixel 4 XL brand/google  rom/android  network/wifi  udid/0643fa6abfd3eaff076ff3ee603211ded11fc344  platform/mobile nd/1",
        @SerialName("douBanKey") val douBanKey: String = "bf7dddc7c9cfe6f7",
    ) {
        val configHosts get() = hosts + sniHosts
        val tlsFragmentationDomains get() = sniHosts.keys

        companion object {
            /**
             * 默认配置的固定IP的域名
             */
            val DefaultHosts = persistentMapOf(
                "www.gstatic.cn" to listOf("120.253.244.235"),
            )

            /**
             * 需要通过DOH获取IP然后TLS分片绕过SNI阻断的域
             */
            val DefaultSniHosts = persistentMapOf(
                "bangumi.tv" to listOf("178.79.181.137"),
                "bgm.tv" to listOf("104.26.8.23", "104.26.9.23", "172.67.73.67"),
                "api.bgm.tv" to listOf("104.26.8.23", "104.26.9.23", "172.67.73.67"),
                "next.bgm.tv" to listOf("104.26.8.23", "104.26.9.23", "172.67.73.67"),
                "lain.bgm.tv" to listOf("104.26.8.23", "104.26.9.23", "172.67.73.67"),
                "share.dmhy.org" to listOf("104.25.61.106", "104.25.62.106", "172.67.98.15"),
                "www.pixiv.net" to listOf("172.64.145.17", "104.18.42.239"),
                "app-api.pixiv.net" to listOf("172.64.145.17", "104.18.42.239"),
                "oauth.secure.pixiv.net" to listOf("172.64.145.17", "104.18.42.239"),
                "accounts.pixiv.net" to listOf("172.64.145.17", "104.18.42.239"),
                "imgur.la" to listOf("104.21.90.143", "172.67.157.192"),
                "www.recaptcha.net" to listOf("120.253.255.98")
            )

            /**
             * 确认托管在 Cloudflare CDN 上的域名白名单。
             * 仅对白名单域名应用 CF 优选 IP，避免影响非 CF 域名（如 bangumi.tv、www.recaptcha.net）。
             */
            val CloudflareDomains = setOf(
                "bgm.tv",
                "api.bgm.tv",
                "next.bgm.tv",
                "lain.bgm.tv",
                "share.dmhy.org",
                "www.pixiv.net",
                "app-api.pixiv.net",
                "oauth.secure.pixiv.net",
                "accounts.pixiv.net",
                "imgur.la",
            )
            val Default = NetworkConfig()
        }
    }

    companion object {
        val Default = ComposeSetting()
    }
}
