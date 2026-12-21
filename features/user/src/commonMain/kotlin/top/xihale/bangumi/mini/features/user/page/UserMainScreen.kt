package top.xihale.bangumi.mini.features.user.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_empty_content
import top.xihale.bangumi.mini.core_resource.resources.user_score_unit
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.ignoreLazyGridContentPadding
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.component.text.SectionTitle
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.semanticColors
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenUnobstructedCover

private const val CONTENT_TYPE_SUBJECT_HEADER = "CONTENT_TYPE_SUBJECT_HEADER"
private const val CONTENT_TYPE_SUBJECT_SECTION = "CONTENT_TYPE_SUBJECT_SECTION"

/**
 * 用户空间“时光机” Tab 页面，按分类展示无遮挡封面网格并衔接详情页共享元素转场。
 *
 * @param state 当前用户主页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务动作事件回调。
 * @param onOpenCollection 点击分组标题跳转对应类型收藏页的回调。
 */
@Composable
fun UserMainScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
    onOpenCollection: (Int) -> Unit = {},
) {
    if (state.timeMachine.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = zenContentBottomPadding()),
            contentAlignment = Alignment.Center,
        ) {
            ZenEmptyState(
                title = stringResource(Res.string.global_empty_content),
                onAction = null,
            )
        }
        return
    }

    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Adaptive(76.dp),
        state = rememberScrollUpLazyGridState(),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMarginHalf,
            bottom = zenContentBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        items(
            items = state.timeMachine,
            key = { it.key },
            span = { if (it.isHeader) GridItemSpan(maxLineSpan) else GridItemSpan(1) },
            contentType = { if (it.isHeader) CONTENT_TYPE_SUBJECT_HEADER else CONTENT_TYPE_SUBJECT_SECTION }
        ) {
            UserMainScreenSection(
                item = it,
                onUiEvent = onUiEvent,
                onOpenCollection = onOpenCollection
            )
        }
    }
}

/**
 * 渲染时光机分组标题或单个无遮挡条目卡片，将状态与个人评分移至封面下方以保持原画完整。
 *
 * @param item 时光机分组数据项。
 * @param onUiEvent UI 导航事件回调。
 * @param onOpenCollection 点击分组更多回调。
 */
@Composable
private fun UserMainScreenSection(
    item: ComposeSection<ComposeSubject>,
    onUiEvent: (UserEvent.UI) -> Unit,
    onOpenCollection: (Int) -> Unit,
) {
    if (item.isHeader) {
        SectionTitle(
            modifier = Modifier
                .ignoreLazyGridContentPadding(ContentMargin)
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf),
            text = item.header.title,
            subtitle = item.header.subtitle,
            action = item.header.more,
            onClick = {
                val subjectType = item.header.id.toIntOrNull() ?: SubjectType.ANIME
                onOpenCollection(subjectType)
            }
        )
    } else {
        val quickCollect = LocalSubjectQuickCollect.current
        val collectionLabel = CollectionType.string(item.item.type, item.item.interest.type)
        val scoreUnit = stringResource(Res.string.user_score_unit)
        val starGold = MaterialTheme.semanticColors.starGold
        val metaText = remember(collectionLabel, item.item.interest.rate, scoreUnit, starGold) {
            buildAnnotatedString {
                append(collectionLabel)
                if (item.item.interest.rate > 0) {
                    append(" · ")
                    withSpanStyle(color = starGold, fontWeight = FontWeight.SemiBold) {
                        append(item.item.interest.rate.toString())
                        append(scoreUnit)
                    }
                }
            }
        }

        Column(
            modifier = Modifier.sharedContainerBounds(
                key = SharedTransitionKeys.subjectCard(item.item.id),
                shape = MaterialTheme.shapes.small,
                enabled = item.item.id > 0L,
            ),
            verticalArrangement = Arrangement.spacedBy(ContentMarginHalf / 2),
        ) {
            ZenUnobstructedCover(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharedCoverElement(
                        key = SharedTransitionKeys.subjectCover(item.item.id),
                        enabled = item.item.id > 0L,
                    ),
                model = item.item.images.displayMediumImage,
                contentDescription = item.item.displayName,
                shape = MaterialTheme.shapes.small,
                onClick = remember(item.item.id, onUiEvent) {
                    {
                        SharedTransitionOrigins.selectSubject(item.item.id)
                        onUiEvent(UserEvent.UI.OnNavScreen(Screen.SubjectDetail(item.item.id)))
                    }
                },
                onLongClick = remember(item.item, quickCollect) {
                    { quickCollect(item.item) }
                },
            )
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = item.item.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = metaText,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

