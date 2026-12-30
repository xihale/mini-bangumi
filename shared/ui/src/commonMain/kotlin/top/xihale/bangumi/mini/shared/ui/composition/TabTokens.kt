@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.ui.composition

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_ad
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_argument
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_attack
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_illegal
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_irrelevant
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_other
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_political
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_privacy
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_score
import top.xihale.bangumi.mini.core_resource.resources.action_report_menu_spoiler
import top.xihale.bangumi.mini.core_resource.resources.calendar_friday
import top.xihale.bangumi.mini.core_resource.resources.calendar_monday
import top.xihale.bangumi.mini.core_resource.resources.calendar_saturday
import top.xihale.bangumi.mini.core_resource.resources.calendar_sunday
import top.xihale.bangumi.mini.core_resource.resources.calendar_thursday
import top.xihale.bangumi.mini.core_resource.resources.calendar_tuesday
import top.xihale.bangumi.mini.core_resource.resources.calendar_wednesday
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_anime
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_book
import top.xihale.bangumi.mini.core_resource.resources.global_game
import top.xihale.bangumi.mini.core_resource.resources.global_grid
import top.xihale.bangumi.mini.core_resource.resources.global_group_topic
import top.xihale.bangumi.mini.core_resource.resources.global_hide
import top.xihale.bangumi.mini.core_resource.resources.global_home
import top.xihale.bangumi.mini.core_resource.resources.global_hot
import top.xihale.bangumi.mini.core_resource.resources.global_index
import top.xihale.bangumi.mini.core_resource.resources.global_list
import top.xihale.bangumi.mini.core_resource.resources.global_music
import top.xihale.bangumi.mini.core_resource.resources.global_newest
import top.xihale.bangumi.mini.core_resource.resources.global_off
import top.xihale.bangumi.mini.core_resource.resources.global_on
import top.xihale.bangumi.mini.core_resource.resources.global_person
import top.xihale.bangumi.mini.core_resource.resources.global_real
import top.xihale.bangumi.mini.core_resource.resources.global_show
import top.xihale.bangumi.mini.core_resource.resources.global_sort_bookmark
import top.xihale.bangumi.mini.core_resource.resources.global_sort_date
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rank
import top.xihale.bangumi.mini.core_resource.resources.global_sort_rating
import top.xihale.bangumi.mini.core_resource.resources.global_sort_title
import top.xihale.bangumi.mini.core_resource.resources.global_sort_trends
import top.xihale.bangumi.mini.core_resource.resources.global_sort_update
import top.xihale.bangumi.mini.core_resource.resources.global_subject_topic
import top.xihale.bangumi.mini.core_resource.resources.group_filter_all
import top.xihale.bangumi.mini.core_resource.resources.group_filter_joined
import top.xihale.bangumi.mini.core_resource.resources.group_filter_managed
import top.xihale.bangumi.mini.core_resource.resources.group_member_role_blocked
import top.xihale.bangumi.mini.core_resource.resources.group_member_role_creator
import top.xihale.bangumi.mini.core_resource.resources.group_member_role_member
import top.xihale.bangumi.mini.core_resource.resources.group_member_role_moderator
import top.xihale.bangumi.mini.core_resource.resources.group_sort_created
import top.xihale.bangumi.mini.core_resource.resources.group_sort_members
import top.xihale.bangumi.mini.core_resource.resources.group_sort_topics
import top.xihale.bangumi.mini.core_resource.resources.group_tab_intro
import top.xihale.bangumi.mini.core_resource.resources.group_tab_members
import top.xihale.bangumi.mini.core_resource.resources.group_tab_recent_topics
import top.xihale.bangumi.mini.core_resource.resources.ic_bottom_rank
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_browse
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_hidden
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_home
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_message
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_profile
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_rakuen
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_rank
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_schedule
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_tag
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_timeline
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_tracking
import top.xihale.bangumi.mini.core_resource.resources.ic_process
import top.xihale.bangumi.mini.core_resource.resources.ic_show
import top.xihale.bangumi.mini.core_resource.resources.ic_tag
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_co_star
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_guest
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_main
import top.xihale.bangumi.mini.core_resource.resources.mono_cast_other
import top.xihale.bangumi.mini.core_resource.resources.rakuen_filter_joined_short
import top.xihale.bangumi.mini.core_resource.resources.search_match_e
import top.xihale.bangumi.mini.core_resource.resources.search_match_m
import top.xihale.bangumi.mini.core_resource.resources.search_sort_date
import top.xihale.bangumi.mini.core_resource.resources.search_sort_date_create
import top.xihale.bangumi.mini.core_resource.resources.search_sort_date_update
import top.xihale.bangumi.mini.core_resource.resources.search_sort_relation
import top.xihale.bangumi.mini.core_resource.resources.settings_indication_fade
import top.xihale.bangumi.mini.core_resource.resources.settings_indication_none
import top.xihale.bangumi.mini.core_resource.resources.settings_indication_ripped
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_expand
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_fade
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_none
import top.xihale.bangumi.mini.core_resource.resources.settings_navigation_animation_slide
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_scope_all
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_scope_friends
import top.xihale.bangumi.mini.core_resource.resources.settings_privacy_scope_none
import top.xihale.bangumi.mini.core_resource.resources.settings_theme_dark
import top.xihale.bangumi.mini.core_resource.resources.settings_theme_light
import top.xihale.bangumi.mini.core_resource.resources.settings_theme_system
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_on_air
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_progress
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_rating
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_recently_updated
import top.xihale.bangumi.mini.core_resource.resources.settings_tracking_sort_title
import top.xihale.bangumi.mini.core_resource.resources.timeline_friend_title
import top.xihale.bangumi.mini.core_resource.resources.timeline_status
import top.xihale.bangumi.mini.core_resource.resources.timeline_timeline
import top.xihale.bangumi.mini.core_resource.resources.topic_list_all
import top.xihale.bangumi.mini.core_resource.resources.topic_list_created
import top.xihale.bangumi.mini.core_resource.resources.topic_list_replied
import top.xihale.bangumi.mini.core_resource.resources.type_feature_discover
import top.xihale.bangumi.mini.core_resource.resources.type_feature_hidden
import top.xihale.bangumi.mini.core_resource.resources.type_feature_rakuen
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupFilterMode
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupSortType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.GroupTopicFilter
import top.xihale.bangumi.mini.core_resource.resources.type_feature_pm
import top.xihale.bangumi.mini.core_resource.resources.type_feature_process
import top.xihale.bangumi.mini.core_resource.resources.type_feature_profile
import top.xihale.bangumi.mini.core_resource.resources.type_feature_rank
import top.xihale.bangumi.mini.core_resource.resources.type_feature_schedule
import top.xihale.bangumi.mini.core_resource.resources.type_feature_subject_browser
import top.xihale.bangumi.mini.core_resource.resources.type_feature_tag
import top.xihale.bangumi.mini.core_resource.resources.type_feature_timeline
import top.xihale.bangumi.mini.core_resource.resources.type_interest_doing
import top.xihale.bangumi.mini.core_resource.resources.type_interest_done
import top.xihale.bangumi.mini.core_resource.resources.type_interest_drop
import top.xihale.bangumi.mini.core_resource.resources.type_interest_hold
import top.xihale.bangumi.mini.core_resource.resources.type_interest_wish
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.FeatureType
import top.xihale.bangumi.mini.shared.core.types.HomeTab
import top.xihale.bangumi.mini.shared.core.types.IndexOrderType
import top.xihale.bangumi.mini.shared.core.types.LayoutType
import top.xihale.bangumi.mini.shared.core.types.MagnetGardenSort
import top.xihale.bangumi.mini.shared.core.types.MagnetGardenTeam
import top.xihale.bangumi.mini.shared.core.types.MagnetGardenType
import top.xihale.bangumi.mini.shared.core.types.MonoCastType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.TimelineCat
import top.xihale.bangumi.mini.shared.core.types.TimelineTab
import top.xihale.bangumi.mini.shared.core.types.settings.SettingIndication
import top.xihale.bangumi.mini.shared.core.types.settings.SettingNavigationAnimation
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTheme
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.core.types.settings.SettingUpdateChannel
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupMemberRole
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeDrawableTab
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeNavigationTab
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.DrawableResource

