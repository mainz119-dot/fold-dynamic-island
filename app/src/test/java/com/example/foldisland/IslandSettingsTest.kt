package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.5 — `가로모드 아일랜드` 토글의 기본값 검증.
 *
 * 설정 저장은 안드로이드 `SharedPreferences` 를 쓰므로 JVM 테스트에서는 값 객체(`IslandSettings`)의
 * 기본값과 복사 동작만 고정합니다. 저장값 읽기(`IslandPrefs.read`)는 이 기본값을 그대로 기본 인자로
 * 씁니다.
 */
class IslandSettingsTest {

    @Test
    fun `가로모드 아일랜드 토글은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_LANDSCAPE_ISLAND)
        assertEquals(DEFAULT_LANDSCAPE_ISLAND, IslandSettings().landscapeIsland)
    }

    @Test
    fun `토글을 끈 설정은 다른 값과 함께 복사해도 유지된다`() {
        val off = IslandSettings().copy(landscapeIsland = false)
        assertEquals(false, off.landscapeIsland)
        // 시계·배터리 알약처럼 다른 토글과 섞이지 않습니다.
        assertTrue(off.showStatusBarInIdle)
        assertNotEquals(IslandSettings().landscapeIsland, off.landscapeIsland)
    }
}
