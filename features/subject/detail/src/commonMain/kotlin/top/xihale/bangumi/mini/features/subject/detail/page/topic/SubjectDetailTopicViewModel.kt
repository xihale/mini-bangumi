package top.xihale.bangumi.mini.features.subject.detail.page.topic

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.types.PublishPostType
import top.xihale.bangumi.mini.shared.core.types.list.ListTopicType
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.model.request.list.topic.ListTopicParam
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository

/**
 * 按条目 ID 获取或复用 [SubjectDetailTopicViewModel] 实例。
 *
 * @param subjectId 条目 ID。
 */
@Composable
fun koinSubjectDetailTopicViewModel(subjectId: Long): SubjectDetailTopicViewModel {
    return koinViewModel(
        key = subjectId.toString(),
        parameters = { parametersOf(subjectId) },
    )
}

/**
 * 条目详情讨论话题列表 ViewModel。
 *
 * @param subjectId 条目 ID。
 * @param topicRepository 话题数据仓库。
 * @param personalStateStore 全局个人状态事件存储，用于监听条目讨论发布成功事件。
 */
class SubjectDetailTopicViewModel(
    private val subjectId: Long,
    topicRepository: TopicRepository,
    private val personalStateStore: PersonalStateStore,
) : BaseViewModel<Any, Any, Any>() {

    private val topicController = topicRepository.fetchTopicPager(
        ListTopicParam(
            type = ListTopicType.SUBJECT_TARGET,
            subjectID = subjectId,
        ),
    )

    internal val topics = topicController.flow.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            personalStateStore.publishSuccess
                .filter {
                    it.type == PublishPostType.TOPIC_SUBJECT &&
                        it.publishAttachId.toLongOrNull() == subjectId
                }
                .collect {
                    topicController.refresh()
                }
        }
    }

    override fun createInitialState() = Unit

    override fun onEvent(event: Any) = Unit
}
