package top.xihale.bangumi.mini.shared.data.parser.bgm

import com.fleeksoft.ksoup.nodes.Element
import top.xihale.bangumi.mini.shared.core.utils.formatMills
import top.xihale.bangumi.mini.shared.core.utils.hrefId
import top.xihale.bangumi.mini.shared.core.utils.hrefLongId
import top.xihale.bangumi.mini.shared.data.constant.subjectImage
import top.xihale.bangumi.mini.shared.data.constant.userImage
import top.xihale.bangumi.mini.shared.data.marker.AppParserDsl
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeImages
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.parser.BaseParser
import kotlinx.collections.immutable.toPersistentList

@AppParserDsl
class BlogParser : BaseParser() {

    suspend fun Element.fetchBrowserBlogConverted(): List<ComposeBlogDisplay> {
        requireNoError()
        return select("#entry_list > .item").map { item ->
            val img = item.select(".cover a img")
            val image = img.src()
            val isSubjectCover = img.hasClass("avatarCoverPortrait")
            val title = item.select("h2.title").text()
            val id = item.select("h2.title a").hrefLongId()

            val tls = item.select(".time > a.l")
            val nickname = tls.first()?.text().orEmpty()
            val username = tls.first()?.hrefId().orEmpty()
            val commentCnt = tls.last()?.text().orEmpty().parseCount()

            // 3个情况是正常日志列表，其它是目录内解析填充，没有条目数据
            val subject: ComposeSubject
            if (tls.size == 3) {
                val subjectId = tls[1].hrefLongId()
                val subjectName = tls[1].text()
                subject = ComposeSubject(
                    id = subjectId,
                    images = ComposeImages.fromUrl(if (isSubjectCover) image else subjectImage(subjectId, "medium")),
                    name = subjectName
                )
            } else {
                subject = ComposeSubject.Empty
            }

            val time = item.select(".time").let {
                it.select("a").remove()
                it.text()
                    .substringBeforeLast("·")
                    .substringAfterLast("·")
                    .trim()
            }
            val content = item.select(".content").text()
            val tags = item.select(".tags").text().split(" ").map { it.trim() }

            // 目录内复用解析填充
            val indexNote = item.select("#comment_box").text()
            val indexRelatedId = item.attr("attr-index-related")

            ComposeBlogDisplay(
                id = id,
                tags = tags.toPersistentList(),
                user = ComposeUser(
                    username = username,
                    nickname = nickname,
                    avatar = ComposeImages.fromUrl(if (isSubjectCover) userImage(username) else image)
                ),
                blog = ComposeBlogEntry(
                    id = id,
                    title = title,
                    updatedAt = time.formatMills(),
                    summary = content,
                    replies = commentCnt,
                    icon = subject.images.displayMediumImage
                ),
                indexNote = indexNote,
                indexRelatedId = indexRelatedId,
            )
        }
    }
}