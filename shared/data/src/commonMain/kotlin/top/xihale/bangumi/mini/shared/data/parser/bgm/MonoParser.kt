@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.data.parser.bgm

import com.fleeksoft.ksoup.nodes.Element
import top.xihale.bangumi.mini.shared.core.utils.hrefLongId
import top.xihale.bangumi.mini.shared.data.marker.AppParserDsl
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoCollab
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoWebInfo
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePersonPersonType
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePersonPosition
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.BaseParser
import kotlinx.collections.immutable.toPersistentList

@AppParserDsl
class MonoParser : BaseParser() {

    suspend fun Element.fetchMonoDetailConverted(): ComposeMonoWebInfo {
        requireNoError()
        val infoList = select("#infobox > li")
        val subInfoList = infoList.select("li.sub_container").remove()
        infoList.removeAll(subInfoList)
        val infoHtml = infoList.toMutableList()
        val subInfoHtml = subInfoList.select("ul > li")
        infoHtml.addAll(if (infoHtml.isNotEmpty()) 1 else 0, subInfoHtml)
        infoHtml.removeAll { it.text().contains("别名") }


        val info = infoHtml.joinToString("<br>") { it.infoHtml() }
        val shortInfo = infoHtml.take(10).joinToString("<br>") { it.infoHtml() }

        val columns = select(".columns")
        val indexList = columns.select("#subjectPanelIndex ul > li").map {
            val username = it.attr("data-item-user")
            val avatarUrl = it.select("a.avatar > span").styleAvatarUrl()

            ComposeIndex(
                id = it.select(".innerWithAvatar > a").hrefLongId(),
                title = it.select(".innerWithAvatar > a").text(),
                creator = ComposeUser(
                    id = avatarUrl.avatarUrlId(username),
                    username = username,
                    avatar = ComposeImages.fromUrl(avatarUrl),
                    nickname = it.select("small a").text()
                )
            )
        }

        // 解析合作者列表 (ul.coversSmall)
        val collabs = select("ul.coversSmall > li").map { li ->
            val href = li.select("a.avatar").attr("href")
            val coverUrl = li.select("span.coverNeue").styleAvatarUrl()
                .replace("/crt/m/", "/crt/g/")
            ComposeMonoCollab(
                id = href.substringAfterLast("/").toLongOrNull() ?: 0,
                name = li.select("a.l").text(),
                images = ComposeImages.fromUrl(coverUrl),
                count = li.select("small").text().replace("(", "").replace(")", ""),
            )
        }

        return ComposeMonoWebInfo(
            info = info,
            indexList = indexList.toPersistentList(),
            shortInfo = shortInfo,
            collabs = collabs.toPersistentList(),
        )
    }

    suspend fun Element.fetchPersonWorkPositionConverted(): List<ComposePersonPosition> {
        requireNoError()
        return select(".subjectFilter > .grouped")
            .first { it.select("li.title").text().trim() == "职位" }
            .select("li > a")
            .map {
                ComposePersonPosition(
                    summary = it.text(),
                    type = ComposePersonPersonType.from(it.hrefLongId(), it.text())
                )
            }
    }
}






