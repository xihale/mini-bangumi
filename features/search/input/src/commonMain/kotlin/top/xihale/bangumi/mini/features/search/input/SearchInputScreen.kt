package top.xihale.bangumi.mini.features.search.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_back
import top.xihale.bangumi.mini.core_resource.resources.global_clear
import top.xihale.bangumi.mini.core_resource.resources.global_empty_content
import top.xihale.bangumi.mini.core_resource.resources.global_search
import top.xihale.bangumi.mini.core_resource.resources.ic_action_arrow_back
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_delete
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.search_clear_history_confirm
import top.xihale.bangumi.mini.core_resource.resources.search_history
import top.xihale.bangumi.mini.features.search.input.business.SearchInputEvent
import top.xihale.bangumi.mini.features.search.input.business.SearchInputSideEffect
import top.xihale.bangumi.mini.features.search.input.business.SearchInputState
import top.xihale.bangumi.mini.features.search.input.business.SearchInputViewModel
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.utils.asTextFieldValue
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.BgmAlertDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.alert.rememberAlertDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonSectionHeader
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard

private const val CONTENT_TYPE_SUGGESTION = "Suggestion"
private const val CONTENT_TYPE_HISTORY = "History"

/**
 * 搜索输入页面路由入口。
 *
 * @param viewModel 搜索输入业务视图模型。
 * @param onNavUp 返回上一页回调。
 * @param onNavScreen 路由跳转回调。
 */
@Composable
fun SearchInputRoute(
    viewModel: SearchInputViewModel,
    onNavUp: () -> Unit,
    onNavScreen: (Screen) -> Unit,
) {
    val baseState by viewModel.collectAsState()
    val keyboardController = LocalSoftwareKeyboardController.current

    viewModel.collectBaseSideEffect {
        when (it) {
            is SearchInputSideEffect.OnSearchResult -> {
                keyboardController?.hide()
                onNavScreen(Screen.SearchResult(it.value))
            }
        }
    }

    SearchInputScreen(
        uiState = baseState,
        onActionEvent = viewModel::onEvent,
        onUiEvent = {
            when (it) {
                is SearchInputEvent.UI.OnNavUp -> onNavUp()
                is SearchInputEvent.UI.OnNavScreen -> onNavScreen(it.screen)
            }
        },
    )
}

/**
 * 搜索输入页面主体结构，顶部使用柔和胶囊搜索框。
 *
 * @param uiState 页面 UI 状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun SearchInputScreen(
    uiState: UiState<SearchInputState>,
    onUiEvent: (SearchInputEvent.UI) -> Unit,
    onActionEvent: (SearchInputEvent.Action) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                    .padding(horizontal = ContentMarginHalf, vertical = ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
            ) {
                IconButton(
                    onClick = { onUiEvent(SearchInputEvent.UI.OnNavUp) },
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_action_arrow_back),
                        contentDescription = stringResource(Res.string.global_back),
                    )
                }

                SearchInputBar(
                    modifier = Modifier.weight(1f),
                    state = uiState.data,
                    onActionEvent = onActionEvent,
                )

                IconButton(
                    onClick = { onActionEvent(SearchInputEvent.Action.OnSearch) },
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_action_search),
                        contentDescription = stringResource(Res.string.global_search),
                    )
                }
            }
        }
    ) {
        StateLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(it),
            onRefresh = { onActionEvent(SearchInputEvent.Action.OnRefresh(it)) },
            uiState = uiState,
            loadingContent = {
                Column(modifier = Modifier.fillMaxSize()) {
                    SkeletonSectionHeader(
                        titleWidth = 96.dp,
                        titleHeight = 22.dp,
                        showTrailing = true,
                        trailingWidth = 24.dp,
                        contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
                    )
                    SkeletonList(
                        count = 6,
                        showDivider = false,
                        showMedia = false,
                        lineCount = 1,
                        showTrailing = true,
                    )
                }
            },
        ) { state ->
            SearchInputScreenContent(state, onActionEvent)
        }
    }
}

/**
 * 搜索输入内容区：联想词列表、历史记录列表或友好的空状态引导。
 *
 * @param state 搜索输入状态。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun SearchInputScreenContent(
    state: SearchInputState,
    onActionEvent: (SearchInputEvent.Action) -> Unit,
) {
    when {
        state.suggestions.isNotEmpty() -> {
            val distinctSuggestions = remember(state.suggestions) { state.suggestions.distinct() }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = rememberScrollUpLazyListState(),
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMarginHalf,
                    bottom = zenContentBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                items(
                    items = distinctSuggestions,
                    key = { it },
                    contentType = { CONTENT_TYPE_SUGGESTION },
                ) { suggestion ->
                    ZenEditorialCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onActionEvent(SearchInputEvent.Action.OnQueryChange(suggestion.asTextFieldValue()))
                            onActionEvent(SearchInputEvent.Action.OnSearch)
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ContentMargin, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
                        ) {
                            Icon(
                                modifier = Modifier.size(18.dp),
                                imageVector = vectorResource(Res.drawable.ic_action_search),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = suggestion,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Normal,
                            )
                        }
                    }
                }
            }
        }

        state.histories.isNotEmpty() && state.query.text.isBlank() -> SearchInputHistory(
            state = state,
            onActionEvent = onActionEvent
        )

        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = zenContentBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                ZenEmptyState(
                    title = if (state.query.text.isBlank()) {
                        stringResource(Res.string.global_search)
                    } else {
                        stringResource(Res.string.global_empty_content)
                    },
                    icon = Res.drawable.ic_action_search,
                    actionText = null,
                )
            }
        }
    }
}

/**
 * 胶囊样式搜索输入框，带清空按钮。
 *
 * @param state 搜索输入状态。
 * @param onActionEvent 业务操作事件回调。
 * @param modifier 外部修饰符。
 */
