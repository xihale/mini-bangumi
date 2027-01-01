package top.xihale.bangumi.mini.shared.ui.view.episode

import androidx.annotation.IntRange
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Grid
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.episode_action_done
import top.xihale.bangumi.mini.core_resource.resources.episode_action_drop
import top.xihale.bangumi.mini.core_resource.resources.episode_action_remove
import top.xihale.bangumi.mini.core_resource.resources.episode_action_skip_to
import top.xihale.bangumi.mini.core_resource.resources.episode_action_wish
import top.xihale.bangumi.mini.core_resource.resources.global_all
import top.xihale.bangumi.mini.core_resource.resources.global_hide
import top.xihale.bangumi.mini.core_resource.resources.global_topic
import top.xihale.bangumi.mini.core_resource.resources.ic_action_close
import top.xihale.bangumi.mini.core_resource.resources.ic_action_delete_sweep
import top.xihale.bangumi.mini.core_resource.resources.ic_action_done
import top.xihale.bangumi.mini.core_resource.resources.ic_action_done_all
import top.xihale.bangumi.mini.core_resource.resources.ic_action_favorite_border
import top.xihale.bangumi.mini.core_resource.resources.ic_action_tag
import top.xihale.bangumi.mini.core_resource.resources.ic_action_undo
import top.xihale.bangumi.mini.shared.core.types.CollectionEpisodeType
import top.xihale.bangumi.mini.shared.core.types.EpisodeActionMenu
import top.xihale.bangumi.mini.shared.core.types.EpisodeType
import top.xihale.bangumi.mini.shared.core.utils.formatDate
import top.xihale.bangumi.mini.shared.core.utils.localDayBounds
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.findNextToWatchEpisodeKey
import top.xihale.bangumi.mini.shared.data.model.response.bgm.grouped
import top.xihale.bangumi.mini.shared.ui.component.button.episodeCollectionButtonColors
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmGridPager
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.LocalReducedMotion
import top.xihale.bangumi.mini.shared.ui.theme.PreviewColumn
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.time.Clock

private fun tab(@EpisodeActionMenu action: Int, label: StringResource) = ComposeTextTab(action, label = label)

private val episodeNumberAutoSize = TextAutoSize.StepBased(
    minFontSize = 6.sp,
    maxFontSize = 12.sp,
    stepSize = 0.5.sp,
)

private val episodeBadgeAutoSize = TextAutoSize.StepBased(
    minFontSize = 6.sp,
    maxFontSize = 11.sp,
    stepSize = 0.5.sp,
)

val episodeOptions: Map<Int, ImmutableList<ComposeTextTab<Int>>> =
    mapOf(
        CollectionEpisodeType.UNKNOWN to persistentListOf(
            tab(EpisodeActionMenu.DONE, Res.string.episode_action_done),
            tab(EpisodeActionMenu.SKIP_TO, Res.string.episode_action_skip_to),
            tab(EpisodeActionMenu.WISH, Res.string.episode_action_wish),
            tab(EpisodeActionMenu.DROP, Res.string.episode_action_drop),
        ),
        CollectionEpisodeType.WISH to persistentListOf(
            tab(EpisodeActionMenu.DONE, Res.string.episode_action_done),
            tab(EpisodeActionMenu.SKIP_TO, Res.string.episode_action_skip_to),
            tab(EpisodeActionMenu.DROP, Res.string.episode_action_drop),
            tab(EpisodeActionMenu.REMOVE, Res.string.episode_action_remove),
        ),
        CollectionEpisodeType.DONE to persistentListOf(
            tab(EpisodeActionMenu.DONE, Res.string.episode_action_done),
            tab(EpisodeActionMenu.WISH, Res.string.episode_action_wish),
            tab(EpisodeActionMenu.DROP, Res.string.episode_action_drop),
            tab(EpisodeActionMenu.REMOVE, Res.string.episode_action_remove),
        ),
        CollectionEpisodeType.DROPPED to persistentListOf(
            tab(EpisodeActionMenu.DONE, Res.string.episode_action_done),
            tab(EpisodeActionMenu.SKIP_TO, Res.string.episode_action_skip_to),
            tab(EpisodeActionMenu.WISH, Res.string.episode_action_wish),
            tab(EpisodeActionMenu.REMOVE, Res.string.episode_action_remove),
        ),
    )

private const val DEFAULT_COLLAPSED_ROWS = 5

/**
 * 表示调用方未显式传入 `nextToWatchKey` 的哨兵值，用于区分「未提供（需组件内部扫描）」与「已预计算且结果为 `null`」。
 */
