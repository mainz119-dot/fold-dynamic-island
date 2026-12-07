package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * v1.2.2: 리스너 재연결 시 상태바에 남아 있던 알림을 아일랜드 목록에 **조용히** 채우는
 * [IslandBridge.syncNotifications] 병합 규칙 테스트.
 *
 * - 이미 알고 있는 키는 다시 넣지 않습니다(내용이 최신본으로 덮이지 않게).
 * - 새로 안 키만 최신(`timestamp`) 순으로 합치고, 목록은 [IslandBridge.MAX_RECENT] 개까지만 유지합니다.
 * - 동기화로 들어온 항목은 `fromSync = true` 라 서비스가 '새 알림'으로 보지 않습니다(앨범 접힘 없음).
 */
class IslandBridgeSyncTest {

    @Before
    fun clearBridge() {
        IslandBridge.clearAll()
    }

    private fun card(key: String, timestamp: Long, fromSync: Boolean) = IslandNotification(
        key = key,
        appLabel = "앱",
        title = key,
        text = "",
        icon = null,
        timestamp = timestamp,
        contentIntent = null,
        packageName = "com.example.app",
        fromSync = fromSync,
    )

    @Test
    fun `이미 있는 알림은 동기화로 다시 들어오지 않는다`() {
        IslandBridge.pushNotification(card("a", 300L, fromSync = false))
        IslandBridge.pushNotification(card("b", 200L, fromSync = false))

        IslandBridge.syncNotifications(listOf(card("a", 100L, fromSync = true), card("c", 150L, fromSync = true)))

        val keys = IslandBridge.notifications.value.map { it.key }
        assertEquals(listOf("a", "b", "c"), keys)
        // 이미 있던 a 는 동기화 값(timestamp 100) 으로 덮이지 않습니다.
        assertEquals(300L, IslandBridge.notifications.value.first { it.key == "a" }.timestamp)
    }

    @Test
    fun `동기화로 들어온 알림은 fromSync 로 표시된다`() {
        IslandBridge.syncNotifications(listOf(card("old", 100L, fromSync = true)))

        assertTrue(IslandBridge.notifications.value.all { it.fromSync })
    }

    @Test
    fun `동기화 뒤에도 최신 MAX_RECENT 개만 남는다`() {
        IslandBridge.syncNotifications(
            (1..8).map { card("k$it", it * 10L, fromSync = true) }
        )

        val keys = IslandBridge.notifications.value.map { it.key }
        assertEquals(IslandBridge.MAX_RECENT, keys.size)
        // 최신(postTime 이 큰) 알림부터 남습니다.
        assertEquals(listOf("k8", "k7", "k6", "k5", "k4"), keys)
    }

    @Test
    fun `새 알림이 들어오면 동기화분보다 앞에 온다`() {
        IslandBridge.syncNotifications(listOf(card("old", 100L, fromSync = true)))
        IslandBridge.pushNotification(card("new", 400L, fromSync = false))

        assertEquals(listOf("new", "old"), IslandBridge.notifications.value.map { it.key })
    }
}
