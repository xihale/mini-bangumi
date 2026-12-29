package top.xihale.bangumi.mini.shared.data.repository

import top.xihale.bangumi.mini.shared.core.types.CollectionType
import top.xihale.bangumi.mini.shared.core.types.ReportReason
import top.xihale.bangumi.mini.shared.core.types.ReportType
import top.xihale.bangumi.mini.shared.core.types.SubjectType
import top.xihale.bangumi.mini.shared.core.utils.ResultZip2
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeList
import top.xihale.bangumi.mini.shared.core.utils.serialization.SerializeMap
import top.xihale.bangumi.mini.shared.data.model.request.bgm.NextWebLoginParam
import top.xihale.bangumi.mini.shared.data.model.request.bgm.UpdatePrivacyParam
import top.xihale.bangumi.mini.shared.data.model.request.list.user.ListUserParam
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeAuthToken
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeBlocklist
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeFriend
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReportResult
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeStatus
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeUnRead
import top.xihale.bangumi.mini.shared.data.model.response.bgm.home.ComposeHome
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmConversation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.pm.ComposePmMessageDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.subject.ComposeSubjectRelation
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeNotice
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserEdit
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserPrivacy
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserServicesEdit
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [UserRepository]
 *
 * @author why
 * @since 2025/1/15
 */
interface UserRepository {
    fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long>

    fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String>

    suspend fun fetchUserHomeInfo(): Result<ComposeHome>

    suspend fun fetchUserInfo(username: String): Result<ComposeUser>

    /**
     * 按精确用户名或数字 ID 查询基础用户信息（仅调用 Next API，不抓取网页主页）。
     *
     * @param username 精确用户名或数字 ID。
     */
    suspend fun fetchUserByUsername(username: String): Result<ComposeUser>

    suspend fun fetchSelfFriends(): Result<List<ComposeFriend>>

    /**
     * 获取当前登录用户的好友 ID 集合。
     */
    suspend fun fetchFriendIds(): Result<Set<Long>>

    /**
     * 获取当前登录用户的绝交名单 ID 集合。
     */
    suspend fun fetchBlocklistIds(): Result<Set<Long>>

    /**
     * 添加指定用户为好友。
     *
     * @param username 目标用户名。
     */
    suspend fun addFriend(username: String): Result<ComposeStatus>

    /**
     * 解除与指定用户的好友关系。
     *
     * @param username 目标用户名。
     */
    suspend fun removeFriend(username: String): Result<ComposeStatus>

    /**
     * 将指定用户加入绝交名单。
     *
     * @param username 目标用户名。
     */
    suspend fun addUserToBlocklist(username: String): Result<ComposeBlocklist>

    /**
     * 将指定用户移出绝交名单。
     *
     * @param username 目标用户名。
     */
    suspend fun removeUserFromBlocklist(username: String): Result<ComposeBlocklist>

    suspend fun fetchUserList(param: ListUserParam): Result<List<ComposeUserDisplay>>

    suspend fun fetchUserListByPage(param: ListUserParam, offset: Int, limit: Int): ComposePage<ComposeUserDisplay>

    suspend fun fetchUserProfile(): Result<ComposeUser>

    suspend fun fetchUserEditInfo(): Result<ResultZip2<ComposeUserEdit, ComposeUserServicesEdit>>

    suspend fun fetchUserPrivacy(): Result<ComposeUserPrivacy>


    suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead>

    suspend fun fetchUserNotify(unread: Boolean?): Result<List<ComposeNotice>>

    suspend fun fetchUserPmConversation(page: Int): Result<List<ComposePmConversation>>

    suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail>

    suspend fun fetchUserCollectionSubject(
        username: String,
        @SubjectType subjectType: Int = SubjectType.UNKNOWN,
        @CollectionType type: Int = CollectionType.UNKNOWN,
        offset: Int = 0,
        limit: Int = 20,
    ): Result<List<ComposeSubjectRelation>>

    suspend fun submitLogin(param: NextWebLoginParam): Result<ComposeUser>

    suspend fun submitUserPrivacy(privacy: UpdatePrivacyParam): Result<ComposeUserPrivacy>

    suspend fun submitRequestToken(formHash: String): Result<ComposeAuthToken>

    suspend fun submitUserInfoUpdate(
        avatarBytes: ByteArray,
        items: Map<String, String>,
        networkItems: SerializeMap<String, String>
    ): Result<Unit>

    suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit>

    suspend fun submitMarkAllNotificationRead(): Result<Unit>

    /**
     * 同意并添加指定用户为好友。
     *
     * @param username 目标用户名。
     */
    suspend fun submitAddFriend(username: String): Result<Unit>

    suspend fun submitSendMessage(
        text: String,
        topic: String? = null,
        inputs: Map<String, String>,
    ): Result<Unit>

    /**
     * 向指定用户发起新私信话题。
     *
     * @param receiverUsername 收件人用户名。
     * @param title 私信标题。
     * @param body 私信正文内容。
     */
    suspend fun submitNewPrivateMessage(
        receiverUsername: String,
        title: String,
        body: String,
    ): Result<Unit>

    suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit>

    suspend fun submitReport(id: Long, @ReportType type: Int, @ReportReason reason: Int, comment: String): Result<ComposeReportResult>
}