const val UNSPECIFIED_NEXT_TO_WATCH_KEY = "\u0000__UNSPECIFIED__"

private data class EpisodeAirTimeSnapshot(
    val nowMillis: Long,
    val dayStartMillis: Long,
    val nextDayStartMillis: Long,
)

/**
 * 判断剧集网格展开或折叠时是否应启用容器尺寸动画。
 *
 * @param reducedMotion 当前是否启用减弱动态效果。
 */
internal fun shouldAnimateEpisodeGridSize(reducedMotion: Boolean): Boolean = !reducedMotion

/**
 * 解析剧集格子下一话高亮边框的目标颜色。
 *
 * @param isNextToWatch 当前格子是否为下一话待看剧集。
 * @param primaryColor 当前主题主色。
 */
internal fun resolveEpisodeCellBorderColor(
    isNextToWatch: Boolean,
    primaryColor: Color,
): Color = primaryColor.copy(alpha = if (isNextToWatch) 0.55f else 0f)

/**
 * 剧集网格组件。
 *
 * 当剧集数量超过 [collapsedRows] 行时，默认仅渲染靠近当前观看进度的窗口区间，
 * 避免长篇番剧在列表卡片内一次性组合大量单元格导致滚动卡顿，并提供展开/收起按钮查看全部剧集。
 *
 * @param episodes 剧集列表
 * @param modifier 外部修饰符
 * @param minItemSize 单个格子的最小边长
 * @param maxRows 展开后允许显示的最大行数
 * @param verticalSpacing 纵向间距
 * @param horizontalSpacing 横向间距
 * @param contentPadding 内容内边距
 * @param collapsedRows 默认折叠态展示的最大行数
 * @param nextToWatchKey 外部预计算的下一话待看剧集标识；省略时由组件通过 `remember` 执行纯函数扫描。
 * @param onEpisodeChange 剧集状态变更回调
 * @param onClickEpisode 点击剧集跳转讨论回调
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EpisodeGrid(
    episodes: SerializeList<ComposeEpisode>,
    modifier: Modifier = Modifier,
    minItemSize: Dp = 32.dp,
    @IntRange(from = 1) maxRows: Int = 10,
    verticalSpacing: Dp = ContentMarginHalf,
    horizontalSpacing: Dp = ContentMarginHalf,
    contentPadding: PaddingValues = PaddingValues(
        start = ContentMargin,
        top = ContentMarginHalf,
        end = ContentMargin,
        bottom = ContentMargin
    ),
    @IntRange(from = 1) collapsedRows: Int = DEFAULT_COLLAPSED_ROWS,
    nextToWatchKey: String? = UNSPECIFIED_NEXT_TO_WATCH_KEY,
    onEpisodeChange: (List<ComposeEpisode>, Int) -> Unit = { _, _ -> },
    onClickEpisode: (ComposeEpisode) -> Unit = {},
) {
    val episodeGroupKey = episodes.firstOrNull()?.subjectId ?: 0L
    var expanded by rememberSaveable(episodeGroupKey) { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier) {
        val screenWidth = maxWidth -
                contentPadding.calculateStartPadding(LocalLayoutDirection.current) -
                contentPadding.calculateEndPadding(LocalLayoutDirection.current)

        val columns = floor(screenWidth / (minItemSize + horizontalSpacing))
            .roundToInt()
            .coerceAtLeast(1)
        val horizontalSpacingCount = columns - 1
        val itemSize = (screenWidth - horizontalSpacing * horizontalSpacingCount) / columns

        val maxLimit = (columns * maxRows).coerceAtMost(episodes.size)
        val effectiveCollapsedLimit = (columns * minOf(maxRows, collapsedRows)).coerceAtMost(maxLimit)
        val canToggle = maxLimit > effectiveCollapsedLimit

        val items = remember(episodes, columns, maxLimit, effectiveCollapsedLimit, expanded) {
            if (expanded || maxLimit <= effectiveCollapsedLimit) {
                episodes.subList(0, maxLimit)
            } else {
                // 优先围绕最近看过的剧集定位折叠窗口，便于长篇作品直接看到当前追番进度
                val lastDoneIndex = episodes.indexOfLast {
                    it.collection.status == CollectionEpisodeType.DONE
                }
                val startIndex = if (lastDoneIndex >= effectiveCollapsedLimit) {
                    val aligned = ((lastDoneIndex - columns).coerceAtLeast(0) / columns) * columns
                    aligned.coerceAtMost(maxLimit - effectiveCollapsedLimit)
                } else {
                    0
                }
                episodes.subList(startIndex, startIndex + effectiveCollapsedLimit)
            }
        }

        val timeSnapshot = remember(episodes) {
            val now = Clock.System.now().toEpochMilliseconds()
            val (dayStart, nextDayStart) = now.localDayBounds()
            EpisodeAirTimeSnapshot(
                nowMillis = now,
                dayStartMillis = dayStart,
                nextDayStartMillis = nextDayStart,
            )
        }
        val resolvedNextToWatchKey = if (nextToWatchKey != UNSPECIFIED_NEXT_TO_WATCH_KEY) {
            nextToWatchKey
        } else {
            remember(episodes, timeSnapshot) {
                findNextToWatchEpisodeKey(
                    episodes = episodes,
                    nowMillis = timeSnapshot.nowMillis,
                    dayStartMillis = timeSnapshot.dayStartMillis,
                    nextDayStartMillis = timeSnapshot.nextDayStartMillis,
                )
            }
        }

        val sizeAnimationModifier = if (shouldAnimateEpisodeGridSize(LocalReducedMotion.current)) {
            Modifier.animateContentSize(
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            )
        } else {
            Modifier
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(sizeAnimationModifier)
                .padding(contentPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Grid(
                config = {
                    repeat(columns) { column(minmax(0.dp, 1.fr)) }
                    gap(row = verticalSpacing, column = horizontalSpacing)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                val bodySmallStyle = MaterialTheme.typography.bodySmall.tabularNums()
                items.forEach {
                    key(it.key) {
                        Box(modifier = Modifier.size(itemSize)) {
                            EpisodeCell(
                                episodes = episodes,
                                item = it,
                                isNextToWatch = it.key == resolvedNextToWatchKey,
                                nowMillis = timeSnapshot.nowMillis,
                                dayStartMillis = timeSnapshot.dayStartMillis,
                                nextDayStartMillis = timeSnapshot.nextDayStartMillis,
                                onEpisodeChange = onEpisodeChange,
                                onClickEpisode = onClickEpisode,
                                textStyle = bodySmallStyle,
                            )
                        }
                    }
                }
            }

            if (canToggle) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = ContentMargin, vertical = ContentMarginHalf / 2),
                ) {
                    Text(
                        text = if (expanded) {
                            stringResource(Res.string.global_hide)
                        } else {
                            "${stringResource(Res.string.global_all)} ($maxLimit)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

/**
 * 剧集分页网格组件。
 *
 * @param episodes 剧集列表。
 * @param modifier 外部修饰符。
 * @param maxRows 每页最大行数。
 * @param nextToWatchKey 外部预计算的下一话待看剧集标识；省略时由组件通过 `remember` 执行纯函数扫描。
 * @param onEpisodeChange 剧集状态变更回调。
 * @param onClickEpisode 点击剧集跳转讨论回调。
 */
