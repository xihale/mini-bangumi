package top.xihale.bangumi.mini.features.subject.detail.page.rant

import top.xihale.bangumi.mini.shared.data.model.response.bgm.ComposeReply
import top.xihale.bangumi.mini.shared.data.model.response.bgm.reaction.ComposeReaction

sealed class SubjectDetailRantEvent {
    data class OnReactionClick(val comment: ComposeReply, val reaction: ComposeReaction) : SubjectDetailRantEvent()
}