object TabTokens {
    val ScreenBrowser = Screen.SubjectBrowser(
        body = SubjectBrowserBody(
            subjectType = SubjectType.ANIME,
            sort = SubjectSortBrowserType.TRENDS,
        )
    )

    val ScreenRank = Screen.SubjectBrowser(
        body = SubjectBrowserBody(
            subjectType = SubjectType.ANIME,
            sort = SubjectSortBrowserType.RANK,
            hideSortFilter = true
        )
    )

    val filterNsfw = persistentListOf(
        ComposeTextTab(true, Res.string.global_on),
        ComposeTextTab(false, Res.string.global_off),
    )

    val searchTopicSort = persistentListOf(
        ComposeTextTab("", Res.string.search_sort_relation),
        ComposeTextTab("time_date", Res.string.search_sort_date),
    )

    val searchIndexSort = persistentListOf(
        ComposeTextTab("", Res.string.search_sort_relation),
        ComposeTextTab("updated_at", Res.string.search_sort_date_update),
        ComposeTextTab("created_at", Res.string.search_sort_date_create),
    )

    val searchSummaryTabs = persistentListOf(
        ComposeTextTab(true, Res.string.global_show),
        ComposeTextTab(false, Res.string.global_hide),
    )

    val searchMatchTabs = persistentListOf(
        ComposeTextTab(false, Res.string.search_match_m),
        ComposeTextTab(true, Res.string.search_match_e),
    )

