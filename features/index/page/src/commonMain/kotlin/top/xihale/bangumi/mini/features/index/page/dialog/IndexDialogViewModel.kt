package top.xihale.bangumi.mini.features.index.page.dialog

import androidx.compose.runtime.Composable
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.index_add_related_success
import top.xihale.bangumi.mini.core_resource.resources.index_create_success
import top.xihale.bangumi.mini.core_resource.resources.index_dialog_login_required
import top.xihale.bangumi.mini.shared.core.exception.UiMessageException
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.SingleFlightMutationGuard
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postEffect
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.utils.UiError
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateIndexParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.IndexCreateParam
import top.xihale.bangumi.mini.shared.data.repository.IndexRepository
import kotlinx.collections.immutable.toPersistentList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.orbitmvi.orbit.syntax.Syntax

@Composable
fun koinIndexDialogViewModel(
    param: IndexCreateParam,
): IndexDialogViewModel {
    return koinViewModel(
        key = param.uniqueKey,
        parameters = { parametersOf(param) }
    )
}

/**
 * [IndexDialogViewModel]
 *
 * @author why
 * @since 2025/1/12
 */
class IndexDialogViewModel(
    private val indexRepository: IndexRepository,
    private val param: IndexCreateParam,
    private val userManager: UserManager,
) : BaseViewModel<IndexDialogState, IndexDialogSideEffect, IndexDialogEvent.Action>() {
    private val createIndexGuard = SingleFlightMutationGuard()
    internal var stringResolver: suspend (StringResource) -> String = { getString(it) }

    override fun initBaseState(): UiState<IndexDialogState> = initBaseLoadingState()

    override fun createInitialState() = IndexDialogState()

    override fun onEvent(event: IndexDialogEvent.Action) {
        when (event) {
            is IndexDialogEvent.Action.OnRefresh -> refresh(event.loading)
            is IndexDialogEvent.Action.OnSaveToCollection -> onSaveToCollection(event.indexId, event.comment)
            is IndexDialogEvent.Action.OnCreateIndex -> onCreateIndex(event.title, event.desc, event.isPrivate)
            IndexDialogEvent.Action.OnRefreshCollection -> onRefreshCollection()
        }
    }

    override suspend fun Syntax<UiState<IndexDialogState>, UiSideEffect<IndexDialogSideEffect>>.refreshSync() {
        val username = userManager.userInfo.username
        if (username.isBlank()) {
            reduceError { UiMessageException(UiError.Resource(Res.string.index_dialog_login_required)) }
            return
        }
        indexRepository.fetchUserCreatedIndex(username)
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(indexList = it.toPersistentList()) }
            }
    }

    private fun onRefreshCollection() = intent {
        val username = userManager.userInfo.username
        if (username.isBlank()) {
            reduceError { UiMessageException(UiError.Resource(Res.string.index_dialog_login_required)) }
            return@intent
        }
        indexRepository.fetchUserCreatedIndex(username)
            .onFailure { reduceError { it } }
            .onSuccess {
                reduceData { state.copy(indexList = it.toPersistentList()) }
            }
    }

    private fun onSaveToCollection(indexId: Long, comment: String) = intent {
        val requestParam = param.copy(comment = comment.trim().ifBlank { null })
        withActionLoading { indexRepository.submitIndexAddRelated(indexId, requestParam) }
            .onSuccess {
                postToast { stringResolver(Res.string.index_add_related_success) }

                postEffect { IndexDialogSideEffect.OnSaveSuccess }
            }
    }

    private fun onCreateIndex(
        title: String,
        desc: String,
        isPrivate: Boolean,
    ) = intent {
        createIndexGuard.runIfIdle {
            reduceData { state.copy(creatingIndex = true) }
            try {
                withActionLoading {
                    indexRepository.submitCreateIndex(
                        CreateIndexParam(
                            title = title,
                            desc = desc,
                            isPrivate = isPrivate,
                        )
                    )
                }.onSuccess {
                    postToast { stringResolver(Res.string.index_create_success) }
                    postEffect { IndexDialogSideEffect.OnCreateIndexSuccess }
                    onRefreshCollection()
                }
            } finally {
                reduceData { state.copy(creatingIndex = false) }
            }
        }
    }
}