package top.xihale.bangumi.mini.features.search.result.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.ic_person
import top.xihale.bangumi.mini.core_resource.resources.search_user_error_title
import top.xihale.bangumi.mini.core_resource.resources.search_user_invalid_desc
import top.xihale.bangumi.mini.core_resource.resources.search_user_invalid_title
import top.xihale.bangumi.mini.core_resource.resources.search_user_not_found_desc
import top.xihale.bangumi.mini.core_resource.resources.search_user_not_found_title
import top.xihale.bangumi.mini.core_resource.resources.search_user_retry
import top.xihale.bangumi.mini.features.search.result.business.SearchResultEvent
import top.xihale.bangumi.mini.features.search.result.business.SearchResultState
import top.xihale.bangumi.mini.features.search.result.business.SearchResultUserLookupState
import top.xihale.bangumi.mini.shared.data.constant.userImage
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.component.layout.state.SkeletonList
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenEmptyState
import top.xihale.bangumi.mini.shared.ui.component.layout.state.ZenErrorState
import top.xihale.bangumi.mini.shared.ui.component.navigation.Screen
import top.xihale.bangumi.mini.shared.ui.component.scroll.zenContentBottomPadding
import top.xihale.bangumi.mini.shared.ui.theme.ContentMargin
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import top.xihale.bangumi.mini.shared.ui.theme.tabularNums
import top.xihale.bangumi.mini.shared.ui.view.zen.ZenEditorialCard

private val SearchUserAvatarSize = 48.dp

/**
 * 搜索结果页“用户”标签内容，仅在进入组合时按当前关键词懒加载精确用户资料。
 *
 * @param state 搜索结果页状态。
 * @param onUiEvent UI 导航事件回调。
 * @param onActionEvent 业务操作事件回调。
 */
@Composable
fun SearchResultUser(
    state: SearchResultState,
    onUiEvent: (SearchResultEvent.UI) -> Unit,
    onActionEvent: (SearchResultEvent.Action) -> Unit,
) {
    LaunchedEffect(state.query) {
        onActionEvent(SearchResultEvent.Action.OnLoadUser)
    }

    when (val lookupState = state.userLookupState) {
        SearchResultUserLookupState.Idle,
        SearchResultUserLookupState.Loading,
        -> {
            SkeletonList(
                count = 1,
                showDivider = false,
                mediaSize = SearchUserAvatarSize,
                lineCount = 3,
            )
        }

        is SearchResultUserLookupState.Found -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = ContentMargin,
                    end = ContentMargin,
                    top = ContentMargin,
                    bottom = zenContentBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(ContentMarginHalf),
            ) {
                item(key = lookupState.user.username.ifBlank { "uid_${lookupState.user.id}" }) {
                    SearchResultUserCard(
                        user = lookupState.user,
                        onClick = {
                            onUiEvent(
                                SearchResultEvent.UI.OnNavScreen(
                                    Screen.UserDetail(lookupState.user.username)
                                )
                            )
                        },
                    )
                }
            }
        }

        is SearchResultUserLookupState.InvalidInput -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ZenEmptyState(
                    title = stringResource(Res.string.search_user_invalid_title),
                    subtitle = stringResource(Res.string.search_user_invalid_desc),
                    icon = Res.drawable.ic_person,
                    actionText = null,
                    onAction = null,
                )
            }
        }

        is SearchResultUserLookupState.NotFound -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ZenEmptyState(
                    title = stringResource(Res.string.search_user_not_found_title, lookupState.username),
                    subtitle = stringResource(Res.string.search_user_not_found_desc),
                    icon = Res.drawable.ic_person,
                    actionText = null,
                    onAction = null,
                )
            }
        }

        is SearchResultUserLookupState.Error -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ZenErrorState(
                    title = stringResource(Res.string.search_user_error_title),
                    message = lookupState.uiError.asString(),
                    actionText = stringResource(Res.string.search_user_retry),
                    onRetry = { onActionEvent(SearchResultEvent.Action.OnRetryUser) },
                )
            }
        }
    }
}

/**
 * 用户搜索结果预览卡片，展示头像、昵称、`@username` 与个人签名。
 *
 * @param user 匹配到的用户资料模型。
 * @param onClick 点击卡片跳转用户详情页的回调。
 */
@Composable
private fun SearchResultUserCard(
    user: ComposeUser,
    onClick: () -> Unit,
) {
    ZenEditorialCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ContentMargin, vertical = ContentMarginHalf + 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf + 4.dp),
        ) {
            SearchResultUserAvatar(
                url = user.avatar.displaySmallImage.ifBlank { userImage(user.username, type = "medium") },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = user.nickname.ifBlank { user.username },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (user.username.isNotBlank()) {
                    Text(
                        text = "@${user.username}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (user.sign.isNotBlank()) {
                    Text(
                        text = user.sign,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (user.id != 0L) {
                Text(
                    text = "UID: ${user.id}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 带柔和人物图标占位符的用户搜索结果头像。
 *
 * @param url 用户头像图片地址。
 * @param modifier 外部修饰符。
 */
@Composable
private fun SearchResultUserAvatar(
    url: String,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = modifier
            .size(SearchUserAvatarSize)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(24.dp),
            imageVector = vectorResource(Res.drawable.ic_person),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        )
        if (url.isNotBlank()) {
            StateImage(
                modifier = Modifier.fillMaxSize(),
                model = url,
                shape = shape,
                containerColor = Color.Transparent,
            )
        }
    }
}
