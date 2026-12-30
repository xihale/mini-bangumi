package top.xihale.bangumi.mini.shared.ui.component.image

import android.content.ContextWrapper
import coil3.ColorImage
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.request.ImageRequest
import coil3.request.ImageResult
import coil3.request.SuccessResult
import coil3.size.Size
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import top.xihale.bangumi.mini.shared.core.network.ResourcePriorityCoordinator
import java.util.concurrent.atomic.AtomicReference
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class ImagePriorityGateInterceptorTest {

    @Test
    fun intercept_invokesDiskCacheProviderOnIoThreadInsteadOfCallerThread() = runBlocking {
        val callerThread = Thread.currentThread()
        val diskCacheThreadRef = AtomicReference<Thread?>()
        val criticalEntered = CompletableDeferred<Unit>()
        val releaseCritical = CompletableDeferred<Unit>()

        val criticalJob = launch(Dispatchers.Default) {
            ResourcePriorityCoordinator.withCriticalTask {
                criticalEntered.complete(Unit)
                releaseCritical.await()
            }
        }

        try {
            criticalEntered.await()
            assertTrue(ResourcePriorityCoordinator.hasActiveCritical)

            val request = createTestImageRequest("https://example.com/miss.jpg")
            val chain = FakeInterceptorChain(request)
            val interceptor = ImagePriorityGateInterceptor(
                memoryCacheProvider = { null },
                diskCacheProvider = {
                    diskCacheThreadRef.set(Thread.currentThread())
                    releaseCritical.complete(Unit)
                    null
                },
            )

            interceptor.intercept(chain)

            val diskCacheThread = assertNotNull(
                diskCacheThreadRef.get(),
                "Expected diskCacheProvider() to be invoked during active critical task",
            )
            assertNotSame(
                callerThread,
                diskCacheThread,
                "Expected diskCacheProvider() to run off the caller thread (${callerThread.name})",
            )
            assertTrue(
                diskCacheThread.name.startsWith("DefaultDispatcher-worker"),
                "Expected diskCacheProvider() to execute on Dispatchers.IO worker thread, got ${diskCacheThread.name}",
            )
            assertTrue(chain.proceedCalled, "Expected interceptor to proceed with the request")
        } finally {
            releaseCritical.complete(Unit)
            criticalJob.join()
        }
    }

    @Test
    fun intercept_proceedsImmediatelyOnDiskCacheHitWhileEvaluatingProviderOnIoThread() = runBlocking {
        val callerThread = Thread.currentThread()
        val diskCacheThreadRef = AtomicReference<Thread?>()
        val snapshotClosed = AtomicReference(false)
        val criticalEntered = CompletableDeferred<Unit>()
        val releaseCritical = CompletableDeferred<Unit>()

        val criticalJob = launch(Dispatchers.Default) {
            ResourcePriorityCoordinator.withCriticalTask {
                criticalEntered.complete(Unit)
                releaseCritical.await()
            }
        }

        try {
            criticalEntered.await()
            val request = createTestImageRequest("https://example.com/hit.jpg")
            val chain = FakeInterceptorChain(request)
            val fakeDiskCache = FakeHitDiskCache(onClose = { snapshotClosed.set(true) })
            val interceptor = ImagePriorityGateInterceptor(
                memoryCacheProvider = { null },
                diskCacheProvider = {
                    diskCacheThreadRef.set(Thread.currentThread())
                    fakeDiskCache
                },
            )

            interceptor.intercept(chain)

            val diskCacheThread = assertNotNull(diskCacheThreadRef.get())
            assertNotSame(callerThread, diskCacheThread)
            assertTrue(
                diskCacheThread.name.startsWith("DefaultDispatcher-worker"),
                "Expected diskCacheProvider() on IO worker thread, got ${diskCacheThread.name}",
            )
            assertTrue(snapshotClosed.get(), "Expected disk cache snapshot to be closed immediately")
            assertTrue(chain.proceedCalled, "Expected cache-hit request to proceed")
            assertFalse(
                releaseCritical.isCompleted,
                "Expected disk cache hit to proceed without waiting for critical task completion",
            )
        } finally {
            releaseCritical.complete(Unit)
            criticalJob.join()
        }
    }

    private fun createTestImageRequest(url: String): ImageRequest {
        val context = allocateStubPlatformContext()
        return ImageRequest.Builder(context)
            .data(url)
            .build()
    }

    private fun allocateStubPlatformContext(): PlatformContext {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val theUnsafeField = unsafeClass.getDeclaredField("theUnsafe").apply {
            isAccessible = true
        }
        val unsafe = theUnsafeField.get(null)
        val allocateInstance = unsafeClass.getMethod("allocateInstance", Class::class.java)
        return allocateInstance.invoke(unsafe, ContextWrapper::class.java) as PlatformContext
    }

    private class FakeInterceptorChain(
        override val request: ImageRequest,
        override val size: Size = Size.ORIGINAL,
    ) : Interceptor.Chain {
        var proceedCalled: Boolean = false
            private set

        override fun withRequest(request: ImageRequest): Interceptor.Chain =
            FakeInterceptorChain(request = request, size = size)

        override fun withSize(size: Size): Interceptor.Chain =
            FakeInterceptorChain(request = request, size = size)

        override suspend fun proceed(): ImageResult {
            proceedCalled = true
            return SuccessResult(
                image = ColorImage(),
                request = request,
                dataSource = DataSource.DISK,
            )
        }
    }

    private class FakeHitDiskCache(
        private val onClose: () -> Unit,
    ) : DiskCache {
        override val maxSize: Long = 1024L
        override val size: Long = 0L
        override val directory: Path = "/tmp/fake-disk-cache".toPath()
        override val fileSystem: FileSystem = FileSystem.SYSTEM

        override fun openSnapshot(key: String): DiskCache.Snapshot = object : DiskCache.Snapshot {
            override val metadata: Path = "/tmp/fake-disk-cache/meta".toPath()
            override val data: Path = "/tmp/fake-disk-cache/data".toPath()

            override fun close() {
                onClose()
            }

            override fun closeAndOpenEditor(): DiskCache.Editor? {
                onClose()
                return null
            }
        }

        override fun openEditor(key: String): DiskCache.Editor? = null

        override fun remove(key: String): Boolean = false

        override fun clear() = Unit

        override fun shutdown() = Unit
    }
}
