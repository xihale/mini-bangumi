package top.xihale.bangumi.mini

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.features.community.communityModule
import top.xihale.bangumi.mini.features.friend.friendModule
import top.xihale.bangumi.mini.features.gallery.galleryModule
import top.xihale.bangumi.mini.features.index.detail.indexDetailModule
import top.xihale.bangumi.mini.features.index.page.indexPageModule
import top.xihale.bangumi.mini.features.main.mainModule
import top.xihale.bangumi.mini.features.main.tab.home.calendarModule
import top.xihale.bangumi.mini.features.main.tab.home.homeModule
import top.xihale.bangumi.mini.features.main.tab.profile.profileModule
import top.xihale.bangumi.mini.features.main.tab.timeline.timelineModule
import top.xihale.bangumi.mini.features.main.tab.tracking.trackingModule
import top.xihale.bangumi.mini.features.message.chat.messageChatModule
import top.xihale.bangumi.mini.features.message.messageMainModule
import top.xihale.bangumi.mini.features.mono.browser.monoBrowserModule
import top.xihale.bangumi.mini.features.mono.detail.monoDetailModule
import top.xihale.bangumi.mini.features.mono.page.monoPageModule
import top.xihale.bangumi.mini.features.notification.notificationModule
import top.xihale.bangumi.mini.features.preivew.album.previewAlbumModule
import top.xihale.bangumi.mini.features.preivew.gallery.previewTextModule
import top.xihale.bangumi.mini.features.preivew.main.previewMainModule
import top.xihale.bangumi.mini.features.publish.main.publishMainModule
import top.xihale.bangumi.mini.features.search.input.searchInputModule
import top.xihale.bangumi.mini.features.search.result.searchResultModule
import top.xihale.bangumi.mini.features.settings.account.settingsAccountModule
import top.xihale.bangumi.mini.features.settings.bar.settingsBarModule
import top.xihale.bangumi.mini.features.settings.block.settingsBlockModule
import top.xihale.bangumi.mini.features.settings.dns.settingsDnsResolverModule
import top.xihale.bangumi.mini.features.settings.main.settingsMainModule
import top.xihale.bangumi.mini.features.settings.network.settingsNetworkModule
import top.xihale.bangumi.mini.features.settings.privacy.settingsPrivacyModule
import top.xihale.bangumi.mini.features.settings.ui.settingsUiModule
import top.xihale.bangumi.mini.features.sign.sign_in.signInModule
import top.xihale.bangumi.mini.features.subject.browser.subjectBrowserModule
import top.xihale.bangumi.mini.features.subject.detail.subjectDetailModule
import top.xihale.bangumi.mini.features.subject.page.subjectPageModule
import top.xihale.bangumi.mini.features.tag.detail.tagDetailModule
import top.xihale.bangumi.mini.features.tag.page.tagPageModule
import top.xihale.bangumi.mini.features.timeline.detail.timelineDetailModule
import top.xihale.bangumi.mini.features.timeline.page.timelinePageModule
import top.xihale.bangumi.mini.features.user.userModule
import top.xihale.bangumi.mini.features.web.webModule
import top.xihale.bangumi.mini.shared.ui.component.navigation.Navigator
import top.xihale.bangumi.mini.shared.ui.component.navigation.ScreenNavHost
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module

/**
 * 全局导航与业务页面 Koin 模块定义（已移除未使用的 `splashModule`）。
 *
 * 底部栏支持自定义任意功能页且主 Tab 会内嵌 `*PageViewModel`，因此统一在启动时注册工厂定义
 * 以确保所有页面与内嵌组件在任何导航宿主（`ScreenNavHost` / `PagerNavHost`）下均可解析。
 */
@OptIn(KoinExperimentalAPI::class)
internal val navigationModule = module {
    single { Navigator() }

    includes(
        mainModule,
        signInModule,
        timelineModule,
        trackingModule,
        profileModule,
        homeModule,
        settingsMainModule,
        settingsAccountModule,
        settingsBarModule,
        settingsBlockModule,
        settingsDnsResolverModule,
        settingsNetworkModule,
        settingsPrivacyModule,
        settingsUiModule,
        notificationModule,
        messageMainModule,
        messageChatModule,
        userModule,
        indexDetailModule,
        tagDetailModule,
        friendModule,
        indexPageModule,
        monoPageModule,
        previewAlbumModule,
        subjectPageModule,
        tagPageModule,
        timelinePageModule,
        publishMainModule,
        timelineDetailModule,
        searchInputModule,
        searchResultModule,
        galleryModule,
        previewTextModule,
        subjectDetailModule,
        subjectBrowserModule,
        previewMainModule,
        monoDetailModule,
        monoBrowserModule,
        webModule,
        calendarModule,
        communityModule,
    )
}

@OptIn(KoinExperimentalAPI::class)
@Composable
fun BgmScreenNavGraph(navigator: Navigator) {
    ScreenNavHost(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        navigator = navigator,
    )
}
