package top.xihale.bangumi.mini.features.subject.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.mikan_kind
import top.xihale.bangumi.mini.core_resource.resources.search_filter_public_tag_title
import top.xihale.bangumi.mini.core_resource.resources.search_filter_rank_title
import top.xihale.bangumi.mini.core_resource.resources.search_filter_score_title
import top.xihale.bangumi.mini.core_resource.resources.search_filter_tag_title
import top.xihale.bangumi.mini.core_resource.resources.subject_browser_month_unit
import top.xihale.bangumi.mini.core_resource.resources.subject_browser_year_unit
import top.xihale.bangumi.mini.core_resource.resources.type_path_browser
import top.xihale.bangumi.mini.core_resource.resources.zen_date_sort_note
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_advanced
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_artbook
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_boardgame
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_drama_cn
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_drama_jp
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_drama_west
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_expansion
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_game
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_manga
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_movie
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_novel
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_performance
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_software
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_tv_series
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_cat_variety
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_category
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_custom_date
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_custom_expr_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_custom_expr_rating
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_custom_meta_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_display
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rank_presets_le
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_rating_gte
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_series
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_comment
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_rank
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_score
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_show_tags
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_sort
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_tag_add
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_tag_add_hint
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_tag_presets
import top.xihale.bangumi.mini.core_resource.resources.zen_filter_type
import top.xihale.bangumi.mini.core_resource.resources.zen_nsfw_filter
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserEvent
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserState
import top.xihale.bangumi.mini.features.subject.browser.business.SubjectBrowserViewModel
import top.xihale.bangumi.mini.features.subject.page.SubjectPageRoute
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.types.CollectionViewMode
import top.xihale.bangumi.mini.shared.core.types.SubjectCategory
import top.xihale.bangumi.mini.shared.core.types.SubjectSortBrowserType
import top.xihale.bangumi.mini.shared.core.types.SubjectTagsCategory
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.currentYear
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.shared.LocalHideNavIcon
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectBrowserBody
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.SubjectFilterRange
import top.xihale.bangumi.mini.shared.ui.component.bar.BgmTopAppBar
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.date.MonthPicker
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberEffectiveZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenScrollSource
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectBrowserSortTabs
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.kts.isExtraSmallScreen
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.splitValue
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenActiveFilter
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenOption
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterCollapsibleSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterScrollChipRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSegmentedChoiceRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterSheet
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterTextPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToggleRow
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterToolbar
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenFilterViewModeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenQuickDropdownPill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenRankRangeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenScoreRangeSection
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSelectablePill
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectDetailedSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectGridSkeletonCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalSkeletonItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenYearRangeSection

private const val FILTER_KEY_DATE = "date"
private const val FILTER_KEY_CAT = "cat"
private const val FILTER_KEY_SERIES = "series"
private const val FILTER_KEY_TAGS_CAT = "tagsCat"
private const val FILTER_KEY_RANK = "rank"
private const val FILTER_KEY_RATING = "rating"
private const val FILTER_KEY_NSFW = "nsfw"
private const val FILTER_KEY_TAG_PREFIX = "tag:"
private const val FILTER_KEY_META_TAG_PREFIX = "meta:"

