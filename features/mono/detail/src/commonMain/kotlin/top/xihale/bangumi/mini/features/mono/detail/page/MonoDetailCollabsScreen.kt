package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.mono_detail_collab_count
import top.xihale.bangumi.mini.core_resource.resources.mono_detail_no_collab
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.shared.core.types.MonoType
import top.xihale.bangumi.mini.shared.core.utils.clickWithoutRipped
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoCollab
import top.xihale.bangumi.mini.shared.ui.component.image.InfoImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionKeys
import top.xihale.bangumi.mini.shared.ui.component.navigation.SharedTransitionOrigins
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedContainerBounds
import top.xihale.bangumi.mini.shared.ui.component.navigation.sharedCoverElement
import top.xihale.bangumi.mini.shared.ui.component.scroll.rememberScrollUpLazyGridState
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentCoverWidth
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import org.jetbrains.compose.resources.stringResource

/**
 * [MonoDetailCollabsScreen]
 *
 * 人物/角色的合作者页面，从 webInfo.collabs 获取数据
 *
 * @since 2025/5/18
 */
@Composable
fun MonoDetailCollabsScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    val collabs = state.mono.webInfo.collabs

    if (collabs.isEmpty()) {
        ZenEmptyState(
            modifier = Modifier.fillMaxSize(),
            title = stringResource(Res.string.mono_detail_no_collab),
            actionText = null,
        )
        return
    }

    LazyVerticalGrid(
        state = rememberScrollUpLazyGridState(),
        modifier = Modifier.fillMaxSize(),
        columns = GridCells.Adaptive(minSize = 100.dp),
        contentPadding = PaddingValues(
            start = ContentMargin,
            end = ContentMargin,
            top = ContentMargin,
            bottom = zenContentBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMargin),
    ) {
        items(
            items = collabs,
            key = { it.id },
            contentType = { "Collab" }
        ) { collab ->
            val originTag = "mono_collabs_${state.id}"
            CollabItem(
                modifier = Modifier.sharedContainerBounds(
                    key = SharedTransitionKeys.monoCard(collab.id, MonoType.PERSON.toString(), originTag),
                    shape = MaterialTheme.shapes.small,
                    enabled = collab.id > 0L,
                ),
                avatarModifier = Modifier.sharedCoverElement(
                    key = SharedTransitionKeys.monoAvatar(collab.id, MonoType.PERSON.toString(), originTag),
                    enabled = collab.id > 0L,
                ),
                collab = collab,
                onClick = {
                    SharedTransitionOrigins.selectMono(collab.id, MonoType.PERSON.toString(), originTag)
                    onUiEvent(
                        MonoDetailEvent.UI.OnNavScreen(
                            Screen.MonoDetail(collab.id, MonoType.PERSON)
                        )
                    )
                }
            )
        }
    }
}

@Composable
private fun CollabItem(
    collab: ComposeMonoCollab,
    modifier: Modifier = Modifier,
    avatarModifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickWithoutRipped(onClick = onClick)
            .width(100.dp)
            .padding(vertical = ContentMarginHalf),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        InfoImage(
            modifier = Modifier
                .width(ContentCoverWidth)
                .then(avatarModifier),
            model = collab.images.displayMediumImage,
            onClick = onClick,
        )

        Text(
            modifier = Modifier.fillMaxWidth(),
            text = collab.name,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )

        if (collab.count.isNotBlank()) {
            Text(
                text = stringResource(Res.string.mono_detail_collab_count, collab.count),
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
