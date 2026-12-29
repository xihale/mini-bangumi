package top.xihale.bangumi.mini.features.main.tab.home.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeHomepageCard
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * [HomeState]
 *
 * @author why
 * @since 2025/1/12
 */
@Serializable
@Immutable
data class HomeState(
    /**
     * 首页
     */
    @SerialName("hotSubjects") val hotSubjects: SerializeList<ComposeSubjectRelation> = persistentListOf(),

    /**
     * 下发横向条目数据
     */
    @SerialName("sections") val sections: SerializeList<ComposeHomepageCard> = persistentListOf(),

    /**
     * 追番日程
     */
    @SerialName("todayTotal") val todayTotal: Int = 0,
    @SerialName("todayCalendar") val todayCalendar: SerializeList<ComposeHomeSection> = persistentListOf(),
    @SerialName("tomorrow") val tomorrow: Int = 0,
    @SerialName("tomorrowCalendar") val tomorrowCalendar: SerializeList<ComposeHomeSection> = persistentListOf(),
) {

    /**
     * 当前首页是否已持有可用于展示的本地或已加载内容。
     */
    val hasLocalContent: Boolean
        get() = hotSubjects.isNotEmpty() ||
            todayCalendar.isNotEmpty() ||
            tomorrowCalendar.isNotEmpty() ||
            sections.isNotEmpty()

    @Composable
    fun rememberListIndexParam(order: String): ListIndexParam {
        return remember(order) {
            ListIndexParam(
                type = ListIndexType.BROWSER,
                browserOrder = order
            )
        }
    }
}
