@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.settings.SettingIndication
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTheme
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.constant.WebConstant
import top.xihale.bangumi.mini.shared.data.model.response.chore.ComposeAppRelease
import top.xihale.bangumi.mini.shared.libnative.AppVersion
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

        @SerialName("cacheState") val cacheState: Boolean = true,
        @SerialName("topAppBarScrollUp") val topAppBarScrollUp: Boolean = true,
        @SerialName("zenMode") val zenMode: Boolean = true,
        @SerialName("hideStatusBar") val hideStatusBar: Boolean = false,

        @field:SettingTrackingSortMode
        @SerialName("trackingSortMode") val trackingSortMode: Int = SettingTrackingSortMode.ON_AIR,

        @SerialName("trackingDesc") val trackingDesc: Boolean = false,

        /**
         * 追番进度「全部」分页中是否包含「在玩」游戏条目。
         */
        @SerialName("trackingShowGameInAll")
        val trackingShowGameInAll: Boolean = true,

        /**
         * 追番进度页置顶条目的 ID 列表（按置顶顺序排列）。
         */
        @SerialName("pinnedTrackingSubjectIds")
        val pinnedTrackingSubjectIds: SerializeList<Long> = persistentListOf(),

        /**
         * 标记用户是否已关闭或已使用过追番进度页 `+` 按钮长按滑动批量跳转提示。
         */
        @SerialName("trackingSlideHintDismissed")
        val trackingSlideHintDismissed: Boolean = false,

        @field:SettingIndication
        @SerialName("indication")
        val indication: Int = SettingIndication.RIPPLE,

        @field:SettingNavigationAnimation
        @SerialName("navigationAnimation") val navigationAnimation: Int = SettingNavigationAnimation.CONTAINER_TRANSFORM,

        /**
         * 标记旧版本地配置是否已执行过一次默认转场迁移至 [SettingNavigationAnimation.CONTAINER_TRANSFORM]。
         */
        @SerialName("navigationAnimationDefaultMigratedV1")
        val navigationAnimationDefaultMigratedV1: Boolean = false,

        @SerialName("timeMachineGridLimit") val timeMachineGridLimit: Int = 10,
    ) {
        companion object {
            val Default = UIConfig()
        }
    }

    @Serializable
    @Immutable
    data class HomeTabConfig(
        @SerialName("defaultSelected") val defaultSelected: Int = 0,
        @SerialName("tab1") @field:FeatureType val tab1: String = FeatureType.TYPE_HOME,
        @SerialName("tab2") @field:FeatureType val tab2: String = FeatureType.TYPE_TIMELINE,
        @SerialName("tab3") @field:FeatureType val tab3: String = FeatureType.TYPE_SUBJECT_BROWSER,
        @SerialName("tab4") @field:FeatureType val tab4: String = FeatureType.TYPE_TRACKING,
        @SerialName("tab5") @field:FeatureType val tab5: String = FeatureType.TYPE_PROFILE,
        @SerialName("homeActions") val homeActions: SerializeList<String> = DefaultHomeActions,
        /**
         * 标记旧版本地配置是否已执行过一次默认底栏迁移（将未修改的旧四栏默认配置补充追番进度至 tab4）。
         */
        @SerialName("trackingTabDefaultMigratedV1")
        val trackingTabDefaultMigratedV1: Boolean = false,
    ) {
        companion object {
            /**
             * 首页快捷入口默认展示项
             */
            val DefaultHomeActions: SerializeList<String> = persistentListOf(
                FeatureType.TYPE_RANK,
                FeatureType.TYPE_TRACKING,
                FeatureType.TYPE_SCHEDULE,
                FeatureType.TYPE_TAG,
                FeatureType.TYPE_RAKUEN,
            )

            val Default = HomeTabConfig()
        }
    }

    @Serializable
    @Immutable
    data class NetworkConfig(
        @SerialName("bgmHost") val bgmHost: String = "https://bgm.tv/",
        @SerialName("updateChannel") @field:SettingUpdateChannel val updateChannel: Int = defaultUpdateChannel(),
        /**
         * 标记旧版本地配置是否已执行过一次测试版默认更新通道迁移。
         */
        @SerialName("updateChannelDefaultMigratedV1")
        val updateChannelDefaultMigratedV1: Boolean = false,
        @SerialName("updateNotify") val updateNotify: Boolean = true,
        @SerialName("connectTimeoutMillis") val connectTimeoutMillis: Long = 15_000,
        @SerialName("socketTimeoutMillis") val socketTimeoutMillis: Long = 15_000,
        @SerialName("hosts") val hosts: SerializeMap<String, List<String>> = DefaultHosts,
        @SerialName("sniHosts") val sniHosts: SerializeMap<String, List<String>> = DefaultSniHosts,
        @SerialName("sniHostsUpdatedAt") val sniHostsUpdatedAt: Long = 0L,
        @SerialName("cfOptimizedAt") val cfOptimizedAt: Long = 0L,
        @SerialName("cfLastAttemptAt") val cfLastAttemptAt: Long = 0L,
        @SerialName("cfBestSummary") val cfBestSummary: String = "",
        @SerialName("customResolve") val customResolve: Boolean = true,

        @SerialName("douBanUA") val douBanUA: String = WebConstant.DOUBAN_UA,
        @SerialName("douBanKey") val douBanKey: String = WebConstant.DOUBAN_KEY,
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
            )

            /**
             * 确认托管在 Cloudflare CDN 上的域名白名单。
             * 仅对白名单域名应用 CF 优选 IP，避免影响非 CF 域名（如 bangumi.tv）。
             */
            val CloudflareDomains = setOf(
                "bgm.tv",
                "api.bgm.tv",
                "next.bgm.tv",
                "lain.bgm.tv",
            )

            /**
             * 根据应用版本名推导默认更新检测通道。
             *
             * 当版本名解析出的 SemVer 含有非空预发布标识（如 `0.0.1-beta.1`）时默认选择
             * [SettingUpdateChannel.PREVIEW]，否则选择 [SettingUpdateChannel.RELEASE]。
             *
             * @param versionName 当前应用版本名，默认读取 [AppVersion.versionName]。
             */
            @SettingUpdateChannel
            fun defaultUpdateChannel(versionName: String = AppVersion.versionName): Int {
                val parsed = ComposeAppRelease.parseSemVer(versionName)
                return if (parsed != null && parsed.preRelease.isNotEmpty()) {
                    SettingUpdateChannel.PREVIEW
                } else {
                    SettingUpdateChannel.RELEASE
                }
            }

            val Default = NetworkConfig()
        }
    }

    companion object {
        val Default = ComposeSetting()
    }
}
