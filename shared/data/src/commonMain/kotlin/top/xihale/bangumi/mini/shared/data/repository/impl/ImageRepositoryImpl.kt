package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.compose.ui.graphics.Color
import androidx.paging.PagingConfig
import top.xihale.bangumi.mini.shared.core.types.list.ListAlbumType
import top.xihale.bangumi.mini.shared.core.utils.parseHtmlHexColor
import top.xihale.bangumi.mini.shared.core.utils.toApiOffset
import top.xihale.bangumi.mini.shared.data.api.client.ApiClient
import top.xihale.bangumi.mini.shared.data.model.request.list.album.ListAlbumParam
import top.xihale.bangumi.mini.shared.data.model.response.image.ComposeGallery
import top.xihale.bangumi.mini.shared.data.parser.bgm.SubjectParser
import top.xihale.bangumi.mini.shared.data.repository.ImageRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController
import top.xihale.bangumi.mini.shared.data.repository.datasource.createMemoryPageLimitPagingController
import kotlin.math.roundToInt

/**
 * [ImageRepositoryImpl]
 *
 * @since 2025/5/22
 */
class ImageRepositoryImpl(
    private val client: ApiClient,
    private val pagingConfig: PagingConfig,
    private val subjectParser: SubjectParser,
) : ImageRepository {

    override fun fetchAlbumPager(param: ListAlbumParam): MemoryPagingController<ComposeGallery, String> {
        return createMemoryPageLimitPagingController(
            pagingConfig = pagingConfig,
            idSelector = { it.id },
            onLoadData = { page ->
                fetchAlbumList(param, page, pagingConfig.pageSize).getOrThrow()
            }
        )
    }

    override suspend fun fetchAlbumList(param: ListAlbumParam, page: Int, size: Int): Result<List<ComposeGallery>> {
        return when (param.type) {
            ListAlbumType.CHARACTER_ALBUM -> client.requestWebApi {
                with(subjectParser) {
                    fetchCharacterAlbum(param.characterId, page)
                        .fetchCharacterAlbumCoverted()
                        .map { it.copy(type = param.type) }
                }
            }

            ListAlbumType.SUBJECT_PREVIEW -> {
                if (param.doubanId.isBlank() || param.doubanType.isBlank()) {
                    Result.success(emptyList())
                } else client.requestDouBanApi {
                    client.dbApi
                        .queryDouBanPhotoList(param.doubanId, param.doubanType, page.toApiOffset(size), size)
                        .copy(doubanMediaId = param.doubanId)
                        .photos.map {
                            val hexColor = parseHtmlHexColor(it.image.primaryColor.orEmpty()) ?: Color.LightGray
                            val largeImage = it.displayLargeImage

                            ComposeGallery(
                                id = largeImage.url.orEmpty(),
                                type = param.type,
                                width = largeImage.width,
                                height = largeImage.height,
                                image = largeImage.url.orEmpty(),
                                original = largeImage.url.orEmpty(),
                                color = listOf(
                                    (hexColor.red * 255).roundToInt().coerceIn(0, 255),
                                    (hexColor.green * 255).roundToInt().coerceIn(0, 255),
                                    (hexColor.blue * 255).roundToInt().coerceIn(0, 255),
                                )
                            )
                        }
                }
            }

            else -> error("not support")
        }
    }
}
