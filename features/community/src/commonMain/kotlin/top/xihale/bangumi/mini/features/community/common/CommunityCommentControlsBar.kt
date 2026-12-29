package top.xihale.bangumi.mini.features.community.common

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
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
 * 社区讨论区楼层跳转控制器，统一维护吸顶 [CommunityCommentControlsBar] 的动态像素高度测量、
 * 跳转弹窗显隐状态以及筛选重置后的延迟跳楼队列。
 *
 * @param listState 目标评论列表的滚动状态。
 * @param coroutineScope 执行平滑滚动动画的协程作用域。
 */
@Stable
class CommunityFloorJumpController(
    private val listState: LazyListState,
    private val coroutineScope: CoroutineScope,
) {
    /**
     * 楼层跳转输入弹窗是否处于展示状态。
     */
    var showDialog by mutableStateOf(false)
        private set

    /**
     * 当前吸顶 [CommunityCommentControlsBar] 的实测高度（像素）。
     */
    var stickyHeaderHeightPx by mutableIntStateOf(0)
        private set

    /**
     * 因当前筛选条件隐藏目标楼层而延迟至重置筛选后执行的楼层号。
     */
    internal var pendingJumpFloor by mutableStateOf<Int?>(null)
        private set

    /**
     * 打开楼层跳转弹窗。
     */
    fun openDialog() {
        showDialog = true
    }

    /**
     * 关闭楼层跳转弹窗。
     */
    fun dismissDialog() {
        showDialog = false
    }

    /**
     * 更新吸顶评论控制栏的实测像素高度。
     *
     * @param heightPx 控制栏最新布局高度（像素）。
     */
    fun updateStickyHeaderHeight(heightPx: Int) {
        stickyHeaderHeightPx = heightPx.coerceAtLeast(0)
    }

    /**
     * 为吸顶 [CommunityCommentControlsBar] 附加尺寸测量修饰符，动态记录其渲染高度供跳楼滚动偏移使用。
     *
     * @return 附带 `onSizeChanged` 高度上报的 [Modifier]。
     */
    fun stickyHeaderModifier(): Modifier = Modifier.onSizeChanged { size ->
        updateStickyHeaderHeight(size.height)
    }

    /**
     * 确认跳转到指定 1-based 楼层；若该楼层被当前筛选隐藏，则先重置筛选并在下次投影更新后自动滚动。
     *
     * @param floor 用户确认的 1-based 目标楼层号。
     * @param projection 当前评论列表投影。
     * @param onResetFilter 当目标楼层不可见时用于重置筛选状态的回调。
     */
    fun confirmFloor(
        floor: Int,
        projection: CommunityCommentProjection,
        onResetFilter: () -> Unit,
    ) {
        showDialog = false
        val targetIndex = projection.floorToItemIndex[floor]
        if (targetIndex != null) {
            scrollToItem(targetIndex)
        } else if (floor in 1..projection.totalFloorCount) {
            onResetFilter()
            pendingJumpFloor = floor
        }
    }

    /**
     * 消费并执行筛选重置后的待跳转楼层滚动。
     *
     * @param projection 最新的评论列表投影。
     */
    internal suspend fun consumePendingJump(projection: CommunityCommentProjection) {
        val targetFloor = pendingJumpFloor ?: return
        val targetIndex = projection.floorToItemIndex[targetFloor] ?: return
        pendingJumpFloor = null
        listState.animateScrollToItem(
            index = targetIndex,
            scrollOffset = communityFloorJumpScrollOffset(stickyHeaderHeightPx),
        )
    }

    private fun scrollToItem(targetIndex: Int) {
        coroutineScope.launch {
            listState.animateScrollToItem(
                index = targetIndex,
                scrollOffset = communityFloorJumpScrollOffset(stickyHeaderHeightPx),
            )
        }
    }
}

/**
 * 创建并绑定社区讨论区楼层跳转控制器，自动处理吸顶控制栏高度补偿滚动、
 * 筛选重置后的延迟跳楼以及楼层输入弹窗展示。
 *
 * @param listState 评论列表的 [LazyListState]。
 * @param projection 当前评论列表投影。
 * @param onResetFilter 当目标楼层被当前筛选隐藏时用于重置筛选条件的回调。
 * @return 已绑定副作用与弹窗的 [CommunityFloorJumpController]。
 */
@Composable
fun rememberCommunityFloorJumpController(
    listState: LazyListState,
    projection: CommunityCommentProjection,
    onResetFilter: () -> Unit,
): CommunityFloorJumpController {
    val coroutineScope = rememberCoroutineScope()
    val controller = remember(listState, coroutineScope) {
        CommunityFloorJumpController(
            listState = listState,
            coroutineScope = coroutineScope,
        )
    }

    LaunchedEffect(controller.pendingJumpFloor, projection) {
        controller.consumePendingJump(projection)
    }

    if (controller.showDialog) {
        CommunityFloorJumpDialog(
            totalFloorCount = projection.totalFloorCount,
            onDismiss = controller::dismissDialog,
            onConfirmFloor = { floor ->
                controller.confirmFloor(
                    floor = floor,
                    projection = projection,
                    onResetFilter = onResetFilter,
                )
            },
        )
    }

    return controller
}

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