    val groupTabs = persistentListOf(
        ComposeTextTab(0, label = Res.string.group_tab_intro),
        ComposeTextTab(1, label = Res.string.group_tab_recent_topics),
        ComposeTextTab(2, label = Res.string.group_tab_members),
    )

    val groupMemberFilters = persistentListOf(
        ComposeTextTab(GroupMemberRole.Member, label = Res.string.group_member_role_member),
        ComposeTextTab(GroupMemberRole.Creator, label = Res.string.group_member_role_creator),
        ComposeTextTab(GroupMemberRole.Moderator, label = Res.string.group_member_role_moderator),
        ComposeTextTab(GroupMemberRole.Blocked, label = Res.string.group_member_role_blocked),
    )

    val layoutTabs = persistentListOf(
        ComposeTextTab(LayoutType.LIST, Res.string.global_list),
        ComposeTextTab(LayoutType.GRID, Res.string.global_grid),
    )

    val subjectTypeAllTabs = persistentListOf(
        ComposeTextTab(SubjectType.UNKNOWN, Res.string.global_all),
        ComposeTextTab(SubjectType.ANIME, Res.string.global_anime),
        ComposeTextTab(SubjectType.BOOK, Res.string.global_book),
        ComposeTextTab(SubjectType.MUSIC, Res.string.global_music),
        ComposeTextTab(SubjectType.GAME, Res.string.global_game),
        ComposeTextTab(SubjectType.REAL, Res.string.global_real),
    )

    val subjectTypeTabs = persistentListOf(
        ComposeTextTab(SubjectType.ANIME, Res.string.global_anime),
        ComposeTextTab(SubjectType.BOOK, Res.string.global_book),
        ComposeTextTab(SubjectType.MUSIC, Res.string.global_music),
        ComposeTextTab(SubjectType.GAME, Res.string.global_game),
        ComposeTextTab(SubjectType.REAL, Res.string.global_real),
    )

    val subjectBrowserSortTabs = persistentListOf(
        ComposeTextTab(SubjectSortBrowserType.TITLE, Res.string.global_sort_title),
        ComposeTextTab(SubjectSortBrowserType.RANK, Res.string.global_sort_rank),
        ComposeTextTab(SubjectSortBrowserType.COLLECTS, Res.string.global_sort_bookmark),
        ComposeTextTab(SubjectSortBrowserType.TRENDS, Res.string.global_sort_trends),
        ComposeTextTab(SubjectSortBrowserType.DATE, Res.string.global_sort_date),
    )

    val mainTabIndex = persistentListOf(
        ComposeTextTab(0, labelText = "Tab-1"),
        ComposeTextTab(1, labelText = "Tab-2"),
        ComposeTextTab(2, labelText = "Tab-3"),
        ComposeTextTab(3, labelText = "Tab-4"),
        ComposeTextTab(4, labelText = "Tab-5"),
    )


