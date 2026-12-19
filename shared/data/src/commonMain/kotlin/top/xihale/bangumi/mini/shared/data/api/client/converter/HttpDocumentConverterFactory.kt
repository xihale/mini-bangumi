package top.xihale.bangumi.mini.shared.data.api.client.converter

import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Document
import top.xihale.bangumi.mini.shared.core.exception.ApiException
import de.jensklingenberg.ktorfit.Ktorfit
import de.jensklingenberg.ktorfit.converter.Converter
import de.jensklingenberg.ktorfit.converter.KtorfitResult
import de.jensklingenberg.ktorfit.converter.TypeData
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * [HttpDocumentConverterFactory]
 *
 * @author why
 * @since 2025/1/14
 */
class HttpDocumentConverterFactory : Converter.Factory {

    override fun suspendResponseConverter(
        typeData: TypeData,
        ktorfit: Ktorfit,
    ): Converter.SuspendResponseConverter<HttpResponse, *>? {
        if (typeData.typeInfo.type == Document::class) {
            return object : Converter.SuspendResponseConverter<HttpResponse, Any> {
                override suspend fun convert(result: KtorfitResult): Any {
                    return when (result) {
                        is KtorfitResult.Failure -> throw ApiException(cause = result.throwable)
                        is KtorfitResult.Success -> {
                            val html = result.response.bodyAsText()
                            withContext(Dispatchers.Default) {
                                Ksoup.parse(html, ktorfit.baseUrl)
                            }
                        }
                    }
                }
            }
        }
        return super.suspendResponseConverter(typeData, ktorfit)
    }
}