package top.xihale.bangumi.mini.features.community.common

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply

/**
 * 讨论区顶层楼层的排序方式。
 */
@Immutable
enum class CommunityCommentSortOrder {
    /**
     * 按时间正序排列（从 1 楼开始）。
     */
    OldestFirst,

    /**
     * 按时间倒序排列（最新楼层优先）。
     */
    NewestFirst,
}

/**
 * 讨论区楼层筛选模式。
 */
@Immutable
enum class CommunityCommentFilter {
    /**
     * 显示全部楼层。
     */
    All,

    /**
     * 仅保留楼主发帖或参与子回复的楼层。
     */
    Op,

    /**
     * 仅保留当前登录用户发帖或参与子回复的楼层。
     */
    Me,

    /**
     * 仅保留包含贴贴表情（含子回复贴贴）的楼层。
     */
    Liked,
}

/**
 * 讨论区吸顶头部控制栏的排序与筛选状态。
 *
 * @param sortOrder 顶层楼层排序方式，默认正序。
 * @param filter 当前选中的楼层筛选模式，默认全部。
 */
@Immutable
data class CommunityCommentControlState(
    val sortOrder: CommunityCommentSortOrder = CommunityCommentSortOrder.OldestFirst,
    val filter: CommunityCommentFilter = CommunityCommentFilter.All,
) {
    /**
     * 在正序与倒序之间切换排序状态。
     *
     * @return 更新排序方式后的控制状态。
     */
    fun toggleSortOrder(): CommunityCommentControlState = copy(
        sortOrder = when (sortOrder) {
            CommunityCommentSortOrder.OldestFirst -> CommunityCommentSortOrder.NewestFirst
            CommunityCommentSortOrder.NewestFirst -> CommunityCommentSortOrder.OldestFirst
        },
    )

    /**
     * 切换当前楼层筛选模式。
     *
     * @param nextFilter 目标筛选模式。
     * @return 更新筛选模式后的控制状态。
     */
    fun selectFilter(nextFilter: CommunityCommentFilter): CommunityCommentControlState =
        if (filter == nextFilter) this else copy(filter = nextFilter)

    /**
     * 将筛选模式重置为全部楼层。
     *
     * @return 重置筛选后的控制状态。
     */
    fun resetFilter(): CommunityCommentControlState = selectFilter(CommunityCommentFilter.All)
}

/**
 * 讨论区评论经过筛选与排序后的客户端视图投影结果。
 *
 * @param visibleComments 当前可见的顶层楼层列表（子回复保持原始时间正序）。
 * @param totalFloorCount 原始顶层楼层总数。
 * @param availableFilters 当前页面支持显示的筛选芯片列表。
 * @param filterCounts 每个可用筛选模式对应的匹配楼层数。
 * @param effectiveFilter 实际生效的筛选模式（若选中项不可用则回退为 [CommunityCommentFilter.All]）。
 * @param floorToItemIndex 1-based 原始楼层号到 `LazyColumn` 扁平项下标的精确映射。
 */
@Immutable
data class CommunityCommentProjection(
    val visibleComments: ImmutableList<ComposeReply>,
    val totalFloorCount: Int,
    val availableFilters: ImmutableList<CommunityCommentFilter>,
    val filterCounts: ImmutableMap<CommunityCommentFilter, Int>,
    val effectiveFilter: CommunityCommentFilter,
    val floorToItemIndex: ImmutableMap<Int, Int>,
)

/**
 * 单个顶层楼层在一次完整递归扫描中预计算出的元数据摘要。
 *
 * @param floorNumber 1-based 原始楼层号。
 * @param reply 顶层楼层评论节点。
 * @param itemCount 该楼层在 `LazyColumn` 中占据的总项数（含顶层与所有嵌套子回复）。
 * @param hasOp 该楼层或其任意嵌套子回复是否包含楼主发言。
 * @param hasMe 该楼层或其任意嵌套子回复是否包含当前登录用户发言。
 * @param hasReaction 该楼层或其任意嵌套子回复是否包含贴贴表情。
 */
@Immutable
data class CommunityCommentFloorSummary(
    val floorNumber: Int,
    val reply: ComposeReply,
    val itemCount: Int,
    val hasOp: Boolean,
    val hasMe: Boolean,
    val hasReaction: Boolean,
)

/**
 * 讨论区评论树的单次遍历预计算索引，供排序与筛选投影复用而无需再次递归子回复。
 *
 * @param floors 按原始时间正序排列的顶层楼层摘要列表。
 * @param totalReplyCount 评论树中的全部回复节点总数（含顶层与所有嵌套子回复）。
 * @param availableFilters 当前页面支持显示的筛选芯片列表。
 * @param filterCounts 每个可用筛选模式对应的匹配楼层数。
 */