private val RankPresets = persistentListOf(100, 500, 1000, 2500)
private val RatingPresets = persistentListOf(9, 8, 7, 6)
private val YearPresets = persistentListOf(2026, 2025, 2024, 2023, 2022)
private val AnimePresetTags = persistentListOf("原创", "漫改", "轻改", "科幻", "悬疑", "日常", "恋爱", "治愈", "校园", "战斗", "喜剧")
private val BookPresetTags = persistentListOf("漫画", "轻小说", "科幻", "悬疑", "恋爱", "治愈", "校园", "百合")
private val GamePresetTags = persistentListOf("RPG", "AVG", "GAL", "独立", "剧情", "悬疑", "科幻", "策略")
private val RealPresetTags = persistentListOf("日剧", "悬疑", "科幻", "喜剧", "剧情", "犯罪", "纪录片")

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
    val zenScope = rememberEffectiveZenChromeState(enabled = currentSettings().ui.zenMode)

    CompositionLocalProvider(LocalZenChromeState provides zenScope.state) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .zenScrollSource(zenScope),
            topBar = {
                ZenCollapsibleHeader(state = zenScope.state) {
                    BgmTopAppBar(
                title = uiState.data.run {
                    buildString {
                        if (title.isNotBlank()) {
                            append(title)
                        } else {
                            append(stringResource(Res.string.type_path_browser))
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
            }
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

    val quickSortOptions = subjectBrowserSortTabs.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type.toString(), label = label)
    }.toPersistentList()

    val quickTypeOptions = TabTokens.subjectTypeTabs.map { tab ->
        val label = tab.label?.let { stringResource(it) } ?: tab.labelText
        ComposeZenOption(value = tab.type, label = label)
    }.toPersistentList()

    Column(modifier = Modifier.fillMaxSize()) {
        ZenCollapsibleHeader(preserveStatusBarInset = false) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ZenFilterToolbar(
                    viewMode = state.viewMode,
                    onViewModeChange = { nextMode ->
                        onActionEvent(SubjectBrowserEvent.Action.OnUpdateViewMode(nextMode))
                    },
                    searchEnabled = false,
                    activeFilterCount = activeFilters.size,
                    onFilterClick = { showFilterSheet = true },
                    leadingContent = {
                        ZenQuickDropdownPill(
                            options = quickTypeOptions,
                            selected = body.subjectType,
                            showChevron = false,
                            onSelect = { newType ->
                                onActionEvent(
                                    SubjectBrowserEvent.Action.OnUpdateBrowserSubjectParam(
                                        body.copy(
                                            subjectType = newType,
                                            cat = 0,
                                            series = if (newType == SubjectType.BOOK) body.series else false,
                                        )
                                    )
                                )
                            },
                        )
                        if (!body.hideSortFilter) {
                            ZenQuickDropdownPill(
                                options = quickSortOptions,
                                selected = body.sort,
                                showChevron = false,
                                onSelect = { nextSort ->
                                    if (nextSort != body.sort) {
                                        onActionEvent(
                                            SubjectBrowserEvent.Action.OnUpdateBrowserSubjectParam(body.copy(sort = nextSort))
                                        )
                                    }
                                },
                            )
                        }
                    },
                    sortLabel = "",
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
                            yearEnd = 0,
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
            }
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

    var tagDraft by remember(state) { mutableStateOf("") }
    var metaTagsText by remember(state) {
        mutableStateOf(initialBody.metaTags.joinToString(" "))
    }
    var rankText by remember(state) {
        mutableStateOf(initialBody.rankFilter.joinToString(" "))
    }
    var ratingText by remember(state) {
        mutableStateOf(initialBody.ratingFilter.joinToString(" "))
    }

    val draftWithTexts = remember(draftBody, metaTagsText, rankText, ratingText) {
        draftBody.copy(
            metaTags = metaTagsText.splitValue() ?: persistentListOf(),
            rankFilter = rankText.splitValue() ?: persistentListOf(),
            ratingFilter = ratingText.splitValue() ?: persistentListOf(),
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
    val categoryOptions = rememberBrowserCategoryOptions(draftBody.subjectType)
    val presetTags = remember(draftBody.subjectType) {
        when (draftBody.subjectType) {
            SubjectType.BOOK -> BookPresetTags
            SubjectType.GAME -> GamePresetTags
            SubjectType.REAL -> RealPresetTags
            SubjectType.MUSIC -> persistentListOf()
            else -> AnimePresetTags
        }
    }

    val addTagTokens: () -> Unit = {
        val tokens = tagDraft.splitValue()
        if (!tokens.isNullOrEmpty()) {
            val merged = (draftBody.tags + tokens).distinct().toPersistentList()
            draftBody = draftBody.copy(tags = merged)
            tagDraft = ""
        }
    }

    val hasAdvancedActive = rankText.isNotBlank() ||
        ratingText.isNotBlank() ||
        metaTagsText.isNotBlank() ||
        draftBody.series ||
        !draftBody.includeNsfw

    ZenFilterSheet(
        onDismissRequest = onDismissRequest,
        activeCount = draftActiveCount,
        onReset = {
            draftBody = draftBody.copy(
                cat = 0,
                series = false,
                year = 0,
                yearEnd = 0,
                month = 0,
                tags = persistentListOf(),
                metaTags = persistentListOf(),
                rankFilter = persistentListOf(),
                ratingFilter = persistentListOf(),
                includeNsfw = true,
                tagsCat = null,
            )
            tagDraft = ""
            metaTagsText = ""
            rankText = ""
            ratingText = ""
            draftViewMode = CollectionViewMode.MINIMAL
            draftShowRank = true
            draftShowScore = true
            draftShowDate = true
            draftShowComment = true
            draftShowTags = false
        },
        onApply = {
            val pendingTokens = tagDraft.splitValue()
            val finalBody = if (!pendingTokens.isNullOrEmpty()) {
                draftWithTexts.copy(tags = (draftWithTexts.tags + pendingTokens).distinct().toPersistentList())
            } else {
                draftWithTexts
            }
            onApply(
                finalBody,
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
            ZenFilterScrollChipRow(
                options = typeOptions,
                selected = draftBody.subjectType,
                onSelect = { newType ->
                    draftBody = draftBody.copy(
                        subjectType = newType,
                        cat = 0,
                        series = if (newType == SubjectType.BOOK) draftBody.series else false,
                    )
                },
            )
        }

        if (categoryOptions.size > 1) {
            ZenFilterSection(title = stringResource(Res.string.zen_filter_category)) {
                ZenFilterScrollChipRow(
                    options = categoryOptions,
                    selected = draftBody.cat,
                    onSelect = { draftBody = draftBody.copy(cat = it) },
                )
            }
        }

        if (!draftBody.hideSortFilter) {
            ZenFilterSection(title = stringResource(Res.string.zen_filter_sort)) {
                ZenFilterScrollChipRow(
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
            val minYear = SubjectFilterRange.DEFAULT_MIN_YEAR
            val thisYear = currentYear()
            val maxYear = thisYear + 1
            val currentStart = if (draftBody.year > 0) draftBody.year.coerceIn(minYear, maxYear) else minYear
            val currentEnd = when {
                draftBody.year <= 0 -> maxYear
                draftBody.yearEnd > draftBody.year -> draftBody.yearEnd.coerceIn(currentStart, maxYear)
                else -> currentStart
            }
            val yearPickerDialogState = rememberAlertDialogState()
            MonthPicker(
                dialogState = yearPickerDialogState,
                currentMonth = draftBody.month,
                currentYear = if (draftBody.year > 0) draftBody.year else thisYear,
                onConfirm = { year, month ->
                    draftBody = draftBody.copy(year = year, yearEnd = 0, month = month)
                },
            )
            ZenYearRangeSection(
                title = stringResource(Res.string.global_date),
                startYear = currentStart,
                endYear = currentEnd,
                minYear = minYear,
                maxYear = maxYear,
                currentYear = thisYear,
                month = draftBody.month,
                onOpenMonthPicker = { yearPickerDialogState.show() },
                onRangeChange = { start, end ->
                    draftBody = when {
                        start <= minYear && end >= maxYear -> draftBody.copy(year = 0, yearEnd = 0, month = 0)
                        start == end -> draftBody.copy(
                            year = start,
                            yearEnd = 0,
                            month = if (draftBody.year == start) draftBody.month else 0,
                        )
                        else -> draftBody.copy(year = start, yearEnd = end, month = 0)
                    }
                },
            )
        }

        val ratingTokens = remember(ratingText) { ratingText.splitValue().orEmpty() }
        val ratingRange = remember(ratingTokens) { SubjectFilterRange.parseRatingRange(ratingTokens) }
        ZenScoreRangeSection(
            title = stringResource(Res.string.search_filter_score_title),
            startScore = ratingRange.start,
            endScore = ratingRange.endInclusive,
            onRangeChange = { start, end ->
                ratingText = SubjectFilterRange.formatRatingRangeTokens(start, end).orEmpty().joinToString(" ")
            },
        )

        val rankTokens = remember(rankText) { rankText.splitValue().orEmpty() }
        val rankRange = remember(rankTokens) { SubjectFilterRange.parseRankStopRange(rankTokens) }
        ZenRankRangeSection(
            title = stringResource(Res.string.search_filter_rank_title),
            startIndex = rankRange.first,
            endIndex = rankRange.last,
            onRangeChange = { startIdx, endIdx ->
                rankText = SubjectFilterRange.formatRankRangeTokens(startIdx, endIdx).orEmpty().joinToString(" ")
            },
        )

        ZenFilterSection(title = stringResource(Res.string.search_filter_tag_title)) {
            ZenFilterSegmentedChoiceRow(
                options = tagsCatOptions,
                selected = draftBody.tagsCat,
                onSelect = { draftBody = draftBody.copy(tagsCat = it) },
            )

            if (draftBody.tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
                ) {
                    draftBody.tags.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable {
                                    draftBody = draftBody.copy(
                                        tags = draftBody.tags.filterNot { it == tag }.toPersistentList()
                                    )
                                }
                                .padding(start = ContentMarginHalf + 2.dp, end = ContentMarginHalf),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                            )
                            Icon(
                                modifier = Modifier.size(13.dp),
                                imageVector = vectorResource(Res.drawable.ic_action_close),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            ZenFilterTextPill(
                value = tagDraft,
                onValueChange = { next ->
                    if (next.endsWith(" ")) {
                        val tokens = next.splitValue()
                        if (!tokens.isNullOrEmpty()) {
                            draftBody = draftBody.copy(tags = (draftBody.tags + tokens).distinct().toPersistentList())
                        }
                        tagDraft = ""
                    } else {
                        tagDraft = next
                    }
                },
                placeholder = stringResource(Res.string.zen_filter_tag_add_hint),
                onImeAction = addTagTokens,
                trailingLabel = stringResource(Res.string.zen_filter_tag_add),
                onTrailingClick = addTagTokens,
            )

            if (presetTags.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.zen_filter_tag_presets),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                ) {
                    presetTags.forEach { tag ->
                        val selected = draftBody.tags.contains(tag)
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    }
                                )
                                .clickable {
                                    val next = if (selected) {
                                        draftBody.tags.filterNot { it == tag }
                                    } else {
                                        draftBody.tags + tag
                                    }
                                    draftBody = draftBody.copy(tags = next.toPersistentList())
                                }
                                .padding(horizontal = ContentMarginHalf + 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        ZenFilterCollapsibleSection(
            title = stringResource(Res.string.zen_filter_advanced),
            initiallyExpanded = hasAdvancedActive,
        ) {
            ZenFilterTextPill(
                value = rankText,
                onValueChange = { rankText = it },
                placeholder = stringResource(Res.string.zen_filter_custom_expr_rank),
            )
            ZenFilterTextPill(
                value = ratingText,
                onValueChange = { ratingText = it },
                placeholder = stringResource(Res.string.zen_filter_custom_expr_rating),
            )
            ZenFilterTextPill(
                value = metaTagsText,
                onValueChange = { metaTagsText = it },
                placeholder = stringResource(Res.string.zen_filter_custom_meta_tags),
            )
            if (draftBody.subjectType == SubjectType.BOOK) {
                ZenFilterToggleRow(
                    label = "${stringResource(Res.string.global_book)} · ${stringResource(Res.string.zen_filter_series)}",
                    checked = draftBody.series,
                    onCheckedChange = { draftBody = draftBody.copy(series = it) },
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
}

/**
 * 筛选面板内的年份快捷胶囊行，末尾附带“自选年月…”触发按钮。
 *
 * @param year 已选年份，0 表示不限
 * @param month 已选月份，0 表示不限
 * @param onSelectYear 点击预设年份回调
 * @param onOpenPicker 点击自定义年月回调
 */
@Composable
private fun BrowserYearQuickRow(
    year: Int,
    month: Int,
    onSelectYear: (Int) -> Unit,
    onOpenPicker: () -> Unit,
) {
    val hasCustomDate = (year > 0 && !YearPresets.contains(year)) || month > 0
    val customLabel = if (hasCustomDate) {
        buildString {
            if (year > 0) append("$year${stringResource(Res.string.subject_browser_year_unit)}")
            if (month > 0) append("$month${stringResource(Res.string.subject_browser_month_unit)}")
        }
    } else {
        stringResource(Res.string.zen_filter_custom_date)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val allSelected = year == 0 && month == 0
        BrowserDateChip(
            label = stringResource(Res.string.global_all),
            selected = allSelected,
            onClick = { onSelectYear(0) },
        )
        YearPresets.forEach { presetYear ->
            BrowserDateChip(
                label = presetYear.toString(),
                selected = year == presetYear && month == 0,
                onClick = { onSelectYear(presetYear) },
            )
        }
        BrowserDateChip(
            label = customLabel,
            selected = hasCustomDate,
            onClick = onOpenPicker,
        )
    }
}

/**
 * 浏览器筛选面板中的年份/自定义日期胶囊按钮。
 *
 * @param label 显示文案。
 * @param selected 是否处于选中态。
 * @param onClick 点击回调。
 */
@Composable
private fun BrowserDateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ZenSelectablePill(
        label = label,
        selected = selected,
        onClick = onClick,
        useTabularNums = true,
    )
}

/**
 * 按条目类型生成可视化子分类选项（直接映射 [SubjectCategory]），告别手填数字 ID。
 *
 * @param subjectType 条目类型，见 [SubjectType]
 */
@Composable
private fun rememberBrowserCategoryOptions(
    @SubjectType subjectType: Int,
): SerializeList<ComposeZenOption<Int>> {
    val all = stringResource(Res.string.global_all)
    val manga = stringResource(Res.string.zen_filter_cat_manga)
    val novel = stringResource(Res.string.zen_filter_cat_novel)
    val artbook = stringResource(Res.string.zen_filter_cat_artbook)
    val game = stringResource(Res.string.zen_filter_cat_game)
    val software = stringResource(Res.string.zen_filter_cat_software)
    val expansion = stringResource(Res.string.zen_filter_cat_expansion)
    val boardgame = stringResource(Res.string.zen_filter_cat_boardgame)
    val dramaJp = stringResource(Res.string.zen_filter_cat_drama_jp)
    val dramaWest = stringResource(Res.string.zen_filter_cat_drama_west)
    val dramaCn = stringResource(Res.string.zen_filter_cat_drama_cn)
    val tvSeries = stringResource(Res.string.zen_filter_cat_tv_series)
    val movie = stringResource(Res.string.zen_filter_cat_movie)
    val performance = stringResource(Res.string.zen_filter_cat_performance)
    val variety = stringResource(Res.string.zen_filter_cat_variety)

    return remember(subjectType, all, manga, novel, artbook, game, software, expansion, boardgame, dramaJp, dramaWest, dramaCn, tvSeries, movie, performance, variety) {
        when (subjectType) {
            SubjectType.ANIME -> persistentListOf(
                ComposeZenOption(0, all),
                ComposeZenOption(SubjectCategory.SubjectAnimeCategory.TV.value, "TV"),
                ComposeZenOption(SubjectCategory.SubjectAnimeCategory.OVA.value, "OVA"),
                ComposeZenOption(SubjectCategory.SubjectAnimeCategory.MOVIE.value, movie),
                ComposeZenOption(SubjectCategory.SubjectAnimeCategory.WEB.value, "WEB"),
            )
            SubjectType.BOOK -> persistentListOf(
                ComposeZenOption(0, all),
                ComposeZenOption(SubjectCategory.SubjectBookCategory.MANGA.value, manga),
                ComposeZenOption(SubjectCategory.SubjectBookCategory.NOVEL.value, novel),
                ComposeZenOption(SubjectCategory.SubjectBookCategory.ARTBOOK.value, artbook),
            )
            SubjectType.GAME -> persistentListOf(
                ComposeZenOption(0, all),
                ComposeZenOption(SubjectCategory.SubjectGameCategory.GAME.value, game),
                ComposeZenOption(SubjectCategory.SubjectGameCategory.SOFTWARE.value, software),
                ComposeZenOption(SubjectCategory.SubjectGameCategory.EXPANSION.value, expansion),
                ComposeZenOption(SubjectCategory.SubjectGameCategory.BOARDGAME.value, boardgame),
            )
            SubjectType.REAL -> persistentListOf(
                ComposeZenOption(0, all),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.JAPANESE_DRAMA.value, dramaJp),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.WESTERN_DRAMA.value, dramaWest),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.CHINESE_DRAMA.value, dramaCn),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.TV_SERIES.value, tvSeries),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.MOVIE.value, movie),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.PERFORMANCE.value, performance),
                ComposeZenOption(SubjectCategory.SubjectRealCategory.VARIETY.value, variety),
            )
            else -> persistentListOf(ComposeZenOption(0, all))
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
    val yearUnit = stringResource(Res.string.subject_browser_year_unit)
    val monthUnit = stringResource(Res.string.subject_browser_month_unit)
    val allDateLabel = when {
        body.year > 0 && body.yearEnd > body.year -> "${body.year}–${body.yearEnd}$yearUnit"
        body.year > 0 || body.month > 0 -> buildString {
            if (body.year > 0) append("${body.year}$yearUnit")
            if (body.month > 0) append("${body.month}$monthUnit")
        }
        else -> ""
    }
    val catPrefix = stringResource(Res.string.mikan_kind)
    val bookLabel = stringResource(Res.string.global_book)
    val rankPrefix = stringResource(Res.string.global_rank_no)
    val scorePrefix = stringResource(Res.string.global_score)
    val nsfwLabel = stringResource(Res.string.zen_nsfw_filter)
    val publicTagLabel = stringResource(Res.string.search_filter_public_tag_title)
    val userTagLabel = stringResource(Res.string.search_filter_tag_title)
    val seriesLabel = stringResource(Res.string.zen_filter_series)

    val catOptions = rememberBrowserCategoryOptions(body.subjectType)
    val catLabel = remember(catOptions, body.cat, catPrefix) {
        catOptions.firstOrNull { it.value == body.cat }?.label ?: "$catPrefix ${body.cat}"
    }

    return remember(
        body,
        allDateLabel,
        catLabel,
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
                add(ComposeZenActiveFilter(FILTER_KEY_CAT, catLabel))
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
    key == FILTER_KEY_DATE -> body.copy(year = 0, yearEnd = 0, month = 0)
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
