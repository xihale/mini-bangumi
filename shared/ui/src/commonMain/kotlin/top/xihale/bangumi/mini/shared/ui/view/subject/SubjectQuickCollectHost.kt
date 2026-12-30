package top.xihale.bangumi.mini.shared.ui.view.subject

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.collect_cancel_success
import top.xihale.bangumi.mini.core_resource.resources.collect_success
import top.xihale.bangumi.mini.shared.core.mvi.SingleFlightMutationGuard
import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.LoadingState
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.PersonalStateStore
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CollectionSubjectProgressParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeTag
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubject
import top.xihale.bangumi.mini.shared.data.repository.CollectionRepository
import top.xihale.bangumi.mini.shared.data.repository.SubjectRepository
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.BottomSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.dialog.sheet.rememberSheetDialogState
import top.xihale.bangumi.mini.shared.ui.component.popup.LocalPopupTipState
import top.xihale.bangumi.mini.shared.ui.component.popup.PopupTipState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.koin.compose.currentKoinScope

/**
 * 全局条目快捷收藏触发入口，直接传入当前卡片的 [ComposeSubject] 以实现秒开弹窗。
 */
val LocalSubjectQuickCollect = staticCompositionLocalOf<(ComposeSubject) -> Unit> { {} }

/**
 * 全局条目快捷收藏触发入口（支持指定初始收藏状态覆写，例如完成流程预选 [CollectionType.DONE]）。
 */
val LocalSubjectQuickCollectWithType = staticCompositionLocalOf<(ComposeSubject, Int?) -> Unit> { { _, _ -> } }

/**
 * 全局条目快捷收藏弹窗控制器。
 *
 * 长按卡片后立即弹出弹窗；「常用标签」与「我的标签」仅在用户点击对应标签页时按需懒加载。
 * 仓储与会话管理器通过提供函数按需获取，避免在应用首帧组合期提前实例化整条依赖链。
 *
 * @param scope 协程作用域
 * @param subjectRepositoryProvider 条目数据仓储提供函数
 * @param collectionRepositoryProvider 收藏数据仓储提供函数
 * @param userManagerProvider 用户会话管理器提供函数
 * @param personalStateStoreProvider 全局个人状态存储提供函数
 * @param tipState 全局提示条状态
 * @param dialogState 底部收藏弹窗状态
 * @param onRequireSignIn 未登录时触发的登录跳转回调
 * @param isLoginProvider 当前登录态提供函数，默认读取 [userManagerProvider]
 */