@Composable
fun EpisodePager(
    episodes: SerializeList<ComposeEpisode>,
    modifier: Modifier = Modifier,
    maxRows: Int = 5,
    nextToWatchKey: String? = UNSPECIFIED_NEXT_TO_WATCH_KEY,
    onEpisodeChange: (List<ComposeEpisode>, Int) -> Unit = { _, _ -> },
    onClickEpisode: (ComposeEpisode) -> Unit = {},
) {
    val groupedEpisodes = remember(episodes) { episodes.grouped() }
    val timeSnapshot = remember(episodes) {
        val now = Clock.System.now().toEpochMilliseconds()
        val (dayStart, nextDayStart) = now.localDayBounds()
        EpisodeAirTimeSnapshot(
            nowMillis = now,
            dayStartMillis = dayStart,
            nextDayStartMillis = nextDayStart,
        )
    }
    val resolvedNextToWatchKey = if (nextToWatchKey != UNSPECIFIED_NEXT_TO_WATCH_KEY) {
        nextToWatchKey
    } else {
        remember(episodes, timeSnapshot) {
            findNextToWatchEpisodeKey(
                episodes = episodes,
                nowMillis = timeSnapshot.nowMillis,
                dayStartMillis = timeSnapshot.dayStartMillis,
                nextDayStartMillis = timeSnapshot.nextDayStartMillis,
            )
        }
    }

    val bodyMediumStyle = MaterialTheme.typography.bodyMedium.tabularNums()
    BgmGridPager(
        modifier = modifier,
        items = groupedEpisodes,
        key = { groupedEpisodes[it].key },
        minItemSize = 36.dp,
        maxRows = maxRows,
        contentPadding = PaddingValues(start = ContentMargin, top = ContentMarginHalf, end = ContentMargin, bottom = ContentMargin)
    ) {
        EpisodeCell(
            episodes = groupedEpisodes,
            item = it,
            isNextToWatch = it.key == resolvedNextToWatchKey,
            nowMillis = timeSnapshot.nowMillis,
            dayStartMillis = timeSnapshot.dayStartMillis,
            nextDayStartMillis = timeSnapshot.nextDayStartMillis,
            onEpisodeChange = onEpisodeChange,
            onClickEpisode = onClickEpisode,
            textStyle = bodyMediumStyle,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoxScope.EpisodeCell(
    episodes: SerializeList<ComposeEpisode>,
    item: ComposeEpisode,
    isNextToWatch: Boolean = false,
    nowMillis: Long,
    dayStartMillis: Long,
    nextDayStartMillis: Long,
    onEpisodeChange: (List<ComposeEpisode>, Int) -> Unit,
    onClickEpisode: (ComposeEpisode) -> Unit,
    textStyle: TextStyle,
) {
    val semantic = MaterialTheme.semanticColors
    val isSplitter = item.splitter.isNotEmpty()
    val showTypeBadge = !isSplitter && item.episodeType != EpisodeType.TYPE_MAIN
    var expanded by remember { mutableStateOf(false) }

    val isDone = item.collection.status == CollectionEpisodeType.DONE
    val (resolvedBg, resolvedContent) = when {
        isSplitter -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        isDone -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        isNextToWatch -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f) to MaterialTheme.colorScheme.primary
        item.collection.status == CollectionEpisodeType.WISH ->
            semantic.statusWishContainer to semantic.statusWish
        item.collection.status == CollectionEpisodeType.DROPPED ->
            semantic.statusDroppedContainer to semantic.statusDropped
        item.isAiringOn(dayStartMillis, nextDayStartMillis) ->
            semantic.airingContainer.copy(alpha = 0.6f) to semantic.airing.copy(alpha = 0.85f)
        item.isAiredAt(nowMillis) ->
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f) to MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        else ->
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f) to MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
    }

    val colorSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val animatedBg by animateColorAsState(
        targetValue = resolvedBg,
        animationSpec = colorSpec,
        label = "episodeCellBg",
    )
    val animatedContent by animateColorAsState(
        targetValue = resolvedContent,
        animationSpec = colorSpec,
        label = "episodeCellContent",
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = resolveEpisodeCellBorderColor(
            isNextToWatch = isNextToWatch,
            primaryColor = MaterialTheme.colorScheme.primary,
        ),
        animationSpec = colorSpec,
        label = "episodeCellBorder",
    )

    val cellShape = MaterialTheme.shapes.small
    val cellBorderModifier = if (animatedBorderColor.alpha > 0f) {
        Modifier.border(
            width = 1.dp,
            color = animatedBorderColor,
            shape = cellShape,
        )
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .matchParentSize()
            .clip(cellShape)
            .background(animatedBg)
            .then(cellBorderModifier)
            .clickable(enabled = !isSplitter) { expanded = true },
        contentAlignment = Alignment.Center
    ) {
        val labelWeight = when {
            isNextToWatch || isSplitter -> FontWeight.Bold
            isDone -> FontWeight.SemiBold
            else -> FontWeight.Normal
        }
        if (showTypeBadge) {
            Text(
                modifier = Modifier.padding(horizontal = 3.dp),
                text = "${EpisodeType.toAbbrType(item.episodeType)} ${item.sortOrder.toTrimString()}",
                color = animatedContent,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                autoSize = episodeBadgeAutoSize,
                fontWeight = labelWeight,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                text = item.splitter.ifEmpty { item.sortOrder.toTrimString() },
                color = animatedContent,
                style = if (isSplitter) MaterialTheme.typography.labelMedium else textStyle,
                autoSize = if (isSplitter) null else episodeNumberAutoSize,
                fontWeight = labelWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (shouldMountEpisodeDropMenu(item)) {
            EpisodeDropMenu(
                episodes = episodes,
                item = item,
                expanded = expanded,
                onDismissRequest = { expanded = false },
                onEpisodeChange = onEpisodeChange,
                onClickEpisode = { onClickEpisode(item) }
            )
        }
    }
}

/**
 * 判断剧集格子是否应挂载操作菜单；分隔符格子不挂载下拉菜单，普通剧集格子保持挂载以播放退场动画。
 *
 * @param item 当前剧集格子数据。
 */
internal fun shouldMountEpisodeDropMenu(item: ComposeEpisode): Boolean = item.splitter.isEmpty()

@Composable
fun EpisodeDropMenu(
    episodes: SerializeList<ComposeEpisode>,
    item: ComposeEpisode,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onClickEpisode: () -> Unit,
    onEpisodeChange: (List<ComposeEpisode>, Int) -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    DropdownMenu(
        modifier = modifier,
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
    ) {
        val options = remember(item.collection.status) {
            episodeOptions[item.collection.status] ?: persistentListOf()
        }

        val semantic = MaterialTheme.semanticColors
        options.forEach {
            val contentColor = when (it.type) {
                EpisodeActionMenu.WISH -> semantic.statusWish
                EpisodeActionMenu.DONE -> semantic.statusDone
                EpisodeActionMenu.SKIP_TO -> semantic.statusDone
                EpisodeActionMenu.DROP -> semantic.statusDropped
                EpisodeActionMenu.REMOVE -> semantic.statusDropped
                else -> MaterialTheme.colorScheme.onSurface
            }

            DropdownMenuItem(
                onClick = {
                    onDismissRequest()
                    when (it.type) {
                        EpisodeActionMenu.WISH -> onEpisodeChange(listOf(item), CollectionEpisodeType.WISH)
                        EpisodeActionMenu.DONE -> onEpisodeChange(listOf(item), CollectionEpisodeType.DONE)
                        EpisodeActionMenu.DROP -> onEpisodeChange(listOf(item), CollectionEpisodeType.DROPPED)
                        EpisodeActionMenu.REMOVE -> onEpisodeChange(listOf(item), CollectionEpisodeType.UNKNOWN)
                        EpisodeActionMenu.SKIP_TO -> {
                            // 看到
                            val indexOf = episodes.indexOf(item)
                            val ids = if (indexOf != -1) episodes.subList(0, indexOf + 1) else emptyList()
                            onEpisodeChange(ids, CollectionEpisodeType.DONE)
                        }
                    }
                },
                colors = MenuDefaults.itemColors(
                    textColor = contentColor,
                    leadingIconColor = contentColor
                ),
                leadingIcon = {
                    Icon(
                        imageVector = when (it.type) {
                            EpisodeActionMenu.REMOVE -> vectorResource(Res.drawable.ic_action_undo)
                            EpisodeActionMenu.WISH -> vectorResource(Res.drawable.ic_action_favorite_border)
                            EpisodeActionMenu.DONE -> vectorResource(Res.drawable.ic_action_done)
                            EpisodeActionMenu.SKIP_TO -> vectorResource(Res.drawable.ic_action_done_all)
                            EpisodeActionMenu.DROP -> vectorResource(Res.drawable.ic_action_delete_sweep)
                            else -> vectorResource(Res.drawable.ic_action_close)
                        },
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = buildAnnotatedString {
                            append(it.displayText())
                            // 看过的条目，菜单后面跟个时间
                            if (item.collection.status == CollectionEpisodeType.DONE
                                && it.type == EpisodeActionMenu.DONE
                                && item.collection.updatedAt > 0
                            ) {
                                append("「")
                                append(item.collection.updatedAt.formatDate("yyyy-MM-dd HH:mm"))
                                append("」")
                            }
                        }
                    )
                }
            )
        }

        if (item.id > 0L) {
            DropdownMenuItem(
                onClick = {
                    onDismissRequest()
                    onClickEpisode()
                },
                leadingIcon = {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_action_tag),
                        contentDescription = stringResource(Res.string.global_topic),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                text = {
                    Text(
                        text = item.displayTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }

        if (content != null) content()
    }
}

@Preview
@Composable
fun EpisodeGridPreview() {
    val episodes = remember {
        (1..24).map {
            ComposeEpisode(
                id = it.toLong(),
                sortOrder = it.toDouble(),
                collection = ComposeEpisode.EpCollection(
                    status = if (it <= 5) CollectionEpisodeType.DONE
                    else if (it <= 8) CollectionEpisodeType.WISH
                    else if (it <= 10) CollectionEpisodeType.DROPPED
                    else CollectionEpisodeType.UNKNOWN
                ),
                airdate = "2023-01-01",
            )
        }.toPersistentList()
    }

    PreviewColumn {
        EpisodeGrid(episodes = episodes)
    }
}
