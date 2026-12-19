package top.xihale.bangumi.mini.shared.data.model.request.list.subject

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.types.PersonType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import kotlinx.serialization.Serializable

@Serializable
@Immutable
data class SubjectPersonWorkBody(
    val personId: Long = 0,
    @field:SubjectType val subjectType: Int = SubjectType.UNKNOWN,
    @field:PersonType val position: Int = PersonType.UNKNOWN,
) {
    companion object {
        val Empty = SubjectPersonWorkBody()
    }
}