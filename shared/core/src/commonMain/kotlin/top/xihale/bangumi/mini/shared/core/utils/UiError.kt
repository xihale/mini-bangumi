package top.xihale.bangumi.mini.shared.core.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * 面向界面展示的强类型错误信息模型。
 *
 * 用于隔离底层异常细节与面向用户的本地化文案，确保所有错误提示均来自字符串资源或经校验的服务端可读消息。
 */
@Immutable
sealed interface UiError {

    /**
     * 基于本地化字符串资源的错误提示。
     *
     * @param res 对应的字符串资源引用。
     */
    @Immutable
    data class Resource(
        val res: StringResource,
    ) : UiError

    /**
     * 经过校验的服务端可读错误消息。
     *
     * @param message 服务端返回的人类可读提示文案。
     */
    @Immutable
    data class Text(
        val message: String,
    ) : UiError

    /**
     * 在挂起上下文（如 ViewModel）中解析为最终展示文案。
     */
    suspend fun resolve(): String = when (this) {
        is Resource -> getString(res)
        is Text -> message
    }

    /**
     * 在 Composable 上下文中解析为最终展示文案。
     */
    @Composable
    fun asString(): String = when (this) {
        is Resource -> stringResource(res)
        is Text -> message
    }
}
