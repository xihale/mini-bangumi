package top.xihale.bangumi.mini.features.main.tab.profile.page

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileEvent
import top.xihale.bangumi.mini.features.main.tab.profile.business.ProfileState
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.data.manager.shared.currentUser
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuChip
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.vectorResource

@Composable
fun ProfileCollectionScreen(
    state: ProfileState,
    onUiEvent: (ProfileEvent.UI) -> Unit,
    onActionEvent: (ProfileEvent.Action) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val currentUser = currentUser()
        val listParam = state.rememberListSubjectParam(currentUser.username)

        SubjectPageRoute(
            param = listParam,
            onNavScreen = { onUiEvent(ProfileEvent.UI.OnNavScreen(it)) },
            headerSticky = true,
            header = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = ContentMarginHalf, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                ) {
                    DropMenuChip(
                        options = TabTokens.collectionTypeFilters
                            .map { it.copy(labelText = CollectionType.string(state.selectedSubjectType, it.type)) }
                            .toPersistentList(),
                        current = state.selectedCollectType,
                        trailingIcon = { Icon(vectorResource(Res.drawable.ic_action_arrow_drop_down), contentDescription = null) },
                        onOptionClick = {
                            onActionEvent(ProfileEvent.Action.OnChangeCollectionTypeFilter(it.type))
                        }
                    )

                    DropMenuChip(
                        options = TabTokens.subjectTypeFilters,
                        current = state.selectedSubjectType,
                        trailingIcon = { Icon(vectorResource(Res.drawable.ic_action_arrow_drop_down), contentDescription = null) },
                        onOptionClick = {
                            onActionEvent(ProfileEvent.Action.OnChangeSubjectTypeFilter(it.type))
                        }
                    )

                    DropMenuChip(
                        options = TabTokens.collectionSortFilters,
                        current = state.selectedCollectSort,
                        trailingIcon = { Icon(vectorResource(Res.drawable.ic_action_arrow_drop_down), contentDescription = null) },
                        onOptionClick = {
                            onActionEvent(ProfileEvent.Action.OnChangeCollectionSortFilter(it.type))
                        }
                    )
                }
            }
        )
    }
}
