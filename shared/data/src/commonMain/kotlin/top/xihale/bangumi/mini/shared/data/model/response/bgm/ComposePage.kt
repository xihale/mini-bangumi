package top.xihale.bangumi.mini.shared.data.model.response.bgm

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val DEFAULT_LOAD_ALL_LIMIT = 100
private const val DEFAULT_LOAD_ALL_MAX_CONCURRENCY = 3

/**
 * [ComposePage]
 *
 * @author why
 * @since 2025/1/25
 */
@Immutable
@Serializable
data class ComposePage<T>(
    @SerialName("data") val result: List<T> = emptyList(),
    @SerialName("limit") val limit: Int = 0,
    @SerialName("offset") val offset: Int = 0,
    @SerialName("total") val total: Int = 0,
)

/**
 * 转换分页数据，并保留分页信息。
 *
 * @param transform 每条数据的转换函数
 * @return 包含转换后数据的分页结果
 */
fun <T, R> ComposePage<T>.transform(transform: (T) -> R): ComposePage<R> {
    return ComposePage(
        result = result.map(transform),
        limit = limit,
        offset = offset,
        total = total,
    )
}

/**
 * 拉取分页接口的全部数据。
 * 首屏请求完成后根据总数计算剩余页偏移量，并在受限并发下并行拉取剩余页，最终按页偏移顺序拼接返回。
 *
 * @param limit 每次请求条数，默认 100，必须为正数
 * @param maxConcurrency 剩余页最大并发请求数，默认 3，必须为正数
 * @param maxItems 最大拉取条数上限，为 null 时不限制，非 null 时必须为正数
 * @param fetcher 分页数据获取函数，参数为 offset, limit
 * @return 按原始分页顺序合并后的全部数据
 */
suspend fun <T> loadAllData(
    limit: Int = DEFAULT_LOAD_ALL_LIMIT,
    maxConcurrency: Int = DEFAULT_LOAD_ALL_MAX_CONCURRENCY,
    maxItems: Int? = null,
    fetcher: suspend (offset: Int, limit: Int) -> ComposePage<T>,
): List<T> {
    require(limit > 0) { "limit must be positive, was $limit" }
    require(maxConcurrency > 0) { "maxConcurrency must be positive, was $maxConcurrency" }
    if (maxItems != null) {
        require(maxItems > 0) { "maxItems must be positive, was $maxItems" }
    }

    val firstLimit = if (maxItems != null) minOf(limit, maxItems) else limit
    val firstPage = fetcher(0, firstLimit)
    val effectiveTotal = if (maxItems != null) minOf(firstPage.total, maxItems) else firstPage.total
    if (
        firstPage.result.isEmpty() ||
        firstPage.result.size < firstLimit ||
        firstPage.result.size >= effectiveTotal ||
        firstLimit >= effectiveTotal
    ) {
        return if (maxItems != null && firstPage.result.size > maxItems) {
            firstPage.result.take(maxItems)
        } else {
            firstPage.result
        }
    }

    val remainingOffsets = firstLimit until effectiveTotal step limit
    val semaphore = Semaphore(maxConcurrency)
    val remainingPages = coroutineScope {
        remainingOffsets.map { offset ->
            val pageLimit = if (maxItems != null) {
                minOf(limit, effectiveTotal - offset)
            } else {
                limit
            }
            async {
                semaphore.withPermit {
                    fetcher(offset, pageLimit).result
                }
            }
        }.awaitAll()
    }

    val totalSize = firstPage.result.size + remainingPages.sumOf { it.size }
    val cappedSize = if (maxItems != null) minOf(totalSize, maxItems) else totalSize
    return buildList(cappedSize) {
        addAll(firstPage.result)
        for (page in remainingPages) {
            if (maxItems != null && size >= maxItems) break
            addAll(page)
        }
        if (maxItems != null && size > maxItems) {
            subList(maxItems, size).clear()
        }
    }
}