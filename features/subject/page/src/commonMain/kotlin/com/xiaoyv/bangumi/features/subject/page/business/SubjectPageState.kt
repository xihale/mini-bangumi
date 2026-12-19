package com.xiaoyv.bangumi.features.subject.page.business

import androidx.compose.runtime.Immutable
import com.xiaoyv.bangumi.shared.core.utils.serialization.SerializeList
import com.xiaoyv.bangumi.shared.data.model.request.list.subject.ListSubjectParam
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeTag
import com.xiaoyv.bangumi.shared.data.model.response.bgm.subject.ComposeSubject
import com.xiaoyv.bangumi.shared.core.types.LoadingState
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
