@file:Suppress("UNCHECKED_CAST")

package top.xihale.bangumi.mini.shared.data.repository.impl

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import top.xihale.bangumi.mini.shared.core.utils.debugLog
import top.xihale.bangumi.mini.shared.data.repository.CacheRepository
import top.xihale.bangumi.mini.shared.libnative.System
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.concurrent.Volatile

/**
 * [CacheRepositoryImpl]
 *
 * 通过后台线程异步预加载 DataStore 快照到内存，避免冷启动期间主线程 `runBlocking` 阻塞。
 * 使用内存锁与待落盘叠加层（pending overlay）保证并发写入原子性，防止旧磁盘快照回滚尚未落盘的写入。
 *
 * @since 2025/5/11
 */
class CacheRepositoryImpl : CacheRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val snapshotLock = SynchronizedObject()
    private val diskMutex = Mutex()

    private var nextSeq: Long = 0L
    private var baseSnapshot: Map<Preferences.Key<*>, Any> = emptyMap()
    private val pendingWrites: MutableMap<Preferences.Key<*>, PendingWrite> = mutableMapOf()
    private var pendingClearSeq: Long? = null
    private var lastClearedSeq: Long = 0L

    @Volatile
    private var snapshot: Map<Preferences.Key<*>, Any> = emptyMap()

    private val _isPreloaded = MutableStateFlow(false)
    override val isPreloaded: StateFlow<Boolean> = _isPreloaded.asStateFlow()

    init {
        scope.launch {
            System.datastore.data.collect { prefs ->
                synchronized(snapshotLock) {
                    baseSnapshot = prefs.asMap()
                    publishMergedSnapshotLocked()
                }
                if (!_isPreloaded.value) {
                    _isPreloaded.value = true
                }
            }
        }
    }

    override fun <T : Any> readSync(key: Preferences.Key<T>): T? {
        return snapshot[key] as? T
    }

    override fun <T : Any> readSync(key: Preferences.Key<T>, default: T): T {
        return (snapshot[key] as? T) ?: default
    }

    override suspend fun <T : Any> read(key: Preferences.Key<T>): T? {
        if (_isPreloaded.value) {
            return snapshot[key] as? T
        }
        val (hasOverride, overrideValue) = synchronized(snapshotLock) {
            val pending = pendingWrites[key]
            when {
                pending != null -> true to (pending.value as? T)
                pendingClearSeq != null -> true to null
                else -> false to null
            }
        }
        if (hasOverride) {
            return overrideValue
        }
        return System.datastore.data.map { it[key] }.firstOrNull()
    }

    override suspend fun <T : Any> write(key: Preferences.Key<T>, value: T): Result<Unit> {
        val seq = recordPendingWrite(key, value)
        return persistPendingWrite(key, value, seq)
    }

    override fun <T : Any> writeAsync(key: Preferences.Key<T>, value: T) {
        val seq = recordPendingWrite(key, value)
        scope.launch {
            persistPendingWrite(key, value, seq)
        }
    }

    override suspend fun <T : Any> remove(key: Preferences.Key<T>): Result<Unit> {
        val seq = recordPendingWrite(key, null)
        return diskMutex.withLock {
            val skippedByClear = synchronized(snapshotLock) { seq < lastClearedSeq }
            if (skippedByClear) {
                return@withLock Result.success(Unit)
            }
            runCatching {
                System.datastore.edit { it.remove(key) }
            }.onFailure { error ->
                debugLog { "CacheRepository remove failed for ${key.name}: $error" }
            }.also { result ->
                synchronized(snapshotLock) {
                    val current = pendingWrites[key]
                    if (current != null && current.seq == seq) {
                        if (result.isSuccess) {
                            baseSnapshot = baseSnapshot.toMutableMap().apply { remove(key) }
                        }
                        pendingWrites.remove(key)
                    }
                    publishMergedSnapshotLocked()
                }
            }.map { }
        }
    }

    override suspend fun clear(): Result<Unit> {
        val seq = synchronized(snapshotLock) {
            val newSeq = ++nextSeq
            pendingClearSeq = newSeq
            pendingWrites.clear()
            baseSnapshot = emptyMap()
            snapshot = emptyMap()
            newSeq
        }
        return diskMutex.withLock {
            runCatching {
                System.datastore.edit { it.clear() }
            }.onFailure { error ->
                debugLog { "CacheRepository clear failed: $error" }
            }.also { result ->
                synchronized(snapshotLock) {
                    if (result.isSuccess) {
                        if (seq > lastClearedSeq) {
                            lastClearedSeq = seq
                        }
                        baseSnapshot = emptyMap()
                    }
                    if (pendingClearSeq == seq) {
                        pendingClearSeq = null
                    }
                    publishMergedSnapshotLocked()
                }
            }.map { }
        }
    }

    private fun <T : Any> recordPendingWrite(key: Preferences.Key<T>, value: T?): Long {
        return synchronized(snapshotLock) {
            val seq = ++nextSeq
            pendingWrites[key] = PendingWrite(seq = seq, value = value)
            publishMergedSnapshotLocked()
            seq
        }
    }

    private suspend fun <T : Any> persistPendingWrite(
        key: Preferences.Key<T>,
        value: T,
        seq: Long,
    ): Result<Unit> = diskMutex.withLock {
        val skippedByClear = synchronized(snapshotLock) { seq < lastClearedSeq }
        if (skippedByClear) {
            return@withLock Result.success(Unit)
        }
        runCatching {
            System.datastore.edit { it[key] = value }
        }.onFailure { error ->
            debugLog { "CacheRepository write failed for ${key.name}: $error" }
        }.also { result ->
            synchronized(snapshotLock) {
                val current = pendingWrites[key]
                if (current != null && current.seq == seq) {
                    if (result.isSuccess) {
                        baseSnapshot = baseSnapshot.toMutableMap().apply { put(key, value) }
                    }
                    pendingWrites.remove(key)
                }
                publishMergedSnapshotLocked()
            }
        }.map { }
    }

    private fun publishMergedSnapshotLocked() {
        val merged = if (pendingClearSeq != null) {
            mutableMapOf()
        } else {
            baseSnapshot.toMutableMap()
        }
        for ((key, pending) in pendingWrites) {
            val value = pending.value
            if (value == null) {
                merged.remove(key)
            } else {
                merged[key] = value
            }
        }
        snapshot = merged
    }

    private class PendingWrite(
        val seq: Long,
        val value: Any?,
    )
}