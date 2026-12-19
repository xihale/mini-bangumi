package top.xihale.bangumi.mini.shared.ui.view.timeline

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.timeline_member_cnt
import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeGroup
import top.xihale.bangumi.mini.shared.data.model.response.bgm.timeline.ComposeTimeline
import top.xihale.bangumi.mini.shared.data.model.response.bgm.user.ComposeUser
import top.xihale.bangumi.mini.shared.ui.component.image.StateImage
import top.xihale.bangumi.mini.shared.ui.theme.ContentMarginHalf
import org.jetbrains.compose.resources.stringResource

internal const val CONTENT_TYPE_TIMELINE_DAILY = "CONTENT_TYPE_TIMELINE_DAILY"

@Composable
internal fun TimelinePageItemDaily(
    item: ComposeTimeline,
    onClickGroup: (ComposeGroup) -> Unit,
    onClickUser: (ComposeUser) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf),
    ) {
        if (item.memo.daily.users.isNotEmpty()) {
            itemsIndexed(
                items = item.memo.daily.users,
                key = { index, user -> "u_${user.username}_$index" },
                contentType = { _, _ -> CONTENT_TYPE_TIMELINE_DAILY }
            ) { _, user ->
                OutlinedCard(onClick = { onClickUser(user) }) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                    ) {
                        StateImage(
                            modifier = Modifier.size(44.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
                            shape = MaterialTheme.shapes.small,
                            model = user.avatar.displayGridImage
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = user.nickname, style = MaterialTheme.typography.bodyMedium)
                            Text(text = user.sign.ifBlank { "@" + user.username }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (item.memo.daily.groups.isNotEmpty()) {
            itemsIndexed(
                items = item.memo.daily.groups,
                key = { index, group -> "g_${group.name}_$index" },
                contentType = { _, _ -> CONTENT_TYPE_TIMELINE_DAILY }
            ) { _, group ->
                OutlinedCard(onClick = { onClickGroup(group) }) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(ContentMarginHalf)
                    ) {
                        StateImage(
                            modifier = Modifier.size(44.dp).border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
                            shape = MaterialTheme.shapes.small,
                            model = group.images.displayGridImage
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = group.title, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = stringResource(Res.string.timeline_member_cnt, group.members),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
