package com.example.foldisland

import com.example.foldisland.AccessibilityAlertPolicy.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.9 — 접근성 오버레이가 끊겼을 때의 **원탭 복구 알림 정책** 검증.
 *
 * 실기기 제보: 갤럭시 Z 폴드에서 하루 이틀에 한 번꼴로 One UI 가 접근성 서비스 연결을 끊어
 * 오버레이가 일반 오버레이로 폴백되고 상태바 맨 위 터치가 안 먹힙니다. 이 정책은
 * (1) 새 설치·아일랜드 끄기·알림 토글 끄기에는 조용하고,
 * (2) 진짜로 끊겨 확인 시간이 지나면 **한 번만** 알리고,
 * (3) 다시 연결되면 알림을 거두고 가드를 푸는지 확인합니다.
 */
class AccessibilityAlertPolicyTest {

    private val confirm = AccessibilityAlertPolicy.DISCONNECT_CONFIRM_MS

    /** 아일랜드 켜짐·알림 켜짐·접근성 연결됨의 기본 상태. */
    private fun connectedState(
        nowMs: Long = 100_000L,
        armed: Boolean = false,
        notified: Boolean = false,
        enabledInSettings: Boolean = true,
    ) = AccessibilityAlertPolicy.State(
        islandEnabled = true,
        alertEnabled = true,
        connected = true,
        enabledInSettings = enabledInSettings,
        armed = armed,
        notified = notified,
        disconnectedSinceMs = 0L,
        nowMs = nowMs,
    )

    /** 연결이 끊긴 상태. */
    private fun droppedState(
        nowMs: Long = 100_000L,
        armed: Boolean = true,
        notified: Boolean = false,
        enabledInSettings: Boolean = false,
        disconnectedSinceMs: Long = 0L,
    ) = AccessibilityAlertPolicy.State(
        islandEnabled = true,
        alertEnabled = true,
        connected = false,
        enabledInSettings = enabledInSettings,
        armed = armed,
        notified = notified,
        disconnectedSinceMs = disconnectedSinceMs,
        nowMs = nowMs,
    )

    // ------------------------------------------------- 새 설치·아일랜드 끄기

