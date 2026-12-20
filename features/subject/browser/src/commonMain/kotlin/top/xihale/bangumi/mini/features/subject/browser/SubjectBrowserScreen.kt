package top.xihale.bangumi.mini.features.subject.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_book
import top.xihale.bangumi.mini.core_resource.resources.global_date
import top.xihale.bangumi.mini.core_resource.resources.global_rank_no
import top.xihale.bangumi.mini.core_resource.resources.global_score
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_back
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.mikan_kind
import top.xihale.bangumi.mini.core_resource.resources.search_filter_public_tag_desc
import top.xihale.bangumi.mini.core_resource.resources.search_filter_public_tag_hint
import top.xihale.bangumi.mini.core_resource.resources.search_filter_public_tag_title
import top.xihale.bangumi.mini.core_resource.resources.search_filter_rank_desc
import top.xihale.bangumi.mini.core_resource.resources.search_filter_rank_hint
import top.xihale.bangumi.mini.core_resource.resources.search_filter_rank_title
import top.xihale.bangumi.mini.core_resource.resources.search_filter_score_desc
import top.xihale.bangumi.mini.core_resource.resources.search_filter_score_hint
import top.xihale.bangumi.mini.core_resource.resources.search_filter_score_title
import top.xihale.bangumi.mini.core_resource.resources.search_filter_tag_desc
import top.xihale.bangumi.mini.core_resource.resources.search_filter_tag_hint
import top.xihale.bangumi.mini.core_resource.resources.search_filter_tag_title
import top.xihale.bangumi.mini.core_resource.resources.subject_browser_month_unit
import top.xihale.bangumi.mini.core_resource.resources.subject_browser_year_unit
import top.xihale.bangumi.mini.core_resource.resources.type_path_browser
import top.xihale.bangumi.mini.core_resource.resources.zen_date_sort_note
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_display
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_gte
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_series
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_score
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_type
import top.xihale.bangumi.mini.core_resource.resources.zen_nsfw_filter
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserEvent
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserState
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserViewModel
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectTagsCategory
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.asTextFieldValue
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalHideNavIcon
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.date.MonthPicker
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectBrowserSortTabs
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectAdvanceFilterTextField
import top.xihale.bangumi.mini.shared.ui.view.subject.splitValue
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenActiveFilter
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterChipGroup
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSheet
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToggleRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToolbar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterViewModeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridSkeletonCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalSkeletonItem

private const val FILTER_KEY_DATE = "date"
private const val FILTER_KEY_CAT = "cat"
private const val FILTER_KEY_SERIES = "series"
private const val FILTER_KEY_TAGS_CAT = "tagsCat"
private const val FILTER_KEY_RANK = "rank"
private const val FILTER_KEY_RATING = "rating"
private const val FILTER_KEY_NSFW = "nsfw"
private const val FILTER_KEY_TAG_PREFIX = "tag:"
private const val FILTER_KEY_META_TAG_PREFIX = "meta:"

private val RankPresets = persistentListOf("<=100", "<=500", "<=1000")
private val RatingPresets = persistentListOf(6, 7, 8, 9)

/**
 * 条目浏览页路由入口。
 *
 * @param viewModel 条目浏览页状态管理
 * @param onNavUp 返回上一页回调
 * @param onNavScreen 跳转目标页面回调
 */