@Stable
class SubjectQuickCollectController(
    private val scope: CoroutineScope,
    private val subjectRepositoryProvider: () -> SubjectRepository,
    private val collectionRepositoryProvider: () -> CollectionRepository,
    private val userManagerProvider: () -> UserManager,
    private val personalStateStoreProvider: () -> PersonalStateStore,
    private val tipState: PopupTipState,
    val dialogState: BottomSheetDialogState,
    private val onRequireSignIn: () -> Unit = {},
    private val isLoginProvider: () -> Boolean = { userManagerProvider().isLogin },
) {
    private val subjectRepository: SubjectRepository get() = subjectRepositoryProvider()
    private val collectionRepository: CollectionRepository get() = collectionRepositoryProvider()
    private val personalStateStore: PersonalStateStore get() = personalStateStoreProvider()
    private val submitGuard = SingleFlightMutationGuard()
    internal var stringResolver: suspend (StringResource) -> String = { getString(it) }
    var editingSubject by mutableStateOf(ComposeSubject.Empty)
        private set

    var initialCollectionTypeOverride by mutableStateOf<Int?>(null)
        private set

    var myTags by mutableStateOf(persistentListOf<ComposeTag>())
        private set

    var collectionLoading by mutableStateOf<LoadingState>(LoadingState.NotLoading)
        private set

    var commonTagsLoading by mutableStateOf(false)
        private set

    var myTagsLoading by mutableStateOf(false)
        private set

    /**
     * 使用已有条目数据立即弹出快捷收藏弹窗。
     *
     * 若条目缺少收藏状态，会在后台静默请求轻量详情接口以回填既有评分/状态/评价，
     * 不会阻塞弹窗弹出，也不会预抓取网页个人标签。
     *
     * @param subject 目标条目。
     * @param initialTypeOverride 可选初始收藏状态覆写（如完成流程传入 [CollectionType.DONE]）。
     */
    fun open(
        subject: ComposeSubject,
        @CollectionType initialTypeOverride: Int? = null,
    ) {
        if (subject == ComposeSubject.Empty || subject.id <= 0L) return
        if (!isLoginProvider()) {
            onRequireSignIn()
            return
        }

        val initialInterest = subject.interest
        editingSubject = subject
        initialCollectionTypeOverride = initialTypeOverride
        myTags = persistentListOf()
        commonTagsLoading = false
        myTagsLoading = false
        collectionLoading = LoadingState.NotLoading
        dialogState.show()

        if (initialInterest.type == CollectionType.UNKNOWN) {
            scope.launch {
                subjectRepository.fetchSubjectDetail(subject.id)
                    .onSuccess { detail ->
                        if (editingSubject.id == subject.id) {
                            editingSubject = editingSubject.copy(
                                eps = if (editingSubject.eps == 0) detail.eps else editingSubject.eps,
                                volumes = if (editingSubject.volumes == 0) detail.volumes else editingSubject.volumes,
                                interest = if (editingSubject.interest == initialInterest) {
                                    detail.interest
                                } else {
                                    editingSubject.interest
                                },
                                tags = if (editingSubject.tags.isEmpty()) detail.tags else editingSubject.tags,
                            )
                        }
                    }
            }
        }
    }

    /**
     * 用户点击「常用标签」后懒加载条目常用标签。
     */
    fun loadCommonTags() {
        val subject = editingSubject
        if (subject == ComposeSubject.Empty || subject.id <= 0L || commonTagsLoading) return
        if (subject.tags.isNotEmpty()) return

        commonTagsLoading = true
        scope.launch {
            try {
                subjectRepository.fetchSubjectDetail(subject.id)
                    .onSuccess { detail ->
                        if (editingSubject.id == subject.id && detail.tags.isNotEmpty()) {
                            editingSubject = editingSubject.copy(tags = detail.tags)
                        }
                    }
                    .onFailure {
                        tipState.showToast(it.toUiError().resolve())
                    }
            } finally {
                if (editingSubject.id == subject.id) {
                    commonTagsLoading = false
                }
            }
        }
    }

    /**
     * 用户点击「我的标签」后懒加载用户个人标签。
     */
    fun loadMyTags() {
        val subject = editingSubject
        if (subject == ComposeSubject.Empty || subject.id <= 0L || myTagsLoading) return
        if (myTags.isNotEmpty()) return

        myTagsLoading = true
        scope.launch {
            try {
                subjectRepository.fetchMySubjectTags(subject.id)
                    .onSuccess { tags ->
                        if (editingSubject.id == subject.id) {
                            myTags = tags.toPersistentList()
                        }
                    }
                    .onFailure {
                        tipState.showToast(it.toUiError().resolve())
                    }
            } finally {
                if (editingSubject.id == subject.id) {
                    myTagsLoading = false
                }
            }
        }
    }

    /**
     * 提交当前弹窗中的收藏修改并广播全局同步事件；若同时修改了书籍阅读进度，则在收藏保存成功后顺次提交进度。
     *
     * 当收藏已保存成功但进度更新失败时，保留已保存的收藏状态并通过提示条上报进度错误。
     *
     * @param param 要更新的收藏参数。
     * @param progressParam 可选的书籍阅读进度更新参数。
     */
    fun submit(
        param: CollectionSubjectParam,
        progressParam: CollectionSubjectProgressParam? = null,
    ) {
        val subject = editingSubject
        if (subject == ComposeSubject.Empty || subject.id <= 0L) return
        if (collectionLoading == LoadingState.Loading || !scope.isActive) return
        if (!submitGuard.tryAcquire()) return

        collectionLoading = LoadingState.Loading
        scope.launch {
            try {
                collectionRepository.submitUpdateSubjectCollection(subject.id, param)
                    .onFailure {
                        tipState.showToast(it.toUiError().resolve())
                        collectionLoading = LoadingState.Error(it)
                    }
                    .onSuccess {
                        var updatedSubject = subject.copy(interest = subject.interest.updateFrom(param))
                        editingSubject = updatedSubject

                        if (progressParam != null) {
                            collectionRepository.submitUpdateSubjectProgress(subject.id, progressParam)
                                .onSuccess {
                                    updatedSubject = updatedSubject.copy(
                                        interest = updatedSubject.interest.updateFrom(progressParam),
                                    )
                                    editingSubject = updatedSubject
                                    tipState.showToast(stringResolver(Res.string.collect_success))
                                }
                                .onFailure { progressError ->
                                    tipState.showToast(progressError.toUiError().resolve())
                                }
                        } else {
                            tipState.showToast(stringResolver(Res.string.collect_success))
                        }

                        collectionLoading = LoadingState.NotLoading
                        personalStateStore.emitSubjectUpdated(
                            id = subject.id,
                            data = updatedSubject,
                            isMutation = true,
                        )
                        personalStateStore.emitUpdateTrackingSuccess(subject.id)
                    }
            } finally {
                if (collectionLoading == LoadingState.Loading) {
                    collectionLoading = LoadingState.NotLoading
                }
                submitGuard.release()
            }
        }
    }

    /**
     * 删除当前弹窗中条目的收藏状态并广播全局同步事件。
     *
     * 当条目为空、尚未收藏或已有收藏变更请求在途时直接忽略；失败时保留弹窗并上报错误以便重试。
     */
    fun remove() {
        val subject = editingSubject
        if (subject == ComposeSubject.Empty || subject.id <= 0L) return
        if (subject.interest.type == CollectionType.UNKNOWN) return
        if (collectionLoading == LoadingState.Loading || !scope.isActive) return
        if (!submitGuard.tryAcquire()) return

        collectionLoading = LoadingState.Loading
        scope.launch {
            try {
                collectionRepository.submitRemoveSubjectCollection(subject.id)
                    .onFailure {
                        tipState.showToast(it.toUiError().resolve())
                        collectionLoading = LoadingState.Error(it)
                    }
                    .onSuccess {
                        val updatedSubject = subject.copy(
                            interest = subject.interest.copy(type = CollectionType.UNKNOWN),
                        )
                        editingSubject = updatedSubject
                        tipState.showToast(stringResolver(Res.string.collect_cancel_success))
                        collectionLoading = LoadingState.NotLoading
                        personalStateStore.emitSubjectUpdated(
                            id = subject.id,
                            data = updatedSubject,
                            isMutation = true,
                        )
                        personalStateStore.emitUpdateTrackingSuccess(subject.id)
                    }
            } finally {
                if (collectionLoading == LoadingState.Loading) {
                    collectionLoading = LoadingState.NotLoading
                }
                submitGuard.release()
            }
        }
    }
}

