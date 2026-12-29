package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.9 — `접근성 꺼짐 알림` 토글과 접근성 끊김 정책 상태(armed·notified)의 저장 경로 검증.
 */
class AccessibilityAlertPrefsTest {

    private fun freshStorage(): FakeSharedPreferences {
        val storage = FakeSharedPreferences()
        IslandPrefs.attachStorageForTest(storage)
        return storage
    }

    @Test
    fun `접근성 꺼짐 알림 토글은 기본으로 켜져 있고 다른 토글과 섞이지 않는다`() {
        assertTrue(DEFAULT_REMIND_ACCESSIBILITY_DROP)
        assertTrue(IslandSettings().remindAccessibilityDrop)

        val off = IslandSettings().copy(remindAccessibilityDrop = false)
        assertFalse(off.remindAccessibilityDrop)
        // 미러링·전체화면 자동 숨김은 그대로입니다.
        assertTrue(off.autoHideMirroring)
        assertTrue(off.autoHideFullscreen)
    }

    @Test
    fun `접근성 꺼짐 알림 토글은 실제 저장소에 쓰이고 다시 읽힌다`() {
        val storage = freshStorage()
        assertTrue(IslandPrefs.settings.remindAccessibilityDrop)

        IslandPrefs.setRemindAccessibilityDrop(false)

        assertFalse("저장 키가 꺼짐으로 기록됩니다", storage.getBoolean("remind_accessibility_drop", true))
        assertFalse(IslandPrefs.settings.remindAccessibilityDrop)
        // 다른 토글은 기본값 그대로입니다.
        assertTrue(IslandPrefs.settings.autoHideMirroring)

        IslandPrefs.setRemindAccessibilityDrop(true)
        assertTrue(storage.getBoolean("remind_accessibility_drop", false))
        assertTrue(IslandPrefs.settings.remindAccessibilityDrop)
    }

    @Test
    fun `기대 상태와 알림 가드는 기본 false 이고 저장소에 기록된다`() {
        val storage = freshStorage()
        assertFalse(IslandPrefs.isAccessibilityAlertArmed())
        assertFalse(IslandPrefs.isAccessibilityDropNotified())

        IslandPrefs.setAccessibilityAlertArmed(true)
        IslandPrefs.setAccessibilityDropNotified(true)

        assertTrue(storage.getBoolean("accessibility_alert_armed", false))
        assertTrue(storage.getBoolean("accessibility_drop_notified", false))
        assertTrue(IslandPrefs.isAccessibilityAlertArmed())
        assertTrue(IslandPrefs.isAccessibilityDropNotified())

        IslandPrefs.setAccessibilityDropNotified(false)
        assertFalse(storage.getBoolean("accessibility_drop_notified", true))
        assertFalse(IslandPrefs.isAccessibilityDropNotified())
        // armed 는 그대로입니다.
        assertTrue(IslandPrefs.isAccessibilityAlertArmed())
    }

    @Test
    fun `정책 상태는 앱을 다시 열어도 살아 있다`() {
        val storage = freshStorage()
        IslandPrefs.setAccessibilityAlertArmed(true)
        IslandPrefs.setAccessibilityDropNotified(true)

        // 같은 저장소로 다시 읽습니다(서비스 재시작 흉내).
        IslandPrefs.attachStorageForTest(storage)

        assertTrue(IslandPrefs.isAccessibilityAlertArmed())
        assertTrue(IslandPrefs.isAccessibilityDropNotified())
    }

    @Test
    fun `정책 상태를 바꿔도 사용자 설정 흐름은 흔들리지 않는다`() {
        freshStorage()
        val before = IslandPrefs.settings
        IslandPrefs.setAccessibilityAlertArmed(true)
        IslandPrefs.setAccessibilityDropNotified(true)
        assertEquals(before, IslandPrefs.settings)
    }

    @Test
    fun `끊김 시각은 저장소에 기록되고 프로세스가 다시 살아나도 이어진다`() {
        val storage = freshStorage()
        val settingsBefore = IslandPrefs.settings
        assertEquals(0L, IslandPrefs.accessibilityDropSinceMs())

        IslandPrefs.setAccessibilityDropSinceMs(1_700_000_000_000L)

        assertEquals(1_700_000_000_000L, storage.getLong("accessibility_drop_since_ms", 0L))
        // 같은 저장소로 다시 읽습니다(서비스 프로세스 재시작 흉내).
        IslandPrefs.attachStorageForTest(storage)
        assertEquals(1_700_000_000_000L, IslandPrefs.accessibilityDropSinceMs())

        // 0 이나 음수는 0 으로 저장합니다(에피소드 없음).
        IslandPrefs.setAccessibilityDropSinceMs(-5L)
        assertEquals(0L, storage.getLong("accessibility_drop_since_ms", -1L))
        assertEquals(0L, IslandPrefs.accessibilityDropSinceMs())
        // 정책 상태를 바꿔도 사용자 설정 흐름은 흔들리지 않습니다.
        assertEquals(settingsBefore, IslandPrefs.settings)
    }
}
