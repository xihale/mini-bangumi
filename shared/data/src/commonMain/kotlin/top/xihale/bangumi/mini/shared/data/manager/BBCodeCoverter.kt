@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.data.manager

import top.xihale.bangumi.mini.shared.core.utils.getBangumiSmileUrl
import com.xiaoyv.library.convert.BBCodeToHtml
import com.xiaoyv.library.convert.DefaultSmileTextReplacement


val bbCodeConverter = BBCodeToHtml(listOf(BgmDefaultSmileTextReplacement()))

fun String.bbcodeToHtml(escapeHtml: Boolean = true): String {
    return bbCodeConverter.convert(this, escapeHtml = escapeHtml)
}

class BgmDefaultSmileTextReplacement : DefaultSmileTextReplacement() {
    override fun renderSmile(smileId: String, prefix: String): String {
        val url = getBangumiSmileUrl(smileId) ?: "https://lain.bgm.tv/img/smiles/tv_vs/bgm_232.png"
        return "<img src=\"$url\" class=\"smile smile-$prefix\" smileid=\"$smileId\">"
    }
}