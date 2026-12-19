package top.xihale.bangumi.mini.features.main.tab.profile.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.CollectionWebSortType
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.types.list.ListBlogType
import top.xihale.bangumi.mini.shared.core.types.list.ListGroupType
import top.xihale.bangumi.mini.shared.core.types.list.ListIndexType
import top.xihale.bangumi.mini.shared.core.types.list.ListMonoType
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.blog.ListBlogParam
import top.xihale.bangumi.mini.shared.data.model.request.list.group.ListGroupParam
import top.xihale.bangumi.mini.shared.data.model.request.list.index.ListIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.ListMonoParam
import top.xihale.bangumi.mini.shared.data.model.request.list.mono.MonoCollectionBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectCollectionBody
import top.xihale.bangumi.mini.shared.data.model.ui.PageUI
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.persistentListOf

/**
 * [ProfileState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class ProfileState(
    val tabs: SerializeList<ComposeTextTab<String>> = persistentListOf(),

    val topBarMenu: SerializeList<ComposeTextTab<Int>> = persistentListOf(),

    /**
     * 收藏 TAB 过滤项目
     */
    @field:CollectionType
    val selectedCollectType: Int = CollectionType.DONE,
    @field:SubjectType
    val selectedSubjectType: Int = SubjectType.ANIME,
    @field:CollectionWebSortType
    val selectedCollectSort: String = CollectionWebSortType.COLLECT_TIME,

    /**
     * 人物 TAB 过滤项目
     */
    val monoTypeFilters: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
    /**
     * 目录TAB 过滤项目
     */
    val indexFilters: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
) {
    @Composable
    fun rememberListSubjectParam(username: String): ListSubjectParam {
        return remember(selectedCollectType, selectedSubjectType, selectedCollectSort, username) {
            ListSubjectParam(
                type = ListSubjectType.USER_COLLECTION,
                collection = SubjectCollectionBody(
                    username = username,
                    subjectType = selectedSubjectType,
                    collectionType = selectedCollectType,
                    collectionSort = selectedCollectSort
                )
            )
        }
    }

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

    @Composable
    fun rememberListBlogParam(username: String): ListBlogParam {
        return remember(username) {
            ListBlogParam(
                type = ListBlogType.USER_CREATE,
                username = username
            )
        }
    }

    @Composable
    fun rememberListIndexParam(@ListIndexType type: Int, username: String): ListIndexParam {
        return remember(type, username) {
            ListIndexParam(
                type = type,
                username = username
            )
        }
    }

    @Composable
    fun rememberListGroupParam(username: String): ListGroupParam {
        return remember(username) {
            ListGroupParam(
                type = ListGroupType.USER,
                username = username
            )
        }
    }
}
