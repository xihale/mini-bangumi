package top.xihale.bangumi.mini.shared.core.utils

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

suspend inline fun <T> runResult(
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    crossinline block: suspend () -> T,
) = withContext(dispatcher) {
    runCatching { block() }
}

inline fun <T> Result<T>.onCompletion(block: (T?) -> Unit): Result<T> {
    block(getOrNull())
    return this
}

data class ResultZip2<T1, T2>(val data1: T1, val data2: T2)
data class ResultZip5<T1, T2, T3, T4, T5>(val data1: T1, val data2: T2, val data3: T3, val data4: T4, val data5: T5)

suspend fun <T1, T2> awaitAll(
    block1: suspend () -> Result<T1>,
    block2: suspend () -> Result<T2>,
    transform: (T1, T2) -> ResultZip2<T1, T2> = { data1, data2 -> ResultZip2(data1, data2) },
): Result<ResultZip2<T1, T2>> = coroutineScope {
    val deferred1 = async { block1() }
    val deferred2 = async { block2() }
    val data1 = deferred1.await()
    val data2 = deferred2.await()
    if (data1.isSuccess && data2.isSuccess) {
        Result.success(transform(data1.getOrThrow(), data2.getOrThrow()))
    } else {
        val error = data1.exceptionOrNull() ?: data2.exceptionOrNull()
        Result.failure(error ?: Exception("Unknown error"))
    }
}

suspend fun <T1, T2, T3, T4, T5> awaitAll(
    block1: suspend () -> Result<T1>,
    block2: suspend () -> Result<T2>,
    block3: suspend () -> Result<T3>,
    block4: suspend () -> Result<T4>,
    block5: suspend () -> Result<T5>,
    transform: (T1, T2, T3, T4, T5) -> ResultZip5<T1, T2, T3, T4, T5> = { d1, d2, d3, d4, d5 -> ResultZip5(d1, d2, d3, d4, d5) },
): Result<ResultZip5<T1, T2, T3, T4, T5>> = coroutineScope {
    val deferred1 = async { block1() }
    val deferred2 = async { block2() }
    val deferred3 = async { block3() }
    val deferred4 = async { block4() }
    val deferred5 = async { block5() }

    val data1 = deferred1.await()
    val data2 = deferred2.await()
    val data3 = deferred3.await()
    val data4 = deferred4.await()
    val data5 = deferred5.await()

    if (data1.isSuccess && data2.isSuccess && data3.isSuccess && data4.isSuccess && data5.isSuccess) {
        Result.success(transform(data1.getOrThrow(), data2.getOrThrow(), data3.getOrThrow(), data4.getOrThrow(), data5.getOrThrow()))
    } else {
        val error = data1.exceptionOrNull() ?: data2.exceptionOrNull() ?: data3.exceptionOrNull() ?: data4.exceptionOrNull()
        ?: data5.exceptionOrNull()
        Result.failure(error ?: Exception("Unknown error"))
    }
}
