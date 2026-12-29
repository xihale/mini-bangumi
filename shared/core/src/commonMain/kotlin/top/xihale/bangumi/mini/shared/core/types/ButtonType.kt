@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.core.types

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import top.xihale.bangumi.mini.core_resource.resources.Res
import top.xihale.bangumi.mini.core_resource.resources.action_report
import top.xihale.bangumi.mini.core_resource.resources.global_add_to_index
import top.xihale.bangumi.mini.core_resource.resources.global_copy
import top.xihale.bangumi.mini.core_resource.resources.global_copy_link
import top.xihale.bangumi.mini.core_resource.resources.global_copy_name
import top.xihale.bangumi.mini.core_resource.resources.global_copy_name_cn
import top.xihale.bangumi.mini.core_resource.resources.global_delete
import top.xihale.bangumi.mini.core_resource.resources.global_edit
import top.xihale.bangumi.mini.core_resource.resources.global_netabare
import top.xihale.bangumi.mini.core_resource.resources.global_open_browser
import top.xihale.bangumi.mini.core_resource.resources.global_reaction
import top.xihale.bangumi.mini.core_resource.resources.global_share
import top.xihale.bangumi.mini.core_resource.resources.global_sort_asc
import top.xihale.bangumi.mini.core_resource.resources.global_sort_desc
import top.xihale.bangumi.mini.core_resource.resources.global_translate
import top.xihale.bangumi.mini.core_resource.resources.global_translate_off
import top.xihale.bangumi.mini.core_resource.resources.notification_mark_all_read
import top.xihale.bangumi.mini.core_resource.resources.user_action_add_friend
import top.xihale.bangumi.mini.core_resource.resources.user_action_block
import top.xihale.bangumi.mini.core_resource.resources.user_action_remove_friend
import top.xihale.bangumi.mini.core_resource.resources.user_action_send_pm
import top.xihale.bangumi.mini.core_resource.resources.user_action_unblock
import org.jetbrains.compose.resources.StringResource

enum class ButtonType(val label: StringResource) {
    Share(Res.string.global_share),
    Report(Res.string.action_report),
    OpenInBrowser(Res.string.global_open_browser),
    CopyLink(Res.string.global_copy_link),
    Netabare(Res.string.global_netabare),
    AddToIndex(Res.string.global_add_to_index),
    Translate(Res.string.global_translate),
    TranslateOff(Res.string.global_translate_off),
    Reaction(Res.string.global_reaction),
    Copy(Res.string.global_copy),
    CopyName(Res.string.global_copy_name),
    CopyNameCn(Res.string.global_copy_name_cn),
    SortDesc(Res.string.global_sort_desc),
    SortAsc(Res.string.global_sort_asc),
    Edit(Res.string.global_edit),
    Delete(Res.string.global_delete),
    AddFriend(Res.string.user_action_add_friend),
    RemoveFriend(Res.string.user_action_remove_friend),
    SendPm(Res.string.user_action_send_pm),
    BlockUser(Res.string.user_action_block),
    UnblockUser(Res.string.user_action_unblock),
    MarkAllRead(Res.string.notification_mark_all_read);

    fun contentColor(colorScheme: ColorScheme): Color {
        return when (this) {
            Report -> colorScheme.error
            Delete -> colorScheme.error
            BlockUser -> colorScheme.error
            else -> colorScheme.onSurface
        }
    }
}