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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_filter_title
import top.xihale.bangumi.mini.core_resource.resources.empty_reset_filters
import top.xihale.bangumi.mini.core_resource.resources.empty_works_subtitle
import top.xihale.bangumi.mini.core_resource.resources.empty_works_title
import top.xihale.bangumi.mini.core_resource.resources.global_kind
import top.xihale.bangumi.mini.core_resource.resources.global_staff
import top.xihale.bangumi.mini.core_resource.resources.ic_filter
import top.xihale.bangumi.mini.core_resource.resources.ic_nav_browse
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_desc
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenQuickDropdownPill


/**
 * 人物参与作品列表页，顶部提供与条目浏览一致的描边选择器按钮筛选类别与职位。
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
        val subjectTypeOptions = TabTokens.subjectTypeAllTabs.map { tab ->
            val label = tab.label?.let { stringResource(it) } ?: tab.labelText
            ComposeZenOption(value = tab.type, label = label)
        }.toPersistentList()
        val positionOptions = remember(state.positions) {
            state.positions
                .map { ComposeZenOption(value = it.type.id.toInt(), label = it.type.displayName) }
                .toPersistentList()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .horizontalScroll(rememberScrollState())
                .padding(vertical = ContentMarginHalf, horizontal = ContentMargin),
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ZenQuickDropdownPill(
                options = subjectTypeOptions,
                selected = selectedSubjectType,
                labelPrefix = stringResource(Res.string.global_kind),
                showChevron = false,
                onSelect = { selectedSubjectType = it },
            )

            ZenQuickDropdownPill(
                options = positionOptions,
                selected = selectedPosition,
                enabled = positionOptions.isNotEmpty(),
                labelPrefix = stringResource(Res.string.global_staff),
                showChevron = false,
                onSelect = { selectedPosition = it },
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val hasActiveFilters = selectedSubjectType != SubjectType.UNKNOWN || selectedPosition != 0
            val emptySpec = remember(hasActiveFilters) {
                if (hasActiveFilters) {
                    ZenEmptySpec(
                        icon = Res.drawable.ic_filter,
                        titleRes = Res.string.empty_filter_title,
                        subtitleRes = Res.string.zen_empty_filtered_desc,
                        primaryAction = ZenEmptyAction(
                            textRes = Res.string.empty_reset_filters,
                            onClick = {
                                selectedSubjectType = SubjectType.UNKNOWN
                                selectedPosition = 0
                            },
                        ),
                        secondaryAction = ZenEmptyAction.refresh(),
                    )
                } else {
                    ZenEmptySpec(
                        icon = Res.drawable.ic_nav_browse,
                        titleRes = Res.string.empty_works_title,
                        subtitleRes = Res.string.empty_works_subtitle,
                        primaryAction = null,
                    )
                }
            }
            SubjectPageRoute(
                param = state.rememberPersonWorkParam(selectedSubjectType, selectedPosition),
                emptySpec = emptySpec,
                onNavScreen = { screen ->
                    onUiEvent(MonoDetailEvent.UI.OnNavScreen(screen))
                }
            )
        }
    }
}
