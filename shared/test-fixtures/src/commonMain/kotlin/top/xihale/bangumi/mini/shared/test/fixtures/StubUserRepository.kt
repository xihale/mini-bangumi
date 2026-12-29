package top.xihale.bangumi.mini.shared.test.fixtures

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
import top.xihale.bangumi.mini.shared.data.repository.UserRepository
import top.xihale.bangumi.mini.shared.data.repository.datasource.MemoryPagingController

/**
 * [UserRepository] 开放桩基类，所有未覆写方法均抛出 `error("Unused")`。
 */
open class StubUserRepository : UserRepository {
    override fun fetchUserPmConversationPager(): MemoryPagingController<ComposePmConversation, Long> = error("Unused")

    override fun fetchUserPager(param: ListUserParam): MemoryPagingController<ComposeUserDisplay, String> = error("Unused")

    override suspend fun fetchUserHomeInfo(): Result<ComposeHome> = error("Unused")

    override suspend fun fetchUserInfo(username: String): Result<ComposeUser> = error("Unused")

    override suspend fun fetchUserByUsername(username: String): Result<ComposeUser> = error("Unused")

    override suspend fun fetchSelfFriends(): Result<List<ComposeFriend>> = error("Unused")

    override suspend fun fetchFriendIds(): Result<Set<Long>> = error("Unused")

    override suspend fun fetchBlocklistIds(): Result<Set<Long>> = error("Unused")

    override suspend fun addFriend(username: String): Result<ComposeStatus> = error("Unused")

    override suspend fun removeFriend(username: String): Result<ComposeStatus> = error("Unused")

    override suspend fun addUserToBlocklist(username: String): Result<ComposeBlocklist> = error("Unused")

    override suspend fun removeUserFromBlocklist(username: String): Result<ComposeBlocklist> = error("Unused")

    override suspend fun fetchUserList(param: ListUserParam): Result<List<ComposeUserDisplay>> = error("Unused")

    override suspend fun fetchUserListByPage(
        param: ListUserParam,
        offset: Int,
        limit: Int,
    ): ComposePage<ComposeUserDisplay> = error("Unused")

    override suspend fun fetchUserProfile(): Result<ComposeUser> = error("Unused")

    override suspend fun fetchUserEditInfo(): Result<ResultZip2<ComposeUserEdit, ComposeUserServicesEdit>> = error("Unused")

    override suspend fun fetchUserPrivacy(): Result<ComposeUserPrivacy> = error("Unused")

    override suspend fun fetchUserUnreadNotification(): Result<ComposeUnRead> = error("Unused")

    override suspend fun fetchUserNotify(unread: Boolean?): Result<List<ComposeNotice>> = error("Unused")

    override suspend fun fetchUserPmConversation(page: Int): Result<List<ComposePmConversation>> = error("Unused")

    override suspend fun fetchUserPmMessage(id: Long, thread: Long): Result<ComposePmMessageDetail> = error("Unused")

    override suspend fun fetchUserCollectionSubject(
        username: String,
        @SubjectType subjectType: Int,
        @CollectionType type: Int,
        offset: Int,
        limit: Int,
    ): Result<List<ComposeSubjectRelation>> = error("Unused")

    override suspend fun submitLogin(param: NextWebLoginParam): Result<ComposeUser> = error("Unused")

    override suspend fun submitUserPrivacy(privacy: UpdatePrivacyParam): Result<ComposeUserPrivacy> = error("Unused")

    override suspend fun submitRequestToken(formHash: String): Result<ComposeAuthToken> = error("Unused")

    override suspend fun submitUserInfoUpdate(
        avatarBytes: ByteArray,
        items: Map<String, String>,
        networkItems: SerializeMap<String, String>,
    ): Result<Unit> = error("Unused")

    override suspend fun submitMarkNotificationRead(notificationId: Long): Result<Unit> = error("Unused")

    override suspend fun submitMarkAllNotificationRead(): Result<Unit> = error("Unused")

    override suspend fun submitAddFriend(username: String): Result<Unit> = error("Unused")

    override suspend fun submitSendMessage(
        text: String,
        topic: String?,
        inputs: Map<String, String>,
    ): Result<Unit> = error("Unused")

    override suspend fun submitNewPrivateMessage(
        receiverUsername: String,
        title: String,
        body: String,
    ): Result<Unit> = error("Unused")

    override suspend fun submitDeleteMessage(ids: SerializeList<Long>): Result<Unit> = error("Unused")

    override suspend fun submitReport(
        id: Long,
        @ReportType type: Int,
        @ReportReason reason: Int,
        comment: String,
    ): Result<ComposeReportResult> = error("Unused")
}
