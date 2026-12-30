@file:Suppress("unused", "SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.IntDef

/**
 * Class: [ReportType]
 *
 * @author why
 * @since 11/25/23
 */
@IntDef(
    ReportType.UNKNOWN,
    ReportType.USER,
    ReportType.GROUP_ARTICLE,
    ReportType.GROUP_ARTICLE_COMMENT,
    ReportType.SUBJECT_ARTICLE,
    ReportType.SUBJECT_ARTICLE_COMMENT,
    ReportType.EP_COMMENT,
    ReportType.CHARACTER_COMMENT,
    ReportType.PERSON_COMMENT,
    ReportType.BLOG,
    ReportType.BLOG_COMMENT,
    ReportType.TIMELINE,
    ReportType.TIMELINE_COMMENT,
    ReportType.INDEX,
    ReportType.INDEX_COMMENT
)
@Retention(AnnotationRetention.SOURCE)
annotation class ReportType {

    companion object {
        const val UNKNOWN = 0

        /** 用户 */
        const val USER = 6

        /** 小组话题 */
        const val GROUP_ARTICLE = 7

        /** 小组回复 */
        const val GROUP_ARTICLE_COMMENT = 8

        /** 条目话题 */
        const val SUBJECT_ARTICLE = 9

        /** 条目回复 */
        const val SUBJECT_ARTICLE_COMMENT = 10

        /** 章节回复 */
        const val EP_COMMENT = 11

        /** 角色回复 */
        const val CHARACTER_COMMENT = 12

        /** 人物回复 */
        const val PERSON_COMMENT = 13

        /** 日志 */
        const val BLOG = 14

        /** 日志回复 */
        const val BLOG_COMMENT = 15

        /** 时间线 */
        const val TIMELINE = 16

        /** 时间线回复 */
        const val TIMELINE_COMMENT = 17

        /** 目录 */
        const val INDEX = 18

        /** 目录回复 */
        const val INDEX_COMMENT = 19
    }
}
