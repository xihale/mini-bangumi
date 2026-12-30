package top.xihale.bangumi.mini.shared.ui.component.navigation

import androidx.compose.runtime.Immutable
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.ProfileMenu
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoBrowserBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.koin.core.module.Module
import org.koin.core.scope.Scope

val Scope.navigator get() = get<Navigator>()

inline fun Module.navScope(scopeSet: Module.() -> Unit) {
    scopeSet()
}

/**
 * Creates the required serializing configuration for open polymorphism
 */
val stateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Screen.Empty::class, Screen.Empty.serializer())
            subclass(Screen.Main::class, Screen.Main.serializer())
            subclass(Screen.SignIn::class, Screen.SignIn.serializer())
            subclass(Screen.Timeline::class, Screen.Timeline.serializer())
            subclass(Screen.PublishMain::class, Screen.PublishMain.serializer())
            subclass(Screen.TimelineDetail::class, Screen.TimelineDetail.serializer())
            subclass(Screen.Tracking::class, Screen.Tracking.serializer())
            subclass(Screen.Profile::class, Screen.Profile.serializer())
            subclass(Screen.Home::class, Screen.Home.serializer())
            subclass(Screen.SettingsMain::class, Screen.SettingsMain.serializer())
            subclass(Screen.SettingsAccount::class, Screen.SettingsAccount.serializer())
            subclass(Screen.SettingsBar::class, Screen.SettingsBar.serializer())
            subclass(Screen.SettingsBlock::class, Screen.SettingsBlock.serializer())
            subclass(Screen.SettingsNetwork::class, Screen.SettingsNetwork.serializer())
            subclass(Screen.SettingsPrivacy::class, Screen.SettingsPrivacy.serializer())
            subclass(Screen.SettingsUi::class, Screen.SettingsUi.serializer())
            subclass(Screen.Notification::class, Screen.Notification.serializer())
            subclass(Screen.MessageMain::class, Screen.MessageMain.serializer())
            subclass(Screen.MessageChat::class, Screen.MessageChat.serializer())
            subclass(Screen.UserDetail::class, Screen.UserDetail.serializer())
            subclass(Screen.IndexDetail::class, Screen.IndexDetail.serializer())
            subclass(Screen.TagDetail::class, Screen.TagDetail.serializer())
            subclass(Screen.SearchInput::class, Screen.SearchInput.serializer())
            subclass(Screen.SearchResult::class, Screen.SearchResult.serializer())
            subclass(Screen.Gallery::class, Screen.Gallery.serializer())
            subclass(Screen.PreviewText::class, Screen.PreviewText.serializer())
            subclass(Screen.SubjectDetail::class, Screen.SubjectDetail.serializer())
            subclass(Screen.SubjectBrowser::class, Screen.SubjectBrowser.serializer())
            subclass(Screen.PreviewMain::class, Screen.PreviewMain.serializer())
            subclass(Screen.MonoDetail::class, Screen.MonoDetail.serializer())
            subclass(Screen.MonoBrowser::class, Screen.MonoBrowser.serializer())
            subclass(Screen.Web::class, Screen.Web.serializer())
            subclass(Screen.Calendar::class, Screen.Calendar.serializer())
            subclass(Screen.DnsResolver::class, Screen.DnsResolver.serializer())
            subclass(Screen.TopicDetail::class, Screen.TopicDetail.serializer())
            subclass(Screen.EpisodeDetail::class, Screen.EpisodeDetail.serializer())
            subclass(Screen.BlogDetail::class, Screen.BlogDetail.serializer())
            subclass(Screen.GroupDetail::class, Screen.GroupDetail.serializer())
            subclass(Screen.Rakuen::class, Screen.Rakuen.serializer())
            subclass(Screen.GroupBrowser::class, Screen.GroupBrowser.serializer())
        }
    }
}


