package top.xihale.bangumi.mini.features.subject.page.business

import androidx.compose.runtime.Immutable
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import kotlinx.collections.immutable.persistentListOf

/**
 * [SubjectPageState]
 *
 * @author why
 * @since 2025/1/12
 */
@Immutable
data class SubjectPageState(
    val param: ListSubjectParam,
    val editingSubject: ComposeSubject = ComposeSubject.Empty,
    val myTags: SerializeList<ComposeTag> = persistentListOf(),
    val collectionLoading: LoadingState = LoadingState.NotLoading,
)
