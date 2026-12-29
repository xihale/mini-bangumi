package top.xihale.bangumi.mini.shared.ui.component.dialog.subject

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_clear
import top.xihale.bangumi.mini.core_resource.resources.global_load_error
import top.xihale.bangumi.mini.core_resource.resources.global_loading
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_search
import top.xihale.bangumi.mini.core_resource.resources.publish_add_subject_hint
import top.xihale.bangumi.mini.core_resource.resources.publish_search_subject_empty_desc
import top.xihale.bangumi.mini.core_resource.resources.publish_search_subject_empty_title
import top.xihale.bangumi.mini.core_resource.resources.publish_search_subject_idle_desc
import top.xihale.bangumi.mini.core_resource.resources.publish_search_subject_idle_title
import top.xihale.bangumi.mini.core_resource.resources.publish_search_subject_retry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenErrorState
import top.xihale.bangumi.mini.shared.ui.component.text.BmgTextField
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalItem

private const val CONTENT_TYPE_SEARCH_SUBJECT = "SearchSubjectItem"

/**
 * 搜索并选择条目的半屏弹窗。
 *
 * @param state 弹窗显示状态
 * @param key 同一页面内弹窗实例的稳定标识
 * @param onSelectSubject 选中条目的回调
 */
@Composable
fun SearchSubjectDialog(
    state: BottomSheetDialogState = rememberSheetDialogState(skipPartiallyExpanded = false),
    key: String = "search-subject-dialog",
    onSelectSubject: (ComposeSubject) -> Unit,
) {
    if (state.showing) {
        val viewModel = koinViewModel<SearchSubjectDialogViewModel>(key = key)
        val uiState by viewModel.collectAsState()

        viewModel.collectBaseSideEffect {

        }

        BottomSheetDialog(state = state) {
            SearchSubjectDialogContent(
                state = uiState.data,
                onQueryChange = { viewModel.onEvent(SearchSubjectDialogEvent.OnQueryChange(it)) },
                onSearch = { viewModel.onEvent(SearchSubjectDialogEvent.OnSearch) },
                onClear = { viewModel.onEvent(SearchSubjectDialogEvent.OnClear) },
                onRetry = { viewModel.onEvent(SearchSubjectDialogEvent.OnRetry) },
                onSelectSubject = { subject ->
                    onSelectSubject(subject)
                    state.dismiss()
                },
            )
        }
    }
}

/**
 * 条目搜索弹窗的内容。
 *
 * @param state 当前搜索状态
 * @param onQueryChange 搜索词变化回调
 * @param onSearch 点击键盘搜索动作回调
 * @param onClear 清空搜索输入回调
 * @param onRetry 搜索失败后重试回调
 * @param onSelectSubject 选中条目的回调
 */
@Composable
fun SearchSubjectDialogContent(
    state: SearchSubjectDialogState,
    onQueryChange: (TextFieldValue) -> Unit,
    onSearch: () -> Unit = {},
    onClear: () -> Unit = { onQueryChange(TextFieldValue()) },
    onRetry: () -> Unit = onSearch,
    onSelectSubject: (ComposeSubject) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        SearchSubjectInputBar(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            query = state.query,
            focusRequester = focusRequester,
            onQueryChange = onQueryChange,
            onSearch = onSearch,
            onClear = onClear,
        )

        if (state.status is SearchSubjectDialogStatus.Loading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin)
                    .height(2.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
        }

        SearchSubjectDialogBody(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = state,
            onRetry = onRetry,
            onSelectSubject = { subject ->
                onClear()
                onSelectSubject(subject)
            },
        )

        LaunchedEffect(Unit) {
            if (state.query.text.isBlank()) focusRequester.requestFocus()
        }
    }
}

/**
 * 弹窗顶部的圆角搜索输入框，支持键盘搜索动作与清空按钮。
 *
 * @param query 当前输入文本与光标状态
 * @param focusRequester 焦点控制器
 * @param onQueryChange 文本变化回调
 * @param onSearch 键盘搜索提交回调
 * @param onClear 清空输入回调
 * @param modifier 外部修饰符
 */
