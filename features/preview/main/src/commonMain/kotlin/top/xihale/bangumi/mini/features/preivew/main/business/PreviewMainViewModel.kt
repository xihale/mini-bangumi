package top.xihale.bangumi.mini.features.preivew.main.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_save
import top.xihale.bangumi.mini.core_resource.resources.global_save_gallery_success
import top.xihale.bangumi.mini.core_resource.resources.global_set_wallpaper
import top.xihale.bangumi.mini.core_resource.resources.global_set_wallpaper_success
import top.xihale.bangumi.mini.core_resource.resources.global_share
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.utils.errMsg
import top.xihale.bangumi.mini.shared.data.repository.ChoreRepository
import top.xihale.bangumi.mini.shared.libnative.System
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.saveImageToGallery
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.getString

/**
 * [PreviewMainViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class PreviewMainViewModel(
    private val args: Screen.PreviewMain,
    private val choreRepository: ChoreRepository
) : BaseViewModel<PreviewMainState, PreviewMainSideEffect, PreviewMainEvent.Action>() {

    override fun createInitialState() = PreviewMainState(
        items = args.items.toPersistentList(),
        index = args.index,
        contextMenus = persistentListOf(
            ComposeTextTab(0, Res.string.global_save),
            ComposeTextTab(1, Res.string.global_share),
            ComposeTextTab(2, Res.string.global_set_wallpaper),
        ),
        title = if (args.items.size <= 1) "" else "${args.index + 1}/${args.items.size}"
    )

    override fun onEvent(event: PreviewMainEvent.Action) {
        when (event) {
            is PreviewMainEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is PreviewMainEvent.Action.OnPageSelected -> onPageSelected(event.index)
            is PreviewMainEvent.Action.OnSaveMedia -> onSaveMedia()
            is PreviewMainEvent.Action.OnSetWallpaper -> onSetWallpaper()
            is PreviewMainEvent.Action.OnShareMedia -> onShareMedia()
        }
    }

    private fun onPageSelected(index: Int) = intent {
        reduceData {
            state.copy(
                index = index,
                title = if (state.items.size <= 1) "" else "${index + 1}/${state.items.size}"
            )
        }
    }

    private fun onSaveMedia() = intent {
        withActionLoading {
            choreRepository.fetchPictureFileByUrl(state.items[state.index])
                .map { FileKit.saveImageToGallery(it) }
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess {
            postToast { getString(Res.string.global_save_gallery_success) }
        }
    }

    private fun onShareMedia() = intent {
        withActionLoading { choreRepository.fetchPictureFileByUrl(state.items[state.index]) }
            .onFailure { postToast { it.errMsg } }
            .onSuccess { file ->
                postEffect { PreviewMainSideEffect.OnShareMedia(file) }
            }
    }

    private fun onSetWallpaper() = intent {
        withActionLoading {
            choreRepository.fetchPictureFileByUrl(state.items[state.index])
                .map { System.setWallpaper(it) }
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess {
            postToast { getString(Res.string.global_set_wallpaper_success) }
        }
    }
}