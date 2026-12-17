package com.example.foldisland

import android.content.SharedPreferences

/**
 * 테스트용 메모리 `SharedPreferences` (v1.5.5).
 *
 * `IslandPrefs` 는 실기기에서 `SharedPreferences` 에 값을 저장합니다. JVM 단위 테스트에는 `Context` 가
 * 없어 저장 경로를 확인할 수 없었는데, v1.5.4 에서 **저장이 통째로 무시되던 버그**(각도 `90`/`270` 과
 * 안드로이드 상수 `1`/`3` 의 불일치)가 단위 테스트로는 잡히지 않았습니다. 이 가짜 저장소로 그 경로를
 * 직접 검증합니다(`RotationStorageTest`).
 */
internal class FakeSharedPreferences : SharedPreferences {

    private val values = mutableMapOf<String, Any?>()
    private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    /** 테스트가 값을 직접 심을 때(예: v1.5.4 저장값 재현). */
    fun seed(key: String, value: Any?) {
        values[key] = value
    }

    /** 저장된 키 목록 — "무시되지 않고 실제로 쓰였는지" 확인용. */
    fun keys(): Set<String> = values.keys.toSet()

    override fun getAll(): MutableMap<String, *> = HashMap(values)

    override fun getString(key: String, defValue: String?): String? =
        values[key] as? String ?: defValue

    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
        (values[key] as? Set<*>)?.filterIsInstance<String>()?.toMutableSet() ?: defValues

    override fun getInt(key: String, defValue: Int): Int = values[key] as? Int ?: defValue

    override fun getLong(key: String, defValue: Long): Long = values[key] as? Long ?: defValue

    override fun getFloat(key: String, defValue: Float): Float = values[key] as? Float ?: defValue

    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        values[key] as? Boolean ?: defValue

    override fun contains(key: String): Boolean = values.containsKey(key)

    override fun edit(): SharedPreferences.Editor = Editor()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        listeners.add(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) {
        listeners.remove(listener)
    }

    private inner class Editor : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String, value: String?) = apply { pending[key] = value }

        override fun putStringSet(key: String, values: MutableSet<String>?) =
            apply { pending[key] = values?.toSet() }

        override fun putInt(key: String, value: Int) = apply { pending[key] = value }

        override fun putLong(key: String, value: Long) = apply { pending[key] = value }

        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }

        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }

        override fun remove(key: String) = apply { pending[key] = REMOVED }

        override fun clear() = apply { clearRequested = true }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearRequested) values.clear()
            pending.forEach { (key, value) ->
                if (value === REMOVED) values.remove(key) else values[key] = value
            }
            pending.clear()
        }
    }

    private companion object {
        val REMOVED = Any()
    }
}
