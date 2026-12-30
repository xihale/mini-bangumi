package top.xihale.bangumi.mini.features.main.tab.tracking.business

import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject

/**
 * [TrackingSideEffect]
 *
 * @author why
 * @since 2025/1/12
 */
sealed class TrackingSideEffect {
    /**
     * 提示用户确认将已追完的条目标记为看过/读过，并可顺手评分或撰写吐槽。
     *
     * @param subject 已完成最终进度的条目数据。
     */
    data class OpenCompletionDialog(val subject: ComposeSubject) : TrackingSideEffect()
}