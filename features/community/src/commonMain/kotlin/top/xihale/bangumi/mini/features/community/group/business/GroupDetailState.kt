package top.xihale.bangumi.mini.features.community.group.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup

/**
 * 小组详情页不可变 UI 状态。
 *
 * @param group 小组基本信息与成员状态。
 * @param descriptionHtml 经 BBCode 转 HTML 后的小组简介文本。
 * @param isMembershipUpdating 是否正在提交加入或退出小组请求。
 */
@Immutable
data class GroupDetailState(
    val group: ComposeGroup = ComposeGroup.Empty,
    val descriptionHtml: String = "",
    val isMembershipUpdating: Boolean = false,
)
