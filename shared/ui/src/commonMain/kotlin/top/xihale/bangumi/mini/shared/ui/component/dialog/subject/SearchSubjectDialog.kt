package top.xihale.bangumi.mini.shared.ui.component.dialog.subject

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.publish_add_subject_hint
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.zen.ComposeZenSubjectDisplayOptions
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSubjectMinimalItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.orbitmvi.orbit.compose.collectAsState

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
 * @param onSelectSubject 选中条目的回调
 */
@Composable
fun SearchSubjectDialogContent(
    state: SearchSubjectDialogState,
    onQueryChange: (TextFieldValue) -> Unit,
    onSelectSubject: (ComposeSubject) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val focusRequester = remember { FocusRequester() }

        TextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(ContentMargin)
                .focusRequester(focusRequester),
            value = state.query,
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
            placeholder = { Text(stringResource(Res.string.publish_add_subject_hint)) },
            onValueChange = onQueryChange,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            itemsIndexed(
                items = state.subjects,
                key = { index, subject -> if (subject.id > 0L) subject.id else "empty-$index" },
                contentType = { _, _ -> CONTENT_TYPE_SEARCH_SUBJECT },
            ) { _, subject ->
                ZenSubjectMinimalItem(
                    contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                    subject = subject,
                    displayOptions = ComposeZenSubjectDisplayOptions.BrowseDefault,
                    onClick = {
                        onQueryChange(TextFieldValue())
                        onSelectSubject(subject)
                    },
                    onLongClick = {},
                )
            }
        }

        LaunchedEffect(Unit) {
            if (state.query.text.isBlank()) focusRequester.requestFocus()
        }
    }
}
