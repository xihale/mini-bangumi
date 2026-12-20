package top.xihale.bangumi.mini.features.subject.browser.business

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam

/**
 * 条目浏览页持久化状态。
 *
 * @param title 页面标题覆盖值
 * @param param 条目列表分页与筛选参数
 * @param viewMode 当前列表视图模式，取值见 [CollectionViewMode]，默认极简视图
 * @param showRank 是否显示排名
 * @param showScore 是否显示评分
 * @param showDate 是否显示日期
 * @param showComment 是否显示吐槽/简介预览
 * @param showTags 是否显示标签
 */
@Immutable
@Serializable
data class SubjectBrowserState(
    @SerialName("title") val title: String = "",
    @SerialName("param") val param: ListSubjectParam = ListSubjectParam.Empty,
    @SerialName("viewMode") @field:CollectionViewMode val viewMode: Int = CollectionViewMode.MINIMAL,
    @SerialName("showRank") val showRank: Boolean = true,
    @SerialName("showScore") val showScore: Boolean = true,
    @SerialName("showDate") val showDate: Boolean = true,
    @SerialName("showComment") val showComment: Boolean = true,
    @SerialName("showTags") val showTags: Boolean = false,
)
