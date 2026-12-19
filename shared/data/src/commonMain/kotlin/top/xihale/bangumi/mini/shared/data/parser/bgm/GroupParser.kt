@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.data.parser.bgm

import com.fleeksoft.ksoup.nodes.Element
import top.xihale.bangumi.mini.shared.core.utils.hrefId
import top.xihale.bangumi.mini.shared.data.marker.AppParserDsl
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroupHomepage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.parser.BaseParser
import kotlinx.collections.immutable.toPersistentList

/**
 * [GroupParser]
 *
 * @author why
 * @since 2025/1/16
 */
@AppParserDsl
class GroupParser(val topicTableParser: TopicTableParser) : BaseParser() {

    suspend fun Element.fetchGroupHomepageConverted(): ComposeGroupHomepage {
        requireNoError()

        val hotGroups = select(".groupsLarge > li").map { item ->
            ComposeGroup(
                name = item.select("a[title]").hrefId(),
                title = item.select("a[title]").attr("title"),
                members = item.select("small").text().parseCount(),
                images = ComposeImages.fromUrl(item.select("img").src())
            )
        }
        val newestGroups = select(".groupsSmall > li").map { item ->
            ComposeGroup(
                name = item.select(".inner > a.avatar").hrefId(),
                title = item.select(".inner > a.avatar").text(),
                members = item.select("small").text().parseCount(),
                images = ComposeImages.fromUrl(item.select("img.avatar").src())
            )
        }

        val topicItems = with(topicTableParser) { fetchGroupTopicTableItem() }

        return ComposeGroupHomepage(
            hotGroups = hotGroups.toPersistentList(),
            newestGroups = newestGroups.toPersistentList(),
            newestTopics = topicItems.toPersistentList()
        )
    }
}