/**
 * 创建并记住 [SubjectQuickCollectController]。
 *
 * @param onRequireSignIn 未登录时触发的登录跳转回调
 */
@Composable
fun rememberSubjectQuickCollectController(
    onRequireSignIn: () -> Unit = {},
): SubjectQuickCollectController {
    val scope = rememberCoroutineScope()
    val koinScope = currentKoinScope()
    val tipState = LocalPopupTipState.current
    val dialogState = rememberSheetDialogState()
    val currentOnRequireSignIn by rememberUpdatedState(onRequireSignIn)

    return remember(scope, koinScope, tipState, dialogState) {
        SubjectQuickCollectController(
            scope = scope,
            subjectRepositoryProvider = { koinScope.get() },
            collectionRepositoryProvider = { koinScope.get() },
            userManagerProvider = { koinScope.get() },
            personalStateStoreProvider = { koinScope.get() },
            tipState = tipState,
            dialogState = dialogState,
            onRequireSignIn = { currentOnRequireSignIn() },
        )
    }
}

/**
 * 全局快捷收藏弹窗宿主容器。
 *
 * @param controller 快捷收藏控制器
 */
@Composable
fun SubjectQuickCollectHost(controller: SubjectQuickCollectController) {
    if (controller.editingSubject != ComposeSubject.Empty) {
        SubjectCollectionDialog(
            state = controller.dialogState,
            subject = controller.editingSubject,
            myTags = controller.myTags,
            loadState = controller.collectionLoading,
            commonTagsLoading = controller.commonTagsLoading,
            myTagsLoading = controller.myTagsLoading,
            onRequestCommonTags = controller::loadCommonTags,
            onRequestMyTags = controller::loadMyTags,
            onCollectionDelete = controller::remove,
            initialCollectionTypeOverride = controller.initialCollectionTypeOverride,
            onCollectionUpdate = controller::submit,
        )
    }
}
