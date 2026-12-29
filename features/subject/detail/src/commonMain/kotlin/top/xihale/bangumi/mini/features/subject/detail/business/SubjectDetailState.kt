package top.xihale.bangumi.mini.features.subject.detail.business

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_blog
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_character
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_chart
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_collect_comment
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_episode
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_index
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_overview
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_person
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_preview
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_related
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_topic
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_tracks
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.substringBeforeAnyPunctuation
import top.xihale.bangumi.mini.shared.core.utils.toTrimString
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.chineseNames
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

/**
 * [SubjectDetailState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
@Serializable
data class SubjectDetailState(
    @SerialName("id") val id: Long,
    @SerialName("subject") val subject: ComposeSubject = ComposeSubject.Empty,
    @SerialName("photo") val photo: ComposeDoubanPhoto = ComposeDoubanPhoto.Empty,
    @SerialName("parade") val parade: ComposeParade = ComposeParade.Empty,
    @SerialName("characters") val characters: SerializeList<ComposeMonoDisplay> = persistentListOf(),
    @SerialName("persons") val persons: SerializeList<ComposeMonoDisplay> = persistentListOf(),
    @SerialName("related") val related: SerializeList<ComposeSubjectRelation> = persistentListOf(),
    @SerialName("myTags") val myTags: SerializeList<ComposeTag> = persistentListOf(),

    @Transient
    @SubjectDetailTab
    val selectedTab: Int = SubjectDetailTab.OVERVIEW,
    @Transient
    val loading: LoadingState = LoadingState.NotLoading,
    @Transient
    val previewLoading: LoadingState = LoadingState.Loading,
) {

    fun magnetQuery(episode: ComposeEpisode = ComposeEpisode.Empty): String {
        val ep = if (episode == ComposeEpisode.Empty) "" else listOf(episode.sortOrder, episode.episodeNumber)
            .asSequence()
            .filter { it != 0.0 }
            .map { it.toTrimString().padStart(2, '0') }
            .distinct()
            .joinToString("|")

        return subject.infobox
            .chineseNames(subject.nameCn)
            .let { it + listOf(subject.name) }
            .asSequence()
            .map { it.substringBefore(" ").substringBeforeAnyPunctuation() }
            .distinct()
            .joinToString("|")
            .let { "$it CHT|CHS|GB|简|繁|中 $ep".trim() }
    }

    /**
     * 根据当前条目类型构建详情页标签列表。
     */
    fun buildTabs(): ImmutableList<ComposeTextTab<Int>> = buildSubjectDetailTabs(subject.type)

    @Composable
    fun rememberTabs() = remember(subject.type) { buildTabs() }
}

/**
 * 根据条目类型生成详情页标签列表，统一包含讨论与评论标签页。
 *
 * @param subjectType 条目类型，取值为 [SubjectType] 常量。
 */
internal fun buildSubjectDetailTabs(@SubjectType subjectType: Int): ImmutableList<ComposeTextTab<Int>> {
    val items = mutableListOf<ComposeTextTab<Int>>()
    items.add(ComposeTextTab(SubjectDetailTab.OVERVIEW, Res.string.subject_tab_overview))
    // 动画和三次元和音乐 才显示章节 TAB
    if (subjectType == SubjectType.MUSIC || subjectType == SubjectType.REAL || subjectType == SubjectType.ANIME) {
        items.add(
            ComposeTextTab(
                SubjectDetailTab.EPISODE,
                if (subjectType == SubjectType.MUSIC) Res.string.subject_tab_tracks
                else Res.string.subject_tab_episode
            )
        )
    }
    // 动画和三次元 相关的TAB
    if (subjectType == SubjectType.REAL || subjectType == SubjectType.ANIME) {
        items.add(ComposeTextTab(SubjectDetailTab.PREVIEW, Res.string.subject_tab_preview))
    }
    items.add(ComposeTextTab(SubjectDetailTab.RANT, Res.string.subject_tab_collect_comment))
    items.add(ComposeTextTab(SubjectDetailTab.TOPIC, Res.string.subject_tab_topic))
    items.add(ComposeTextTab(SubjectDetailTab.BLOG, Res.string.subject_tab_blog))
    items.add(ComposeTextTab(SubjectDetailTab.CHARACTER, Res.string.subject_tab_character))
    items.add(ComposeTextTab(SubjectDetailTab.PERSON, Res.string.subject_tab_person))
    items.add(ComposeTextTab(SubjectDetailTab.RELATED, Res.string.subject_tab_related))
    items.add(ComposeTextTab(SubjectDetailTab.INDEX, Res.string.subject_tab_index))
    items.add(ComposeTextTab(SubjectDetailTab.CHART, Res.string.subject_tab_chart))
    return items.toImmutableList()
}
