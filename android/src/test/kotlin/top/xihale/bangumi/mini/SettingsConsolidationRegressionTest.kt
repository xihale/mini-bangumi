package top.xihale.bangumi.mini

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import java.io.File

/**
 * 回归校验：确保设置页清理与整合的各项约束持续满足，防止泄漏控件或重复入口回退。
 */
class SettingsConsolidationRegressionTest {

    private fun resolveRepoFile(relativePath: String): File {
        val workingDir = File(System.getProperty("user.dir") ?: ".")
        val candidates = listOf(
            File(workingDir, relativePath),
            File(workingDir.parentFile, relativePath),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Unable to locate $relativePath from ${workingDir.absolutePath}")
    }

    @Test
    fun dnsResolverDefaultsFromSplashToFalseAndGatesEnterHomeButton() {
        assertFalse(Screen.DnsResolver().fromSplash)
        assertTrue(Screen.DnsResolver(fromSplash = true).fromSplash)

        val dnsScreen = resolveRepoFile(
            "features/settings/dns/src/commonMain/kotlin/top/xihale/bangumi/mini/features/settings/dns/SettingsDnsResolverScreen.kt",
        ).readText()
        assertTrue(
            "SettingsDnsResolverScreen must gate splash_enter_home behind fromSplash",
            dnsScreen.contains("if (fromSplash && state.isComplete && !state.isResolving)"),
        )

        val networkScreen = resolveRepoFile(
            "features/settings/network/src/commonMain/kotlin/top/xihale/bangumi/mini/features/settings/network/SettingsNetworkScreen.kt",
        ).readText()
        assertTrue(
            "SettingsNetworkScreen must open DnsResolver with fromSplash = false",
            networkScreen.contains("Screen.DnsResolver(fromSplash = false)"),
        )
    }

    @Test
    fun settingsMainGatesAccountRowsAndConsolidatesUpdatesOnce() {
        val mainScreen = resolveRepoFile(
            "features/settings/main/src/commonMain/kotlin/top/xihale/bangumi/mini/features/settings/main/SettingsMainScreen.kt",
        ).readText()

        assertTrue(
            "SettingsMainScreen must gate settings_account behind isLogin",
            mainScreen.contains("if (sharedState.isLogin)"),
        )
        assertTrue(
            "SettingsMainScreen must offer SignIn entry when logged out",
            mainScreen.contains("Screen.SignIn"),
        )
        assertEquals(
            "settings_update_check must appear exactly once in SettingsMainScreen",
            1,
            Regex("Res\\.string\\.settings_update_check\\b").findAll(mainScreen).count(),
        )
        assertTrue(
            "SettingsMainScreen must contain settings_update_notify",
            mainScreen.contains("Res.string.settings_update_notify"),
        )
        assertTrue(
            "SettingsMainScreen must contain settings_update_channel",
            mainScreen.contains("Res.string.settings_update_channel"),
        )
    }

    @Test
    fun settingsNetworkHasNoUpdateContainerAndCollapsesDoubanInputs() {
        val networkScreen = resolveRepoFile(
            "features/settings/network/src/commonMain/kotlin/top/xihale/bangumi/mini/features/settings/network/SettingsNetworkScreen.kt",
        ).readText()

        assertFalse(
            "SettingsNetworkScreen must not contain global_update",
            networkScreen.contains("global_update"),
        )
        assertFalse(
            "SettingsNetworkScreen must not contain settings_update_notify",
            networkScreen.contains("settings_update_notify"),
        )
        assertFalse(
            "SettingsNetworkScreen must not contain settings_update_channel",
            networkScreen.contains("settings_update_channel"),
        )
        assertFalse(
            "SettingsNetworkScreen must not contain settings_update_check",
            networkScreen.contains("settings_update_check"),
        )
        assertTrue(
            "SettingsNetworkScreen must collapse Douban inputs with AnimatedVisibility",
            networkScreen.contains("AnimatedVisibility(visible = showAdvancedIntegrations)"),
        )
        assertTrue(
            "SettingsNetworkScreen must provide helper descriptions for Douban Secret and UA",
            networkScreen.contains("Res.string.settings_dou_ban_secret_desc") &&
                networkScreen.contains("Res.string.settings_dou_ban_ua_desc"),
        )
    }

    @Test
    fun settingsBlockGuardsFriendRouteAgainstLoggedOutOrBlankUsername() {
        val blockScreen = resolveRepoFile(
            "features/settings/block/src/commonMain/kotlin/top/xihale/bangumi/mini/features/settings/block/SettingsBlockScreen.kt",
        ).readText()

        assertTrue(
            "SettingsBlockScreenContent must guard FriendRoute when logged out or username is blank",
            blockScreen.contains("if (!isLogin || user.username.isBlank())"),
        )
        assertTrue(
            "SettingsBlockScreenContent must render BgmRequireLoginLayout when guarded",
            blockScreen.contains("BgmRequireLoginLayout("),
        )
    }

    @Test
    fun settingsUiSeparatesAppearanceAndBehaviorSections() {
        val uiScreen = resolveRepoFile(
            "features/settings/ui/src/commonMain/kotlin/top/xihale/bangumi/mini/features/settings/ui/SettingsUiScreen.kt",
        ).readText()

        assertTrue(
            "SettingsUiScreen must have settings_appearance section",
            uiScreen.contains("Res.string.settings_appearance"),
        )
        assertTrue(
            "SettingsUiScreen must have settings_behavior section",
            uiScreen.contains("Res.string.settings_behavior"),
        )
        assertFalse(
            "SettingsUiScreen must no longer use settings_performance label",
            uiScreen.contains("Res.string.settings_performance"),
        )
        assertFalse(
            "SettingsUiScreen must no longer use settings_content label",
            uiScreen.contains("Res.string.settings_content"),
        )
    }
}
