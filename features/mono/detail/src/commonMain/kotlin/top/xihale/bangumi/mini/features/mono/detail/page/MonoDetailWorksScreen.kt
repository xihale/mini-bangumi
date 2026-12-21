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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_kind
import top.xihale.bangumi.mini.core_resource.resources.global_staff
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource


/**
 * 人物参与作品列表页，顶部提供与编辑风胶囊体系一致的类别与职位筛选。
 *
 * @param state 人物/角色详情页面状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 业务动作回调。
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
                .padding(vertical = ContentMarginHalf, horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
        ) {
            ZenFilterDropdownPill(
                options = TabTokens.subjectTypeAllTabs,
                labelPrefix = stringResource(Res.string.global_kind),
                current = selectedSubjectType,
                onOptionClick = { selectedSubjectType = it.type },
            )

            ZenFilterDropdownPill(
                options = remember(state.positions) {
                    state.positions
                        .map { ComposeTextTab(type = it.type.id.toInt(), labelText = it.type.displayName) }
                        .toPersistentList()
                },
                labelPrefix = stringResource(Res.string.global_staff),
                current = selectedPosition,
                onOptionClick = { selectedPosition = it.type },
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

/**
 * 编辑风无边框 tonal 胶囊下拉筛选按钮，用于替代旧版 `DropMenuChip`。
 *
 * @param options 可选项列表。
 * @param labelPrefix 前缀文案（如“分类”“职位”）。
 * @param current 当前选中的选项值。
 * @param onOptionClick 选择回调。
 */
@Composable
private fun ZenFilterDropdownPill(
    options: List<ComposeTextTab<Int>>,
    labelPrefix: String,
    current: Int,
    onOptionClick: (ComposeTextTab<Int>) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeOption = options.firstOrNull { it.type == current }
    val activeLabel = activeOption?.let {
        it.label?.let { res -> stringResource(res) } ?: it.labelText
    }.orEmpty()
    val displayText = if (activeLabel.isNotBlank()) "$labelPrefix · $activeLabel" else labelPrefix
    val isFiltered = current != 0 && current != SubjectType.UNKNOWN

    Box {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = if (isFiltered) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            contentColor = if (isFiltered) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            onClick = { if (options.isNotEmpty()) expanded = true },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isFiltered) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_arrow_drop_down),
                    contentDescription = null,
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.large,
        ) {
            options.forEach { option ->
                val text = option.label?.let { stringResource(it) } ?: option.labelText
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (option.type == current) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (option.type == current) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    },
                    onClick = {
                        expanded = false
                        onOptionClick(option)
                    },
                )
            }
        }
    }
}
