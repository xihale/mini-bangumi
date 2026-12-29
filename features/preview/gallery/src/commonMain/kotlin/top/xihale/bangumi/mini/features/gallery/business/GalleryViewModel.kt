package top.xihale.bangumi.mini.features.gallery.business

import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.types.cache.CacheNamespace
import top.xihale.bangumi.mini.shared.core.types.cache.CacheScope
import top.xihale.bangumi.mini.shared.data.cache.CacheKey
import top.xihale.bangumi.mini.shared.data.cache.CacheOptions
import top.xihale.bangumi.mini.shared.data.cache.MultiLevelCache
import top.xihale.bangumi.mini.shared.data.cache.loadMultiLevelCacheIntoState
import top.xihale.bangumi.mini.shared.data.cache.writeMultiLevelCache
import top.xihale.bangumi.mini.shared.data.usecase.ImageRepoUseCase
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import org.orbitmvi.orbit.syntax.Syntax

/**
 * [GalleryViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class GalleryViewModel(
    private val args: Screen.Gallery,
    private val imageRepoUseCase: ImageRepoUseCase,
    private val multiLevelCache: MultiLevelCache,
) : BaseViewModel<GalleryState, GallerySideEffect, GalleryEvent.Action>() {

    private val cacheKey = CacheKey.build(CacheNamespace.GALLERY, args.type, args.id)
    private val cacheOptions = CacheOptions(
        namespace = CacheNamespace.GALLERY,
        scope = CacheScope.GLOBAL,
    )

    init {
        loadMultiLevelCacheIntoState(
            multiLevelCache = multiLevelCache,
            cacheKey = cacheKey,
            options = cacheOptions,
            canApply = { it.data.images.isEmpty() },
        )
    }

    override fun initBaseState() = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState() = GalleryState(
        id = args.id
    )

    override suspend fun Syntax<UiState<GalleryState>, UiSideEffect<GallerySideEffect>>.refreshSync() {
        imageRepoUseCase.fetchPictureGallery(args.id, args.type)
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(images = it) }
            }
            .onSuccess {
                writeMultiLevelCache(
                    multiLevelCache = multiLevelCache,
                    cacheKey = cacheKey,
                    options = cacheOptions,
                    saveCondition = { it.images.isNotEmpty() },
                )
            }
    }

    override fun onEvent(event: GalleryEvent.Action) {
        when (event) {
            is GalleryEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
        }
    }
}
