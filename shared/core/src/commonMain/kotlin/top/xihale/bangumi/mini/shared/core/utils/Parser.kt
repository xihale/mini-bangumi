@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.core.utils

import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.select.Elements
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.parse_data_none
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import org.jetbrains.compose.resources.getString

/**
 * Parse background-image background-image:url('//lain.bgm.tv/r/100x100/pic/cover/l/eb/e9/397808_m3g00.jpg');
 */
fun String.fetchStyleBackgroundUrl(): String {
    val imageUrl = "url\\((.*?)\\)".toRegex().find(this)?.groupValues?.getOrNull(1).orEmpty()
        .replace("['|\"]".toRegex(), "")
    if (imageUrl.startsWith("//")) {
        return "https:$imageUrl"
    }
    return imageUrl
}

val blankImageUrlRegex = "https://.*/(info_only\\.png|no_icon\\.jpg|no_photo\\.png|no_icon_subject\\.png|icon\\.jpg)".toRegex()

/**
 * 检测图片链接是否合法
 */
fun String.sanitizeImageUrl(): String {
    val imageUrl = when {
        startsWith("//") -> "https:$this"
        startsWith("/") -> "https://lain.bgm.tv$this"
        else -> this
    }
    return imageUrl
        .bgmImageUrl(BgmImageVariant.ORIGINAL)
        .ifBlank { "https://lain.bgm.tv/img/no_icon_subject.png" }
}

fun String?.parseCount(): Int {
    val orNull = this?.toIntOrNull()
    if (orNull != null) return orNull
    return "(\\d+)".toRegex().find(this ?: return 0)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
}

fun Elements.href() = attr("href")
fun Element.href() = attr("href")

fun Element.hrefId() = href()
    .substringAfterLast("/")
    .substringBefore("?")

fun Elements.hrefId() = href()
    .substringAfterLast("/")
    .substringBefore("?")

fun Element.hrefLongId() = hrefId().parseCount().toLong()
fun Elements.hrefLongId() = hrefId().parseCount().toLong()

fun Elements.firsTextNode() = textNodes().firstOrNull()?.text().orEmpty()
fun Element.firsTextNode() = textNodes().firstOrNull()?.text().orEmpty()

fun Element.parseStar(): Double {
    return select(".starstop-s > span, .starstop > span").attr("class")
        .split(" ")
        .find { it.startsWith("stars") }.orEmpty()
        .replace("stars", "")
        .toDoubleOrNull() ?: 0.0
}

fun Elements.parseStar(): Double {
    return select(".starstop-s > span").attr("class")
        .split(" ")
        .find { it.startsWith("stars") }.orEmpty()
        .replace("stars", "")
        .toDoubleOrNull() ?: 0.0
}

suspend fun <T : Element> T.requireNoError() {
    val errorMsg = select("#colunmNotice .text").text().trim()
    if (errorMsg.isNotBlank()) {
        throw ApiException(errorMsg.ifBlank { getString(Res.string.parse_data_none) })
    }
}

/**
 * 提取页面的 FormHash，这个值每个用户是固定的
 */
fun Element.parserFormHash(): String {
    val fromHashFunName = "(ignoreUser|erasePM)"
    val formHash = select("input[name=formhash]").attr("value")
        .ifBlank {
            val a = "gh=(\\S+?)\"".toRegex().groupValueOne(toString())
            a.trim()
        }
        .ifBlank {
            val b = "$fromHashFunName\\('[\\s\\S]+?'\\s*,\\s*'(.*?)'\\)".toRegex()
                .groupValue(toString(), 2)
            b.trim()
        }
        .ifBlank {
            val c = "disconnectFriend\\(\\d+?\\s*,\\s*'[\\s\\S]+?'\\s*,\\s*'(.*?)'\\)".toRegex()
                .groupValueOne(toString())
            c.trim()
        }

    debugLog { "页面 FormHash: $formHash" }
    return formHash
}








