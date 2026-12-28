package top.xihale.bangumi.mini.features.preivew.main.business

import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.global_copy_link
import top.xihale.bangumi.mini.core_resource.resources.global_copy_success
import top.xihale.bangumi.mini.core_resource.resources.global_open_browser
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
import top.xihale.bangumi.mini.shared.core.utils.toUiError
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
        index = args.index.coerceIn(0, (args.items.size - 1).coerceAtLeast(0)),
        contextMenus = persistentListOf(
            ComposeTextTab(PreviewMainMenu.SAVE, Res.string.global_save),
            ComposeTextTab(PreviewMainMenu.SHARE, Res.string.global_share),
            ComposeTextTab(PreviewMainMenu.SET_WALLPAPER, Res.string.global_set_wallpaper),
            ComposeTextTab(PreviewMainMenu.COPY_LINK, Res.string.global_copy_link),
            ComposeTextTab(PreviewMainMenu.OPEN_BROWSER, Res.string.global_open_browser),
        ),
        title = if (args.items.size <= 1) "" else "${args.index.coerceIn(0, args.items.size - 1) + 1}/${args.items.size}"
    )

    override fun onEvent(event: PreviewMainEvent.Action) {
        when (event) {
            is PreviewMainEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            is PreviewMainEvent.Action.OnPageSelected -> onPageSelected(event.index)
            is PreviewMainEvent.Action.OnSaveMedia -> onSaveMedia()
            is PreviewMainEvent.Action.OnSetWallpaper -> onSetWallpaper()
            is PreviewMainEvent.Action.OnShareMedia -> onShareMedia()
            is PreviewMainEvent.Action.OnCopyLink -> onCopyLink()
            is PreviewMainEvent.Action.OnOpenInBrowser -> onOpenInBrowser()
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

    private fun currentImageUrl(state: PreviewMainState): String? {
        return state.items.getOrNull(state.index)?.takeIf { it.isNotBlank() }
    }

    private fun onSaveMedia() = intent {
        val url = currentImageUrl(state.data) ?: return@intent
        withActionLoading {
            choreRepository.fetchPictureFileByUrl(url)
                .map { FileKit.saveImageToGallery(it) }
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            postToast { getString(Res.string.global_save_gallery_success) }
        }
    }

    private fun onShareMedia() = intent {
        val url = currentImageUrl(state.data) ?: return@intent
        withActionLoading { choreRepository.fetchPictureFileByUrl(url) }
            .onFailure { postToast { it.toUiError().resolve() } }
            .onSuccess { file ->
                postEffect { PreviewMainSideEffect.OnShareMedia(file) }
            }
    }

    private fun onSetWallpaper() = intent {
        val url = currentImageUrl(state.data) ?: return@intent
        withActionLoading {
            choreRepository.fetchPictureFileByUrl(url)
                .map { System.setWallpaper(it) }
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            postToast { getString(Res.string.global_set_wallpaper_success) }
        }
    }

    private fun onCopyLink() = intent {
        val url = currentImageUrl(state.data) ?: return@intent
        postEffect { PreviewMainSideEffect.OnCopyLink(url) }
        postToast { getString(Res.string.global_copy_success) }
    }

    private fun onOpenInBrowser() = intent {
        val url = currentImageUrl(state.data) ?: return@intent
        postEffect { PreviewMainSideEffect.OnOpenInBrowser(url) }
    }
}