@Composable
fun SubjectBrowserRoute(
    viewModel: SubjectBrowserViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()

    viewModel.collectBaseSideEffect {
    }

    SubjectBrowserScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SubjectBrowserEvent.UI.OnNavUp -> onNavUp()
                is SubjectBrowserEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

@Composable
private fun SubjectBrowserScreen(
    uiState: UiState<SubjectBrowserState>,
    onUiEvent: (SubjectBrowserEvent.UI) -> Unit,
    onActionEvent: (SubjectBrowserEvent.Action) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BgmTopAppBar(
                title = uiState.data.run {
                    buildString {
                        if (title.isNotBlank()) {
                            append(title)
                        } else {
                            append(stringResource(Res.string.type_path_browser))
                            append(" - ")
                            append(stringResource(SubjectSortBrowserType.string(param.browser.sort)))
                            if (param.browser.tags.isNotEmpty()) {
                                append(" - ")
                                append(param.browser.tags.joinToString("，"))
                            }
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { onUiEvent(SubjectBrowserEvent.UI.OnNavScreen(Screen.SearchInput())) }) {
                        Icon(
                            imageVector = vectorResource(Res.drawable.ic_action_search),
                            contentDescription = stringResource(Res.string.global_search),
                        )
                    }
                },
                navigationIcon = if (LocalHideNavIcon.current) null else {
                    {
                        IconButton(onClick = { onUiEvent(SubjectBrowserEvent.UI.OnNavUp) }) {
                            Icon(
                                imageVector = vectorResource(Res.drawable.ic_action_arrow_back),
                                contentDescription = null,
                            )
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        val skeletonColumns = if (isExtraSmallScreen) 3 else 4
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            onRefresh = { onActionEvent(SubjectBrowserEvent.Action.OnRefresh(it)) },
            uiState = uiState,
            loadingContent = {
                SubjectBrowserLoadingSkeleton(
                    viewMode = uiState.data.viewMode,
                    columns = skeletonColumns,
                )
            },
        ) { state ->
            SubjectBrowserScreenContent(state, onUiEvent, onActionEvent)
        }
    }
}

@Composable
private fun SubjectBrowserScreenContent(
    state: SubjectBrowserState,
    onUiEvent: (SubjectBrowserEvent.UI) -> Unit,
    onActionEvent: (SubjectBrowserEvent.Action) -> Unit,
) {
    val param = state.param
    val body = param.browser
    var showFilterSheet by remember { mutableStateOf(false) }

    val sortCapability = remember(body) { body.resolveSortCapability() }
    val showSortFallbackNote = sortCapability.usesSearchApi && !sortCapability.exactSortSupported
    val activeFilters = rememberBrowserActiveFilters(body)
    val displayOptions = remember(
        state.showRank,
        state.showScore,
        state.showDate,
        state.showComment,
        state.showTags,
    ) {
        ComposeZenSubjectDisplayOptions.BrowseDefault.copy(
            showRank = state.showRank,
            showScore = state.showScore,
            showDate = state.showDate,
            showComment = state.showComment,
            showTags = state.showTags,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ZenFilterToolbar(
            viewMode = state.viewMode,
            onViewModeChange = { nextMode ->
                onActionEvent(SubjectBrowserEvent.Action.OnUpdateViewMode(nextMode))
            },
            searchEnabled = false,
            activeFilterCount = activeFilters.size,
            onFilterClick = { showFilterSheet = true },
            sortLabel = if (!body.hideSortFilter) {
                stringResource(SubjectSortBrowserType.string(body.sort))
            } else {
                ""
            },
            onSortClick = if (!body.hideSortFilter) {
                { showFilterSheet = true }
            } else {
                null
            },
            activeFilters = activeFilters,
            onRemoveActiveFilter = { key ->
                val updated = removeBrowserFilterByKey(body, key)
                onActionEvent(SubjectBrowserEvent.Action.OnUpdateBrowserSubjectParam(updated))
            },
            onClearAllFilters = {
                val cleared = body.copy(
                    cat = 0,
                    series = false,
                    year = 0,
                    month = 0,
                    tags = persistentListOf(),
                    metaTags = persistentListOf(),
                    rankFilter = persistentListOf(),
                    ratingFilter = persistentListOf(),
                    includeNsfw = true,
                    tagsCat = null,
                )
                onActionEvent(SubjectBrowserEvent.Action.OnUpdateBrowserSubjectParam(cleared))
            },
        )

        AnimatedVisibility(visible = showSortFallbackNote) {
            SortFallbackNoticeBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin)
                    .padding(bottom = ContentMarginHalf),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            SubjectPageRoute(
                param = param,
                viewMode = state.viewMode,
                displayOptions = displayOptions,
                onNavScreen = { onUiEvent(SubjectBrowserEvent.UI.OnNavScreen(it)) },
            )
        }
    }

    if (showFilterSheet) {
        SubjectBrowserFilterSheet(
            state = state,
            onDismissRequest = { showFilterSheet = false },
            onApply = { updatedBody, viewMode, showRank, showScore, showDate, showComment, showTags ->
                showFilterSheet = false
                onActionEvent(
                    SubjectBrowserEvent.Action.OnApplyPreferences(
                        body = updatedBody,
                        viewMode = viewMode,
                        showRank = showRank,
                        showScore = showScore,
                        showDate = showDate,
                        showComment = showComment,
                        showTags = showTags,
                    )
                )
            },
        )
    }
}

/**
 * 筛选条件路由至搜索接口且无法精确保持原排序语义时的提示条。
 *
 * @param modifier 外部修饰符
 */
@Composable
private fun SortFallbackNoticeBar(modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = ContentMarginHalf + 4.dp, vertical = ContentMarginHalf),
        text = stringResource(Res.string.zen_date_sort_note),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 条目浏览器 Zen 筛选与显示偏好底部面板。
 *
 * @param state 当前浏览状态
 * @param onDismissRequest 关闭面板回调
 * @param onApply 应用筛选及显示偏好回调
 */
@Composable
private fun SubjectBrowserFilterSheet(
    state: SubjectBrowserState,
    onDismissRequest: () -> Unit,
    onApply: (
        body: SubjectBrowserBody,
        viewMode: Int,
        showRank: Boolean,
        showScore: Boolean,
        showDate: Boolean,
        showComment: Boolean,
        showTags: Boolean,
    ) -> Unit,
) {
    val initialBody = state.param.browser
    var draftBody by remember(state) { mutableStateOf(initialBody) }
    var draftViewMode by remember(state) { mutableStateOf(state.viewMode) }
    var draftShowRank by remember(state) { mutableStateOf(state.showRank) }
    var draftShowScore by remember(state) { mutableStateOf(state.showScore) }
    var draftShowDate by remember(state) { mutableStateOf(state.showDate) }
    var draftShowComment by remember(state) { mutableStateOf(state.showComment) }
    var draftShowTags by remember(state) { mutableStateOf(state.showTags) }

    var catText by remember(state) {
        mutableStateOf(if (initialBody.cat > 0) initialBody.cat.toString().asTextFieldValue() else TextFieldValue())
    }
    var tagsText by remember(state) {
        mutableStateOf(initialBody.tags.joinToString(" ").asTextFieldValue())
    }
    var metaTagsText by remember(state) {
        mutableStateOf(initialBody.metaTags.joinToString(" ").asTextFieldValue())
    }
    var rankText by remember(state) {
        mutableStateOf(initialBody.rankFilter.joinToString(" ").asTextFieldValue())
    }
    var ratingText by remember(state) {
        mutableStateOf(initialBody.ratingFilter.joinToString(" ").asTextFieldValue())
    }

    val draftWithTexts = remember(draftBody, catText.text, tagsText.text, metaTagsText.text, rankText.text, ratingText.text) {
        draftBody.copy(
            cat = catText.text.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0,
            tags = tagsText.text.splitValue() ?: persistentListOf(),
            metaTags = metaTagsText.text.splitValue() ?: persistentListOf(),
            rankFilter = rankText.text.splitValue() ?: persistentListOf(),
            ratingFilter = ratingText.text.splitValue() ?: persistentListOf(),
        )
    }
    val draftCapability = remember(draftWithTexts) { draftWithTexts.resolveSortCapability() }
    val draftActiveCount = rememberBrowserActiveFilters(draftWithTexts).size

    val typeOptions = TabTokens.subjectTypeTabs.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type, label = label)
    }.toPersistentList()
    val sortOptions = subjectBrowserSortTabs.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type, label = label)
    }.toPersistentList()
    val tagsCatOptions = persistentListOf(
        ComposeZenOption<String?>(value = null, label = stringResource(Res.string.global_all)),
        ComposeZenOption<String?>(
            value = SubjectTagsCategory.META,
            label = stringResource(Res.string.search_filter_public_tag_title),
        ),
        ComposeZenOption<String?>(
            value = SubjectTagsCategory.SUBJECT,
            label = stringResource(Res.string.search_filter_tag_title),
        ),
    )

    ZenFilterSheet(
        onDismissRequest = onDismissRequest,
        activeCount = draftActiveCount,
        onReset = {
            draftBody = draftBody.copy(
                cat = 0,
                series = false,
                year = 0,
                month = 0,
                tags = persistentListOf(),
                metaTags = persistentListOf(),
                rankFilter = persistentListOf(),
                ratingFilter = persistentListOf(),
                includeNsfw = true,
                tagsCat = null,
            )
            catText = TextFieldValue()
            tagsText = TextFieldValue()
            metaTagsText = TextFieldValue()
            rankText = TextFieldValue()
            ratingText = TextFieldValue()
            draftViewMode = CollectionViewMode.MINIMAL
            draftShowRank = true
            draftShowScore = true
            draftShowDate = true
            draftShowComment = true
            draftShowTags = false
        },
        onApply = {
            onApply(
                draftWithTexts,
                draftViewMode,
                draftShowRank,
                draftShowScore,
                draftShowDate,
                draftShowComment,
                draftShowTags,
            )
        },
    ) {
        ZenFilterViewModeSection(
            viewMode = draftViewMode,
            onViewModeChange = { draftViewMode = it },
        )

        ZenFilterSection(title = stringResource(Res.string.zen_filter_type)) {
            ZenFilterChipGroup(
                options = typeOptions,
                selected = draftBody.subjectType,
                onSelect = { newType ->
                    draftBody = draftBody.copy(
                        subjectType = newType,
                        series = if (newType == SubjectType.BOOK) draftBody.series else false,
                    )
                },
            )
        }

        if (!draftBody.hideSortFilter) {
            ZenFilterSection(title = stringResource(Res.string.zen_filter_sort)) {
                ZenFilterChipGroup(
                    options = sortOptions,
                    selected = draftBody.sort,
                    onSelect = { draftBody = draftBody.copy(sort = it) },
                )
                if (draftCapability.usesSearchApi && !draftCapability.exactSortSupported) {
                    SortFallbackNoticeBar(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        if (!draftBody.hideDateFilter) {
            val yearPickerDialogState = rememberAlertDialogState()
            MonthPicker(
                dialogState = yearPickerDialogState,
                currentMonth = draftBody.month,
                currentYear = draftBody.year,
                onConfirm = { year, month ->
                    draftBody = draftBody.copy(year = year, month = month)
                },
            )
            ZenFilterSection(title = stringResource(Res.string.global_date)) {
                BrowserDateTriggerRow(
                    year = draftBody.year,
                    month = draftBody.month,
                    onClick = { yearPickerDialogState.show() },
                    onClear = if (draftBody.year > 0 || draftBody.month > 0) {
                        { draftBody = draftBody.copy(year = 0, month = 0) }
                    } else {
                        null
                    },
                )
            }
        }

        ZenFilterSection(title = stringResource(Res.string.mikan_kind)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = catText.text.isBlank() || catText.text.trim() == "0",
                    onClick = { catText = TextFieldValue() },
                    border = null,
                    shape = MaterialTheme.shapes.small,
                    colors = browserFilterChipColors(),
                    label = { Text(stringResource(Res.string.global_all)) },
                )
                OutlinedTextField(
                    modifier = Modifier.weight(1f),
                    value = catText,
                    onValueChange = { next ->
                        if (next.text.all { it.isDigit() }) {
                            catText = next
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text(stringResource(Res.string.mikan_kind)) },
                )
            }
        }

        if (draftBody.subjectType == SubjectType.BOOK) {
            ZenFilterToggleRow(
                label = "${stringResource(Res.string.global_book)} · series",
                checked = draftBody.series,
                onCheckedChange = { draftBody = draftBody.copy(series = it) },
            )
        }

        ZenFilterSection(title = stringResource(Res.string.search_filter_tag_title)) {
            ZenFilterChipGroup(
                options = tagsCatOptions,
                selected = draftBody.tagsCat,
                onSelect = { draftBody = draftBody.copy(tagsCat = it) },
            )
            SubjectAdvanceFilterTextField(
                modifier = Modifier.fillMaxWidth(),
                value = tagsText,
                onValueChange = { tagsText = it },
                title = stringResource(Res.string.search_filter_tag_title),
                hint = stringResource(Res.string.search_filter_tag_hint),
                description = stringResource(Res.string.search_filter_tag_desc),
            )
        }

        SubjectAdvanceFilterTextField(
            modifier = Modifier.fillMaxWidth(),
            value = metaTagsText,
            onValueChange = { metaTagsText = it },
            title = stringResource(Res.string.search_filter_public_tag_title),
            hint = stringResource(Res.string.search_filter_public_tag_hint),
            description = stringResource(Res.string.search_filter_public_tag_desc),
        )

        ZenFilterSection(title = stringResource(Res.string.search_filter_rank_title)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
            ) {
                FilterChip(
                    selected = rankText.text.isBlank(),
                    onClick = { rankText = TextFieldValue() },
                    border = null,
                    shape = MaterialTheme.shapes.small,
                    colors = browserFilterChipColors(),
                    label = { Text(stringResource(Res.string.global_all)) },
                )
                RankPresets.forEach { preset ->
                    val selected = rankText.text.trim() == preset
                    FilterChip(
                        selected = selected,
                        onClick = {
                            rankText = if (selected) TextFieldValue() else preset.asTextFieldValue()
                        },
                        border = null,
                        shape = MaterialTheme.shapes.small,
                        colors = browserFilterChipColors(),
                        label = { Text(preset) },
                    )
                }
            }
            SubjectAdvanceFilterTextField(
                modifier = Modifier.fillMaxWidth(),
                value = rankText,
                onValueChange = { rankText = it },
                title = stringResource(Res.string.search_filter_rank_title),
                hint = stringResource(Res.string.search_filter_rank_hint),
                description = stringResource(Res.string.search_filter_rank_desc),
            )
        }

        ZenFilterSection(title = stringResource(Res.string.search_filter_score_title)) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
            ) {
                FilterChip(
                    selected = ratingText.text.isBlank(),
                    onClick = { ratingText = TextFieldValue() },
                    border = null,
                    shape = MaterialTheme.shapes.small,
                    colors = browserFilterChipColors(),
                    label = { Text(stringResource(Res.string.global_all)) },
                )
                RatingPresets.forEach { threshold ->
                    val expr = ">=$threshold"
                    val selected = ratingText.text.trim() == expr
                    FilterChip(
                        selected = selected,
                        onClick = {
                            ratingText = if (selected) TextFieldValue() else expr.asTextFieldValue()
                        },
                        border = null,
                        shape = MaterialTheme.shapes.small,
                        colors = browserFilterChipColors(),
                        label = { Text(stringResource(Res.string.zen_filter_rating_gte, threshold)) },
                    )
                }
            }
            SubjectAdvanceFilterTextField(
                modifier = Modifier.fillMaxWidth(),
                value = ratingText,
                onValueChange = { ratingText = it },
                title = stringResource(Res.string.search_filter_score_title),
                hint = stringResource(Res.string.search_filter_score_hint),
                description = stringResource(Res.string.search_filter_score_desc),
            )
        }

        ZenFilterToggleRow(
            label = stringResource(Res.string.zen_nsfw_filter),
            checked = draftBody.includeNsfw,
            onCheckedChange = { draftBody = draftBody.copy(includeNsfw = it) },
        )

        ZenFilterSection(title = stringResource(Res.string.zen_filter_display)) {
            Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_rank),
                    checked = draftShowRank,
                    onCheckedChange = { draftShowRank = it },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_score),
                    checked = draftShowScore,
                    onCheckedChange = { draftShowScore = it },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_comment),
                    checked = draftShowComment,
                    onCheckedChange = { draftShowComment = it },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.zen_filter_show_tags),
                    checked = draftShowTags,
                    onCheckedChange = { draftShowTags = it },
                )
                ZenFilterToggleRow(
                    label = stringResource(Res.string.global_date),
                    checked = draftShowDate,
                    onCheckedChange = { draftShowDate = it },
                )
            }
        }
    }
}

