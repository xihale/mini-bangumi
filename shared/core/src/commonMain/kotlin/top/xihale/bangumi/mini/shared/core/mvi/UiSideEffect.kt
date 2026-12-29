package top.xihale.bangumi.mini.shared.core.mvi

sealed class UiSideEffect<T> {
    data class Loading<T>(val isLoading: Boolean) : UiSideEffect<T>()
    data class Toast<T>(val message: String) : UiSideEffect<T>()

    /**
     * 提示当前操作需要登录后继续，由统一副作用收集器跳转至登录页。
     */
    class RequireLogin<T> : UiSideEffect<T>() {
        override fun equals(other: Any?): Boolean = other is RequireLogin<*>
        override fun hashCode(): Int = this::class.hashCode()
        override fun toString(): String = "UiSideEffect.RequireLogin"
    }

    data class Wrapped<T>(val effect: T) : UiSideEffect<T>()
}