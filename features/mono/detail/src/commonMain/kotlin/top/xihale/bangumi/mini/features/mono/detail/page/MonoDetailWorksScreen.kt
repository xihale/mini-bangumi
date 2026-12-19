package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_kind
import top.xihale.bangumi.mini.core_resource.resources.global_staff
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.ui.component.chip.DropMenuChip
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource


/**
 * [MonoDetailWorksScreen]
 *
 * @since 2025/5/18
 */
@Composable
fun MonoDetailWorksScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        var selectedSubjectType by rememberSaveable { mutableIntStateOf(SubjectType.UNKNOWN) }
        var selectedPosition by rememberSaveable { mutableIntStateOf(0) }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(vertical = ContentMarginHalf, horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            DropMenuChip(
                options = TabTokens.subjectTypeAllTabs,
                labelPrefix = stringResource(Res.string.global_kind),
                current = selectedSubjectType,
                trailingIcon = { Icon(vectorResource(Res.drawable.ic_action_arrow_drop_down), contentDescription = null) },
                onOptionClick = {
                    selectedSubjectType = it.type
                }
            )

            DropMenuChip(
                options = remember(state.positions.size) {
                    state.positions
                        .map { ComposeTextTab(type = it.type.id.toInt(), labelText = it.type.displayName) }
                        .toPersistentList()
                },
                labelPrefix = stringResource(Res.string.global_staff),
                current = selectedPosition,
                trailingIcon = { Icon(vectorResource(Res.drawable.ic_action_arrow_drop_down), contentDescription = null) },
                onOptionClick = {
                    selectedPosition = it.type
                }
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            SubjectPageRoute(
                param = state.rememberPersonWorkParam(selectedSubjectType, selectedPosition),
                onNavScreen = { screen ->
                    onUiEvent(MonoDetailEvent.UI.OnNavScreen(screen))
                }
            )
        }
    }
}
