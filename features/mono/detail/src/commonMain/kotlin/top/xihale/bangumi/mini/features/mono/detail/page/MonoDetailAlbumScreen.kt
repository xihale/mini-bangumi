package top.xihale.bangumi.mini.features.mono.detail.page

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailEvent
import top.xihale.bangumi.mini.features.mono.detail.business.MonoDetailState
import top.xihale.bangumi.mini.features.preivew.album.PreviewAlbumRoute
import top.xihale.bangumi.mini.shared.core.types.list.ListAlbumType
import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam

/**
 * [MonoDetailPicturesScreen]
 *
 * @since 2025/5/18
 */
@Composable
fun MonoDetailAlbumScreen(
    state: MonoDetailState,
    onUiEvent: (MonoDetailEvent.UI) -> Unit,
    onActionEvent: (MonoDetailEvent.Action) -> Unit,
) {
    PreviewAlbumRoute(
        param = remember {
            ListAlbumParam(
                type = ListAlbumType.CHARACTER_ALBUM,
                characterId = state.id
            )
        },
        onNavScreen = {
            onUiEvent(MonoDetailEvent.UI.OnNavScreen(it))
        }
    )
}