@Immutable
data class CommunityCommentIndex(
    val floors: ImmutableList<CommunityCommentFloorSummary>,
    val totalReplyCount: Int,
    val availableFilters: ImmutableList<CommunityCommentFilter>,
    val filterCounts: ImmutableMap<CommunityCommentFilter, Int>,
)

/**
 * 通过单次递归遍历构建评论树索引，一次性计算总回复数、可用筛选芯片、筛选计数以及每个顶层楼层的摘要元数据。
 *
 * @param comments 原始顶层楼层评论列表（正序）。
 * @param authorUsername 帖子或日志作者用户名；为空或空白时不展示“只看楼主”芯片。
 * @param currentUsername 当前登录用户名；为空或空白时不展示“只看自己”芯片。
 * @param supportsReactions 当前页面是否支持贴贴反应；为 `false` 时不展示“有贴贴”芯片。
 * @return 构建完成的不可变 [CommunityCommentIndex]。
 */
fun buildCommunityCommentIndex(
    comments: List<ComposeReply>,
    authorUsername: String? = null,
    currentUsername: String = "",
    supportsReactions: Boolean = true,
): CommunityCommentIndex = buildCommunityCommentIndexInternal(
    comments = comments,
    authorUsername = authorUsername,
    currentUsername = currentUsername,
    supportsReactions = supportsReactions,
    onVisitNode = null,
)

internal fun buildCommunityCommentIndexInternal(
    comments: List<ComposeReply>,
    authorUsername: String? = null,
    currentUsername: String = "",
    supportsReactions: Boolean = true,
    onVisitNode: ((ComposeReply) -> Unit)? = null,
): CommunityCommentIndex {
    val normalizedAuthor = authorUsername?.trim().orEmpty()
    val normalizedCurrentUser = currentUsername.trim()
    val trackOp = normalizedAuthor.isNotEmpty()
    val trackMe = normalizedCurrentUser.isNotEmpty()

    val availableFilters = buildList {
        add(CommunityCommentFilter.All)
        if (trackOp) {
            add(CommunityCommentFilter.Op)
        }
        if (trackMe) {
            add(CommunityCommentFilter.Me)
        }
        if (supportsReactions) {
            add(CommunityCommentFilter.Liked)
        }
    }.toImmutableList()

    var totalReplyCount = 0
    var opFloorCount = 0
    var meFloorCount = 0
    var likedFloorCount = 0

    val floors = buildList<CommunityCommentFloorSummary>(comments.size) {
        comments.forEachIndexed { index, reply ->
            var itemCount = 0
            var hasOp = false
            var hasMe = false
            var hasReaction = false

            fun scan(node: ComposeReply) {
                onVisitNode?.invoke(node)
                itemCount++
                if (trackOp && !hasOp && node.user.username == normalizedAuthor) {
                    hasOp = true
                }
                if (trackMe && !hasMe && node.user.username == normalizedCurrentUser) {
                    hasMe = true
                }
                if (supportsReactions && !hasReaction && node.reactions.isNotEmpty()) {
                    hasReaction = true
                }
                val children = node.replies
                for (i in 0 until children.size) {
                    scan(children[i])
                }
            }

            scan(reply)

            totalReplyCount += itemCount
            if (hasOp) opFloorCount++
            if (hasMe) meFloorCount++
            if (hasReaction) likedFloorCount++

            add(
                CommunityCommentFloorSummary(
                    floorNumber = index + 1,
                    reply = reply,
                    itemCount = itemCount,
                    hasOp = hasOp,
                    hasMe = hasMe,
                    hasReaction = hasReaction,
                ),
            )
        }
    }.toImmutableList()

    val filterCounts = LinkedHashMap<CommunityCommentFilter, Int>(availableFilters.size)
    filterCounts[CommunityCommentFilter.All] = comments.size
    if (trackOp) {
        filterCounts[CommunityCommentFilter.Op] = opFloorCount
    }
    if (trackMe) {
        filterCounts[CommunityCommentFilter.Me] = meFloorCount
    }
    if (supportsReactions) {
        filterCounts[CommunityCommentFilter.Liked] = likedFloorCount
    }

    return CommunityCommentIndex(
        floors = floors,
        totalReplyCount = totalReplyCount,
        availableFilters = availableFilters,
        filterCounts = filterCounts.toImmutableMap(),
    )
}

/**
 * 基于已构建的 [CommunityCommentIndex] 派生排序与筛选后的 [CommunityCommentProjection]，
 * 仅扫描顶层楼层摘要而不递归嵌套子回复。
 *
 * @param index 预计算的评论树索引。
 * @param state 当前排序与筛选控制状态。
 * @param headerItemCount 评论列表之前在 `LazyColumn` 中占据的头部项数量（含 `stickyHeader`）。
 * @return 计算完成的 [CommunityCommentProjection]。
 */
