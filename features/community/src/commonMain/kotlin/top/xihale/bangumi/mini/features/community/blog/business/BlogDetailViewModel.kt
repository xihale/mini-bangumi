package top.xihale.bangumi.mini.features.community.blog.business

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.orbitmvi.orbit.syntax.Syntax
import top.xihale.bangumi.mini.shared.core.mvi.BaseViewModel
import top.xihale.bangumi.mini.shared.core.mvi.PageStatus
import top.xihale.bangumi.mini.shared.core.mvi.UiSideEffect
import top.xihale.bangumi.mini.shared.core.mvi.UiState
import top.xihale.bangumi.mini.shared.core.mvi.postToast
import top.xihale.bangumi.mini.shared.core.mvi.reduceData
import top.xihale.bangumi.mini.shared.core.mvi.reduceError
import top.xihale.bangumi.mini.shared.core.mvi.withActionLoading
import top.xihale.bangumi.mini.shared.core.types.TopicType
import top.xihale.bangumi.mini.shared.core.utils.toUiError
import top.xihale.bangumi.mini.shared.data.manager.app.UserManager
import top.xihale.bangumi.mini.shared.data.repository.BlogRepository
import top.xihale.bangumi.mini.shared.data.repository.TopicRepository
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen

/**
 * 日志详情页状态控制器，负责并行拉取日志正文、评论树和关联条目。
 *
 * @param args 日志详情页路由参数。
 * @param blogRepository 日志数据仓库。
 * @param topicRepository 话题/评论通用仓库，用于删除日志评论。
 * @param userManager 当前登录用户管理器。
 */
class BlogDetailViewModel(
    private val args: Screen.BlogDetail,
    private val blogRepository: BlogRepository,
    private val topicRepository: TopicRepository,
    private val userManager: UserManager,
) : BaseViewModel<BlogDetailState, BlogDetailSideEffect, BlogDetailEvent.Action>() {

    override fun initBaseState(): UiState<BlogDetailState> = UiState(
        data = createInitialState(),
        status = PageStatus.Loading,
    )

    override fun createInitialState(): BlogDetailState = BlogDetailState(
        blogId = args.blogId,
        currentUsername = userManager.userInfo.username,
    )

    override fun onEvent(event: BlogDetailEvent.Action) {
        when (event) {
            is BlogDetailEvent.Action.OnRefresh -> refresh(contentLoading = event.loading)
            BlogDetailEvent.Action.OnAppendComment -> onAppendComment()
            is BlogDetailEvent.Action.OnDeleteComment -> onDeleteComment(event.commentId)
        }
    }

    /**
     * 回复成功后重新拉取评论列表，并更新本地展示的回复数。
     */
    private fun onAppendComment() = intent {
        blogRepository.fetchBlogComments(args.blogId)
            .onFailure { postToast { it.toUiError().resolve() } }
            .onSuccess { replies ->
                val updatedBlog = state.data.blog.copy(replies = state.data.blog.replies + 1)
                reduceData {
                    state.copy(
                        blog = updatedBlog,
                        replies = replies.toImmutableList(),
                        currentUsername = userManager.userInfo.username,
                    )
                }
            }
    }

    /**
     * 删除指定日志评论，成功后刷新评论列表。
     *
     * @param commentId 目标评论 ID。
     */
    private fun onDeleteComment(commentId: Long) = intent {
        withActionLoading {
            topicRepository.deleteComment(TopicType.TYPE_BLOG, commentId)
        }.onFailure {
            postToast { it.toUiError().resolve() }
        }.onSuccess {
            blogRepository.fetchBlogComments(args.blogId)
                .onFailure { postToast { it.toUiError().resolve() } }
                .onSuccess { replies ->
                    val updatedBlog = state.data.blog.copy(
                        replies = (state.data.blog.replies - 1).coerceAtLeast(0),
                    )
                    reduceData {
                        state.copy(
                            blog = updatedBlog,
                            replies = replies.toImmutableList(),
                        )
                    }
                }
        }
    }

    override suspend fun Syntax<UiState<BlogDetailState>, UiSideEffect<BlogDetailSideEffect>>.refreshSync() {
        val (detailResult, commentsResult, subjectsResult) = coroutineScope {
            val detailDeferred = async { blogRepository.fetchBlogDetail(args.blogId) }
            val commentsDeferred = async { blogRepository.fetchBlogComments(args.blogId) }
            val subjectsDeferred = async { blogRepository.fetchBlogRelateSubjects(args.blogId) }
            Triple(
                detailDeferred.await(),
                commentsDeferred.await(),
                subjectsDeferred.await(),
            )
        }

        detailResult
            .onFailure {
                reduceError { it }
            }
            .onSuccess { detail ->
                commentsResult.onFailure { postToast { it.toUiError().resolve() } }
                val replies = commentsResult.getOrNull()?.toImmutableList() ?: state.data.replies
                val relatedSubjects = subjectsResult.getOrNull()?.toImmutableList() ?: state.data.relatedSubjects
                reduceData {
                    state.copy(
                        blog = detail,
                        replies = replies,
                        relatedSubjects = relatedSubjects,
                        currentUsername = userManager.userInfo.username,
                    )
                }
            }
    }
}