@Composable
private fun SearchSubjectInputBar(
    query: TextFieldValue,
    focusRequester: FocusRequester,
    onQueryChange: (TextFieldValue) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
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
            value = query,
            onValueChange = onQueryChange,
            focusRequester = focusRequester,
            shape = MaterialTheme.shapes.medium,
            singleLine = true,
            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            placeholder = {
                Text(
                    text = stringResource(Res.string.publish_add_subject_hint),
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
        if (query.text.isNotEmpty()) {
            IconButton(
                modifier = Modifier.size(36.dp),
                onClick = onClear,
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
 * 根据当前搜索状态展示引导态、加载态、空结果态、错误重试卡片或条目列表。
 *
 * @param state 当前搜索状态
 * @param onRetry 重试搜索回调
 * @param onSelectSubject 选中条目回调
 * @param modifier 外部修饰符
 */
@Composable
private fun SearchSubjectDialogBody(
    state: SearchSubjectDialogState,
    onRetry: () -> Unit,
    onSelectSubject: (ComposeSubject) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (val status = state.status) {
        SearchSubjectDialogStatus.Idle -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center,
            ) {
                ZenEmptyState(
                    title = stringResource(Res.string.publish_search_subject_idle_title),
                    subtitle = stringResource(Res.string.publish_search_subject_idle_desc),
                    icon = Res.drawable.ic_action_search,
                    actionText = null,
                )
            }
        }

        SearchSubjectDialogStatus.Loading -> {
            if (state.subjects.isEmpty()) {
                Box(
                    modifier = modifier,
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                        )
                        Text(
                            text = stringResource(Res.string.global_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                SearchSubjectResultList(
                    modifier = modifier,
                    subjects = state.subjects,
                    onSelectSubject = onSelectSubject,
                )
            }
        }

        is SearchSubjectDialogStatus.Empty -> {
            Box(
                modifier = modifier,
                contentAlignment = Alignment.Center,
            ) {
                ZenEmptyState(
                    title = stringResource(Res.string.publish_search_subject_empty_title, status.keyword),
                    subtitle = stringResource(Res.string.publish_search_subject_empty_desc),
                    icon = Res.drawable.ic_action_search,
                    actionText = null,
                )
            }
        }

        is SearchSubjectDialogStatus.Error -> {
            Box(
                modifier = modifier.padding(ContentMargin),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    ZenErrorState(
                        title = stringResource(Res.string.global_load_error),
                        message = status.error.asString(),
                        actionText = stringResource(Res.string.publish_search_subject_retry),
                        onRetry = onRetry,
                    )
                }
            }
        }

        SearchSubjectDialogStatus.Success -> {
            SearchSubjectResultList(
                modifier = modifier,
                subjects = state.subjects,
                onSelectSubject = onSelectSubject,
            )
        }
    }
}

/**
 * 条目搜索结果列表，包含底部安全间距以避让输入法与系统导航栏。
 *
 * @param subjects 搜索结果条目列表
 * @param onSelectSubject 选中条目回调
 * @param modifier 外部修饰符
 */
@Composable
private fun SearchSubjectResultList(
    subjects: List<ComposeSubject>,
    onSelectSubject: (ComposeSubject) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            top = ContentMarginHalf,
            bottom = ContentMargin * 2,
        ),
    ) {
        itemsIndexed(
            items = subjects,
            key = { index, subject -> if (subject.id > 0L) subject.id else "empty-$index" },
            contentType = { _, _ -> CONTENT_TYPE_SEARCH_SUBJECT },
        ) { _, subject ->
            ZenSubjectMinimalItem(
                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                subject = subject,
                displayOptions = ComposeZenSubjectDisplayOptions.BrowseDefault,
                onClick = { onSelectSubject(subject) },
                onLongClick = {},
            )
        }
    }
}
