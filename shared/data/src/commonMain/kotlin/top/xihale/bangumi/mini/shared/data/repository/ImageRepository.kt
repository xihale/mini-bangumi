package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [ImageRepository]
 *
 * @since 2025/5/22
 */
interface ImageRepository {

    fun fetchAlbumPager(param: ListAlbumParam): MemoryPagingController<ComposeGallery, String>

    suspend fun fetchAlbumList(param: ListAlbumParam, page: Int, size: Int): Result<List<ComposeGallery>>
}
