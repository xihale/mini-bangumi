package top.xihale.bangumi.mini.features.subject.detail.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import top.xihale.bangumi.mini.features.preivew.album.PreviewAlbumRoute
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailEvent
import top.xihale.bangumi.mini.features.subject.detail.business.SubjectDetailState
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.list.ListAlbumType
import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonBox
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf

/**
 * [SubjectDetailTopicScreen]
 *
 * @since 2025/5/11
 */
@Composable
fun SubjectDetailPreviewScreen(
    state: SubjectDetailState,
    onUiEvent: (SubjectDetailEvent.UI) -> Unit,
    onActionEvent: (SubjectDetailEvent.Action) -> Unit,
) {
    if (state.previewLoading == LoadingState.Loading && state.photo.doubanMediaId.isBlank()) {
        SubjectDetailPreviewSkeleton()
    } else {
        PreviewAlbumRoute(
            param = remember(state.photo.doubanMediaId, state.photo.doubanMediaType) {
                ListAlbumParam(
                    type = ListAlbumType.SUBJECT_PREVIEW,
                    doubanId = state.photo.doubanMediaId,
                    doubanType = state.photo.doubanMediaType
                )
            },
            onNavScreen = {
                onUiEvent(SubjectDetailEvent.UI.OnNavScreen(it))
            }
        )
    }
}

/**
 * 条目预览图网格静态骨架占位，与相册三列缩略图布局保持一致。
 */
@Composable
private fun SubjectDetailPreviewSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ContentMargin),
        verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        repeat(4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                repeat(3) {
                    SkeletonBox(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f),
                        shape = MaterialTheme.shapes.small,
                    )
                }
            }
        }
    }
}