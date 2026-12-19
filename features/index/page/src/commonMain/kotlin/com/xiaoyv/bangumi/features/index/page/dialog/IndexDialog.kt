package com.xiaoyv.bangumi.features.index.page.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.index_collect_to_my_catalog
import com.xiaoyv.bangumi.core_resource.resources.index_create_title
import com.xiaoyv.bangumi.core_resource.resources.index_dialog_comment_hint
import com.xiaoyv.bangumi.core_resource.resources.index_dialog_comment_label
import com.xiaoyv.bangumi.core_resource.resources.index_dialog_empty_tip
import com.xiaoyv.bangumi.shared.data.model.request.bgm.IndexCreateParam
import com.xiaoyv.bangumi.shared.ui.component.dialog.sheet.BottomSheetDialog
import com.xiaoyv.bangumi.shared.ui.component.dialog.sheet.BottomSheetDialogState
import com.xiaoyv.bangumi.shared.ui.component.layout.state.StateLayout
import com.xiaoyv.bangumi.shared.ui.component.scroll.rememberScrollUpLazyListState
import com.xiaoyv.bangumi.shared.ui.kts.collectBaseSideEffect
import com.xiaoyv.bangumi.shared.ui.theme.ContentMargin
import com.xiaoyv.bangumi.shared.ui.theme.ContentMarginHalf
import com.xiaoyv.bangumi.shared.ui.view.index.IndexDialogItem
import com.xiaoyv.bangumi.shared.ui.view.index.IndexEditDialog
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState

/**
 * 收集条目/人物/角色至用户目录的底部弹窗。
 *
 * @param state 底部弹窗状态
 * @param target 待收集目标参数
 */
@Composable
fun IndexDialog(
    state: BottomSheetDialogState,
    target: IndexCreateParam,
) {
    BottomSheetDialog(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 120.dp),
        state = state,
        contentWindowInsets = { WindowInsets() },
    ) {
        val viewModel = koinIndexDialogViewModel(param = target)
        val baseState by viewModel.collectAsState()
        var showCreateDialog by remember { mutableStateOf(false) }

        viewModel.collectBaseSideEffect {
            when (it) {
                IndexDialogSideEffect.OnSaveSuccess -> state.dismiss()
            }
        }

        if (showCreateDialog) {
            IndexEditDialog(
                dialogTitle = stringResource(Res.string.index_create_title),
                onDismiss = { showCreateDialog = false },
                onConfirm = { title, desc, isPrivate ->
                    showCreateDialog = false
                    viewModel.onEvent(
                        IndexDialogEvent.Action.OnCreateIndex(
                            title = title,
                            desc = desc,
                            isPrivate = isPrivate,
                        )
                    )
                },
            )
        }

        StateLayout(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            onRefresh = { loading -> viewModel.onEvent(IndexDialogEvent.Action.OnRefresh(loading)) },
            uiState = baseState,
        ) { dialogState ->
            IndexDialogContent(
                state = dialogState,
                target = target,
                onCreateClick = { showCreateDialog = true },
                onActionEvent = { viewModel.onEvent(it) }
            )
        }
    }
}

/**
 * 收集至目录弹窗主体内容。
 *
 * @param state 弹窗状态
 * @param target 待收集目标参数
 * @param onCreateClick 点击新建目录回调
 * @param onActionEvent 业务事件回调
 */
@Composable
fun IndexDialogContent(
    state: IndexDialogState,
    target: IndexCreateParam,
    onCreateClick: () -> Unit = {},
    onActionEvent: (IndexDialogEvent.Action) -> Unit,
) {
    var comment by remember(target.uniqueKey) { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        if (target.displayName.isNotBlank()) {
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
                text = target.displayName,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                textAlign = TextAlign.Center,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.index_collect_to_my_catalog),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextButton(onClick = onCreateClick) {
                Text(text = stringResource(Res.string.index_create_title))
            }
        }

        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .padding(bottom = ContentMarginHalf),
            value = comment,
            onValueChange = { comment = it },
            label = { Text(stringResource(Res.string.index_dialog_comment_label)) },
            placeholder = { Text(stringResource(Res.string.index_dialog_comment_hint)) },
            maxLines = 3,
            shape = MaterialTheme.shapes.medium,
        )

        if (state.indexList.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(ContentMargin),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ContentMargin, Alignment.CenterVertically),
            ) {
                Text(
                    text = stringResource(Res.string.index_dialog_empty_tip),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onCreateClick) {
                    Text(text = stringResource(Res.string.index_create_title))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = rememberScrollUpLazyListState(),
            ) {
                items(
                    items = state.indexList,
                    key = { it.id },
                    contentType = { "IndexDialogItem" },
                ) { item ->
                    IndexDialogItem(
                        modifier = Modifier.fillMaxWidth(),
                        item = item,
                        onClick = {
                            onActionEvent(
                                IndexDialogEvent.Action.OnSaveToCollection(
                                    indexId = item.id,
                                    comment = comment,
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
