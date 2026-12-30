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
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_recommendation
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_related
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_topic
import top.xihale.bangumi.mini.core_resource.resources.subject_tab_tracks
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.SubjectDetailTab
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeMonoDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeParade
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRecommendation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.db.ComposeDoubanPhoto
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import org.jetbrains.compose.resources.stringResource
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePlatform
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.Airtime

/**
 * 条目详情头部区域所需的最小不可变数据切片，避免次要区块或收藏状态更新触发头部重组。
 *
 * @param subjectId 条目 ID。
 * @param isSkeleton 是否仍处于条目主体未就绪的骨架状态。
 * @param displayName 头部展示标题（优先中文名）。
 * @param originalName 条目原名。
 * @param coverUrl 头部封面展示图地址。
 * @param previewOriginalUrl 点击封面进入大图预览时的原图地址。
 * @param rank 站内排名。
 * @param score 站内评分。
 * @param locked 条目是否已锁定。
 * @param date 放送或发售日期文案。
 * @param type 条目类型，取值为 [SubjectType] 常量。
 * @param platform 条目平台中文名。
 */
@Immutable
data class SubjectDetailHeaderSlice(
    val subjectId: Long,
    val isSkeleton: Boolean,
    val displayName: String,
    val originalName: String,
    val coverUrl: String,
    val previewOriginalUrl: String,
    val rank: Int,
    val score: Double,
    val locked: Boolean,
    val date: String,
    @SubjectType val type: Int,
    val platform: String,
) {
    /**
     * 组合条目类型、平台与日期的头部元信息文案，与 [ComposeSubject.rememberDisplayDateAndType] 输出保持一致。
     */
    @Composable
    fun rememberDisplayDateAndType(): String {
        val typeText = stringResource(SubjectType.string(type))
        return remember(typeText, platform, date) {
            buildString {
                append(typeText)
                if (platform.isNotBlank()) {
                    append(" - ")
                    append(platform)
                }
                if (date.isNotBlank()) {
                    append(" - ")
                    append(date)
                }
            }
        }
    }
}

/**
 * 条目详情概览标签页所需的不可变数据切片，隔离预览加载态与标签页切换等无关字段。
 *
 * @param id 条目 ID。
 * @param subject 条目主体数据。
 * @param photos 豆瓣预览图列表。
 * @param paradePoints 圣地巡礼地标列表。
 * @param characters 角色列表。
 * @param related 关联条目列表。
 * @param recommendations 相似推荐条目列表。
 * @param myTags 当前用户的个人标签列表。
 * @param loading 收藏操作加载状态。
 */
@Immutable
data class SubjectDetailOverviewSlice(
    val id: Long,
    val subject: ComposeSubject,
    val photos: ImmutableList<ComposeDoubanPhoto.Photo>,
    val paradePoints: ImmutableList<ComposeParade.LitePoint>,
    val characters: ImmutableList<ComposeMonoDisplay>,
    val related: ImmutableList<ComposeSubjectRelation>,
    val recommendations: ImmutableList<ComposeSubjectRecommendation>,
    val myTags: ImmutableList<ComposeTag>,
    val loading: LoadingState,
)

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
    @SerialName("recommendations") val recommendations: SerializeList<ComposeSubjectRecommendation> = persistentListOf(),
    @SerialName("myTags") val myTags: SerializeList<ComposeTag> = persistentListOf(),

    @Transient
    @SubjectDetailTab
    val selectedTab: Int = SubjectDetailTab.OVERVIEW,
    @Transient
    val loading: LoadingState = LoadingState.NotLoading,
    @Transient
    val previewLoading: LoadingState = LoadingState.Loading,
) {

    /**
     * 提取头部展示所需的最小不可变切片。
     */
    fun toHeaderSlice(): SubjectDetailHeaderSlice {
        val isSkeleton = subject == ComposeSubject.Empty
        return SubjectDetailHeaderSlice(
            subjectId = id,
            isSkeleton = isSkeleton,
            displayName = subject.displayName,
            originalName = subject.name,
            coverUrl = subject.images.displayMediumImage,
            previewOriginalUrl = subject.images.displayOriginalUrl
                .ifBlank { subject.images.displayLargeImage },
            rank = subject.rating.rank,
            score = subject.rating.score,
            locked = subject.locked,
            date = if (subject.airtime != Airtime.Empty) subject.airtime.date else "",
            type = subject.type,
            platform = if (subject.platform != ComposePlatform.Empty) subject.platform.typeCN else "",
        )
    }

    /**
     * 提取概览标签页所需的不可变切片。
     */
    fun toOverviewSlice(): SubjectDetailOverviewSlice = SubjectDetailOverviewSlice(
        id = id,
        subject = subject,
        photos = photo.photos,
        paradePoints = parade.litePoints,
        characters = characters,
        related = related,
        recommendations = recommendations,
        myTags = myTags,
        loading = loading,
    )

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
    items.add(ComposeTextTab(SubjectDetailTab.RECOMMENDATION, Res.string.subject_tab_recommendation))
    items.add(ComposeTextTab(SubjectDetailTab.INDEX, Res.string.subject_tab_index))
    items.add(ComposeTextTab(SubjectDetailTab.CHART, Res.string.subject_tab_chart))
    return items.toImmutableList()
}