    @Test
    fun `새 설치 직후 접근성을 한 번도 쓴 적 없으면 알리지 않는다`() {
        val decision = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 1_000L, armed = false, enabledInSettings = false),
        )
        assertEquals(Action.NONE, decision.action)
        assertFalse(decision.armed)
        assertFalse(decision.notified)
    }

    @Test
    fun `새 설치 상태에서 시간이 한참 지나도 알리지 않는다`() {
        val first = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 1_000L, armed = false, enabledInSettings = false),
        )
        val later = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = 1_000_000L,
                armed = first.armed,
                notified = first.notified,
                enabledInSettings = false,
                disconnectedSinceMs = first.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NONE, later.action)
        assertFalse(later.notified)
        assertEquals(0L, later.disconnectedSinceMs)
    }

    @Test
    fun `아일랜드를 끄면 떠 있던 알림을 거두고 무장을 푼다`() {
        val decision = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 50_000L, armed = true, notified = true)
                .copy(islandEnabled = false),
        )
        assertEquals(Action.CANCEL, decision.action)
        assertFalse(decision.armed)
        assertFalse(decision.notified)
        assertEquals(0L, decision.disconnectedSinceMs)
    }

    @Test
    fun `아일랜드를 끈 상태에서는 알림을 띄우지 않는다`() {
        val decision = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 50_000L, armed = true, notified = false, enabledInSettings = true)
                .copy(islandEnabled = false),
        )
        assertEquals(Action.NONE, decision.action)
        assertFalse(decision.notified)
    }

    @Test
    fun `아일랜드를 껐다 켜도 접근성이 꺼져 있으면 알리지 않는다`() {
        // 앱에서 끄기 → 무장 해제
        val off = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 10_000L, armed = true)
                .copy(islandEnabled = false),
        )
        assertFalse(off.armed)
        // 다시 켰는데 접근성은 설정에서도 꺼져 있고 한 번도 연결된 적 없음
        val on = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = 20_000L,
                armed = off.armed,
                enabledInSettings = false,
            ),
        )
        assertEquals(Action.NONE, on.action)
        assertFalse(on.armed)
        assertFalse(on.notified)
    }

    @Test
    fun `아일랜드를 껐다 켜도 접근성이 계속 연결돼 있으면 다시 무장한다`() {
        val off = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = 10_000L, armed = true).copy(islandEnabled = false),
        )
        assertFalse(off.armed)
        val on = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = 20_000L, armed = off.armed),
        )
        assertEquals(Action.NONE, on.action)
        assertTrue(on.armed)
        assertFalse(on.notified)
        // 그 뒤 끊기면 다시 알립니다.
        val dropped = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 30_000L, armed = on.armed, enabledInSettings = false),
        )
        val confirmed = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = 30_000L + confirm,
                armed = dropped.armed,
                notified = dropped.notified,
                enabledInSettings = false,
                disconnectedSinceMs = dropped.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NOTIFY, confirmed.action)
    }

    // ------------------------------------------------- 알림 토글 끄기

    @Test
    fun `알림 토글이 꺼져 있으면 알리지 않고 떠 있던 알림만 거둔다`() {
        val decision = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 50_000L, armed = true, notified = true)
                .copy(alertEnabled = false),
        )
        assertEquals(Action.CANCEL, decision.action)
        assertFalse(decision.notified)
        // 연결 기억(armed)은 유지합니다.
        assertTrue(decision.armed)
        assertEquals(0L, decision.disconnectedSinceMs)
    }

    @Test
    fun `알림 토글이 꺼져 있으면 끊겨도 알림을 띄우지 않는다`() {
        val decision = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 50_000L, armed = true).copy(alertEnabled = false),
        )
        assertEquals(Action.NONE, decision.action)
        assertFalse(decision.notified)
    }

    // ------------------------------------------------- 재연결

    @Test
    fun `연결되면 무장하고 가드를 풀며 떠 있던 알림을 취소한다`() {
        val decision = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = 50_000L, armed = true, notified = true),
        )
        assertEquals(Action.CANCEL, decision.action)
        assertTrue(decision.armed)
        assertFalse(decision.notified)
        assertEquals(0L, decision.disconnectedSinceMs)
    }

    @Test
    fun `알림이 없을 때 연결되면 취소할 것도 없다`() {
        val decision = AccessibilityAlertPolicy.decide(connectedState(nowMs = 50_000L))
        assertEquals(Action.NONE, decision.action)
        assertTrue(decision.armed)
        assertFalse(decision.notified)
    }

    // ------------------------------------------------- 끊김 확인·가드

    @Test
    fun `연결된 뒤 끊기면 확인 시간이 지나야 한 번만 알린다`() {
        val armed = AccessibilityAlertPolicy.decide(connectedState(nowMs = 1_000L))
        assertTrue(armed.armed)

        // 끊긴 순간 — 아직 확인 시간 전이라 알리지 않습니다.
        val t0 = 10_000L
        val first = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0,
                armed = armed.armed,
                enabledInSettings = false,
            ),
        )
        assertEquals(Action.NONE, first.action)
        assertTrue(first.armed)
        assertFalse(first.notified)
        assertEquals(t0, first.disconnectedSinceMs)

        // 확인 시간 1ms 전 — 여전히 조용합니다.
        val almost = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + confirm - 1,
                armed = first.armed,
                notified = first.notified,
                enabledInSettings = false,
                disconnectedSinceMs = first.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NONE, almost.action)
        assertFalse(almost.notified)

        // 확인 시간이 지나면 한 번 알립니다.
        val due = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + confirm,
                armed = almost.armed,
                notified = almost.notified,
                enabledInSettings = false,
                disconnectedSinceMs = almost.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NOTIFY, due.action)
        assertTrue(due.notified)
        assertTrue(due.armed)
        assertEquals(t0, due.disconnectedSinceMs)

        // 같은 끊김으로는 다시 알리지 않습니다(반복 알림 방지).
        val again = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + confirm + 500L,
                armed = due.armed,
                notified = due.notified,
                enabledInSettings = false,
                disconnectedSinceMs = due.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NONE, again.action)
        assertTrue(again.notified)

        val muchLater = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + 10 * 60_000L,
                armed = again.armed,
                notified = again.notified,
                enabledInSettings = false,
                disconnectedSinceMs = again.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NONE, muchLater.action)
        assertTrue(muchLater.notified)
    }

    @Test
    fun `확인 시간 안에 다시 연결되면 알리지 않고 가드를 푼다`() {
        val first = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = 10_000L, armed = true, enabledInSettings = false),
        )
        assertEquals(Action.NONE, first.action)
        val back = AccessibilityAlertPolicy.decide(
            connectedState(
                nowMs = 10_000L + confirm / 2,
                armed = first.armed,
                notified = first.notified,
            ),
        )
        assertEquals(Action.NONE, back.action)
        assertTrue(back.armed)
        assertFalse(back.notified)
        assertEquals(0L, back.disconnectedSinceMs)
    }

    @Test
    fun `재연결로 가드가 풀린 뒤 다시 끊기면 새로 한 번 더 알린다`() {
        // 1차 끊김 → 알림
        val shown = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = 10_000L + confirm,
                armed = true,
                notified = false,
                enabledInSettings = false,
                disconnectedSinceMs = 10_000L,
            ),
        )
        assertEquals(Action.NOTIFY, shown.action)
        assertTrue(shown.notified)

        // 재연결 → 알림 취소·가드 리셋
        val reconnected = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = 20_000L, armed = shown.armed, notified = shown.notified),
        )
        assertEquals(Action.CANCEL, reconnected.action)
        assertFalse(reconnected.notified)

        // 2차 끊김 → 확인 시간 뒤 다시 알림
        val secondStart = 30_000L
        val secondPending = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = secondStart,
                armed = reconnected.armed,
                notified = reconnected.notified,
                enabledInSettings = false,
            ),
        )
        assertEquals(Action.NONE, secondPending.action)
        assertEquals(secondStart, secondPending.disconnectedSinceMs)

        val secondShown = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = secondStart + confirm,
                armed = secondPending.armed,
                notified = secondPending.notified,
                enabledInSettings = false,
                disconnectedSinceMs = secondPending.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NOTIFY, secondShown.action)
        assertTrue(secondShown.notified)
    }

    @Test
    fun `알림을 띄운 뒤 서비스가 새로 떠도 같은 끊김에는 다시 알리지 않는다`() {
        // disconnectedSinceMs = 0 은 서비스가 재시작돼 확인 시각을 잃은 상태입니다.
        val restarted = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = 40_000L,
                armed = true,
                notified = true,
                enabledInSettings = false,
                disconnectedSinceMs = 0L,
            ),
        )
        assertEquals(Action.NONE, restarted.action)
        assertTrue(restarted.notified)
        assertTrue(restarted.armed)
        assertEquals(40_000L, restarted.disconnectedSinceMs)
    }

    // ------------------------------------------------- 설정에만 켜져 있는 경우·설정에서 끈 경우

    @Test
    fun `설정에 켜져 있지만 아직 연결되지 않은 짧은 틈에는 알리지 않는다`() {
        // 방금 설정에서 접근성을 켠 직후 — 서비스가 붙기 전의 짧은 틈
        val t0 = 10_000L
        val first = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = t0, armed = false, enabledInSettings = true),
        )
        assertEquals(Action.NONE, first.action)
        assertTrue(first.armed)
        assertFalse(first.notified)
        assertEquals(t0, first.disconnectedSinceMs)

        // 그 안에 연결되면 알림 없이 정상 무장
        val connected = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = t0 + confirm / 2, armed = first.armed, notified = first.notified),
        )
        assertEquals(Action.NONE, connected.action)
        assertTrue(connected.armed)
        assertFalse(connected.notified)
    }

    @Test
    fun `설정에 켜져 있는데 확인 시간이 지나도 연결되지 않으면 알린다`() {
        val t0 = 10_000L
        val first = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = t0, armed = false, enabledInSettings = true),
        )
        val due = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + confirm,
                armed = first.armed,
                notified = first.notified,
                enabledInSettings = true,
                disconnectedSinceMs = first.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NOTIFY, due.action)
        assertTrue(due.notified)
    }

    @Test
    fun `설정에서 접근성을 꺼 버려도 무장된 뒤라면 끊김으로 보고 알린다`() {
        val t0 = 20_000L
        val first = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = t0, armed = true, enabledInSettings = false),
        )
        assertEquals(Action.NONE, first.action)
        val due = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + confirm,
                armed = first.armed,
                notified = first.notified,
                enabledInSettings = false,
                disconnectedSinceMs = first.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NOTIFY, due.action)
        assertTrue(due.notified)
    }

    @Test
    fun `아일랜드가 꺼진 상태에서 알림 가드가 남아 있어도 끄면 알림을 거두고 가드를 푼다`() {
        val decision = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = 1_000L, armed = true, notified = true)
                .copy(islandEnabled = false),
        )
        assertEquals(Action.CANCEL, decision.action)
        assertFalse(decision.armed)
        assertFalse(decision.notified)
    }

    // ------------------------------------------- v1.6.3 짧은 재연결('튐') 보호

    @Test
    fun `끊김 에피소드 중 아주 짧게 다시 붙었다 끊기면 알림 가드와 끊김 시계를 그대로 둔다`() {
        val t0 = 100_000L
        // 1) 끊김 확인 시작
        val dropped = AccessibilityAlertPolicy.decide(
            droppedState(nowMs = t0, armed = true, enabledInSettings = false),
        )
        assertEquals(Action.NONE, dropped.action)
        assertEquals(t0, dropped.disconnectedSinceMs)

        // 2) 300ms 뒤 잠깐 다시 붙었습니다(onServiceConnected).
        val t1 = t0 + 300L
        val blip = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = t1, armed = dropped.armed, notified = dropped.notified)
                .copy(
                    connectedSinceMs = t1,
                    disconnectedSinceMs = dropped.disconnectedSinceMs,
                ),
        )
        // 1.5초를 못 채운 연결은 복구로 치지 않습니다 — 시계를 0 으로 되돌리지 않습니다.
        assertEquals(Action.NONE, blip.action)
        assertTrue(blip.armed)
        assertFalse(blip.notified)
        assertEquals(t0, blip.disconnectedSinceMs)

        // 3) 1.1초 만에 다시 끊김 —원래 끊김 시각부터 세므로 2초가 지나면 바로 알립니다.
        val t2 = t0 + 1_100L
        val again = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t2,
                armed = blip.armed,
                notified = blip.notified,
                enabledInSettings = false,
                disconnectedSinceMs = blip.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NONE, again.action)
        assertEquals("끊김 시계가 처음부터 다시 시작되지 않습니다", t0, again.disconnectedSinceMs)

        val due = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + confirm,
                armed = again.armed,
                notified = again.notified,
                enabledInSettings = false,
                disconnectedSinceMs = again.disconnectedSinceMs,
            ),
        )
        assertEquals(Action.NOTIFY, due.action)
        assertTrue(due.notified)
        assertEquals(t0, due.disconnectedSinceMs)
    }

    @Test
    fun `알림을 띄운 뒤 짧게 붙었다 끊겨도 가드가 그대로라 반복 알림을 띄우지 않는다`() {
        val t0 = 200_000L
        val due = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0,
                armed = true,
                notified = false,
                enabledInSettings = false,
                disconnectedSinceMs = t0 - confirm,
            ),
        )
        assertEquals(Action.NOTIFY, due.action)
        assertTrue(due.notified)

        // 400ms 만 붙었다 끊김 — 아직 진짜 복구가 아니므로 알림을 거두지도, 가드를 풀지도 않습니다.
        val blip = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = t0 + 100L, armed = due.armed, notified = due.notified)
                .copy(
                    connectedSinceMs = t0 + 100L,
                    disconnectedSinceMs = due.disconnectedSinceMs,
                ),
        )
        assertEquals(Action.NONE, blip.action)
        assertTrue(blip.notified)

        val again = AccessibilityAlertPolicy.decide(
            droppedState(
                nowMs = t0 + 500L,
                armed = blip.armed,
                notified = blip.notified,
                enabledInSettings = false,
                disconnectedSinceMs = blip.disconnectedSinceMs,
            ),
        )
        assertEquals("같은 끊김은 한 번만 알립니다", Action.NONE, again.action)
        assertTrue(again.notified)
    }

    @Test
    fun `재연결이 1_5초 이상 이어지면 진짜 복구로 보고 알림을 거두고 가드를 푼다`() {
        val t0 = 300_000L
        val connectedSince = t0
        // 1.4초째 — 아직 튐 단계(에피소드 유지).
        val early = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = connectedSince + 1_400L, armed = true, notified = true)
                .copy(connectedSinceMs = connectedSince),
        )
        assertEquals(Action.NONE, early.action)
        assertTrue(early.notified)

        // 1.5초 — 진짜 복구로 인정, 떠 있던 알림을 거두고 가드를 풉니다.
        val stable = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = connectedSince + 1_500L, armed = true, notified = true)
                .copy(connectedSinceMs = connectedSince),
        )
        assertEquals(Action.CANCEL, stable.action)
        assertTrue(stable.armed)
        assertFalse(stable.notified)
        assertEquals(0L, stable.disconnectedSinceMs)
    }

    @Test
    fun `에피소드가 없을 때의 연결은 곧바로 복구로 본다`() {
        val d = AccessibilityAlertPolicy.decide(
            connectedState(nowMs = 400_000L).copy(connectedSinceMs = 400_000L),
        )
        assertEquals(Action.NONE, d.action)
        assertTrue(d.armed)
        assertFalse(d.notified)
        assertEquals(0L, d.disconnectedSinceMs)
    }
}
