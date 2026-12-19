package com.xiaoyv.bangumi.shared.ui.view.subject

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.xiaoyv.bangumi.core_resource.resources.Res
import com.xiaoyv.bangumi.core_resource.resources.collect_success
import com.xiaoyv.bangumi.core_resource.resources.login_first
import com.xiaoyv.bangumi.shared.core.types.CollectionType
import com.xiaoyv.bangumi.shared.core.types.LoadingState
import com.xiaoyv.bangumi.shared.core.utils.errMsg
import com.xiaoyv.bangumi.shared.data.manager.app.PersonalStateStore
import com.xiaoyv.bangumi.shared.data.manager.app.UserManager
import com.xiaoyv.bangumi.shared.data.model.request.bgm.CollectionSubjectParam
import com.xiaoyv.bangumi.shared.data.model.response.bgm.ComposeTag
import com.xiaoyv.bangumi.shared.data.model.response.bgm.subject.ComposeSubject
import com.xiaoyv.bangumi.shared.data.repository.CollectionRepository
import com.xiaoyv.bangumi.shared.data.repository.SubjectRepository
import com.xiaoyv.bangumi.shared.ui.component.dialog.sheet.BottomSheetDialogState
import com.xiaoyv.bangumi.shared.ui.component.dialog.sheet.rememberSheetDialogState
import com.xiaoyv.bangumi.shared.ui.component.popup.LocalPopupTipState
import com.xiaoyv.bangumi.shared.ui.component.popup.PopupTipState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.koinInject

/**
 * 全局条目快捷收藏触发入口，直接传入当前卡片的 [ComposeSubject] 以实现秒开弹窗。
 */
val LocalSubjectQuickCollect = staticCompositionLocalOf<(ComposeSubject) -> Unit> { {} }

/**
 * 全局条目快捷收藏弹窗控制器。
 *
 * 长按卡片后立即弹出弹窗；「常用标签」与「我的标签」仅在用户点击对应标签页时按需懒加载。
 *
 * @param scope 协程作用域
 * @param subjectRepository 条目数据仓储
 * @param collectionRepository 收藏数据仓储
 * @param userManager 用户会话管理器
 * @param personalStateStore 全局个人状态存储
 * @param tipState 全局提示条状态
 * @param dialogState 底部收藏弹窗状态
 */
@Stable
class SubjectQuickCollectController(
    private val scope: CoroutineScope,
    private val subjectRepository: SubjectRepository,
    private val collectionRepository: CollectionRepository,
    private val userManager: UserManager,
    private val personalStateStore: PersonalStateStore,
    private val tipState: PopupTipState,
    val dialogState: BottomSheetDialogState,
) {
    var editingSubject by mutableStateOf(ComposeSubject.Empty)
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
     * @param subject 目标条目
     */
    fun open(subject: ComposeSubject) {
        if (subject == ComposeSubject.Empty || subject.id <= 0L) return
        if (!userManager.isLogin) {
            scope.launch { tipState.showToast(getString(Res.string.login_first)) }
            return
        }

        val initialInterest = subject.interest
        editingSubject = subject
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
                        tipState.showToast(it.errMsg)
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
                        tipState.showToast(it.errMsg)
                    }
            } finally {
                if (editingSubject.id == subject.id) {
                    myTagsLoading = false
                }
            }
        }
    }

    /**
     * 提交当前弹窗中的收藏修改并广播全局同步事件。
     *
     * @param param 要更新的收藏参数
     */
    fun submit(param: CollectionSubjectParam) {
        val subject = editingSubject
        if (subject == ComposeSubject.Empty || subject.id <= 0L) return

        collectionLoading = LoadingState.Loading
        scope.launch {
            collectionRepository.submitUpdateSubjectCollection(subject.id, param)
                .onFailure {
                    tipState.showToast(it.errMsg)
                    collectionLoading = LoadingState.Error(it)
                }
                .onSuccess {
                    val updatedSubject = subject.copy(interest = subject.interest.updateFrom(param))
                    editingSubject = updatedSubject
                    collectionLoading = LoadingState.NotLoading
                    tipState.showToast(getString(Res.string.collect_success))
                    personalStateStore.emitSubjectUpdated(
                        id = subject.id,
                        data = updatedSubject,
                        isMutation = true,
                    )
                    personalStateStore.emitUpdateTrackingSuccess(subject.id)
                }
        }
    }
}

/**
 * 创建并记住 [SubjectQuickCollectController]。
 */
@Composable
fun rememberSubjectQuickCollectController(): SubjectQuickCollectController {
    val scope = rememberCoroutineScope()
    val subjectRepository = koinInject<SubjectRepository>()
    val collectionRepository = koinInject<CollectionRepository>()
    val userManager = koinInject<UserManager>()
    val personalStateStore = koinInject<PersonalStateStore>()
    val tipState = LocalPopupTipState.current
    val dialogState = rememberSheetDialogState()

    return remember(
        scope,
        subjectRepository,
        collectionRepository,
        userManager,
        personalStateStore,
        tipState,
        dialogState,
    ) {
        SubjectQuickCollectController(
            scope = scope,
            subjectRepository = subjectRepository,
            collectionRepository = collectionRepository,
            userManager = userManager,
            personalStateStore = personalStateStore,
            tipState = tipState,
            dialogState = dialogState,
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
            onCollectionUpdate = controller::submit,
        )
    }
}
