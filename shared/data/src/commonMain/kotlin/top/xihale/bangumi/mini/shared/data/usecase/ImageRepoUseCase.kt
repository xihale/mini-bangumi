package top.xihale.bangumi.mini.shared.data.usecase

import top.xihale.bangumi.mini.shared.core.types.list.ListAlbumType
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery

/**
 * [ImageRepoUseCase]
 *
 * @since 2025/5/24
 */
class ImageRepoUseCase {

    suspend fun fetchPictureGallery(
        id: String,
        @ListAlbumType type: Int,
    ): Result<List<ComposeGallery>> {
        return when (type) {
            else -> Result.success(emptyList())
        }
    }
}