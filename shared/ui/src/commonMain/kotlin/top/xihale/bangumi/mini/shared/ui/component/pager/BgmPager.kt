package top.xihale.bangumi.mini.shared.ui.component.pager

import androidx.annotation.FloatRange
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalScrollUpState
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpPagerState
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.MinTabWidth
import kotlin.math.ceil
import kotlin.math.floor

private val ZenTabIndicatorWidth = 30.dp
private val ZenTabIndicatorHeight = 3.5.dp
private val ZenTabIndicatorGap = 8.dp
private val ZenTabHorizontalPadding = 12.dp
private val ZenTabTopPadding = 14.dp
private val ZenTabBottomPadding = 10.dp
private val ZenTabContentBottomPadding =
    ZenTabBottomPadding + ZenTabIndicatorHeight + ZenTabIndicatorGap
private val ZenTabMinWidth = ZenTabIndicatorWidth + ZenTabHorizontalPadding * 2

/**
 * 计算分页器当前的连续页码偏移量，并钳制在有效标签索引范围内。
 *
 * @param currentPage 当前整数页索引。
 * @param currentPageOffsetFraction 当前页偏移比例。
 * @param tabCount 标签总数。
 */
internal fun resolveZenPagerOffset(
    currentPage: Int,
    currentPageOffsetFraction: Float,
    tabCount: Int,
): Float {
    if (tabCount <= 1) return 0f
    return (currentPage + currentPageOffsetFraction).coerceIn(0f, (tabCount - 1).toFloat())
}

/**
 * 根据连续页码偏移量与可见标签布局信息，计算 `drawBehind` 坐标系下指示条的左上角横坐标。
 *
 * 当向下取整与向上取整对应的标签均在可视区内时线性插值二者中心；若其中一端已滚出可视区则平滑回退至可见标签中心；
 * 若两端均不可见或输入无效则返回 `null`。
 *
 * @param pageOffset 连续页码偏移量。
 * @param tabCount 标签总数。
 * @param visibleItems `LazyRow` 当前可见项布局列表。
 * @param beforeContentPaddingPx `LazyRow` 起始内容留白像素值。
 * @param viewportWidthPx `LazyRow` 可视区总宽度像素值。
 * @param indicatorWidthPx 指示条宽度像素值。
 * @param isRtl 当前布局方向是否为从右到左。
 */
internal fun resolveZenPillIndicatorLeftX(
    pageOffset: Float,
    tabCount: Int,
    visibleItems: List<LazyListItemInfo>,
    beforeContentPaddingPx: Int,
    viewportWidthPx: Float,
    indicatorWidthPx: Float,
    isRtl: Boolean = false,
): Float? {
    if (tabCount <= 0 || visibleItems.isEmpty() || viewportWidthPx <= 0f || pageOffset.isNaN()) {
        return null
    }

    val clampedOffset = pageOffset.coerceIn(0f, (tabCount - 1).toFloat())
    val floorIndex = floor(clampedOffset).toInt().coerceIn(0, tabCount - 1)
    val ceilIndex = ceil(clampedOffset).toInt().coerceIn(0, tabCount - 1)
    val fraction = (clampedOffset - floorIndex).coerceIn(0f, 1f)

    var floorItem: LazyListItemInfo? = null
    var ceilItem: LazyListItemInfo? = null
    for (i in visibleItems.indices) {
        val item = visibleItems[i]
        if (item.index == floorIndex) floorItem = item
        if (item.index == ceilIndex) ceilItem = item
        if (floorItem != null && ceilItem != null) break
    }

    val centerFromStart = when {
        floorItem != null && ceilItem != null -> {
            val floorCenter = beforeContentPaddingPx + floorItem.offset + floorItem.size / 2f
            if (floorIndex == ceilIndex) {
                floorCenter
            } else {
                val ceilCenter = beforeContentPaddingPx + ceilItem.offset + ceilItem.size / 2f
                floorCenter + (ceilCenter - floorCenter) * fraction
            }
        }

        floorItem != null -> beforeContentPaddingPx + floorItem.offset + floorItem.size / 2f
        ceilItem != null -> beforeContentPaddingPx + ceilItem.offset + ceilItem.size / 2f
        else -> return null
    }

    val centerX = if (isRtl) viewportWidthPx - centerFromStart else centerFromStart
    return centerX - indicatorWidthPx / 2f
}

@Composable
fun rememberPagerState(
    initialPage: Int = 0,
    @FloatRange(from = -0.5, to = 0.5) initialPageOffsetFraction: Float = 0f,
    onPageChange: (Int) -> Unit = {},
    pageCount: () -> Int,
): PagerState {
    val pagerState =
        rememberPagerState(initialPage.coerceAtLeast(0), initialPageOffsetFraction, pageCount)
    LaunchedEffect(Unit) {
        snapshotFlow { pagerState.currentPage }.collect {
            onPageChange(it)
        }
    }
    return pagerState
}

