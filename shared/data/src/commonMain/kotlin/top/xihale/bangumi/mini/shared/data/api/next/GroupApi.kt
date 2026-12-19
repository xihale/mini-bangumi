package top.xihale.bangumi.mini.shared.data.api.next

import top.xihale.bangumi.mini.shared.data.marker.AppJsonApiDsl
import top.xihale.bangumi.mini.shared.core.types.GroupFilterType
import top.xihale.bangumi.mini.shared.core.types.GroupMemberRoleType
import top.xihale.bangumi.mini.shared.data.model.emnu.GroupSortType
import top.xihale.bangumi.mini.shared.data.model.request.bgm.CreateGroupTopicRequest
import top.xihale.bangumi.mini.shared.data.model.request.bgm.GroupTopicFilter
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposePage
import top.xihale.bangumi.mini.shared.data.model.response.base.ComposeId
import top.xihale.bangumi.mini.shared.data.model.response.bgm.topic.ComposeTopicDetail
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUserDisplay
import de.jensklingenberg.ktorfit.http.Body
import de.jensklingenberg.ktorfit.http.GET
import de.jensklingenberg.ktorfit.http.POST
import de.jensklingenberg.ktorfit.http.Path
import de.jensklingenberg.ktorfit.http.Query

@AppJsonApiDsl
interface GroupApi {
    /**
     * 创建小组话题
     *
     * @param groupName 小组名称
     * @param createGroupTopicRequest 话题标题、内容和验证令牌
     */
    @POST("p1/groups/{groupName}/topics")
    suspend fun createGroupTopic(
        @Path("groupName") groupName: String,
        @Body createGroupTopicRequest: CreateGroupTopicRequest,
    ): ComposeId

    /**
     * 获取小组详情
     *
     * @param groupName 小组名称
     */
    @GET("p1/groups/{groupName}")
    suspend fun getGroup(@Path("groupName") groupName: String): ComposeGroup

    /**
     * 获取小组成员列表
     *
     * @param groupName 小组名称
     * @param role  (optional)
     * @param limit  (optional, default to 20)
     * @param offset  (optional, default to 0)
     */
    @GET("p1/groups/{groupName}/members")
    suspend fun getGroupMembers(
        @Path("groupName") groupName: String,
        @Query("role") @GroupMemberRoleType role: Int? = null,
        @Query("limit") limit: Int? = 20,
        @Query("offset") offset: Int? = 0,
    ): ComposePage<ComposeUserDisplay>

    /**
     * 获取小组话题列表
     *
     * @param groupName 小组名称
     * @param limit  (optional, default to 20)
     * @param offset  (optional, default to 0)
     */
    @GET("p1/groups/{groupName}/topics")
    suspend fun getGroupTopics(
        @Path("groupName") groupName: String,
        @Query("limit") limit: Int? = 20,
        @Query("offset") offset: Int? = 0,
    ): ComposePage<ComposeTopicDetail>

    /**
     * 获取小组列表
     *
     * @param sort  (default to created)
     * @param mode  (optional)
     * @param limit  (optional, default to 20)
     * @param offset  (optional, default to 0)
     */
    @GET("p1/groups")
    suspend fun getGroups(
        @Query("sort") @GroupSortType sort: String = GroupSortType.CREATED,
        @Query("mode") @GroupFilterType mode: String? = null,
        @Query("limit") limit: Int? = 20,
        @Query("offset") offset: Int? = 0,
    ): ComposePage<ComposeGroup>

    /**
     * 获取最新的小组话题
     *
     * @param mode joined,all,created,replied
     * @param limit  (optional, default to 20)
     * @param offset  (optional, default to 0)
     */
    @GET("p1/groups/-/topics")
    suspend fun getRecentGroupTopics(
        @Query("mode") @GroupTopicFilter mode: String,
        @Query("limit") limit: Int? = 20,
        @Query("offset") offset: Int? = 0,
    ): ComposePage<ComposeTopicDetail>
}