    val mainTabFeatureItems = persistentMapOf(
        Screen.Empty to ComposeNavigationTab(
            type = FeatureType.TYPE_UNSET,
            label = Res.string.type_feature_hidden,
            icon = Res.drawable.ic_nav_hidden
        ),
        Screen.Home to ComposeNavigationTab(
            type = FeatureType.TYPE_HOME,
            label = Res.string.type_feature_discover,
            icon = Res.drawable.ic_nav_home
        ),
        Screen.Timeline to ComposeNavigationTab(
            type = FeatureType.TYPE_TIMELINE,
            label = Res.string.type_feature_timeline,
            icon = Res.drawable.ic_nav_timeline
        ),
        Screen.Tracking to ComposeNavigationTab(
            type = FeatureType.TYPE_TRACKING,
            label = Res.string.type_feature_process,
            icon = Res.drawable.ic_nav_tracking
        ),
        Screen.TagDetail() to ComposeNavigationTab(
            type = FeatureType.TYPE_TAG,
            label = Res.string.type_feature_tag,
            icon = Res.drawable.ic_nav_tag
        ),
        ScreenRank to ComposeNavigationTab(
            type = FeatureType.TYPE_RANK,
            label = Res.string.type_feature_rank,
            icon = Res.drawable.ic_nav_rank
        ),
        ScreenBrowser to ComposeNavigationTab(
            type = FeatureType.TYPE_SUBJECT_BROWSER,
            label = Res.string.type_feature_subject_browser,
            icon = Res.drawable.ic_nav_browse
        ),
        Screen.Profile to ComposeNavigationTab(
            type = FeatureType.TYPE_PROFILE,
            label = Res.string.type_feature_profile,
            icon = Res.drawable.ic_nav_profile
        ),
        Screen.Calendar(true) to ComposeNavigationTab(
            type = FeatureType.TYPE_SCHEDULE,
            label = Res.string.type_feature_schedule,
            icon = Res.drawable.ic_nav_schedule
        ),
        Screen.MessageMain to ComposeNavigationTab(
            type = FeatureType.TYPE_SMS,
            label = Res.string.type_feature_pm,
            icon = Res.drawable.ic_nav_message
        ),
        Screen.Rakuen to ComposeNavigationTab(
            type = FeatureType.TYPE_RAKUEN,
            label = Res.string.type_feature_rakuen,
            icon = Res.drawable.ic_nav_rakuen
        ),
    )

    val mainTabFeatures: PersistentList<ComposeTextTab<String>> = mainTabFeatureItems
        .map { ComposeTextTab(it.value.type, it.value.label) }
        .toPersistentList()

    val mainHomeTabs = persistentListOf(
        ComposeTextTab(HomeTab.HOME, Res.string.global_home),
        ComposeTextTab(HomeTab.MONO, Res.string.global_person),
        ComposeTextTab(HomeTab.INDEX, Res.string.global_index),
    )

    val mainHomeActions = persistentListOf(
        createFeature(FeatureType.TYPE_RANK, Res.drawable.ic_bottom_rank),
        createFeature(FeatureType.TYPE_TRACKING, Res.drawable.ic_nav_tracking),
        createFeature(FeatureType.TYPE_SCHEDULE, Res.drawable.ic_show),
        createFeature(FeatureType.TYPE_TAG, Res.drawable.ic_tag),
        createFeature(FeatureType.TYPE_RAKUEN, Res.drawable.ic_nav_rakuen),
        createFeature(FeatureType.TYPE_SUBJECT_BROWSER, Res.drawable.ic_nav_browse),
        createFeature(FeatureType.TYPE_TIMELINE, Res.drawable.ic_nav_timeline),
        createFeature(FeatureType.TYPE_SMS, Res.drawable.ic_nav_message),
    )

    /**
     * 超展开小组话题筛选芯片列表。
     */
    val rakuenGroupTopicFilters = persistentListOf(
        ComposeTextTab(GroupTopicFilter.ALL, Res.string.topic_list_all),
        ComposeTextTab(GroupTopicFilter.JOINED, Res.string.rakuen_filter_joined_short),
        ComposeTextTab(GroupTopicFilter.CREATED, Res.string.topic_list_created),
        ComposeTextTab(GroupTopicFilter.REPLIED, Res.string.topic_list_replied),
    )

    /**
     * 小组目录筛选模式芯片列表。
     */
    val groupFilterModes = persistentListOf(
        ComposeTextTab(GroupFilterMode.All, Res.string.group_filter_all),
        ComposeTextTab(GroupFilterMode.Joined, Res.string.group_filter_joined),
        ComposeTextTab(GroupFilterMode.Managed, Res.string.group_filter_managed),
    )

    /**
     * 小组目录排序芯片列表（排除接口无效果的 POSTS 与 UPDATED）。
     */
    val groupSortTabs = persistentListOf(
        ComposeTextTab(GroupSortType.TOPICS, Res.string.group_sort_topics),
        ComposeTextTab(GroupSortType.MEMBERS, Res.string.group_sort_members),
        ComposeTextTab(GroupSortType.CREATED, Res.string.group_sort_created),
    )

