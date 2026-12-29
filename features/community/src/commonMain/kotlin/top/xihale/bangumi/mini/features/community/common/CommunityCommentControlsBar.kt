package top.xihale.bangumi.mini.features.community.common

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.community_comment_count
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_all
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_count_fmt
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_empty
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_liked
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_me
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_op
import top.xihale.bangumi.mini.core_resource.resources.community_comment_filter_reset
import top.xihale.bangumi.mini.core_resource.resources.community_comment_jump_floor_cd
import top.xihale.bangumi.mini.core_resource.resources.community_comment_jump_floor_error
import top.xihale.bangumi.mini.core_resource.resources.community_comment_jump_floor_hint
import top.xihale.bangumi.mini.core_resource.resources.community_comment_jump_floor_title
import top.xihale.bangumi.mini.core_resource.resources.community_comment_sort_newest
import top.xihale.bangumi.mini.core_resource.resources.community_comment_sort_oldest
import top.xihale.bangumi.mini.core_resource.resources.community_comment_sort_toggle_cd
import top.xihale.bangumi.mini.core_resource.resources.global_cancel
import top.xihale.bangumi.mini.core_resource.resources.global_confirm
import top.xihale.bangumi.mini.core_resource.resources.ic_action_floor_jump
import top.xihale.bangumi.mini.core_resource.resources.ic_action_swap_vert
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums

/**
 * 社区讨论详情页共享吸顶评论控制栏，展示回复总数、正倒序切换按钮、跳楼按钮以及可横向滚动的实时计数筛选芯片。
 *
 * @param totalReplyCount 评论总数（用于标题展示）。
 * @param controlState 当前排序与筛选状态。
 * @param projection 经过筛选与排序投影后的楼层数据与实时计数。
 * @param onToggleSort 点击切换正序/倒序的回调。
 * @param onSelectFilter 点击切换筛选芯片的回调。
 * @param onOpenFloorJump 点击打开楼层跳转弹窗的回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun CommunityCommentControlsBar(
    totalReplyCount: Int,
    controlState: CommunityCommentControlState,
    projection: CommunityCommentProjection,
    onToggleSort: () -> Unit,
    onSelectFilter: (CommunityCommentFilter) -> Unit,
    onOpenFloorJump: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isReversed = controlState.sortOrder == CommunityCommentSortOrder.NewestFirst
    val sortLabel = stringResource(
        if (isReversed) Res.string.community_comment_sort_newest else Res.string.community_comment_sort_oldest,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            Text(
                modifier = Modifier.weight(1f),
                text = stringResource(Res.string.community_comment_count, totalReplyCount),
                style = MaterialTheme.typography.titleMedium.tabularNums(),
                color = MaterialTheme.colorScheme.onSurface,
            )

            IconButton(
                modifier = Modifier.size(36.dp),
                onClick = onToggleSort,
            ) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_swap_vert),
                    contentDescription = stringResource(Res.string.community_comment_sort_toggle_cd, sortLabel),
                    tint = if (isReversed) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            IconButton(
                modifier = Modifier.size(36.dp),
                enabled = projection.totalFloorCount > 0,
                onClick = onOpenFloorJump,
            ) {
                Icon(
                    modifier = Modifier.size(20.dp),
                    imageVector = vectorResource(Res.drawable.ic_action_floor_jump),
                    contentDescription = stringResource(Res.string.community_comment_jump_floor_cd),
                    tint = if (projection.totalFloorCount > 0) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    },
                )
            }
        }

        if (projection.availableFilters.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                projection.availableFilters.forEach { filter ->
                    val label = stringResource(filter.labelRes())
                    val count = projection.filterCounts[filter] ?: 0
                    FilterChip(
                        selected = projection.effectiveFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = {
                            Text(
                                text = stringResource(Res.string.community_comment_filter_count_fmt, label, count),
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                            )
                        },
                    )
                }
            }
        }
    }
}

/**
 * 楼层跳转输入弹窗，校验 1-based 楼层号范围并回调给列表执行平滑滚动。
 *
 * @param totalFloorCount 当前主题的顶层楼层总数。
 * @param onDismiss 关闭弹窗回调。
 * @param onConfirmFloor 确认跳转目标楼层号（1-based）的回调。
 */
@Composable
fun CommunityFloorJumpDialog(
    totalFloorCount: Int,
    onDismiss: () -> Unit,
    onConfirmFloor: (Int) -> Unit,
) {
    var input by remember(totalFloorCount) { mutableStateOf("") }
    val validFloor = parseValidFloorNumber(input, totalFloorCount)
    val showError = input.isNotBlank() && validFloor == null

    val submit: () -> Unit = {
        if (validFloor != null) {
            onConfirmFloor(validFloor)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.community_comment_jump_floor_title))
        },
        text = {
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = input,
                onValueChange = { raw ->
                    input = raw.filter { it.isDigit() }
                },
                singleLine = true,
                isError = showError,
                label = {
                    Text(text = stringResource(Res.string.community_comment_jump_floor_hint, totalFloorCount))
                },
                supportingText = if (showError) {
                    {
                        Text(
                            text = stringResource(Res.string.community_comment_jump_floor_error, totalFloorCount),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = { submit() },
                ),
            )
        },
        confirmButton = {
            TextButton(
                enabled = validFloor != null,
                onClick = submit,
            ) {
                Text(text = stringResource(Res.string.global_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.global_cancel))
            }
        },
    )
}

/**
 * 当前筛选条件无匹配楼层时的空态提示，附带一键重置回全部回复的按钮。
 *
 * @param onResetFilter 点击重置筛选条件的回调。
 * @param modifier 外部修饰符。
 */
@Composable
fun CommunityFilteredEmptyCommentTip(
    onResetFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = ContentMargin * 2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        Text(
            text = stringResource(Res.string.community_comment_filter_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = onResetFilter) {
            Text(text = stringResource(Res.string.community_comment_filter_reset))
        }
    }
}

private fun CommunityCommentFilter.labelRes() = when (this) {
    CommunityCommentFilter.All -> Res.string.community_comment_filter_all
    CommunityCommentFilter.Op -> Res.string.community_comment_filter_op
    CommunityCommentFilter.Me -> Res.string.community_comment_filter_me
    CommunityCommentFilter.Liked -> Res.string.community_comment_filter_liked
}
