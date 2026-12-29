package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.empty_filter_title
import top.xihale.bangumi.mini.core_resource.resources.empty_reset_filters
import top.xihale.bangumi.mini.core_resource.resources.empty_search_subtitle
import top.xihale.bangumi.mini.core_resource.resources.global_date
import top.xihale.bangumi.mini.core_resource.resources.global_rank_no
import top.xihale.bangumi.mini.core_resource.resources.global_score
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.ic_filter
import top.xihale.bangumi.mini.core_resource.resources.search_filter_date_desc
import top.xihale.bangumi.mini.core_resource.resources.search_filter_date_hint
import top.xihale.bangumi.mini.core_resource.resources.search_filter_date_title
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
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_desc
import top.xihale.bangumi.mini.core_resource.resources.zen_empty_filtered_title
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_advanced
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_display
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_gte
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_score
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_type
import top.xihale.bangumi.mini.core_resource.resources.zen_nsfw_filter
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.asTextFieldValue
import top.xihale.bangumi.mini.shared.core.utils.currentYear
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectFilterRange
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectSearchBody
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyAction
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptySpec
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.SubjectAdvanceFilterTextField
import top.xihale.bangumi.mini.shared.ui.view.subject.splitValue
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenActiveFilter
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterChipGroup
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterCollapsibleSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSheet
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToggleRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToolbar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterViewModeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenQuickDropdownPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenRankRangeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreRangeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenYearRangeSection

internal const val SEARCH_FILTER_KEY_TYPE = "type"
private const val SEARCH_FILTER_KEY_DATE = "date"
private const val SEARCH_FILTER_KEY_RANK = "rank"
private const val SEARCH_FILTER_KEY_RATING = "rating"
private const val SEARCH_FILTER_KEY_NSFW = "nsfw"
private const val SEARCH_FILTER_KEY_TAG_PREFIX = "tag:"
private const val SEARCH_FILTER_KEY_META_PREFIX = "meta:"

/**
 * 搜索结果页：条目标签页，集成 Zen 筛选工具栏、底部筛选面板与多种视图模式。
 *
 * @param state 搜索结果页状态
 * @param onUiEvent UI 导航事件回调
 * @param onActionEvent 业务操作事件回调
 */
