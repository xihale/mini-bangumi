package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.type_interest_doing
import top.xihale.bangumi.mini.core_resource.resources.type_interest_done
import top.xihale.bangumi.mini.core_resource.resources.type_interest_drop
import top.xihale.bangumi.mini.core_resource.resources.type_interest_hold
import top.xihale.bangumi.mini.core_resource.resources.type_interest_wish
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.page.rant.SubjectDetailRantPageRoute
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectRantFilters
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentSubjectType
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList


/**
 * [SubjectDetailTopicScreen]
 *
 * @since 2025/5/11
 */
@Composable
fun SubjectDetailRantScreen(
    subjectId: Long,
    @SubjectType subjectType: Int,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    CompositionLocalProvider(LocalCommentSubjectType provides subjectType) {
        val labels = subjectRantFilters.map { CollectionType.string(subjectType, it.type) }
        val tabs = remember(subjectType, labels) {
            subjectRantFilters
                .mapIndexed { index, tab -> tab.copy(labelText = labels[index], label = null) }
                .toPersistentList()
        }

        BgmChipHorizontalPager(
            modifier = Modifier.fillMaxSize(),
            tabs = tabs,
        ) {
            SubjectDetailRantPageRoute(
                subjectId = subjectId,
                type = tabs[it].type,
                onUiEvent = onUiEvent,
            )
        }
    }
}
