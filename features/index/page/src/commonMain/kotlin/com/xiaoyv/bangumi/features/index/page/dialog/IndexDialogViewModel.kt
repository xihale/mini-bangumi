package com.xiaoyv.bangumi.features.index.page.dialog

import androidx.compose.runtime.Composable
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.index_add_related_success
import com.xiaoyv.bangumi.core_resource.resources.index_create_success
import com.xiaoyv.bangumi.core_resource.resources.index_dialog_login_required
import com.xiaoyv.bangumi.shared.core.mvi.BaseViewModel
import com.xiaoyv.bangumi.shared.core.mvi.UiSideEffect
import com.xiaoyv.bangumi.shared.core.mvi.UiState
import com.xiaoyv.bangumi.shared.core.mvi.postEffect
import com.xiaoyv.bangumi.shared.core.mvi.postToast
import com.xiaoyv.bangumi.shared.core.mvi.reduceData
import com.xiaoyv.bangumi.shared.core.mvi.reduceError
import com.xiaoyv.bangumi.shared.core.mvi.withActionLoading
import com.xiaoyv.bangumi.shared.core.utils.errMsg
import com.xiaoyv.bangumi.shared.data.manager.app.UserManager
import com.xiaoyv.bangumi.shared.data.model.request.bgm.CreateIndexParam
import com.xiaoyv.bangumi.shared.data.model.request.bgm.IndexCreateParam
import com.xiaoyv.bangumi.shared.data.repository.IndexRepository
import kotlinx.collections.immutable.toPersistentList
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
            val message = getString(Res.string.index_dialog_login_required)
            reduceError { IllegalStateException(message) }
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
            val message = getString(Res.string.index_dialog_login_required)
            reduceError { IllegalStateException(message) }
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
            .onFailure { postToast { it.errMsg } }
            .onSuccess {
                postToast { getString(Res.string.index_add_related_success) }

                postEffect { IndexDialogSideEffect.OnSaveSuccess }
            }
    }

    private fun onCreateIndex(
        title: String,
        desc: String,
        isPrivate: Boolean,
    ) = intent {
        withActionLoading {
            indexRepository.submitCreateIndex(
                CreateIndexParam(
                    title = title,
                    desc = desc,
                    isPrivate = isPrivate,
                )
            )
        }.onFailure {
            postToast { it.errMsg }
        }.onSuccess {
            postToast { getString(Res.string.index_create_success) }
            onRefreshCollection()
        }
    }
}