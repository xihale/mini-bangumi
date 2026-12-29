package top.xihale.bangumi.mini.shared.ui.view.zen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_date
import top.xihale.bangumi.mini.core_resource.resources.zen_display_reset
import top.xihale.bangumi.mini.core_resource.resources.zen_display_settings
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_display
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_score
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_tags
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * 列表视图模式与卡片元数据展示开关的默认配置与状态模型。
 *
 * @param viewMode 当前视图模式，取值见 [ZenViewMode]。
 * @param showRank 是否显示排名。
 * @param showScore 是否显示评分。
 * @param showDate 是否显示日期。
 * @param showComment 是否显示吐槽或简介预览。
 * @param showTags 是否显示标签。
 */
@Immutable
data class ComposeZenDisplayPreferences(
    val viewMode: Int = ZenViewMode.MINIMAL,
    val showRank: Boolean = true,
    val showScore: Boolean = true,
    val showDate: Boolean = true,
    val showComment: Boolean = true,
    val showTags: Boolean = false,
) {
    companion object {
        /**
         * 条目发现页默认显示偏好配置。
         */
        val Default = ComposeZenDisplayPreferences()
    }
}

/**
 * 可复用的列表显示设置底部面板，独立承载视图模式与卡片元数据展示开关，
 * 避免与查询筛选条件耦合及在重置筛选时误清个人显示偏好。
 *
 * @param viewMode 当前视图模式，取值见 [ZenViewMode]。
 * @param showRank 是否显示排名。
 * @param showScore 是否显示评分。
 * @param showDate 是否显示日期。
 * @param showComment 是否显示吐槽或简介预览。
 * @param showTags 是否显示标签。
 * @param onDismissRequest 关闭面板回调。
 * @param onApply 应用显示设置回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun ZenDisplayOptionsSheet(
    viewMode: Int,
    showRank: Boolean,
    showScore: Boolean,
    showDate: Boolean,
    showComment: Boolean,
    showTags: Boolean,
    onDismissRequest: () -> Unit,
    onApply: (
        viewMode: Int,
        showRank: Boolean,
        showScore: Boolean,
        showDate: Boolean,
        showComment: Boolean,
        showTags: Boolean,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initialPrefs = remember(viewMode, showRank, showScore, showDate, showComment, showTags) {
        ComposeZenDisplayPreferences(
            viewMode = viewMode,
            showRank = showRank,
            showScore = showScore,
            showDate = showDate,
            showComment = showComment,
            showTags = showTags,
        )
    }
    var draft by remember(initialPrefs) { mutableStateOf(initialPrefs) }

    ZenFilterSheet(
        modifier = modifier,
        title = stringResource(Res.string.zen_display_settings),
        onDismissRequest = onDismissRequest,
        activeCount = 0,
        resetLabel = stringResource(Res.string.zen_display_reset),
        onReset = {
            draft = ComposeZenDisplayPreferences.Default
        },
        onApply = {
            onApply(
                draft.viewMode,
                draft.showRank,
                draft.showScore,
                draft.showDate,
                draft.showComment,
                draft.showTags,
            )
        },
    ) {
        ZenFilterViewModeSection(
            viewMode = draft.viewMode,
            onViewModeChange = { draft = draft.copy(viewMode = it) },
        )

        ZenFilterSection(title = stringResource(Res.string.zen_filter_display)) {
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_rank),
                    checked = draft.showRank,
                    onCheckedChange = { draft = draft.copy(showRank = it) },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_score),
                    checked = draft.showScore,
                    onCheckedChange = { draft = draft.copy(showScore = it) },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_comment),
                    checked = draft.showComment,
                    onCheckedChange = { draft = draft.copy(showComment = it) },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_tags),
                    checked = draft.showTags,
                    onCheckedChange = { draft = draft.copy(showTags = it) },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.global_date),
                    checked = draft.showDate,
                    onCheckedChange = { draft = draft.copy(showDate = it) },
                )
            }
        }
    }
}
