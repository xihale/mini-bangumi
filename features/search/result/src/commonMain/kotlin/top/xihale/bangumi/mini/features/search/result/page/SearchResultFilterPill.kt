package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_drop_down
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenQuickScrubPicker
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSelectablePill

/**
 * 搜索结果页共用的无边框胶囊下拉筛选器，基于 [ZenQuickScrubPicker] 与 [ZenSelectablePill]。
 *
 * 在保留前缀语义（例如 `NSFW · 关`）的同时，支持点击展开与按住下滑磁吸快选。
 *
 * @param labelPrefix 筛选维度前缀文案。
 * @param current 当前选中的值。
 * @param options 可选项列表。
 * @param onOptionClick 选中新选项回调。
 * @param modifier 外部修饰符。
 */
@Composable
internal fun <T> SearchResultDropdownPill(
    labelPrefix: String,
    current: T,
    options: List<ComposeTextTab<T>>,
    onOptionClick: (ComposeTextTab<T>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zenOptions = options.map { option ->
        ComposeZenOption(
            value = option.type,
            label = option.label?.let { stringResource(it) } ?: option.labelText,
        )
    }.toImmutableList()

    val activeLabel = zenOptions.firstOrNull { it.value == current }?.label
        ?: zenOptions.firstOrNull()?.label.orEmpty()
    val displayLabel = if (activeLabel.isNotBlank()) "$labelPrefix · $activeLabel" else labelPrefix

    ZenQuickScrubPicker(
        modifier = modifier,
        options = zenOptions,
        selected = current,
        onSelect = { selected ->
            options.firstOrNull { it.type == selected }?.let(onOptionClick)
        },
        contentDescription = displayLabel,
    ) { pressed, expanded ->
        ZenSelectablePill(
            label = displayLabel,
            selected = expanded || pressed,
            highlighted = !expanded && !pressed,
            showActiveRing = expanded,
            trailingIcon = Res.drawable.ic_action_arrow_drop_down,
        )
    }
}
