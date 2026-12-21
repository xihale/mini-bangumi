package top.xihale.bangumi.mini.shared.core.types.list

import androidx.annotation.IntDef

@IntDef(
    ListAlbumType.UNKNOWN,
    ListAlbumType.CHARACTER_ALBUM,
    ListAlbumType.SUBJECT_PREVIEW,
)
@Retention(AnnotationRetention.SOURCE)
annotation class ListAlbumType {
    companion object Companion {
        const val UNKNOWN = 0
        const val SUBJECT_PREVIEW = 1
        const val CHARACTER_ALBUM = 2
    }
}