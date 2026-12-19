package com.xiaoyv.bangumi.features.gallery.business

import com.xiaoyv.bangumi.shared.core.mvi.BaseViewModel
import com.xiaoyv.bangumi.shared.core.mvi.PageStatus
import com.xiaoyv.bangumi.shared.core.mvi.UiSideEffect
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.mvi.reduceData
import com.xiaoyv.bangumi.shared.core.mvi.reduceError
import com.xiaoyv.bangumi.shared.core.types.cache.CacheNamespace
import com.xiaoyv.bangumi.shared.core.types.cache.CacheScope
import com.xiaoyv.bangumi.shared.data.cache.CacheKey
import com.xiaoyv.bangumi.shared.data.cache.CacheOptions
import com.xiaoyv.bangumi.shared.data.cache.MultiLevelCache
import com.xiaoyv.bangumi.shared.data.cache.loadMultiLevelCacheIntoState
import com.xiaoyv.bangumi.shared.data.cache.writeMultiLevelCache
import com.xiaoyv.bangumi.shared.data.usecase.ImageRepoUseCase
import com.xiaoyv.bangumi.shared.ui.component.navigation.Screen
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

    }
}
