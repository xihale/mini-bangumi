package top.xihale.bangumi.mini.features.publish.main.business

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.input.TextFieldValue
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource

/**
 * [PublishMainState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class PublishMainState(
    @PublishPostType val type: Int = PublishPostType.TIMELINE_STATUS,
    val title: StringResource,
    val subject: TextFieldValue = TextFieldValue(""),
    val content: TextFieldValue = TextFieldValue(""),
    val turnstileToken: String = "",
    val turnstileRefreshKey: Long = 0,

    val attachSubjects: SerializeList<ComposeSubject> = persistentListOf(),
    val attachTags: SerializeList<String> = persistentListOf(),
    val public: Boolean = true,

    val initialSubject: String = "",
    val initialContent: String = "",
    val initialAttachSubjects: SerializeList<ComposeSubject> = persistentListOf(),
    val initialAttachTags: SerializeList<String> = persistentListOf(),
    val initialPublic: Boolean = true,
) {
    /**
     * 当前是否存在尚未发布的草稿内容或元信息改动。
     */
    val hasUnsavedDraft: Boolean
        get() = subject.text != initialSubject
                || content.text != initialContent
                || attachSubjects != initialAttachSubjects
                || attachTags != initialAttachTags
                || public != initialPublic

    val canPublish: Boolean
        get() = content.text.isNotBlank() && turnstileToken.isNotBlank() && (needsTitle.not() || subject.text.isNotBlank())

    /**
     * 需要标题的发布
     */
    val needsTitle: Boolean
        get() = type == PublishPostType.BLOG
                || type == PublishPostType.TOPIC_GROUP
                || type == PublishPostType.TOPIC_SUBJECT

    companion object {
        const val MAX_ATTACH_SUBJECT_COUNT = 5
    }
}
