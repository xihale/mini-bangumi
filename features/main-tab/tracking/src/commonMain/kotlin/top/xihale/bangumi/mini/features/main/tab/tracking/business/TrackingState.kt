package top.xihale.bangumi.mini.features.main.tab.tracking.business

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeEpisode
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHomeProgress
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.types.settings.SettingTrackingSortMode
import top.xihale.bangumi.mini.shared.ui.component.tab.ComposeTextTab
import top.xihale.bangumi.mini.shared.ui.view.subject.ComposeTrackingStepOption

/**
 * [TrackingState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class TrackingState(
    val tabs: SerializeList<ComposeTextTab<Int>> = persistentListOf(),
    val progressAll: SerializeList<ComposeHomeProgress> = persistentListOf(),
    val progressAnime: SerializeList<ComposeHomeProgress> = persistentListOf(),
    val progressBook: SerializeList<ComposeHomeProgress> = persistentListOf(),
    val progressReal: SerializeList<ComposeHomeProgress> = persistentListOf(),
    val progressGame: SerializeList<ComposeHomeProgress> = persistentListOf(),
    /**
     * 在后台线程预过滤后的「全部」分页列表。
     */
    val filteredAll: ImmutableList<ComposeHomeProgress> = persistentListOf(),
    /**
     * 在后台线程预过滤后的「动画」分页列表。
     */
    val filteredAnime: ImmutableList<ComposeHomeProgress> = persistentListOf(),
    /**
     * 在后台线程预过滤后的「书籍」分页列表。
     */
    val filteredBook: ImmutableList<ComposeHomeProgress> = persistentListOf(),
    /**
     * 在后台线程预过滤后的「三次元」分页列表。
     */
    val filteredReal: ImmutableList<ComposeHomeProgress> = persistentListOf(),
    /**
     * 在后台线程预过滤后的「游戏」分页列表。
     */
    val filteredGame: ImmutableList<ComposeHomeProgress> = persistentListOf(),
    /**
     * 按条目 ID 索引的预计算追番卡片投影，避免在主线程组合阶段排序剧集与解析放送日期。
     */
    val cardProjections: ImmutableMap<Long, ComposeTrackingCardProjection> = persistentMapOf(),

    /**
     * 用于固定条目显示位置的 ID 顺序列表 (All)
     */
    val allOrder: SerializeList<Long> = persistentListOf(),
    /**
     * 用于固定条目显示位置的 ID 顺序列表 (Anime)
     */
    val animeOrder: SerializeList<Long> = persistentListOf(),
    /**
     * 用于固定条目显示位置的 ID 顺序列表 (Book)
     */
    val bookOrder: SerializeList<Long> = persistentListOf(),
    /**
     * 用于固定条目显示位置的 ID 顺序列表 (Real)
     */
    val realOrder: SerializeList<Long> = persistentListOf(),
    /**
     * 用于固定条目显示位置的 ID 顺序列表 (Game)
     */
    val gameOrder: SerializeList<Long> = persistentListOf(),
    val collectionLoading: LoadingState = LoadingState.NotLoading,
    val editingSubjectId: Long = 0L,
    val editingCommonTags: SerializeList<ComposeTag> = persistentListOf(),
    val editingMyTags: SerializeList<ComposeTag> = persistentListOf(),
    /**
     * 当前等待延迟提交的进度更新撤销提示信息；为空时不展示撤销条。
     */
    val pendingUndo: ComposePendingProgressUndo? = null,
    /**
     * 内联标题筛选关键词。
     */
    val filterQuery: String = "",
    /**
     * 是否启用“今日放送”快捷筛选。
     */
    val filterAiringToday: Boolean = false,
    /**
     * 是否启用“有未看已播”快捷筛选。
     */
    val filterHasUnwatchedAired: Boolean = false,
    /**
     * 已置顶条目的 ID 列表（按置顶顺序排列）。
     */
    val pinnedSubjectIds: SerializeList<Long> = persistentListOf(),
    /**
     * 当前生效的追番进度排序模式，取值见 [SettingTrackingSortMode]。
     */
    @field:SettingTrackingSortMode
    val sortMode: Int = SettingTrackingSortMode.ON_AIR,
    /**
     * 当前是否启用倒序排列。
     */
    val sortDesc: Boolean = false,
    /**
     * 「全部」分页中是否合并展示「在玩」游戏条目。
     */
    val showGameInAll: Boolean = true,
    /**
     * 是否已关闭追番进度 `+` 按钮长按滑动批量跳转提示。
     */
    val trackingSlideHintDismissed: Boolean = false,
) {
    /**
     * 当前是否存在任意生效中的内联筛选条件。
     */
    val hasActiveFilters: Boolean
        get() = filterQuery.isNotBlank() || filterAiringToday || filterHasUnwatchedAired
}

/**
 * 单条追番卡片的不可变预计算投影，在后台线程生成供 UI 组合直接读取。
 *
 * @param unwatchedEps 按 `sortOrder` 升序排列的未看主线剧集（无正片时回退至全部剧集）。
 * @param slideOptions 长按 `+` 滑动批量跳转的候选步进选项（按界面展示倒序排列）。
 * @param airedMainCount 当前已放送的主线剧集数量（无正片时回退至全部剧集）。
 * @param hasUnwatchedAired 是否存在已放送但尚未标记为已看的主线剧集。
 * @param nextToWatchKey 下一话待看正片剧集的唯一标识，不存在时为 `null`。
 */
@Immutable
data class ComposeTrackingCardProjection(
    val unwatchedEps: ImmutableList<ComposeEpisode> = persistentListOf(),
    val slideOptions: ImmutableList<ComposeTrackingStepOption> = persistentListOf(),
    val airedMainCount: Int = 0,
    val hasUnwatchedAired: Boolean = false,
    val nextToWatchKey: String? = null,
) {
    companion object {
        val Empty = ComposeTrackingCardProjection()
    }
}

/**
 * 追番进度延迟提交时的撤销提示数据模型。
 *
 * @param id 本次待提交操作的唯一标识，用于匹配撤销与重置倒计时动画。
 * @param subjectId 对应条目 ID。
 * @param targetLabel 目标话数或卷数展示文本（如 `"8"`）。
 * @param isVolume 是否为书籍卷数进度。
 * @param durationMillis 延迟提交倒计时总时长（毫秒）。
 */
@Immutable
data class ComposePendingProgressUndo(
    val id: Long,
    val subjectId: Long,
    val targetLabel: String,
    val isVolume: Boolean = false,
    val durationMillis: Long = UNDO_TIMEOUT_MS,
) {
    companion object {
        const val UNDO_TIMEOUT_MS = 3500L
    }
}