fun projectCommunityComments(
    index: CommunityCommentIndex,
    state: CommunityCommentControlState,
    headerItemCount: Int = 0,
): CommunityCommentProjection {
    val effectiveFilter = if (state.filter in index.availableFilters) {
        state.filter
    } else {
        CommunityCommentFilter.All
    }

    val filteredFloors = when (effectiveFilter) {
        CommunityCommentFilter.All -> index.floors
        CommunityCommentFilter.Op -> index.floors.filter { it.hasOp }
        CommunityCommentFilter.Me -> index.floors.filter { it.hasMe }
        CommunityCommentFilter.Liked -> index.floors.filter { it.hasReaction }
    }

    val orderedFloors = when (state.sortOrder) {
        CommunityCommentSortOrder.OldestFirst -> filteredFloors
        CommunityCommentSortOrder.NewestFirst -> filteredFloors.asReversed()
    }

    val visibleComments = ArrayList<ComposeReply>(orderedFloors.size)
    val floorToItemIndex = LinkedHashMap<Int, Int>(orderedFloors.size)
    var runningIndex = headerItemCount.coerceAtLeast(0)
    for (i in 0 until orderedFloors.size) {
        val entry = orderedFloors[i]
        visibleComments.add(entry.reply)
        floorToItemIndex[entry.floorNumber] = runningIndex
        runningIndex += entry.itemCount
    }

    return CommunityCommentProjection(
        visibleComments = visibleComments.toImmutableList(),
        totalFloorCount = index.floors.size,
        availableFilters = index.availableFilters,
        filterCounts = index.filterCounts,
        effectiveFilter = effectiveFilter,
        floorToItemIndex = floorToItemIndex.toImmutableMap(),
    )
}

/**
 * 根据当前排序、筛选与页面能力，计算客户端可见楼层、各筛选实时计数以及楼层到 `LazyColumn` 下标的映射。
 *
 * 顶层楼层按 [CommunityCommentControlState.sortOrder] 排列，而每个楼层内部的嵌套 [ComposeReply.replies]
 * 始终保持原始时间正序以维持上下文可读性。
 *
 * @param comments 原始顶层楼层评论列表（正序）。
 * @param state 当前排序与筛选控制状态。
 * @param authorUsername 帖子或日志作者用户名；为空或空白时不展示“只看楼主”芯片。
 * @param currentUsername 当前登录用户名；为空或空白时不展示“只看自己”芯片。
 * @param supportsReactions 当前页面是否支持贴贴反应；为 `false` 时不展示“有贴贴”芯片。
 * @param headerItemCount 评论列表之前在 `LazyColumn` 中占据的头部项数量（含 `stickyHeader`）。
 * @return 计算完成的 [CommunityCommentProjection]。
 */
fun buildCommunityCommentProjection(
    comments: List<ComposeReply>,
    state: CommunityCommentControlState,
    authorUsername: String? = null,
    currentUsername: String = "",
    supportsReactions: Boolean = true,
    headerItemCount: Int = 0,
): CommunityCommentProjection {
    val index = buildCommunityCommentIndex(
        comments = comments,
        authorUsername = authorUsername,
        currentUsername = currentUsername,
        supportsReactions = supportsReactions,
    )
    return projectCommunityComments(
        index = index,
        state = state,
        headerItemCount = headerItemCount,
    )
}

/**
 * 校验用户输入的楼层号字符串是否处于 `1..totalFloorCount` 有效范围内。
 *
 * @param input 用户输入的文本。
 * @param totalFloorCount 当前主题的顶层楼层总数。
 * @return 合法时返回对应的 1-based 楼层号；否则返回 `null`。
 */
fun parseValidFloorNumber(
    input: String,
    totalFloorCount: Int,
): Int? {
    if (totalFloorCount <= 0) return null
    val floor = input.trim().toIntOrNull() ?: return null
    return floor.takeIf { it in 1..totalFloorCount }
}

/**
 * 根据吸顶评论控制栏的实测像素高度，计算跳楼滚动应传入 `LazyListState.animateScrollToItem` 的 `scrollOffset`。
 *
 * 返回负值以将目标评论条目定位在吸顶控制栏正下方，避免标题与首行内容被遮挡。
 *
 * @param stickyHeaderHeightPx 吸顶控制栏的实测高度（像素）。
 * @return 供 `animateScrollToItem` 使用的垂直滚动偏移量（非正整数像素）。
 */
fun communityFloorJumpScrollOffset(stickyHeaderHeightPx: Int): Int {
    return -stickyHeaderHeightPx.coerceAtLeast(0)
}