/**
 * 筛选面板内的日期选择触发行。
 *
 * @param year 已选年份，0 表示不限
 * @param month 已选月份，0 表示不限
 * @param onClick 点击打开月份选择器
 * @param onClear 点击清空日期筛选
 */
@Composable
private fun BrowserDateTriggerRow(
    year: Int,
    month: Int,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
) {
    val label = buildString {
        if (year == 0 && month == 0) {
            append(stringResource(Res.string.global_all))
        } else {
            if (year > 0) append("$year${stringResource(Res.string.subject_browser_year_unit)}")
            if (month > 0) append("$month${stringResource(Res.string.subject_browser_month_unit)}")
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClick = onClick)
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 2.dp),
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (onClear != null) {
            FilterChip(
                selected = false,
                onClick = onClear,
                border = null,
                shape = MaterialTheme.shapes.small,
                colors = browserFilterChipColors(),
                label = { Text(stringResource(Res.string.global_all)) },
            )
        }
    }
}

/**
 * 将当前 [SubjectBrowserBody] 转换为筛选工具栏展示的活跃筛选胶囊列表。
 *
 * @param body 当前条目浏览筛选参数
 */
@Composable
private fun rememberBrowserActiveFilters(
    body: SubjectBrowserBody,
): SerializeList<ComposeZenActiveFilter> {
    val allDateLabel = if (body.year > 0 || body.month > 0) {
        buildString {
            if (body.year > 0) append("${body.year}${stringResource(Res.string.subject_browser_year_unit)}")
            if (body.month > 0) append("${body.month}${stringResource(Res.string.subject_browser_month_unit)}")
        }
    } else {
        ""
    }
    val catPrefix = stringResource(Res.string.mikan_kind)
    val bookLabel = stringResource(Res.string.global_book)
    val rankPrefix = stringResource(Res.string.global_rank_no)
    val scorePrefix = stringResource(Res.string.global_score)
    val nsfwLabel = stringResource(Res.string.zen_nsfw_filter)
    val publicTagLabel = stringResource(Res.string.search_filter_public_tag_title)
    val userTagLabel = stringResource(Res.string.search_filter_tag_title)
    val seriesLabel = stringResource(Res.string.zen_filter_series)

    return remember(
        body,
        allDateLabel,
        catPrefix,
        bookLabel,
        seriesLabel,
        rankPrefix,
        scorePrefix,
        nsfwLabel,
        publicTagLabel,
        userTagLabel,
    ) {
        buildList {
            if (allDateLabel.isNotEmpty()) {
                add(ComposeZenActiveFilter(FILTER_KEY_DATE, allDateLabel))
            }
            if (body.cat > 0) {
                add(ComposeZenActiveFilter(FILTER_KEY_CAT, "$catPrefix ${body.cat}"))
            }
            if (body.series) {
                add(ComposeZenActiveFilter(FILTER_KEY_SERIES, "$bookLabel · $seriesLabel"))
            }
            if (!body.tagsCat.isNullOrBlank()) {
                val label = if (body.tagsCat == SubjectTagsCategory.META) publicTagLabel else userTagLabel
                add(ComposeZenActiveFilter(FILTER_KEY_TAGS_CAT, label))
            }
            body.tags.forEach { tag ->
                add(ComposeZenActiveFilter("$FILTER_KEY_TAG_PREFIX$tag", "#$tag"))
            }
            body.metaTags.forEach { tag ->
                add(ComposeZenActiveFilter("$FILTER_KEY_META_TAG_PREFIX$tag", tag))
            }
            if (body.rankFilter.isNotEmpty()) {
                add(ComposeZenActiveFilter(FILTER_KEY_RANK, "$rankPrefix ${body.rankFilter.joinToString(" ")}"))
            }
            if (body.ratingFilter.isNotEmpty()) {
                add(ComposeZenActiveFilter(FILTER_KEY_RATING, "$scorePrefix ${body.ratingFilter.joinToString(" ")}"))
            }
            if (!body.includeNsfw) {
                add(ComposeZenActiveFilter(FILTER_KEY_NSFW, "-$nsfwLabel"))
            }
        }.toPersistentList()
    }
}

