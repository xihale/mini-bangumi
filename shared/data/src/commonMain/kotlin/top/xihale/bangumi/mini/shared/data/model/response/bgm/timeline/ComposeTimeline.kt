package top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString
import top.xihale.bangumi.mini.shared.core.types.TimelineCat
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.BLOG
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.DAILY
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.INDEX
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.MONO
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.PROGRESS
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.STATUS
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.SUBJECT
import top.xihale.bangumi.mini.shared.core.types.TimelineCat.Companion.WIKI
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeDateLong
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.manager.bbcodeToHtml
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlogEntry
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisodeRelated
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMono
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction
import top.xihale.bangumi.mini.shared.data.model.response.bgm.index.ComposeIndex
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class ComposeTimeline(
    @SerialName("batch") val batch: Boolean = false,
    @SerialName("cat") @field:TimelineCat val cat: Int = TimelineCat.UNKNOWN,
    @SerialName("createdAt") val createdAt: SerializeDateLong = 0,
    @SerialName("id") val id: Long = 0,
    @SerialName("memo") val memo: ComposeTimelineMemo = ComposeTimelineMemo.Empty,
    @SerialName("replies") val replies: Int = 0,
    @SerialName("source") val source: ComposeTimelineSource = ComposeTimelineSource.Empty,
    @SerialName("type") val type: Int = 0,
    @SerialName("uid") val uid: Long = 0,
    @SerialName("user") val user: ComposeUser = ComposeUser.Empty,
    @SerialName("reactions") val reactions: SerializeList<ComposeReaction> = persistentListOf(),
) {
    @Composable
    fun rememberTimelineTitle(
        onUserClickListener: (ComposeUser) -> Unit = { },
        onGroupClickListener: (ComposeGroup) -> Unit = { },
        onSubjectClickListener: (ComposeSubject) -> Unit = { },
        onEpisodeClickListener: (ComposeEpisodeRelated) -> Unit = {},
        onBlogClickListener: (ComposeBlogEntry) -> Unit = { },
        onIndexClickListener: (ComposeIndex) -> Unit = {},
        onMonoClickListener: (ComposeMono, Int) -> Unit = { _, _ -> },
    ): AnnotatedString = when (cat) {
        DAILY -> memo.daily.rememberTimelineTitle(
            action = type,
            onUserClickListener = onUserClickListener,
            onGroupClickListener = onGroupClickListener
        )

        WIKI -> memo.wiki.rememberTimelineTitle(
            action = type,
            onSubjectClickListener = onSubjectClickListener
        )

        SUBJECT -> memo.subject.rememberTimelineTitle(
            action = type,
            batch = batch,
            onSubjectClickListener = onSubjectClickListener
        )

        PROGRESS -> memo.progress.rememberTimelineTitle(
            action = type,
            onSubjectClickListener = onSubjectClickListener,
            onEpisodeClickListener = onEpisodeClickListener
        )

        STATUS -> memo.status.rememberTimelineTitle(action = type)

        BLOG -> memo.blog.rememberTimelineTitle(
            onBlogClickListener = onBlogClickListener
        )

        INDEX -> memo.index.rememberTimelineTitle(
            onIndexClickListener = onIndexClickListener
        )

        MONO -> memo.mono.rememberTimelineTitle(
            onMonoClickListener = onMonoClickListener,
        )

        else -> AnnotatedString("")
    }

    fun normalized(): ComposeTimeline {
        return copy(
            memo = memo.copy(
                status = memo.status.copy(
                    tsukkomi = memo.status.tsukkomi.bbcodeToHtml()
                )
            )
        )
    }

    companion object {
        val Empty = ComposeTimeline()
    }

}

