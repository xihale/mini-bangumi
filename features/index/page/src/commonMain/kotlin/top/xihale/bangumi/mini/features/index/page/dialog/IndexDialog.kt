package top.xihale.bangumi.mini.features.index.page.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.orbitmvi.orbit.compose.collectAsState
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.index_collect_to_my_catalog
import top.xihale.bangumi.mini.core_resource.resources.index_create_title
import top.xihale.bangumi.mini.core_resource.resources.index_dialog_comment_hint
import top.xihale.bangumi.mini.core_resource.resources.index_dialog_comment_label
import top.xihale.bangumi.mini.core_resource.resources.index_dialog_empty_tip
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialog
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonLine
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.StateLayout
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.kts.collectBaseSideEffect
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.index.IndexDialogItem
import top.xihale.bangumi.mini.shared.ui.view.index.IndexEditDialog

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
                IndexDialogSideEffect.OnCreateIndexSuccess -> showCreateDialog = false
            }
        }

        if (showCreateDialog) {
            IndexEditDialog(
                dialogTitle = stringResource(Res.string.index_create_title),
                submitting = baseState.data.creatingIndex,
                onDismiss = {
                    if (!baseState.data.creatingIndex) {
                        showCreateDialog = false
                    }
                },
                onConfirm = { title, desc, isPrivate ->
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
            loadingContent = { IndexDialogSkeleton() },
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
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var comment by remember(target.uniqueKey) { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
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
            FilledTonalButton(
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf),
                onClick = onCreateClick,
            ) {
                Text(text = stringResource(Res.string.index_create_title))
            }
        }

        TextField(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .padding(bottom = ContentMarginHalf),
            value = comment,
            onValueChange = { comment = it },
            label = { Text(stringResource(Res.string.index_dialog_comment_label)) },
            placeholder = { Text(stringResource(Res.string.index_dialog_comment_hint)) },
            maxLines = 3,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            ),
            shape = MaterialTheme.shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
        )

        if (state.indexList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(bottom = zenContentBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                ZenEmptyState(
                    title = stringResource(Res.string.index_dialog_empty_tip),
                    actionText = stringResource(Res.string.index_create_title),
                    onAction = onCreateClick,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = rememberScrollUpLazyListState(),
                contentPadding = PaddingValues(bottom = zenContentBottomPadding()),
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

/**
 * 收集至目录底部弹窗静态骨架屏，匹配标题栏、备注输入框与目录列表结构。
 */
@Composable
private fun IndexDialogSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SkeletonLine(modifier = Modifier.weight(0.5f), height = 18.dp, fraction = 0.72f)
            SkeletonBox(
                modifier = Modifier.padding(start = ContentMargin).height(28.dp).fillMaxWidth(0.24f),
                shape = MaterialTheme.shapes.small,
            )
        }
        SkeletonBox(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin)
                .height(56.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        )
        Spacer(modifier = Modifier.height(ContentMarginHalf))
        SkeletonList(
            count = 6,
            showDivider = true,
            mediaSize = 44.dp,
            mediaShape = MaterialTheme.shapes.small,
            lineCount = 2,
            showTrailing = true,
        )
    }
}