    /**
     * 计算首页快捷入口的自适应列数（范围 3~6，优先整除与大按钮，避免末行孤立项）
     *
     * @param count 快捷入口总数
     */
    fun resolveHomeActionColumns(count: Int): Int {
        if (count <= 3) return 3
        val candidates = 3..6
        candidates.firstOrNull { count % it == 0 }?.let { return it }
        val balanced = candidates.filter { count % it > 1 }.ifEmpty { candidates.toList() }
        return balanced.firstOrNull { (count % it).toFloat() / it >= 0.75f }
            ?: balanced.maxWith(
                compareBy<Int> { (count % it).toFloat() / it }
                    .thenBy { -it }
            )
    }

    val mainHomeIndexFilters = persistentListOf(
        ComposeTextTab(IndexOrderType.HOT, Res.string.global_hot),
        ComposeTextTab(IndexOrderType.LATEST, Res.string.global_newest),
    )

    val subjectTypeFilters = persistentListOf(
        ComposeTextTab(SubjectType.ANIME, Res.string.global_anime),
        ComposeTextTab(SubjectType.BOOK, Res.string.global_book),
        ComposeTextTab(SubjectType.MUSIC, Res.string.global_music),
        ComposeTextTab(SubjectType.GAME, Res.string.global_game),
        ComposeTextTab(SubjectType.REAL, Res.string.global_real),
    )

    val collectionTypeFilters = persistentListOf(
        ComposeTextTab(CollectionType.WISH),
        ComposeTextTab(CollectionType.DONE),
        ComposeTextTab(CollectionType.DOING),
        ComposeTextTab(CollectionType.ASIDE),
        ComposeTextTab(CollectionType.DROP),
    )

    val subjectRantFilters = persistentListOf(
        ComposeTextTab(CollectionType.UNKNOWN, Res.string.global_all),
        ComposeTextTab(CollectionType.WISH, Res.string.type_interest_wish),
        ComposeTextTab(CollectionType.DONE, Res.string.type_interest_done),
        ComposeTextTab(CollectionType.DOING, Res.string.type_interest_doing),
        ComposeTextTab(CollectionType.ASIDE, Res.string.type_interest_hold),
        ComposeTextTab(CollectionType.DROP, Res.string.type_interest_drop),
    )

    val collectionSortFilters = persistentListOf(
        ComposeTextTab(CollectionWebSortType.RATE, Res.string.global_sort_rating),
        ComposeTextTab(CollectionWebSortType.COLLECT_TIME, Res.string.global_sort_update),
        ComposeTextTab(CollectionWebSortType.DATE, Res.string.global_sort_date),
        ComposeTextTab(CollectionWebSortType.TITLE, Res.string.global_sort_title),
    )


    val timelineTabs = persistentListOf(
        ComposeTextTab(TimelineCat.UNKNOWN, Res.string.timeline_timeline),
        ComposeTextTab(TimelineCat.STATUS, Res.string.timeline_status),
    )

    val timelineChipTabs = persistentListOf(
        ComposeTextTab(TimelineTab.TIMELINE_ANYONE, Res.string.global_all),
        ComposeTextTab(TimelineTab.TIMELINE_FRIEND, Res.string.timeline_friend_title),
//        ComposeTextTab(TimelineTab.TIMELINE_SELF, Res.string.timeline_mine_title)
    )

    val timelineCatTabs = persistentListOf(
        ComposeTextTab(TimelineCat.UNKNOWN, Res.string.global_all),
//        ComposeTextTab(TimelineCat.STATUS, Res.string.timeline_status),
//        ComposeTextTab(TimelineCat.SUBJECT, Res.string.timeline_subject),
//        ComposeTextTab(TimelineCat.PROGRESS, Res.string.timeline_progress),
//        ComposeTextTab(TimelineCat.BLOG, Res.string.timeline_blog),
//        ComposeTextTab(TimelineCat.DAILY, Res.string.timeline_daily),
//        ComposeTextTab(TimelineCat.MONO, Res.string.timeline_mono),
//        ComposeTextTab(TimelineCat.INDEX, Res.string.timeline_index),
//        ComposeTextTab(TimelineCat.WIKI, Res.string.timeline_wiki),
//        ComposeTextTab(TimelineCat.WINDOW, Res.string.timeline_window),
    )

    val calendarWeekDays = persistentListOf(
        ComposeTextTab(1, Res.string.calendar_monday),
        ComposeTextTab(2, Res.string.calendar_tuesday),
        ComposeTextTab(3, Res.string.calendar_wednesday),
        ComposeTextTab(4, Res.string.calendar_thursday),
        ComposeTextTab(5, Res.string.calendar_friday),
        ComposeTextTab(6, Res.string.calendar_saturday),
        ComposeTextTab(7, Res.string.calendar_sunday),
    )

