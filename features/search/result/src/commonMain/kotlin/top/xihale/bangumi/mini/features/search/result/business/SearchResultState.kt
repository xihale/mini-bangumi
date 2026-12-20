package top.xihale.bangumi.mini.features.search.result.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.tag.ListTagParam
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab

/**
 * 搜索结果页状态模型。
 *
 * @param query 搜索关键词
 * @param tabs 结果分类 Tab 列表
 * @param filterSubjectSort 条目排序选项列表
 * @param subjectParam 条目搜索分页参数
 * @param subjectViewMode 条目搜索结果视图模式，取值见 [CollectionViewMode]
 * @param showSubjectRank 是否显示条目排名
 * @param showSubjectScore 是否显示条目评分
 * @param showSubjectDate 是否显示条目日期
 * @param showSubjectComment 是否显示条目吐槽/简介预览
 * @param showSubjectTags 是否显示条目标签
 * @param characterParam 角色搜索参数
 * @param personParam 人物搜索参数
 * @param topicParam 话题搜索参数
 * @param indexParam 目录搜索参数
 * @param tagParam 标签搜索参数
 */
@Immutable
data class SearchResultState(
    val query: String = "",
    val tabs: SerializeList<ComposeTextTab<String>> = persistentListOf(),
    val filterSubjectSort: SerializeList<ComposeTextTab<String>> = persistentListOf(),

    val subjectParam: ListSubjectParam = ListSubjectParam.Empty,
    @field:CollectionViewMode val subjectViewMode: Int = CollectionViewMode.MINIMAL,
    val showSubjectRank: Boolean = true,
    val showSubjectScore: Boolean = true,
    val showSubjectDate: Boolean = true,
    val showSubjectComment: Boolean = true,
    val showSubjectTags: Boolean = false,
    val characterParam: ListMonoParam = ListMonoParam.Empty,
    val personParam: ListMonoParam = ListMonoParam.Empty,
    val topicParam: ListTopicParam = ListTopicParam.Empty,
    val indexParam: ListIndexParam = ListIndexParam.Empty,
    val tagParam: ListTagParam = ListTagParam.Empty,
)
