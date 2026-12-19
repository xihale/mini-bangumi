@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.StringDef
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.type_topic_blog
import top.xihale.bangumi.mini.core_resource.resources.type_topic_crt
import top.xihale.bangumi.mini.core_resource.resources.type_topic_ep
import top.xihale.bangumi.mini.core_resource.resources.type_topic_group
import top.xihale.bangumi.mini.core_resource.resources.type_topic_index
import top.xihale.bangumi.mini.core_resource.resources.type_topic_person
import top.xihale.bangumi.mini.core_resource.resources.type_topic_subject
import top.xihale.bangumi.mini.core_resource.resources.type_unknown
import org.jetbrains.compose.resources.StringResource

/**
 * Class: [TopicType]
 *
 * @author why
 * @since 11/25/23
 */
@StringDef(
    TopicType.TYPE_UNKNOWN,
    TopicType.TYPE_EP,
    TopicType.TYPE_GROUP,
    TopicType.TYPE_PERSON,
    TopicType.TYPE_CRT,
    TopicType.TYPE_SUBJECT,
    TopicType.TYPE_INDEX,
    TopicType.TYPE_BLOG,
)
@Retention(AnnotationRetention.SOURCE)
annotation class TopicType {
    companion object {
        const val TYPE_UNKNOWN = ""
        const val TYPE_EP = "ep"
        const val TYPE_GROUP = "group"
        const val TYPE_PERSON = "prsn"
        const val TYPE_CRT = "crt"
        const val TYPE_SUBJECT = "subject"
        const val TYPE_INDEX = "index"
        const val TYPE_BLOG = "blog"

        fun isSupportRection(@TopicType type: String): Boolean {
            return type == TYPE_BLOG || type == TYPE_GROUP || type == TYPE_SUBJECT
        }

        fun string(@TopicType type: String): StringResource {
            return when (type) {
                TYPE_EP -> Res.string.type_topic_ep
                TYPE_GROUP -> Res.string.type_topic_group
                TYPE_PERSON -> Res.string.type_topic_person
                TYPE_CRT -> Res.string.type_topic_crt
                TYPE_SUBJECT -> Res.string.type_topic_subject
                TYPE_INDEX -> Res.string.type_topic_index
                TYPE_BLOG -> Res.string.type_topic_blog
                else -> Res.string.type_unknown
            }
        }
    }
}