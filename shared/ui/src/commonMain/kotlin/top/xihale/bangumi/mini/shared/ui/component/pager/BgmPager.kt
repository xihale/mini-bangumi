package top.xihale.bangumi.mini.shared.ui.component.pager

import androidx.annotation.FloatRange
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalScrollUpState
import top.xihale.bangumi.mini.shared.ui.component.scroll.LocalZenChromeState
import top.xihale.bangumi.mini.shared.ui.component.scroll.ZenCollapsibleHeader
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpPagerState
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.theme.BgmPillShape
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.MinTabWidth
import kotlin.math.abs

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
 * 统一的编辑风下划线标签条，使用纯文字与居中短圆角 `3.5dp` 主题色指示条，
 * 避免胶囊堆积与多余分隔线并自动滚动至选中项。函数签名保持兼容。
 *
 * @param tabs 标签列表。
 * @param selectedIndex 当前选中索引。
 * @param onTabClick 点击标签回调。
 * @param modifier 外部修饰符。
 * @param listState 横向滚动状态。
 * @param horizontalPadding 左右边缘留白，默认 [ContentMargin]。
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
) {
    LaunchedEffect(selectedIndex, tabs.size) {
        if (selectedIndex in tabs.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Color>()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface),
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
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
                val indicatorColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    },
                    animationSpec = effectsSpec,
                    label = "ZenTabIndicatorColor",
                )

                Column(
                    modifier = Modifier
                        .width(IntrinsicSize.Max)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .clickable { onTabClick(index) }
                        .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 10.dp)
                        .semantics { contentDescription = text },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Box(
                        modifier = Modifier
                            .width(30.dp)
                            .height(3.5.dp)
                            .clip(BgmPillShape)
                            .background(indicatorColor),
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
    var inputType by remember { mutableStateOf(PointerType.Touch) }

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
                    onTabClick = { index ->
                        scope.launch {
                            if (index != currentPage) {
                                onTabSelected(index)
                            }
                            if (abs(currentPage - index) > 1) {
                                pagerState.scrollToPage(index)
                            } else {
                                pagerState.animateScrollToPage(index)
                            }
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
                    .weight(1f)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pointer = event.changes.firstOrNull()
                                if (pointer != null && inputType != pointer.type) {
                                    inputType = pointer.type
                                }
                            }
                        }
                    },
                state = pagerState,
                userScrollEnabled = inputType == PointerType.Touch && userScrollEnabled,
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

    Column(modifier = modifier) {
        if (tabs.size > 1) {
            ZenPillTabBar(
                tabs = tabs,
                selectedIndex = currentPage,
                listState = listState,
                horizontalPadding = ContentMargin,
                onTabClick = { index ->
                    onTabSelected(index)
                    scope.launch { pagerState.scrollToPage(index) }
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