@Composable
fun SearchResultSubject(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    val param = state.subjectParam
    val searchBody = param.search
    val filter = searchBody.filter
    var showFilterSheet by remember { mutableStateOf(false) }

    val selectedType = filter.type?.firstOrNull() ?: SubjectType.UNKNOWN
    val quickTypeOptions = TabTokens.subjectTypeAllTabs.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type, label = label)
    }.toPersistentList()

    val sortLabel = state.filterSubjectSort
        .firstOrNull { it.type == searchBody.sort }
        ?.label
        ?.let { stringResource(it) }
        .orEmpty()
    val activeFilters = rememberSearchActiveFilters(filter)
    val onClearAllFilters = remember(searchBody, onActionEvent) {
        {
            onActionEvent(
                SearchResultEvent.Action.OnUpdateSearchSubjectParam(
                    body = searchBody.copy(
                        filter = clearAllSearchFilters(),
                    ),
                )
            )
        }
    }
    val emptySpec = remember(activeFilters.isNotEmpty(), onClearAllFilters) {
        if (activeFilters.isNotEmpty()) {
            ZenEmptySpec(
                icon = Res.drawable.ic_filter,
                titleRes = Res.string.empty_filter_title,
                subtitleRes = Res.string.zen_empty_filtered_desc,
                primaryAction = ZenEmptyAction(
                    textRes = Res.string.empty_reset_filters,
                    onClick = onClearAllFilters,
                ),
                secondaryAction = ZenEmptyAction.refresh(),
            )
        } else {
            ZenEmptySpec(
                icon = Res.drawable.ic_action_search,
                titleRes = Res.string.zen_empty_filtered_title,
                subtitleRes = Res.string.empty_search_subtitle,
                primaryAction = null,
            )
        }
    }
    val displayOptions = remember(
        state.showSubjectRank,
        state.showSubjectScore,
        state.showSubjectDate,
        state.showSubjectComment,
        state.showSubjectTags,
    ) {
        ComposeZenSubjectDisplayOptions.BrowseDefault.copy(
            showRank = state.showSubjectRank,
            showScore = state.showSubjectScore,
            showDate = state.showSubjectDate,
            showComment = state.showSubjectComment,
            showTags = state.showSubjectTags,
            showStatusBadge = true,
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ZenFilterToolbar(
            viewMode = state.subjectViewMode,
            onViewModeChange = { nextMode ->
                onActionEvent(SearchResultEvent.Action.OnUpdateSubjectViewMode(nextMode))
            },
            searchEnabled = false,
            activeFilterCount = activeFilters.size,
            onFilterClick = { showFilterSheet = true },
            leadingContent = {
                ZenQuickDropdownPill(
                    options = quickTypeOptions,
                    selected = selectedType,
                    showChevron = false,
                    onSelect = { newType ->
                        if (newType != selectedType) {
                            onActionEvent(
                                SearchResultEvent.Action.OnUpdateSearchSubjectParam(
                                    body = searchBody.copy(
                                        filter = filter.copy(
                                            type = mapSubjectTypeToSearchFilter(newType),
                                        ),
                                    ),
                                )
                            )
                        }
                    },
                )
            },
            sortLabel = sortLabel,
            onSortClick = { showFilterSheet = true },
            activeFilters = activeFilters,
            onRemoveActiveFilter = { key ->
                val updatedFilter = removeSearchFilterByKey(filter, key)
                onActionEvent(
                    SearchResultEvent.Action.OnUpdateSearchSubjectParam(
                        body = searchBody.copy(filter = updatedFilter),
                    )
                )
            },
            onClearAllFilters = onClearAllFilters,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            SubjectPageRoute(
                param = param,
                viewMode = state.subjectViewMode,
                displayOptions = displayOptions,
                emptySpec = emptySpec,
                onNavScreen = { onUiEvent(SearchResultEvent.UI.OnNavScreen(it)) },
            )
        }
    }

    if (showFilterSheet) {
        SearchResultSubjectFilterSheet(
            state = state,
            onDismissRequest = { showFilterSheet = false },
            onApply = { updatedBody, viewMode, showRank, showScore, showDate, showComment, showTags ->
                showFilterSheet = false
                onActionEvent(
                    SearchResultEvent.Action.OnApplySubjectPreferences(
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
 * 条目搜索结果 Zen 筛选与视图配置底部面板。
 *
 * @param state 当前搜索结果状态
 * @param onDismissRequest 关闭面板回调
 * @param onApply 应用筛选与视图配置回调
 */
@Composable
private fun SearchResultSubjectFilterSheet(
    state: SearchResultState,
    onDismissRequest: () -> Unit,
    onApply: (
        body: SubjectSearchBody,
        viewMode: Int,
        showRank: Boolean,
        showScore: Boolean,
        showDate: Boolean,
        showComment: Boolean,
        showTags: Boolean,
    ) -> Unit,
) {
    val initialBody = state.subjectParam.search
    val initialFilter = initialBody.filter

    var draftSort by remember(state) { mutableStateOf(initialBody.sort) }
    var draftType by remember(state) { mutableStateOf(initialFilter.type?.firstOrNull() ?: SubjectType.UNKNOWN) }
    var draftNsfw by remember(state) { mutableStateOf(initialFilter.nsfw) }
    var draftViewMode by remember(state) { mutableStateOf(state.subjectViewMode) }
    var draftShowRank by remember(state) { mutableStateOf(state.showSubjectRank) }
    var draftShowScore by remember(state) { mutableStateOf(state.showSubjectScore) }
    var draftShowDate by remember(state) { mutableStateOf(state.showSubjectDate) }
    var draftShowComment by remember(state) { mutableStateOf(state.showSubjectComment) }
    var draftShowTags by remember(state) { mutableStateOf(state.showSubjectTags) }

    var dateText by remember(state) {
        mutableStateOf(initialFilter.date.orEmpty().joinToString(" ").asTextFieldValue())
    }
    var metaTagsText by remember(state) {
        mutableStateOf(initialFilter.metaTags.orEmpty().joinToString(" ").asTextFieldValue())
    }
    var tagsText by remember(state) {
        mutableStateOf(initialFilter.tags.orEmpty().joinToString(" ").asTextFieldValue())
    }
    var rankText by remember(state) {
        mutableStateOf(initialFilter.rank.orEmpty().joinToString(" ").asTextFieldValue())
    }
    var ratingText by remember(state) {
        mutableStateOf(initialFilter.rating.orEmpty().joinToString(" ").asTextFieldValue())
    }

    val draftFilter = remember(
        draftType,
        draftNsfw,
        dateText.text,
        metaTagsText.text,
        tagsText.text,
        rankText.text,
        ratingText.text,
    ) {
        SubjectSearchBody.SubjectSearchFilter(
            date = dateText.text.splitValue(),
            metaTags = metaTagsText.text.splitValue(),
            nsfw = draftNsfw,
            rank = rankText.text.splitValue(),
            rating = ratingText.text.splitValue(),
            type = mapSubjectTypeToSearchFilter(draftType),
            tags = tagsText.text.splitValue(),
        )
    }

    val typeOptions = TabTokens.subjectTypeAllTabs.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type, label = label)
    }.toPersistentList()
    val sortOptions = state.filterSubjectSort.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type, label = label)
    }.toPersistentList()

    ZenFilterSheet(
        onDismissRequest = onDismissRequest,
        activeCount = draftFilter.activeFilterCount,
        onReset = {
            draftType = SubjectType.UNKNOWN
            draftNsfw = true
            dateText = TextFieldValue()
            metaTagsText = TextFieldValue()
            tagsText = TextFieldValue()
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
                initialBody.copy(
                    sort = draftSort,
                    filter = draftFilter,
                ),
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
                selected = draftType,
                onSelect = { draftType = it },
            )
        }

        ZenFilterSection(title = stringResource(Res.string.zen_filter_sort)) {
            ZenFilterChipGroup(
                options = sortOptions,
                selected = draftSort,
                onSelect = { draftSort = it },
            )
        }

        ZenFilterToggleRow(
            label = stringResource(Res.string.zen_nsfw_filter),
            checked = draftNsfw,
            onCheckedChange = { draftNsfw = it },
        )

        val minYear = SubjectFilterRange.DEFAULT_MIN_YEAR
        val thisYear = currentYear()
        val maxYear = thisYear + 1
        val dateTokens = remember(dateText.text) { dateText.text.splitValue().orEmpty() }
        val yearRange = remember(dateTokens, minYear, maxYear) {
            SubjectFilterRange.parseYearRange(dateTokens, minYear, maxYear)
        }
        ZenYearRangeSection(
            title = stringResource(Res.string.search_filter_date_title),
            startYear = yearRange.first,
            endYear = yearRange.last,
            minYear = minYear,
            maxYear = maxYear,
            currentYear = thisYear,
            onRangeChange = { start, end ->
                dateText = SubjectFilterRange.formatDateRangeTokens(start, end, minYear, maxYear)
                    .orEmpty()
                    .joinToString(" ")
                    .asTextFieldValue()
            },
        )

        val ratingTokens = remember(ratingText.text) { ratingText.text.splitValue().orEmpty() }
        val ratingRange = remember(ratingTokens) { SubjectFilterRange.parseRatingRange(ratingTokens) }
        ZenScoreRangeSection(
            title = stringResource(Res.string.search_filter_score_title),
            startScore = ratingRange.start,
            endScore = ratingRange.endInclusive,
            onRangeChange = { start, end ->
                ratingText = SubjectFilterRange.formatRatingRangeTokens(start, end)
                    .orEmpty()
                    .joinToString(" ")
                    .asTextFieldValue()
            },
        )

        val rankTokens = remember(rankText.text) { rankText.text.splitValue().orEmpty() }
        val rankRange = remember(rankTokens) { SubjectFilterRange.parseRankStopRange(rankTokens) }
        ZenRankRangeSection(
            title = stringResource(Res.string.search_filter_rank_title),
            startIndex = rankRange.first,
            endIndex = rankRange.last,
            onRangeChange = { startIdx, endIdx ->
                rankText = SubjectFilterRange.formatRankRangeTokens(startIdx, endIdx)
                    .orEmpty()
                    .joinToString(" ")
                    .asTextFieldValue()
            },
        )

        SubjectAdvanceFilterTextField(
            modifier = Modifier.fillMaxWidth(),
            value = metaTagsText,
            onValueChange = { metaTagsText = it },
            title = stringResource(Res.string.search_filter_public_tag_title),
            hint = stringResource(Res.string.search_filter_public_tag_hint),
            description = stringResource(Res.string.search_filter_public_tag_desc),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
        )

        SubjectAdvanceFilterTextField(
            modifier = Modifier.fillMaxWidth(),
            value = tagsText,
            onValueChange = { tagsText = it },
            title = stringResource(Res.string.search_filter_tag_title),
            hint = stringResource(Res.string.search_filter_tag_hint),
            description = stringResource(Res.string.search_filter_tag_desc),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
        )

        ZenFilterCollapsibleSection(
            title = stringResource(Res.string.zen_filter_advanced),
            initiallyExpanded = false,
        ) {
            SubjectAdvanceFilterTextField(
                modifier = Modifier.fillMaxWidth(),
                value = dateText,
                onValueChange = { dateText = it },
                title = stringResource(Res.string.search_filter_date_title),
                hint = stringResource(Res.string.search_filter_date_hint),
                description = stringResource(Res.string.search_filter_date_desc),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            )
            SubjectAdvanceFilterTextField(
                modifier = Modifier.fillMaxWidth(),
                value = rankText,
                onValueChange = { rankText = it },
                title = stringResource(Res.string.search_filter_rank_title),
                hint = stringResource(Res.string.search_filter_rank_hint),
                description = stringResource(Res.string.search_filter_rank_desc),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
            )
            SubjectAdvanceFilterTextField(
                modifier = Modifier.fillMaxWidth(),
                value = ratingText,
                onValueChange = { ratingText = it },
                title = stringResource(Res.string.search_filter_score_title),
                hint = stringResource(Res.string.search_filter_score_hint),
                description = stringResource(Res.string.search_filter_score_desc),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
            )
        }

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
 * 将选中的 [SubjectType] 映射为搜索请求体中的类型筛选列表。
 *
 * 选中 [SubjectType.UNKNOWN]（全部）时返回 `null`，以在序列化请求时省略 `filter.type` 字段。
 *
 * @param selectedType 选中的条目类型，取值见 [SubjectType]
 */
internal fun mapSubjectTypeToSearchFilter(
    @SubjectType selectedType: Int,
): SerializeList<Int>? = if (selectedType != SubjectType.UNKNOWN) {
    persistentListOf(selectedType)
} else {
    null
}

/**
 * 构造清空全部搜索筛选条件后的默认筛选对象（全部条目类型且允许 NSFW）。
 */
internal fun clearAllSearchFilters(): SubjectSearchBody.SubjectSearchFilter =
    SubjectSearchBody.SubjectSearchFilter(
        type = null,
        nsfw = true,
    )

/**
 * 将当前 [SubjectSearchBody.SubjectSearchFilter] 转换为工具栏展示的活跃筛选胶囊列表。
 *
 * @param filter 当前搜索筛选条件
 */
@Composable
private fun rememberSearchActiveFilters(
    filter: SubjectSearchBody.SubjectSearchFilter,
): SerializeList<ComposeZenActiveFilter> {
    val typeLabel = filter.type
        ?.takeIf { it.isNotEmpty() }
        ?.map { stringResource(SubjectType.string(it)) }
        ?.joinToString(" / ")
    val datePrefix = stringResource(Res.string.global_date)
    val rankPrefix = stringResource(Res.string.global_rank_no)
    val scorePrefix = stringResource(Res.string.global_score)
    val nsfwLabel = stringResource(Res.string.zen_nsfw_filter)

    return remember(filter, typeLabel, datePrefix, rankPrefix, scorePrefix, nsfwLabel) {
        buildSearchActiveFilters(
            filter = filter,
            typeLabel = typeLabel,
            datePrefix = datePrefix,
            rankPrefix = rankPrefix,
            scorePrefix = scorePrefix,
            nsfwLabel = nsfwLabel,
        )
    }
}

/**
 * 根据已解析的本地化文案，构建工具栏活跃筛选胶囊列表。
 *
 * @param filter 当前搜索筛选条件
 * @param typeLabel 已解析的条目类型展示文案，为空时表示未限定类型
 * @param datePrefix 日期前缀文案
 * @param rankPrefix 排名前缀文案
 * @param scorePrefix 评分前缀文案
 * @param nsfwLabel NSFW 筛选文案
 */
internal fun buildSearchActiveFilters(
    filter: SubjectSearchBody.SubjectSearchFilter,
    typeLabel: String?,
    datePrefix: String,
    rankPrefix: String,
    scorePrefix: String,
    nsfwLabel: String,
): SerializeList<ComposeZenActiveFilter> = buildList {
    if (!filter.type.isNullOrEmpty() && !typeLabel.isNullOrBlank()) {
        add(ComposeZenActiveFilter(SEARCH_FILTER_KEY_TYPE, typeLabel))
    }
    if (!filter.date.isNullOrEmpty()) {
        add(ComposeZenActiveFilter(SEARCH_FILTER_KEY_DATE, "$datePrefix ${filter.date.orEmpty().joinToString(" ")}"))
    }
    filter.tags.orEmpty().forEach { tag ->
        add(ComposeZenActiveFilter("$SEARCH_FILTER_KEY_TAG_PREFIX$tag", "#$tag"))
    }
    filter.metaTags.orEmpty().forEach { tag ->
        add(ComposeZenActiveFilter("$SEARCH_FILTER_KEY_META_PREFIX$tag", tag))
    }
    if (!filter.rank.isNullOrEmpty()) {
        add(ComposeZenActiveFilter(SEARCH_FILTER_KEY_RANK, "$rankPrefix ${filter.rank.orEmpty().joinToString(" ")}"))
    }
    if (!filter.rating.isNullOrEmpty()) {
        add(ComposeZenActiveFilter(SEARCH_FILTER_KEY_RATING, "$scorePrefix ${filter.rating.orEmpty().joinToString(" ")}"))
    }
    if (!filter.nsfw) {
        add(ComposeZenActiveFilter(SEARCH_FILTER_KEY_NSFW, "-$nsfwLabel"))
    }
}.toPersistentList()

/**
 * 按胶囊标识移除对应的单个搜索筛选条件。
 *
 * @param filter 当前搜索筛选条件
 * @param key 待移除胶囊的唯一标识
 */
internal fun removeSearchFilterByKey(
    filter: SubjectSearchBody.SubjectSearchFilter,
    key: String,
): SubjectSearchBody.SubjectSearchFilter = when {
    key == SEARCH_FILTER_KEY_TYPE -> filter.copy(type = null)
    key == SEARCH_FILTER_KEY_DATE -> filter.copy(date = null)
    key == SEARCH_FILTER_KEY_RANK -> filter.copy(rank = null)
    key == SEARCH_FILTER_KEY_RATING -> filter.copy(rating = null)
    key == SEARCH_FILTER_KEY_NSFW -> filter.copy(nsfw = true)
    key.startsWith(SEARCH_FILTER_KEY_TAG_PREFIX) -> {
        val target = key.removePrefix(SEARCH_FILTER_KEY_TAG_PREFIX)
        val remaining = filter.tags.orEmpty().filterNot { it == target }.toPersistentList()
        filter.copy(tags = remaining.takeIf { it.isNotEmpty() })
    }
    key.startsWith(SEARCH_FILTER_KEY_META_PREFIX) -> {
        val target = key.removePrefix(SEARCH_FILTER_KEY_META_PREFIX)
        val remaining = filter.metaTags.orEmpty().filterNot { it == target }.toPersistentList()
        filter.copy(metaTags = remaining.takeIf { it.isNotEmpty() })
    }
    else -> filter
}
