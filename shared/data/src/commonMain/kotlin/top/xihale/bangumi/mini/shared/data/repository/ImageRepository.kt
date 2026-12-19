package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [ImageRepository]
 *
 * @since 2025/5/22
 */
interface ImageRepository {

    fun fetchAlbumPager(param: ListAlbumParam): MemoryPagingController<ComposeGallery, String>

    fun fetchAnimePictures(
        searchTags: String? = null,
        deniedTags: String? = null,
    ): MemoryPagingController<ComposeGallery, String>

    fun fetchPixivPictures(tag: String): MemoryPagingController<ComposeGallery, String>

    suspend fun fetchAlbumList(param: ListAlbumParam, page: Int, size: Int): Result<List<ComposeGallery>>

    suspend fun fetchPixivPictureDetail(id: String): Result<List<ComposeGallery>>

    suspend fun fetchAnimePictureTag(data: ComposeMono): Result<List<String>>
}