    val reportReasonTabs = persistentListOf(
        ComposeTextTab(ReportReason.ABUSE, Res.string.action_report_menu_attack),
        ComposeTextTab(ReportReason.SPAM, Res.string.action_report_menu_irrelevant),
        ComposeTextTab(ReportReason.POLITICAL, Res.string.action_report_menu_political),
        ComposeTextTab(ReportReason.ILLEGAL, Res.string.action_report_menu_illegal),
        ComposeTextTab(ReportReason.PRIVACY, Res.string.action_report_menu_privacy),
        ComposeTextTab(ReportReason.CHEAT_SCORE, Res.string.action_report_menu_score),
        ComposeTextTab(ReportReason.FLAME, Res.string.action_report_menu_argument),
        ComposeTextTab(ReportReason.ADVERTISEMENT, Res.string.action_report_menu_ad),
        ComposeTextTab(ReportReason.SPOILER, Res.string.action_report_menu_spoiler),
        ComposeTextTab(ReportReason.OTHER, Res.string.action_report_menu_other),
    )

    val privacyScope3Tabs = persistentListOf(
        ComposeTextTab("all", Res.string.settings_privacy_scope_all),
        ComposeTextTab("friends", Res.string.settings_privacy_scope_friends),
        ComposeTextTab("none", Res.string.settings_privacy_scope_none),
    )

    val privacyScope2Tabs = persistentListOf(
        ComposeTextTab("all", Res.string.settings_privacy_scope_all),
        ComposeTextTab("none", Res.string.settings_privacy_scope_none),
    )

    val subjectCharacterRoleFilters = persistentListOf(
        ComposeTextTab(MonoCastType.UNKNOWN, Res.string.global_all),
        ComposeTextTab(MonoCastType.MAIN, Res.string.mono_cast_main),
        ComposeTextTab(MonoCastType.CO_STAR, Res.string.mono_cast_co_star),
        ComposeTextTab(MonoCastType.GUEST, Res.string.mono_cast_guest),
        ComposeTextTab(MonoCastType.OTHER, Res.string.mono_cast_other),
    )


    val settingBangumiHosts = persistentListOf(
        ComposeTextTab("https://bgm.tv/", labelText = "bgm.tv"),
        ComposeTextTab("https://bangumi.tv/", labelText = "bangumi.tv"),
    )

    val settingUpdateChannels = persistentListOf(
        ComposeTextTab(SettingUpdateChannel.RELEASE, labelText = "Release"),
        ComposeTextTab(SettingUpdateChannel.PREVIEW, labelText = "Preview"),
    )

    val settingThemeItems = persistentListOf(
        ComposeTextTab(SettingTheme.SYSTEM, Res.string.settings_theme_system),
        ComposeTextTab(SettingTheme.LIGHT, Res.string.settings_theme_light),
        ComposeTextTab(SettingTheme.DARK, Res.string.settings_theme_dark),
    )

    val settingTrackingSortModeItems = persistentListOf(
        ComposeTextTab(SettingTrackingSortMode.ON_AIR, Res.string.settings_tracking_sort_on_air),
        ComposeTextTab(SettingTrackingSortMode.RECENTLY_UPDATED, Res.string.settings_tracking_sort_recently_updated),
        ComposeTextTab(SettingTrackingSortMode.PROGRESS, Res.string.settings_tracking_sort_progress),
        ComposeTextTab(SettingTrackingSortMode.RATING, Res.string.settings_tracking_sort_rating),
        ComposeTextTab(SettingTrackingSortMode.TITLE, Res.string.settings_tracking_sort_title),
    )

    val settingTimeoutItems = persistentListOf(
        ComposeTextTab(10_000L, labelText = "10s"),
        ComposeTextTab(15_000L, labelText = "15s"),
        ComposeTextTab(20_000L, labelText = "20s"),
        ComposeTextTab(25_000L, labelText = "25s"),
        ComposeTextTab(30_000L, labelText = "30s"),
    )

    val settingTimeMachineGridLimitItems = persistentListOf(
        ComposeTextTab(5, labelText = "5"),
        ComposeTextTab(10, labelText = "10"),
        ComposeTextTab(15, labelText = "15"),
        ComposeTextTab(20, labelText = "20"),
        ComposeTextTab(25, labelText = "25"),
        ComposeTextTab(30, labelText = "30"),
        ComposeTextTab(35, labelText = "35"),
        ComposeTextTab(40, labelText = "40"),
    )