@Composable
private fun SearchInputBar(
    modifier: Modifier = Modifier,
    state: SearchInputState,
    onActionEvent: (SearchInputEvent.Action) -> Unit,
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            modifier = Modifier
                .padding(start = ContentMarginHalf + 4.dp)
                .size(18.dp),
            imageVector = vectorResource(Res.drawable.ic_action_search),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BmgTextField(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = ContentMarginHalf, vertical = 10.dp),
            value = state.query,
            onValueChange = { onActionEvent(SearchInputEvent.Action.OnQueryChange(it)) },
            shape = MaterialTheme.shapes.medium,
            autoFocus = true,
            singleLine = true,
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onActionEvent(SearchInputEvent.Action.OnSearch) }),
            placeholder = {
                Text(
                    text = stringResource(Res.string.global_search),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
            ),
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        if (state.query.text.isNotEmpty()) {
            IconButton(
                modifier = Modifier.size(36.dp),
                onClick = { onActionEvent(SearchInputEvent.Action.OnQueryChange("".asTextFieldValue())) },
            ) {
                Icon(
                    modifier = Modifier.size(16.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_close),
                    contentDescription = stringResource(Res.string.global_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 搜索历史卡片列表，支持单条删除与一键清空。
 *
 * @param state 搜索输入状态。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
private fun SearchInputHistory(
    state: SearchInputState,
    onActionEvent: (SearchInputEvent.Action) -> Unit,
) {
    val clearHistoryDialogState = rememberAlertDialogState()

    BgmAlertDialog(
        state = clearHistoryDialogState,
        text = stringResource(Res.string.search_clear_history_confirm),
        onConfirm = { onActionEvent(SearchInputEvent.Action.OnClearHistory) },
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.search_history),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { clearHistoryDialogState.show() }) {
                Icon(
                    imageVector = vectorResource(Res.drawable.ic_action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = stringResource(Res.string.global_clear)
                )
            }
        }

        LazyColumn(
            state = rememberScrollUpLazyListState(),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                start = ContentMargin,
                end = ContentMargin,
                bottom = zenContentBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        ) {
            items(
                items = state.histories,
                key = { it },
                contentType = { CONTENT_TYPE_HISTORY },
            ) { keyword ->
                ZenEditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onActionEvent(SearchInputEvent.Action.OnQueryChange(keyword.asTextFieldValue()))
                        onActionEvent(SearchInputEvent.Action.OnSearch)
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = ContentMargin, end = ContentMarginHalf),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp),
                            text = keyword,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Normal,
                        )
                        IconButton(
                            onClick = {
                                onActionEvent(SearchInputEvent.Action.OnDeleteHistory(keyword))
                            },
                        ) {
                            Icon(
                                modifier = Modifier.size(18.dp),
                                imageVector = vectorResource(Res.drawable.ic_action_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = stringResource(Res.string.global_clear),
                            )
                        }
                    }
                }
            }
        }
    }
}