private fun removeBrowserFilterByKey(
    body: SubjectBrowserBody,
    key: String,
): SubjectBrowserBody = when {
    key == FILTER_KEY_DATE -> body.copy(year = 0, month = 0)
    key == FILTER_KEY_CAT -> body.copy(cat = 0)
    key == FILTER_KEY_SERIES -> body.copy(series = false)
    key == FILTER_KEY_TAGS_CAT -> body.copy(tagsCat = null)
    key == FILTER_KEY_RANK -> body.copy(rankFilter = persistentListOf())
    key == FILTER_KEY_RATING -> body.copy(ratingFilter = persistentListOf())
    key == FILTER_KEY_NSFW -> body.copy(includeNsfw = true)
    key.startsWith(FILTER_KEY_TAG_PREFIX) -> {
        val target = key.removePrefix(FILTER_KEY_TAG_PREFIX)
        body.copy(tags = body.tags.filterNot { it == target }.toPersistentList())
    }
    key.startsWith(FILTER_KEY_META_TAG_PREFIX) -> {
        val target = key.removePrefix(FILTER_KEY_META_TAG_PREFIX)
        body.copy(metaTags = body.metaTags.filterNot { it == target }.toPersistentList())
    }
    else -> body
}

@Composable
private fun SubjectBrowserLoadingSkeleton(
    @CollectionViewMode viewMode: Int,
    columns: Int,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        when (viewMode) {
            CollectionViewMode.GRID -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
                ) {
                    repeat(4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                        ) {
                            repeat(columns) {
                                ZenSubjectGridSkeletonCard(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            CollectionViewMode.DETAILED -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    repeat(6) {
                        ZenSubjectDetailedSkeletonItem(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            else -> {
                repeat(8) {
                    ZenSubjectMinimalSkeletonItem(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun browserFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    labelColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
)