    val settingNavigationAnimationItems = persistentListOf(
        ComposeTextTab(SettingNavigationAnimation.CONTAINER_TRANSFORM, Res.string.settings_navigation_animation_expand),
        ComposeTextTab(SettingNavigationAnimation.NONE, Res.string.settings_navigation_animation_none),
        ComposeTextTab(SettingNavigationAnimation.FADE, Res.string.settings_navigation_animation_fade),
        ComposeTextTab(SettingNavigationAnimation.SLIDE, Res.string.settings_navigation_animation_slide),
    )

    val settingIndicationItems = persistentListOf(
        ComposeTextTab(SettingIndication.NONE, Res.string.settings_indication_none),
        ComposeTextTab(SettingIndication.FADE, Res.string.settings_indication_fade),
        ComposeTextTab(SettingIndication.RIPPLE, Res.string.settings_indication_ripped),
    )

    val magnetGardenSorts by lazy {
        listOf(MagnetGardenSort.RELATED, MagnetGardenSort.DATE_ASC, MagnetGardenSort.DATE_DESC)
            .map { ComposeTextTab(it, labelText = MagnetGardenSort.string(it)) }
            .toPersistentList()
    }

    val magnetGardenTypes by lazy {
        listOf(
            MagnetGardenType.TYPE_ALL,
            MagnetGardenType.TYPE_ANIME,
            MagnetGardenType.TYPE_SEASONAL,
            MagnetGardenType.TYPE_COMIC,
            MagnetGardenType.TYPE_HK,
            MagnetGardenType.TYPE_JP,
            MagnetGardenType.TYPE_MUSIC,
            MagnetGardenType.TYPE_MUSIC_ANIMATION,
            MagnetGardenType.TYPE_MUSIC_COMIC,
            MagnetGardenType.TYPE_MUSIC_POP,
            MagnetGardenType.TYPE_DRAMA,
            MagnetGardenType.TYPE_RAW,
            MagnetGardenType.TYPE_GAME,
            MagnetGardenType.TYPE_GAME_PC,
            MagnetGardenType.TYPE_GAME_TV,
            MagnetGardenType.TYPE_GAME_MOBILE,
            MagnetGardenType.TYPE_GAME_NETWORK,
            MagnetGardenType.TYPE_GAME_TOOL,
            MagnetGardenType.TYPE_SPECIAL,
            MagnetGardenType.TYPE_OTHER,
        ).map { ComposeTextTab(it, labelText = MagnetGardenType.string(it)) }
            .toPersistentList()
    }

