package top.xihale.bangumi.mini.features.community.rakuen.business

import androidx.annotation.IntDef
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_blog
import top.xihale.bangumi.mini.core_resource.resources.global_group_topic
import top.xihale.bangumi.mini.core_resource.resources.global_subject_topic
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.GroupTopicFilter
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens

/**
 * 超展开子标签页类型定义。
 */
@IntDef(
    RakuenTab.GROUP_TOPICS,
    RakuenTab.SUBJECT_TOPICS,
    RakuenTab.BLOGS,
)
@Retention(AnnotationRetention.SOURCE)
annotation class RakuenTab {
    companion object {
        const val GROUP_TOPICS = 0
        const val SUBJECT_TOPICS = 1
        const val BLOGS = 2
    }
}

/**
 * 判断小组话题筛选模式是否需要登录态。
 *
 * @param filter 小组话题筛选模式，见 [GroupTopicFilter]。
 */
fun isGroupTopicFilterLoginRequired(@GroupTopicFilter filter: String): Boolean {
    return filter != GroupTopicFilter.ALL
}

/**
 * 超展开社区聚合页不可变状态模型。
 *
 * @param tabs 顶部分页标签列表（小组话题、条目话题、日志）。
 * @param groupTopicFilters 小组话题筛选芯片列表。
 * @param selectedGroupTopicFilter 当前选中的小组话题筛选模式，见 [GroupTopicFilter]。
 * @param blogSubjectFilters 日志频道筛选芯片列表。
 * @param selectedBlogSubjectType 当前选中的日志频道类型，见 [SubjectType]。
 */
@Immutable
data class RakuenState(
    val tabs: PersistentList<ComposeTextTab<Int>> = persistentListOf(
        ComposeTextTab(RakuenTab.GROUP_TOPICS, Res.string.global_group_topic),
        ComposeTextTab(RakuenTab.SUBJECT_TOPICS, Res.string.global_subject_topic),
        ComposeTextTab(RakuenTab.BLOGS, Res.string.global_blog),
    ),
    val groupTopicFilters: PersistentList<ComposeTextTab<String>> = TabTokens.rakuenGroupTopicFilters,
    @field:GroupTopicFilter
    val selectedGroupTopicFilter: String = GroupTopicFilter.ALL,
    val blogSubjectFilters: PersistentList<ComposeTextTab<Int>> = TabTokens.subjectTypeTabs,
    @field:SubjectType
    val selectedBlogSubjectType: Int = SubjectType.ANIME,
) {
    /**
     * 当前选中的小组话题筛选模式是否需要登录。
     */
    val isGroupTopicFilterRequiresLogin: Boolean
        get() = isGroupTopicFilterLoginRequired(selectedGroupTopicFilter)
}
