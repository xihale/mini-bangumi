package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.data.constant.episodeWebUrl
import top.xihale.bangumi.mini.shared.data.manager.shared.currentSettings
import top.xihale.bangumi.mini.shared.data.model.response.bgm.grouped
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyListState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodeDropMenu
import top.xihale.bangumi.mini.shared.ui.view.episode.EpisodeItem
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenSectionHeader
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

private const val CONTENT_TYPE_EPISODE_HEADER = "CONTENT_TYPE_EPISODE_HEADER"
private const val CONTENT_TYPE_EPISODE_ITEM = "CONTENT_TYPE_EPISODE_ITEM"

/**
 * 条目详情章节列表页，使用无边框 tonal 卡片和底部胶囊滑块替代分割线堆叠。
 *
 * @param state 条目详情页面状态。
 * @param onUiEvent 页面导航等 UI 事件回调。
 * @param onActionEvent 章节标记变更等业务动作回调。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubjectDetailEpisodeScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    val items by produceState(persistentListOf(), state.subject.episodes) {
        value = withContext(Dispatchers.Default) {
            state.subject.episodes.grouped().toPersistentList()
        }
    }

    val listState = rememberScrollUpLazyListState()
    val bgmHost = currentSettings().network.bgmHost
    val totalCount = items.size
    val showSlider = totalCount > 40

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            contentPadding = PaddingValues(
                top = ContentMarginHalf,
                bottom = if (showSlider) zenContentBottomPadding(extra = 96.dp) else zenContentBottomPadding(),
            )
        ) {
            items.forEach { episode ->
                if (episode.splitter.isNotBlank()) {
                    stickyHeader(
                        key = "header_${episode.splitter}",
                        contentType = CONTENT_TYPE_EPISODE_HEADER,
                    ) {
                        ZenSectionHeader(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(top = ContentMarginHalf, bottom = ContentMarginHalf / 2),
                            title = episode.splitter,
                        )
                    }
                }

                if (episode.id != 0L) {
                    item(
                        key = episode.id,
                        contentType = CONTENT_TYPE_EPISODE_ITEM,
                    ) {
                        ZenEditorialCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ContentMargin),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                var expanded by remember { mutableStateOf(false) }

                                EpisodeItem(
                                    modifier = Modifier.fillMaxWidth(),
                                    subjectType = state.subject.type,
                                    item = episode,
                                    contentPadding = PaddingValues(horizontal = ContentMargin, vertical = 12.dp),
                                    onClick = { expanded = true }
                                )

                                if (expanded) {
                                    EpisodeDropMenu(
                                        episodes = items,
                                        item = episode,
                                        offset = DpOffset(x = 120.dp, y = 0.dp),
                                        expanded = true,
                                        onDismissRequest = { expanded = false },
                                        onEpisodeChange = { eps, type ->
                                            onActionEvent(SubjectDetailEvent.Action.OnUpdateEpisodeCollection(eps, type))
                                        },
                                        onClickEpisode = {
                                            if (episode.id > 0L) {
                                                onUiEvent(
                                                    SubjectDetailEvent.UI.OnNavScreen(
                                                        Screen.Web(episodeWebUrl(episode.id, bgmHost))
                                                    )
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showSlider) {
            EpisodeBottomSlider(listState, totalCount)
        }
    }
}

@Composable
private fun BoxScope.EpisodeBottomSlider(
    listState: LazyListState,
    totalCount: Int,
    maxSteps: Int = 20,
) {
    // 是否正在拖动 Slider
    var isUserDragging by remember { mutableStateOf(false) }
    // Slider 的临时值，直接用 index
    var sliderValue by remember { mutableStateOf(0) }

    // 计算列表进度，直接对应 index
    val listIndex by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex.coerceIn(0, totalCount - 1)
        }
    }

    // 当没有在拖动时，才同步列表进度到 Slider
    LaunchedEffect(listIndex, isUserDragging) {
        if (!isUserDragging) {
            sliderValue = listIndex
        }
    }

    Surface(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(0.9f)
            .padding(bottom = zenContentBottomPadding(extra = 12.dp)),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp,
    ) {
        val coroutineScope = rememberCoroutineScope()
        var scrollJob by remember { mutableStateOf<Job?>(null) }

        Slider(
            modifier = Modifier.padding(horizontal = ContentMargin),
            value = sliderValue.toFloat(),
            onValueChange = { newValue ->
                isUserDragging = true
                val targetIndex = newValue.toInt().coerceIn(0, totalCount - 1)
                sliderValue = targetIndex
                if (listState.firstVisibleItemIndex != targetIndex) {
                    scrollJob?.cancel()
                    scrollJob = coroutineScope.launch { listState.scrollToItem(targetIndex) }
                }
            },
            onValueChangeFinished = { isUserDragging = false },
            valueRange = 0f..(totalCount - 1).toFloat(),
            steps = (totalCount - 2).coerceAtMost(maxSteps),
        )
    }
}

