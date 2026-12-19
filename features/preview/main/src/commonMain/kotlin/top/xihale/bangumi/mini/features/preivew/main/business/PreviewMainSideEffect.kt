package top.xihale.bangumi.mini.features.preivew.main.business

import io.github.vinceglb.filekit.PlatformFile

/**
 * [PreviewMainSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class PreviewMainSideEffect {
    data class OnShareMedia(val file: PlatformFile) : PreviewMainSideEffect()
    data class OnCopyLink(val url: String) : PreviewMainSideEffect()
    data class OnOpenInBrowser(val url: String) : PreviewMainSideEffect()
}