    val magnetGardenTeams by lazy {
        listOf(
            MagnetGardenTeam.TEAM_ALL,
            MagnetGardenTeam.TEAM_DMM,
            MagnetGardenTeam.TEAM_DORAEMON,
            MagnetGardenTeam.TEAM_NC_RAWS,
            MagnetGardenTeam.TEAM_MANGA_HOUSE,
            MagnetGardenTeam.TEAM_LILITH,
            MagnetGardenTeam.TEAM_MOXING,
            MagnetGardenTeam.TEAM_YINGDU,
            MagnetGardenTeam.TEAM_TMOON,
            MagnetGardenTeam.TEAM_JIYING,
            MagnetGardenTeam.TEAM_LOLIHOUSE,
            MagnetGardenTeam.TEAM_YUHA,
            MagnetGardenTeam.TEAM_HUANYUE,
            MagnetGardenTeam.TEAM_TSDM,
            MagnetGardenTeam.TEAM_DM_GUO,
            MagnetGardenTeam.TEAM_HUANYING,
            MagnetGardenTeam.TEAM_AILIAN,
            MagnetGardenTeam.TEAM_DBD,
            MagnetGardenTeam.TEAM_CC,
            MagnetGardenTeam.TEAM_LOLI,
            MagnetGardenTeam.TEAM_QIAXIA,
            MagnetGardenTeam.TEAM_IET,
            MagnetGardenTeam.TEAM_KAMIGAMI,
            MagnetGardenTeam.TEAM_SHUANGTING,
            MagnetGardenTeam.TEAM_GM,
            MagnetGardenTeam.TEAM_WINDMILL,
            MagnetGardenTeam.TEAM_FLSNOW,
            MagnetGardenTeam.TEAM_MCE,
            MagnetGardenTeam.TEAM_MARUKO,
            MagnetGardenTeam.TEAM_XINGKONG,
            MagnetGardenTeam.TEAM_MENGLAN,
            MagnetGardenTeam.TEAM_LOVEECHO,
            MagnetGardenTeam.TEAM_SWEETSUB,
            MagnetGardenTeam.TEAM_FENGYE,
            MagnetGardenTeam.TEAM_LITTLE_SUBBERS,
            MagnetGardenTeam.TEAM_LIGHTKINGDOM,
            MagnetGardenTeam.TEAM_YUNGUANG,
            MagnetGardenTeam.TEAM_PEA,
            MagnetGardenTeam.TEAM_TRAINER,
            MagnetGardenTeam.TEAM_ZHONGKEN,
            MagnetGardenTeam.TEAM_SW,
            MagnetGardenTeam.TEAM_SILVER_BULLET,
            MagnetGardenTeam.TEAM_WIND_TEMPLE,
            MagnetGardenTeam.TEAM_YWCN,
            MagnetGardenTeam.TEAM_KRL,
            MagnetGardenTeam.TEAM_HUAMENG,
            MagnetGardenTeam.TEAM_BOLO,
            MagnetGardenTeam.TEAM_DONYIN,
            MagnetGardenTeam.TEAM_VCB,
            MagnetGardenTeam.TEAM_DHR,
            MagnetGardenTeam.TEAM_80V08,
            MagnetGardenTeam.TEAM_CAT,
            MagnetGardenTeam.TEAM_LITTLE,
            MagnetGardenTeam.TEAM_AI,
            MagnetGardenTeam.TEAM_LIPU,
            MagnetGardenTeam.TEAM_NIJIGASAKI,
            MagnetGardenTeam.TEAM_ARIA,
            MagnetGardenTeam.TEAM_CONAN,
            MagnetGardenTeam.TEAM_BAIDONG,
            MagnetGardenTeam.TEAM_LENGFAN,
            MagnetGardenTeam.TEAM_AIGU,
            MagnetGardenTeam.TEAM_JICAI,
            MagnetGardenTeam.TEAM_AQUA,
            MagnetGardenTeam.TEAM_WEIYANG,
            MagnetGardenTeam.TEAM_JIELIAN,
            MagnetGardenTeam.TEAM_YEYING,
            MagnetGardenTeam.TEAM_TDRAWS,
            MagnetGardenTeam.TEAM_MENGHUAN,
            MagnetGardenTeam.TEAM_WBX,
            MagnetGardenTeam.TEAM_LIELLA,
            MagnetGardenTeam.TEAM_CIMENG,
            MagnetGardenTeam.TEAM_ACGN,
            MagnetGardenTeam.TEAM_AKINYUNKI,
            MagnetGardenTeam.TEAM_FURRETAR,
            MagnetGardenTeam.TEAM_LINTIANSHI,
            MagnetGardenTeam.TEAM_PREJUDICE,
            MagnetGardenTeam.TEAM_AILIXIYA,
            MagnetGardenTeam.TEAM_HUANCHENG,
            MagnetGardenTeam.TEAM_ATLAS,
            MagnetGardenTeam.TEAM_SAKURA_HANA,
            MagnetGardenTeam.TEAM_XINXING,
            MagnetGardenTeam.TEAM_ZERO,
            MagnetGardenTeam.TEAM_LVCHA,
            MagnetGardenTeam.TEAM_GUANGYU,
            MagnetGardenTeam.TEAM_AMOR,
            MagnetGardenTeam.TEAM_MINGY,
            MagnetGardenTeam.TEAM_XIAOBAI,
            MagnetGardenTeam.TEAM_SAKURA,
            MagnetGardenTeam.TEAM_PMFAN,
            MagnetGardenTeam.TEAM_EME,
            MagnetGardenTeam.TEAM_ALCHEMIST,
            MagnetGardenTeam.TEAM_BLACKROCK,
            MagnetGardenTeam.TEAM_ANI,
            MagnetGardenTeam.TEAM_DBFC,
            MagnetGardenTeam.TEAM_MSB,
        ).map { ComposeTextTab(it, labelText = MagnetGardenTeam.string(it)) }
            .toPersistentList()
    }


    private fun createFeature(@FeatureType type: String, icon: DrawableResource) =
        ComposeDrawableTab(
            type = type,
            label = FeatureType.name(type),
            icon = icon
        )
}
