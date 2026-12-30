package top.xihale.bangumi.mini.features.community.group.browser.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.PersistentList
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupFilterMode
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupSortType
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens

/**
 * 判断小组目录筛选模式是否需要登录态。
 *
 * @param mode 小组目录筛选模式。
 */
fun isGroupFilterModeLoginRequired(mode: GroupFilterMode): Boolean {
    return mode != GroupFilterMode.All
}

/**
 * 小组目录浏览页不可变状态模型。
 *
 * @param filterModes 可选小组筛选模式（全部、已加入、我管理的）。
 * @param selectedMode 当前选中的小组筛选模式。
 * @param sortTypes 可选排序方式（仅包含有效的 TOPICS、MEMBERS、CREATED）。
 * @param selectedSort 当前选中的排序方式，见 [GroupSortType]。
 */
@Immutable
data class GroupBrowserState(
    val filterModes: PersistentList<ComposeTextTab<GroupFilterMode>> = TabTokens.groupFilterModes,
    val selectedMode: GroupFilterMode = GroupFilterMode.All,
    val sortTypes: PersistentList<ComposeTextTab<String>> = TabTokens.groupSortTabs,
    @field:GroupSortType
    val selectedSort: String = GroupSortType.TOPICS,
) {
    /**
     * 当前筛选模式是否需要登录。
     */
    val requiresLogin: Boolean
        get() = isGroupFilterModeLoginRequired(selectedMode)
}
