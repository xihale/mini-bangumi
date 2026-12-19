package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.StringDef
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.type_path_blog
import top.xihale.bangumi.mini.core_resource.resources.type_path_character
import top.xihale.bangumi.mini.core_resource.resources.type_path_ep
import top.xihale.bangumi.mini.core_resource.resources.type_path_friend
import top.xihale.bangumi.mini.core_resource.resources.type_path_group
import top.xihale.bangumi.mini.core_resource.resources.type_path_index
import top.xihale.bangumi.mini.core_resource.resources.type_path_message_box
import top.xihale.bangumi.mini.core_resource.resources.type_path_person
import top.xihale.bangumi.mini.core_resource.resources.type_path_search_mono
import top.xihale.bangumi.mini.core_resource.resources.type_path_search_subject
import top.xihale.bangumi.mini.core_resource.resources.type_path_search_tag
import top.xihale.bangumi.mini.core_resource.resources.type_path_subject
import top.xihale.bangumi.mini.core_resource.resources.type_path_timeline
import top.xihale.bangumi.mini.core_resource.resources.type_path_topic
import top.xihale.bangumi.mini.core_resource.resources.type_path_user
import top.xihale.bangumi.mini.core_resource.resources.type_unknown
import org.jetbrains.compose.resources.StringResource

/**
 * Class: [BgmPathType]
 *
 * @author why
 * @since 11/25/23
 */
@StringDef(
    BgmPathType.TYPE_UNKNOWN,
    BgmPathType.TYPE_CHARACTER,
    BgmPathType.TYPE_GROUP,
    BgmPathType.TYPE_PERSON,
    BgmPathType.TYPE_USER,
    BgmPathType.TYPE_BLOG,
    BgmPathType.TYPE_TOPIC,
    BgmPathType.TYPE_MESSAGE_BOX,
    BgmPathType.TYPE_SEARCH_SUBJECT,
    BgmPathType.TYPE_SEARCH_MONO,
    BgmPathType.TYPE_SEARCH_TAG,
    BgmPathType.TYPE_SUBJECT,
    BgmPathType.TYPE_INDEX,
    BgmPathType.TYPE_EP,
    BgmPathType.TYPE_TIMELINE,
    BgmPathType.TYPE_FRIEND,
    BgmPathType.TYPE_SCORE
)
@Retention(AnnotationRetention.SOURCE)
annotation class BgmPathType {
    companion object {
        const val TYPE_UNKNOWN = ""
        const val TYPE_CHARACTER = "character"
        const val TYPE_GROUP = "group"
        const val TYPE_PERSON = "person"
        const val TYPE_USER = "user"
        const val TYPE_BLOG = "blog"
        const val TYPE_SCORE = "score"
        const val TYPE_TOPIC = "topic"
        const val TYPE_SUBJECT = "subject"
        const val TYPE_MESSAGE_BOX = "pm"
        const val TYPE_INDEX = "index"
        const val TYPE_FRIEND = "friends"
        const val TYPE_EP = "ep"
        const val TYPE_TIMELINE = "timeline"
        const val TYPE_SEARCH_SUBJECT = "subject_search"
        const val TYPE_SEARCH_MONO = "mono_search"
        const val TYPE_SEARCH_TAG = "tag"

        fun string(@BgmPathType type: String): StringResource {
            return when (type) {
                TYPE_SEARCH_SUBJECT -> Res.string.type_path_search_subject
                TYPE_SEARCH_MONO -> Res.string.type_path_search_mono
                TYPE_SEARCH_TAG -> Res.string.type_path_search_tag
                TYPE_CHARACTER -> Res.string.type_path_character
                TYPE_GROUP -> Res.string.type_path_group
                TYPE_PERSON -> Res.string.type_path_person
                TYPE_USER -> Res.string.type_path_user
                TYPE_BLOG -> Res.string.type_path_blog
                TYPE_TOPIC -> Res.string.type_path_topic
                TYPE_SUBJECT -> Res.string.type_path_subject
                TYPE_MESSAGE_BOX -> Res.string.type_path_message_box
                TYPE_INDEX -> Res.string.type_path_index
                TYPE_FRIEND -> Res.string.type_path_friend
                TYPE_EP -> Res.string.type_path_ep
                TYPE_TIMELINE -> Res.string.type_path_timeline
                else -> Res.string.type_unknown
            }
        }
    }
}
