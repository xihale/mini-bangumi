package top.xihale.bangumi.mini.shared.core.types

import androidx.annotation.IntDef

@IntDef(
    HomeTab.HOME,
    HomeTab.MONO,
    HomeTab.INDEX
)
@Retention(AnnotationRetention.SOURCE)
annotation class HomeTab {
    companion object {
        const val HOME = 0
        const val MONO = 1
        const val INDEX = 3
    }
}