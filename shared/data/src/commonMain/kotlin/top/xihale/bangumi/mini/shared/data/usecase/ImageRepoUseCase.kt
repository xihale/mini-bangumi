package top.xihale.bangumi.mini.shared.data.usecase

import top.xihale.bangumi.mini.shared.core.types.list.ListAlbumType
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.data.repository.ImageRepository

/**
 * [ImageRepoUseCase]
 *
 * @since 2025/5/24
 */
class ImageRepoUseCase(
    private val imageRepository: ImageRepository,
) {

    suspend fun fetchPictureGallery(
        id: String,
        @ListAlbumType type: Int,
    ): Result<List<ComposeGallery>> {
        return when (type) {
            ListAlbumType.PIVIX -> imageRepository.fetchPixivPictureDetail(id)
            else -> Result.success(emptyList())
        }
    }
}