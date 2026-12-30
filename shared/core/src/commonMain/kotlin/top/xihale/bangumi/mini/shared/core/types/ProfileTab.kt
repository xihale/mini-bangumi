@file:Suppress("SpellCheckingInspection")

package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.IntDef
import androidx.annotation.StringDef

/**
 * Class: [ProfileTab]
 *
 * @author why
 * @since 11/25/23
 */
@StringDef(
    ProfileTab.COLLECTION,
    ProfileTab.MONO,
    ProfileTab.BLOG,
    ProfileTab.INDEX,
    ProfileTab.GROUP,
    ProfileTab.FRIEND
)
@Retention(AnnotationRetention.SOURCE)
annotation class ProfileTab {
    companion object Companion {
        const val COLLECTION = "collection"
        const val MONO = "mono"
        const val BLOG = "blog"
        const val INDEX = "index"
        const val GROUP = "group"
        const val FRIEND = "friend"
    }
}

@IntDef(
    ProfileMenu.TIME_MACHINE,
    ProfileMenu.TIMELINE,
    ProfileMenu.BIO,
    ProfileMenu.COLLECTION,
    ProfileMenu.FRIEND,
    ProfileMenu.STATE,
    ProfileMenu.GROUP,
    ProfileMenu.BLOG,
)
@Retention(AnnotationRetention.SOURCE)
annotation class ProfileMenu {
    companion object Companion {
        const val TIME_MACHINE = 1
        const val TIMELINE = 2
        const val BIO = 3
        const val COLLECTION = 4
        const val FRIEND = 5
        const val STATE = 6
        const val GROUP = 7
        const val BLOG = 8
    }
}