@Immutable
@Serializable
sealed class Screen(
    val route: String,
    val mode: LaunchMode = LaunchMode.DEFAULT,
    val stackAction: StackAction = StackAction.None
) : NavKey {
    @Serializable
    data object Empty : Screen("")

    /**
     * 域名解析设置页路由键。
     */
    @Serializable
    data object DnsResolver : Screen(SCREEN_ROUTE_DNS)

    @Serializable
    data object Main : Screen(SCREEN_ROUTE_MAIN, LaunchMode.SINGLE_TASK, StackAction.ClearAll)

    @Serializable
    data object SignIn : Screen(SCREEN_ROUTE_SIGN_IN, LaunchMode.SINGLE_TOP)

    @Serializable
    data object Timeline : Screen(SCREEN_ROUTE_TIMELINE)

    @Serializable
    data class PublishMain(
        @PublishPostType val type: Int,
        val publishAttachId: String = "",
        val publishAttachTitle: String = "",
        val attachSubjects: List<ComposeSubject> = emptyList(),
    ) : Screen(SCREEN_ROUTE_PUBLISH_MAIN)

    @Serializable
    data class TimelineDetail(val timeline: ComposeTimeline) : Screen(SCREEN_ROUTE_TIMELINE_DETAIL)

    @Serializable
    data object Tracking : Screen(SCREEN_ROUTE_TRACKING)

    @Serializable
    data object Profile : Screen(SCREEN_ROUTE_PROFILE)

    @Serializable
    data object Home : Screen(SCREEN_ROUTE_HOME)

    @Serializable
    data object SettingsMain : Screen(SCREEN_ROUTE_SETTINGS_MAIN)

    @Serializable
    data object SettingsAccount : Screen(SCREEN_ROUTE_SETTINGS_ACCOUNT)

    @Serializable
    data object SettingsBar : Screen(SCREEN_ROUTE_SETTINGS_BAR)

    @Serializable
    data object SettingsBlock : Screen(SCREEN_ROUTE_SETTINGS_BLOCK)

    @Serializable
    data object SettingsNetwork : Screen(SCREEN_ROUTE_SETTINGS_NETWORK)

    @Serializable
    data object SettingsPrivacy : Screen(SCREEN_ROUTE_SETTINGS_PRIVACY)

    @Serializable
    data object SettingsUi : Screen(SCREEN_ROUTE_SETTINGS_UI)

    @Serializable
    data object Notification : Screen(SCREEN_ROUTE_NOTIFICATION)

    @Serializable
    data object MessageMain : Screen(SCREEN_ROUTE_MESSAGE_MAIN)

    @Serializable
    data class MessageChat(val conversationId: Long, val nickname: String) : Screen(SCREEN_ROUTE_MESSAGE_CHAT)

    @Serializable
    data class UserDetail(
        val username: String,
        @field:ProfileMenu val tab: Int = ProfileMenu.TIME_MACHINE,
    ) : Screen(SCREEN_ROUTE_USER_DETAIL)

    @Serializable
    data class IndexDetail(val id: Long) : Screen(SCREEN_ROUTE_INDEX_DETAIL)

    @Serializable
    data class TagDetail(val type: Int = SubjectType.ANIME) : Screen(SCREEN_ROUTE_TAG_DETAIL)

    @Serializable
    data class SearchInput(val query: String = "") : Screen(SCREEN_ROUTE_SEARCH_INPUT)

    @Serializable
    data class SearchResult(val query: String) : Screen(SCREEN_ROUTE_SEARCH_RESULT, LaunchMode.SINGLE_TOP)

    @Serializable
    data class Gallery(val id: String, val type: Int) : Screen(SCREEN_ROUTE_GALLERY)

    @Serializable
    data class PreviewText(val text: String) : Screen(SCREEN_ROUTE_PREVIEW_TEXT)

    @Serializable
    data class SubjectDetail(val subjectId: Long, @SubjectDetailTab val selectedTab: Int = SubjectDetailTab.OVERVIEW) : Screen(SCREEN_ROUTE_SUBJECT)

    @Serializable
    data class SubjectBrowser(
        val body: SubjectBrowserBody = SubjectBrowserBody.Empty,
        val title: String = "",
    ) : Screen(SCREEN_ROUTE_SUBJECT_BROWSER)

    @Serializable
    data class PreviewMain(val index: Int, val items: List<String>) : Screen(SCREEN_ROUTE_PREVIEW_MAIN) {
        constructor(url: String) : this(0, listOf(url))
    }

    @Serializable
    data class MonoDetail(val id: Long, @field:MonoType val type: Int) : Screen(SCREEN_ROUTE_MONO)

    @Serializable
    data class MonoBrowser(
        @field:MonoType val type: Int,
        val param: MonoBrowserBody = MonoBrowserBody.Empty
    ) : Screen(SCREEN_ROUTE_MONO_BROWSER)

    @Serializable
    data class Web(val url: String) : Screen(SCREEN_ROUTE_WEB)

    @Serializable
    data class Calendar(val isToday: Boolean) : Screen(SCREEN_ROUTE_CALENDAR)

    /**
     * 小组或条目话题详情页路由键。
     *
     * @param topicId 话题 ID。
     * @param type 话题类型，取值为 [TopicType.TYPE_GROUP] 或 [TopicType.TYPE_SUBJECT]。
     */
    @Serializable
    data class TopicDetail(
        val topicId: Long,
        @field:TopicType val type: String,
    ) : Screen(SCREEN_ROUTE_TOPIC_DETAIL)

    /**
     * 剧集讨论详情页路由键。
     *
     * @param episodeId 剧集 ID。
     */
    @Serializable
    data class EpisodeDetail(
        val episodeId: Long,
    ) : Screen(SCREEN_ROUTE_EPISODE_DETAIL)

    /**
     * 日志详情页路由键。
     *
     * @param blogId 日志 ID。
     */
    @Serializable
    data class BlogDetail(
        val blogId: Long,
    ) : Screen(SCREEN_ROUTE_BLOG_DETAIL)

    /**
     * 小组详情页路由键。
     *
     * @param groupName 小组唯一标识名称。
     */
    @Serializable
    data class GroupDetail(
        val groupName: String,
    ) : Screen(SCREEN_ROUTE_GROUP_DETAIL)

    /**
     * 超展开社区聚合页路由键。
     */
    @Serializable
    data object Rakuen : Screen(SCREEN_ROUTE_RAKUEN)

    /**
     * 小组目录浏览页路由键。
     */
    @Serializable
    data object GroupBrowser : Screen(SCREEN_ROUTE_GROUP_BROWSER)
}
