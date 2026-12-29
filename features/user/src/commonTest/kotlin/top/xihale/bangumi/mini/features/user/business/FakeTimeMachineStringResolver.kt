package top.xihale.bangumi.mini.features.user.business

import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.SubjectType

/**
 * [TimeMachineStringResolver] 共享测试替身，供 `:features:user` 单元测试复用。
 */
internal object FakeTimeMachineStringResolver : TimeMachineStringResolver {
    override suspend fun collectionTypeLabel(
        @SubjectType subjectType: Int,
        @CollectionType collectionType: Int,
    ): String = "label:$subjectType:$collectionType"

    override suspend fun emptyCollectionLabel(): String = "empty"

    override suspend fun sectionTitle(@SubjectType subjectType: Int): String = "section:$subjectType"
}
