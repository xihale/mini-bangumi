package top.xihale.bangumi.mini.features.main.tab.profile.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import kotlinx.collections.immutable.persistentListOf
import top.xihale.bangumi.mini.features.user.collection.ComposeZenCollectionState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoCollectionBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab

/**
 * 个人中心 Tab 页不可变状态模型。
 *
 * @param tabs 主标签页列表。
 * @param topBarMenu 顶部菜单项列表。
 * @param collection 个人收藏 Zen 视图状态。
 * @param monoTypeFilters 人物 Tab 筛选选项。
 * @param indexFilters 目录 Tab 筛选选项。
 */
@Immutable
data class ProfileState(
    val tabs: SerializeList<ComposeTextTab<String>> = persistentListOf(),
    val topBarMenu: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
    val collection: ComposeZenCollectionState = ComposeZenCollectionState(),
    val monoTypeFilters: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
    val indexFilters: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
) {
    /**
     * 构造人物收藏列表参数。
     *
     * @param type 人物类型，取值见 [MonoType]。
     * @param username 当前登录用户名。
     */
    @Composable
    fun rememberListMonoParam(@MonoType type: Int, username: String): ListMonoParam {
        return remember(type, username) {
            ListMonoParam(
                type = ListMonoType.USER_COLLECTION,
                ui = PageUI(gridLayout = true),
                collection = MonoCollectionBody(
                    username = username,
                    monoType = type,
                )
            )
        }
    }

    /**
     * 构造目录列表参数。
     *
     * @param type 目录列表类型，取值见 [ListIndexType]。
     * @param username 当前登录用户名。
     */
    @Composable
    fun rememberListIndexParam(@ListIndexType type: Int, username: String): ListIndexParam {
        return remember(type, username) {
            ListIndexParam(
                type = type,
                username = username
            )
        }
    }
}
