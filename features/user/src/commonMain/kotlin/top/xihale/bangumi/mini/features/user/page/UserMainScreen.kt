package top.xihale.bangumi.mini.features.user.page

import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.user_score_unit
import top.xihale.bangumi.mini.features.user.business.UserEvent
import top.xihale.bangumi.mini.features.user.business.UserState
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.ignoreLazyGridContentPadding
import top.xihale.bangumi.mini.shared.core.utils.withSpanStyle
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeSection
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.ui.component.button.collectionButtonColors
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.text.SectionTitle
import top.xihale.bangumi.mini.shared.ui.component.text.StarColor
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.view.subject.LocalSubjectQuickCollect
import org.jetbrains.compose.resources.stringResource

private const val CONTENT_TYPE_SUBJECT_HEADER = "CONTENT_TYPE_SUBJECT_HEADER"
private const val CONTENT_TYPE_SUBJECT_SECTION = "CONTENT_TYPE_SUBJECT_SECTION"

@Composable
fun UserMainScreen(
    state: UserState,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
    onOpenCollection: (Int) -> Unit = {},
) {
    LazyVerticalGrid(
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Adaptive(50.dp),
        state = rememberScrollUpLazyGridState(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                onActionEvent = onActionEvent,
                onOpenCollection = onOpenCollection
            )
        }
    }
}


@Composable
private fun UserMainScreenSection(
    item: ComposeSection<ComposeSubject>,
    onUiEvent: (UserEvent.UI) -> Unit,
    onActionEvent: (UserEvent.Action) -> Unit,
    onOpenCollection: (Int) -> Unit,
) {
    if (item.isHeader) {
        SectionTitle(
            modifier = Modifier
                .ignoreLazyGridContentPadding(12.dp)
                .padding(horizontal = ContentMargin, vertical = ContentMargin),
            text = item.header.title,
            subtitle = item.header.subtitle,
            action = item.header.more,
            onClick = {
                val subjectType = item.header.id.toIntOrNull() ?: SubjectType.ANIME
                onOpenCollection(subjectType)
            }
        )
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(ContentMarginHalf)) {
            val quickCollect = LocalSubjectQuickCollect.current
            Box(
                modifier = Modifier.sharedContainerBounds(
                    key = SharedTransitionKeys.subjectCard(item.item.id),
                    shape = MaterialTheme.shapes.small,
                    enabled = item.item.id > 0L,
                )
            ) {
                StateImage(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .sharedCoverElement(
                            key = SharedTransitionKeys.subjectCover(item.item.id),
                            enabled = item.item.id > 0L,
                        )
                        .combinedClickable(
                            onClick = remember(item.item.id, onUiEvent) {
                                {
                                    SharedTransitionOrigins.selectSubject(item.item.id)
                                    onUiEvent(UserEvent.UI.OnNavScreen(Screen.SubjectDetail(item.item.id)))
                                }
                            },
                            onLongClick = remember(item.item, quickCollect) {
                                { quickCollect(item.item) }
                            },
                        ),
                    model = item.item.images.displayMediumImage,
                    shape = MaterialTheme.shapes.small,
                )
                val colors = collectionButtonColors(item.item.interest.type)
                val collectionLabel = CollectionType.string(item.item.type, item.item.interest.type)
                val scoreUnit = stringResource(Res.string.user_score_unit)
                val badgeText = remember(collectionLabel, item.item.interest.rate, scoreUnit) {
                    buildAnnotatedString {
                        append(collectionLabel)
                        append(" ")
                        if (item.item.interest.rate > 0) {
                            withSpanStyle(color = StarColor, fontWeight = FontWeight.SemiBold) {
                                append(item.item.interest.rate.toString())
                                append(scoreUnit)
                            }
                        }
                    }
                }
                Text(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(colors.containerColor, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    text = badgeText,
                    fontSize = 8.sp,
                    lineHeight = 8.sp,
                    color = colors.contentColor
                )
            }
            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(Int.MAX_VALUE, spacing = MarqueeSpacing(4.dp)),
                text = item.item.displayName,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurface),
                maxLines = 1,
            )
        }
    }
}

