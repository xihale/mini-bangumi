package top.xihale.bangumi.mini.features.subject.page.business

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewModelScope
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_success
import top.xihale.bangumi.mini.core_resource.resources.login_first
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.list.ListSubjectType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.list.subject.ListSubjectParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.bindSubjectDisplayPersonalState
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf


@Composable
fun koinSubjectPageViewModel(param: ListSubjectParam): SubjectPageViewModel {
    return koinViewModel<SubjectPageViewModel>(key = param.uniqueKey) {
        parametersOf(param)
    }
}

/**
 * 条目分页列表 ViewModel，支持长按快捷修改收藏状态并同步全局状态。
 *
 * @param subjectRepository 条目数据仓储
 * @param collectionRepository 收藏数据仓储
 * @param personalStateStore 全局个人状态存储
 * @param userManager 用户会话管理器
 * @param param 分页查询参数
 */
class SubjectPageViewModel(
    private val subjectRepository: SubjectRepository,
    private val collectionRepository: CollectionRepository,
    private val personalStateStore: PersonalStateStore,
    private val userManager: UserManager,
    private val param: ListSubjectParam,
) : BaseViewModel<SubjectPageState, SubjectPageSideEffect, SubjectPageEvent.Action>() {

    private val isMyCollection = param.type == ListSubjectType.USER_COLLECTION &&
        userManager.isLogin &&
        userManager.userInfo.username == param.collection.username

    private val subjectPager = subjectRepository.fetchSubjectPager(param)
    internal val subjects = subjectPager.cachedIn(viewModelScope)

    init {
        subjectPager.bindSubjectDisplayPersonalState(
            scope = viewModelScope,
            personalStateStore = personalStateStore,
            collectionTypeFilter = if (isMyCollection) param.collection.collectionType else null,
        )
    }

    override fun createInitialState() = SubjectPageState(
        param = param
    )

    override fun onEvent(event: SubjectPageEvent.Action) {
        when (event) {
            is SubjectPageEvent.Action.OnRefresh -> refresh(event.loading)
            is SubjectPageEvent.Action.OnPrepareEditCollection -> onPrepareEditCollection(event.subject)
            is SubjectPageEvent.Action.OnUpdateSubjectCollection -> onUpdateSubjectCollection(
                subject = event.subject,
                update = event.param,
            )
        }
    }

    private fun onPrepareEditCollection(subject: ComposeSubject) = intent {
        if (subject == ComposeSubject.Empty || subject.id <= 0L) return@intent
        if (!userManager.isLogin) {
            postToast { getString(Res.string.login_first) }
            return@intent
        }

        if (isMyCollection) {
            reduceData {
                state.copy(
                    editingSubject = subject,
                    myTags = persistentListOf(),
                    collectionLoading = LoadingState.NotLoading,
                )
            }
            postEffect { SubjectPageSideEffect.ShowCollectionDialog }

            val (detailResult, myTagsResult) = coroutineScope {
                val detailDeferred = async { subjectRepository.fetchSubjectDetail(subject.id) }
                val tagsDeferred = async { subjectRepository.fetchMySubjectTags(subject.id).recover { emptyList() } }
                detailDeferred.await() to tagsDeferred.await()
            }
            val tags = detailResult.getOrNull()?.tags
            val myTags = myTagsResult.getOrDefault(emptyList())
            reduceData {
                if (state.editingSubject.id == subject.id) {
                    state.copy(
                        editingSubject = if (!tags.isNullOrEmpty()) {
                            state.editingSubject.copy(tags = tags)
                        } else {
                            state.editingSubject
                        },
                        myTags = myTags.toPersistentList(),
                    )
                } else {
                    state
                }
            }
        } else {
            withActionLoading {
                coroutineScope {
                    val detailDeferred = async { subjectRepository.fetchSubjectDetail(subject.id) }
                    val tagsDeferred = async { subjectRepository.fetchMySubjectTags(subject.id).recover { emptyList() } }
                    detailDeferred.await().map { it to tagsDeferred.await().getOrDefault(emptyList()) }
                }
            }.onFailure {
                postToast { it.toUiError().resolve() }
            }.onSuccess { (detail, tags) ->
                reduceData {
                    state.copy(
                        editingSubject = detail,
                        myTags = tags.toPersistentList(),
                        collectionLoading = LoadingState.NotLoading,
                    )
                }
                postEffect { SubjectPageSideEffect.ShowCollectionDialog }
            }
        }
    }

    private fun onUpdateSubjectCollection(
        subject: ComposeSubject,
        update: CollectionSubjectParam,
    ) = intent {
        reduceData { state.copy(collectionLoading = LoadingState.Loading) }

        collectionRepository.submitUpdateSubjectCollection(subject.id, update)
            .onFailure {
                postToast { it.toUiError().resolve() }
                reduceData { state.copy(collectionLoading = LoadingState.Error(it)) }
            }
            .onSuccess {
                val updatedSubject = subject.copy(interest = subject.interest.updateFrom(update))
                reduceData {
                    state.copy(
                        editingSubject = updatedSubject,
                        collectionLoading = LoadingState.NotLoading,
                    )
                }
                postToast { getString(Res.string.collect_success) }
                personalStateStore.emitSubjectUpdated(
                    id = subject.id,
                    data = updatedSubject,
                    isMutation = true,
                )
                personalStateStore.emitUpdateTrackingSuccess(subject.id)
            }
    }
}
