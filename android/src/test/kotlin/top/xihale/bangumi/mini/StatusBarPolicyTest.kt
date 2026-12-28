package top.xihale.bangumi.mini

import android.content.SharedPreferences
import android.os.Build
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import top.xihale.bangumi.mini.shared.libnative.component.readCachedHideStatusBar
import top.xihale.bangumi.mini.shared.libnative.component.resolveDisplayCutoutMode
import top.xihale.bangumi.mini.shared.libnative.component.saveCachedHideStatusBar

/**
 * 验证刘海区域布局模式按 API 级别解析以及冷启动状态栏隐藏配置的默认回退与镜像读写行为。
 */
class StatusBarPolicyTest {

    @Test
    fun resolveDisplayCutoutModeReturnsNullBelowApi28() {
        for (sdkInt in Build.VERSION_CODES.N..Build.VERSION_CODES.O_MR1) {
            assertNull(
                "API $sdkInt 不支持 layoutInDisplayCutoutMode，应返回 null",
                resolveDisplayCutoutMode(sdkInt),
            )
        }
    }

    @Test
    fun resolveDisplayCutoutModeReturnsShortEdgesForApi28And29() {
        for (sdkInt in Build.VERSION_CODES.P..Build.VERSION_CODES.Q) {
            assertEquals(
                "API $sdkInt 应使用 LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES",
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES,
                resolveDisplayCutoutMode(sdkInt),
            )
        }
    }

    @Test
    fun resolveDisplayCutoutModeReturnsAlwaysForApi30AndAbove() {
        val apiLevels = listOf(
            Build.VERSION_CODES.R,
            Build.VERSION_CODES.S,
            Build.VERSION_CODES.TIRAMISU,
            Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            Build.VERSION_CODES.VANILLA_ICE_CREAM,
            36,
            37,
        )
        for (sdkInt in apiLevels) {
            assertEquals(
                "API $sdkInt 应使用 LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS",
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,
                resolveDisplayCutoutMode(sdkInt),
            )
        }
    }

    @Test
    fun readCachedHideStatusBarDefaultsToFalseWhenMissingOrNull() {
        assertFalse(readCachedHideStatusBar(null))

        val prefs = InMemorySharedPreferences()
        assertFalse(readCachedHideStatusBar(prefs))
    }

    @Test
    fun saveAndReadCachedHideStatusBarPersistsAndSkipsRedundantWrites() {
        val prefs = InMemorySharedPreferences()

        saveCachedHideStatusBar(prefs, true)
        assertTrue(readCachedHideStatusBar(prefs))
        assertEquals(1, prefs.applyCount)

        saveCachedHideStatusBar(prefs, true)
        assertEquals(1, prefs.applyCount)

        saveCachedHideStatusBar(prefs, false)
        assertFalse(readCachedHideStatusBar(prefs))
        assertEquals(2, prefs.applyCount)
    }

    /**
     * 轻量级内存 [SharedPreferences] 实现，用于 JVM 单元测试验证镜像配置读写逻辑。
     */
    private class InMemorySharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()
        var applyCount: Int = 0
            private set

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()

        override fun getString(key: String?, defValue: String?): String? =
            values[key] as? String ?: defValue

        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (values[key] as? Set<String>)?.toMutableSet() ?: defValues

        override fun getInt(key: String?, defValue: Int): Int =
            values[key] as? Int ?: defValue

        override fun getLong(key: String?, defValue: Long): Long =
            values[key] as? Long ?: defValue

        override fun getFloat(key: String?, defValue: Float): Float =
            values[key] as? Float ?: defValue

        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            values[key] as? Boolean ?: defValue

        override fun contains(key: String?): Boolean = values.containsKey(key)

        override fun edit(): SharedPreferences.Editor = EditorImpl()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        private inner class EditorImpl : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putStringSet(
                key: String?,
                values: MutableSet<String>?,
            ): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = values?.toSet()
            }

            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }

            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) removals.add(key)
            }

            override fun clear(): SharedPreferences.Editor = apply {
                clearAll = true
            }

            override fun commit(): Boolean {
                flush()
                return true
            }

            override fun apply() {
                flush()
                applyCount++
            }

            private fun flush() {
                if (clearAll) {
                    values.clear()
                }
                removals.forEach { values.remove(it) }
                values.putAll(pending)
            }
        }
    }
}