/**
 * 统一的编辑风下划线标签条，使用纯文字与单一连续滑动的居中短圆角 `3.5dp` 主题色指示条，
 * 在 `drawBehind` 阶段读取 [pageOffsetProvider] 以避免滑动期间逐帧重组，并保持固定字重防止标签横向抖动。
 * 函数签名保持向后兼容。
 *
 * @param tabs 标签列表。
 * @param selectedIndex 当前选中索引。
 * @param onTabClick 点击标签回调。
 * @param modifier 外部修饰符。
 * @param listState 横向滚动状态。
 * @param horizontalPadding 左右边缘留白，默认 [ContentMargin]。
 * @param pageOffsetProvider 延迟提供的连续页码偏移量，仅在绘制阶段读取，默认返回当前 [selectedIndex]。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <Key : Any> ZenPillTabBar(
    tabs: SerializeList<ComposeTextTab<Key>>,
    selectedIndex: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    horizontalPadding: Dp = ContentMargin,
    pageOffsetProvider: () -> Float = { selectedIndex.toFloat() },
) {
    LaunchedEffect(selectedIndex, tabs.size) {
        if (selectedIndex in tabs.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()
    val indicatorColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .drawBehind {
                    val layoutInfo = listState.layoutInfo
                    val indicatorWidthPx = ZenTabIndicatorWidth.toPx()
                    val indicatorHeightPx = ZenTabIndicatorHeight.toPx()
                    val leftX = resolveZenPillIndicatorLeftX(
                        pageOffset = pageOffsetProvider(),
                        tabCount = tabs.size,
                        visibleItems = layoutInfo.visibleItemsInfo,
                        beforeContentPaddingPx = layoutInfo.beforeContentPadding,
                        viewportWidthPx = size.width,
                        indicatorWidthPx = indicatorWidthPx,
                        isRtl = layoutDirection == LayoutDirection.Rtl,
                    ) ?: return@drawBehind

                    val topY = (size.height - ZenTabBottomPadding.toPx() - indicatorHeightPx)
                        .coerceAtLeast(0f)
                    val cornerRadiusPx = indicatorHeightPx / 2f

                    clipRect {
                        drawRoundRect(
                            color = indicatorColor,
                            topLeft = Offset(leftX, topY),
                            size = Size(indicatorWidthPx, indicatorHeightPx),
                            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                        )
                    }
                },
            state = listState,
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            itemsIndexed(
                items = tabs,
                key = { _, tab -> tab.type },
                contentType = { _, _ -> "zen_editorial_tab" },
            ) { index, tab ->
                val text = tab.displayText()
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = effectsSpec,
                    label = "ZenTabTextColor",
                )

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = ZenTabMinWidth)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onTabClick(index) },
                        )
                        .padding(
                            start = ZenTabHorizontalPadding,
                            end = ZenTabHorizontalPadding,
                            top = ZenTabTopPadding,
                            bottom = ZenTabContentBottomPadding,
                        )
                        .semantics { contentDescription = text },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

/**
 * 带编辑风下划线标签栏的水平分页容器，兼容原有参数签名并统一全应用标签栏样式。
 *
 * @param tabs 标签列表。
 * @param modifier 外部修饰符。
 * @param initialPage 初始页索引。
 * @param userScrollEnabled 是否允许手势左右滑动切换。
 * @param edgePadding 水平边缘留白（传入 `0.dp` 时默认使用 [ContentMargin]）。
 * @param beyondViewportPageCount 预加载页数。
 * @param style 兼容保留的文字样式参数。
 * @param key 页面唯一键生成器。
 * @param onTabSelected 点击切换标签回调。
 * @param pagerState 分页状态。
 * @param minTabWidth 兼容保留的最小标签宽度参数。
 * @param collapseTabBar 标签栏是否随滚动收起。
 * @param expandOnPageChange 切换分页时是否自动展开收起的顶部栏与标签栏。
 * @param divider 可选底部分隔线插槽，默认无边框留白。
 * @param pageContent 分页内容构建器。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <Key : Any> BgmTabHorizontalPager(
    tabs: SerializeList<ComposeTextTab<Key>>,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    userScrollEnabled: Boolean = true,
    edgePadding: Dp = 0.dp,
    beyondViewportPageCount: Int = 0,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    key: ((index: Int) -> Any)? = { tabs[it].type },
    onTabSelected: (Int) -> Unit = {},
    pagerState: PagerState = rememberPagerState(
        initialPage = initialPage.coerceAtLeast(0),
        pageCount = { tabs.size }
    ),
    minTabWidth: Dp = MinTabWidth,
    collapseTabBar: Boolean = false,
    expandOnPageChange: Boolean = true,
    divider: @Composable () -> Unit = {},
    pageContent: @Composable (page: Int) -> Unit,
) {
    if (tabs.isEmpty()) return

    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage.coerceIn(0, tabs.lastIndex)
    val scrollUpPagerState = rememberScrollUpPagerState(tabs.size, currentPage)
    val tabListState = rememberLazyListState()
    val pageAnimationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    if (collapseTabBar && expandOnPageChange) {
        val zenChromeState = LocalZenChromeState.current
        LaunchedEffect(currentPage, zenChromeState) {
            zenChromeState?.expand()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (tabs.size > 1) {
            val resolvedEdgePadding = if (edgePadding > 0.dp) edgePadding else ContentMargin
            val tabRowContent: @Composable () -> Unit = {
                ZenPillTabBar(
                    tabs = tabs,
                    selectedIndex = currentPage,
                    listState = tabListState,
                    horizontalPadding = resolvedEdgePadding,
                    pageOffsetProvider = {
                        resolveZenPagerOffset(
                            currentPage = pagerState.currentPage,
                            currentPageOffsetFraction = pagerState.currentPageOffsetFraction,
                            tabCount = tabs.size,
                        )
                    },
                    onTabClick = { index ->
                        scope.launch {
                            if (index != currentPage) {
                                onTabSelected(index)
                            }
                            pagerState.animateScrollToPage(
                                page = index,
                                animationSpec = pageAnimationSpec,
                            )
                        }
                    },
                )
            }
            if (collapseTabBar) {
                ZenCollapsibleHeader(preserveStatusBarInset = false) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        tabRowContent()
                        divider()
                    }
                }
            } else {
                tabRowContent()
            }
        }

        if (tabs.size == 1) {
            CompositionLocalProvider(LocalScrollUpState provides scrollUpPagerState.pageState(0)) {
                pageContent(0)
            }
        } else {
            if (!collapseTabBar) {
                divider()
            }
            HorizontalPager(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                state = pagerState,
                userScrollEnabled = userScrollEnabled,
                beyondViewportPageCount = beyondViewportPageCount,
                key = key,
                pageContent = { page ->
                    CompositionLocalProvider(
                        LocalScrollUpState provides scrollUpPagerState.pageState(
                            page
                        )
                    ) {
                        pageContent(page)
                    }
                }
            )
        }
    }
}

/**
 * 嵌套子级标签水平分页容器，使用统一的 [ZenPillTabBar] 连续指示条与平滑翻页动效。
 *
 * @param tabs 标签列表。
 * @param modifier 外部修饰符。
 * @param initialPage 初始页索引。
 * @param userScrollEnabled 是否允许手势左右滑动切换。
 * @param beyondViewportPageCount 预加载页数。
 * @param key 页面唯一键生成器。
 * @param onTabSelected 点击切换标签回调。
 * @param scope 协程作用域。
 * @param listState 标签栏横向滚动状态。
 * @param pagerState 分页状态。
 * @param extra 可选的标签栏与分页主体之间的附加内容插槽。
 * @param pageContent 分页内容构建器。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <Key : Any> BgmChipHorizontalPager(
    tabs: SerializeList<ComposeTextTab<Key>>,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    userScrollEnabled: Boolean = true,
    beyondViewportPageCount: Int = 0,
    key: ((index: Int) -> Any)? = { tabs[it].type },
    onTabSelected: (Int) -> Unit = {},
    scope: CoroutineScope = rememberCoroutineScope(),
    listState: LazyListState = rememberLazyListState(),
    pagerState: PagerState = rememberPagerState(
        onPageChange = { scope.launch { listState.animateScrollToItem(it) } },
        initialPage = initialPage.coerceAtLeast(0),
        pageCount = { tabs.size }
    ),
    extra: @Composable (ColumnScope.() -> Unit)? = null,
    pageContent: @Composable (page: Int) -> Unit,
) {
    if (tabs.isEmpty()) {
        if (extra != null) {
            Column(modifier = modifier) { extra() }
        }
        return
    }

    val currentPage = pagerState.currentPage.coerceIn(0, tabs.lastIndex)
    val scrollUpPagerState = rememberScrollUpPagerState(tabs.size, currentPage)
    val pageAnimationSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    Column(modifier = modifier) {
        if (tabs.size > 1) {
            ZenPillTabBar(
                tabs = tabs,
                selectedIndex = currentPage,
                listState = listState,
                horizontalPadding = ContentMargin,
                pageOffsetProvider = {
                    resolveZenPagerOffset(
                        currentPage = pagerState.currentPage,
                        currentPageOffsetFraction = pagerState.currentPageOffsetFraction,
                        tabCount = tabs.size,
                    )
                },
                onTabClick = { index ->
                    onTabSelected(index)
                    scope.launch {
                        pagerState.animateScrollToPage(
                            page = index,
                            animationSpec = pageAnimationSpec,
                        )
                    }
                },
            )
        }

        if (extra != null) extra()

        if (tabs.size == 1) {
            CompositionLocalProvider(LocalScrollUpState provides scrollUpPagerState.pageState(0)) {
                pageContent(0)
            }
        } else HorizontalPager(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            key = key,
            state = pagerState,
            userScrollEnabled = userScrollEnabled,
            beyondViewportPageCount = beyondViewportPageCount,
            pageContent = { page ->
                CompositionLocalProvider(
                    LocalScrollUpState provides scrollUpPagerState.pageState(
                        page
                    )
                ) {
                    pageContent(page)
                }
            }
        )
    }
}
