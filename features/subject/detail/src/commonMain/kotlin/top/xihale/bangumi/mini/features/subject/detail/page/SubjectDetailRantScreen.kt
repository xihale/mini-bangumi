package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.page.rant.SubjectDetailRantPageRoute
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.ui.component.pager.BgmChipHorizontalPager
import top.xihale.bangumi.mini.shared.ui.component.pager.rememberPagerState
import top.xihale.bangumi.mini.shared.ui.composition.TabTokens.subjectRantFilters
import top.xihale.bangumi.mini.shared.ui.view.comment.LocalCommentSubjectType
import kotlinx.collections.immutable.toPersistentList

private const val TAB_ACTIVATE_DEBOUNCE_MS = 100L

/**
 * 条目详情吐槽墙容器页。
 *
 * 使用停稳门控激活策略：默认立即激活第 0 页（全部），快速滑动经过的中间筛选 Tab
 * 仅在停留超过 [TAB_ACTIVATE_DEBOUNCE_MS] 后才实例化 ViewModel 并发起网络请求。
 *
 * @param subjectId 条目 ID。
 * @param subjectType 条目类型。
 * @param onUiEvent 页面导航等 UI 事件回调。
 */
@Composable
fun SubjectDetailRantScreen(
    subjectId: Long,
    @SubjectType subjectType: Int,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
) {
    CompositionLocalProvider(LocalCommentSubjectType provides subjectType) {
        val labels = subjectRantFilters.map { CollectionType.string(subjectType, it.type) }
        val tabs = remember(subjectType, labels) {
            subjectRantFilters
                .mapIndexed { index, tab -> tab.copy(labelText = labels[index], label = null) }
                .toPersistentList()
        }
        val scope = rememberCoroutineScope()
        val listState = rememberLazyListState()
        val pagerState = rememberPagerState(
            onPageChange = { scope.launch { listState.animateScrollToItem(it) } },
            initialPage = 0,
            pageCount = { tabs.size },
        )
        val activatedPages = remember(subjectId) { mutableStateMapOf(0 to true) }

        LaunchedEffect(pagerState, subjectId) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collectLatest { page ->
                    if (activatedPages[page] != true) {
                        delay(TAB_ACTIVATE_DEBOUNCE_MS)
                        activatedPages[page] = true
                    }
                }
        }

        BgmChipHorizontalPager(
            modifier = Modifier.fillMaxSize(),
            tabs = tabs,
            scope = scope,
            listState = listState,
            pagerState = pagerState,
            onTabSelected = { page -> activatedPages[page] = true },
        ) {
            SubjectDetailRantPageRoute(
                subjectId = subjectId,
                type = tabs[it].type,
                isActivated = activatedPages[it] == true,
                onUiEvent = onUiEvent,
            )
        }
    }
}
