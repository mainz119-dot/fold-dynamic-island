package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.8 — AOD 배터리 동기화 규칙 검증.
 *
 * 사용자 제보: "충전 중 화면이 꺼진 AOD 상태에 떠 있는 다이나믹 아일랜드의 배터리 % 숫자가 실제
 * 충전량과 맞지 않는다". 충전 중에만 15초마다 `BATTERY_PROPERTY_CAPACITY`·sticky 브로드캐스트를
 * 직접 다시 읽고, 화면이 꺼져 있을 때 값이 바뀌면 오버레이 창을 강제로 다시 그리는지 고정합니다.
 */
class BatterySyncPolicyTest {

    // ------------------------------------------------------------ 잔량 계산

    @Test
    fun `level 과 scale 로 잔량 퍼센트를 반올림해 계산한다`() {
        assertEquals(58, BatterySyncPolicy.percentOf(level = 58, scale = 100))
        assertEquals(67, BatterySyncPolicy.percentOf(level = 67, scale = 100))
        assertEquals(50, BatterySyncPolicy.percentOf(level = 1, scale = 2))
        assertEquals(33, BatterySyncPolicy.percentOf(level = 1, scale = 3))
        assertEquals(100, BatterySyncPolicy.percentOf(level = 100, scale = 100))
        assertEquals(0, BatterySyncPolicy.percentOf(level = 0, scale = 100))
    }

    @Test
    fun `level 이나 scale 이 없으면 잔량은 -1 이다`() {
        assertEquals(-1, BatterySyncPolicy.percentOf(level = -1, scale = 100))
        assertEquals(-1, BatterySyncPolicy.percentOf(level = 50, scale = -1))
        assertEquals(-1, BatterySyncPolicy.percentOf(level = 50, scale = 0))
    }

    // ------------------------------------------------------------ 충전 판정

    @Test
    fun `충전 중이거나 만충이거나 전원이 연결돼 있으면 충전으로 본다`() {
        assertTrue(BatterySyncPolicy.isCharging(status = BatterySyncPolicy.STATUS_CHARGING, plugged = 0))
        assertTrue(BatterySyncPolicy.isCharging(status = BatterySyncPolicy.STATUS_FULL, plugged = 0))
        // 상태가 NOT_CHARGING 이어도 전원이 꽂혀 있으면(보호 충전 등) 충전으로 표시합니다.
        assertTrue(BatterySyncPolicy.isCharging(status = 3, plugged = 1))
        assertTrue(BatterySyncPolicy.isCharging(status = 4, plugged = 2))
    }

    @Test
    fun `전원이 빠지고 충전 상태가 아니면 충전 중이 아니다`() {
        assertFalse(BatterySyncPolicy.isCharging(status = 3, plugged = 0))
        assertFalse(BatterySyncPolicy.isCharging(status = 4, plugged = 0))
        assertFalse(BatterySyncPolicy.isCharging(status = -1, plugged = 0))
    }

    // ------------------------------------------------------------ 소스 합치기

    @Test
    fun `CAPACITY 가 유효하면 sticky 브로드캐스트 잔량보다 우선한다`() {
        val reading = BatterySyncPolicy.resolveReading(
            capacity = 71,
            stickyPercent = 68,
            stickyCharging = true,
        )
        assertEquals(71, reading.percent)
        assertTrue(reading.charging)
    }

    @Test
    fun `CAPACITY 를 못 읽으면 sticky 잔량으로 대체한다`() {
        val reading = BatterySyncPolicy.resolveReading(
            capacity = BatterySyncPolicy.INVALID_CAPACITY,
            stickyPercent = 64,
            stickyCharging = true,
        )
        assertEquals(64, reading.percent)
        assertTrue(reading.charging)
    }

    @Test
    fun `CAPACITY 가 범위 밖이면 무시하고 sticky 잔량을 쓴다`() {
        assertEquals(
            55,
            BatterySyncPolicy.resolveReading(capacity = -100, stickyPercent = 55, stickyCharging = false).percent,
        )
        assertEquals(
            55,
            BatterySyncPolicy.resolveReading(capacity = 101, stickyPercent = 55, stickyCharging = false).percent,
        )
        // 0% 와 100% 는 정상 값입니다.
        assertEquals(
            0,
            BatterySyncPolicy.resolveReading(capacity = 0, stickyPercent = 55, stickyCharging = false).percent,
        )
        assertEquals(
            100,
            BatterySyncPolicy.resolveReading(capacity = 100, stickyPercent = 55, stickyCharging = false).percent,
        )
    }

    @Test
    fun `둘 다 잔량을 못 읽으면 직전 잔량을 유지한다`() {
        val fallback = BatterySyncPolicy.Reading(percent = 58, charging = true)
        val reading = BatterySyncPolicy.resolveReading(
            capacity = BatterySyncPolicy.INVALID_CAPACITY,
            stickyPercent = -1,
            stickyCharging = null,
            managerCharging = null,
            fallback = fallback,
        )
        assertEquals(58, reading.percent)
        assertTrue(reading.charging)
    }

    @Test
    fun `충전 상태는 어느 소스든 true 면 true 다`() {
        assertTrue(
            BatterySyncPolicy.resolveReading(
                capacity = 50,
                stickyPercent = 50,
                stickyCharging = false,
                managerCharging = true,
            ).charging,
        )
        assertTrue(
            BatterySyncPolicy.resolveReading(
                capacity = 50,
                stickyPercent = 50,
                stickyCharging = null,
                managerCharging = true,
            ).charging,
        )
        assertTrue(
            BatterySyncPolicy.resolveReading(
                capacity = 50,
                stickyPercent = 50,
                stickyCharging = true,
                managerCharging = false,
            ).charging,
        )
    }

    @Test
    fun `충전 상태를 읽지 못했을 때만 직전 충전 상태를 유지한다`() {
        val fallback = BatterySyncPolicy.Reading(percent = 50, charging = true)
        // sticky 는 꺼짐, isCharging 도 꺼짐 → 꺼짐이 확인된 것이므로 false.
        assertFalse(
            BatterySyncPolicy.resolveReading(
                capacity = 50,
                stickyPercent = 50,
                stickyCharging = false,
                managerCharging = false,
                fallback = fallback,
            ).charging,
        )
        // sticky 가 없고 isCharging 만 꺼짐 → false.
        assertFalse(
            BatterySyncPolicy.resolveReading(
                capacity = 50,
                stickyPercent = 50,
                stickyCharging = null,
                managerCharging = false,
                fallback = fallback,
            ).charging,
        )
        // 아무것도 못 읽음 → fallback 유지.
        assertTrue(
            BatterySyncPolicy.resolveReading(
                capacity = 50,
                stickyPercent = 50,
                stickyCharging = null,
                managerCharging = null,
                fallback = fallback,
            ).charging,
        )
    }

    // ------------------------------------------------------------ 15초 폴링 조건

    @Test
    fun `비충전 중에는 15초가 지나도 폴링하지 않는다`() {
        assertFalse(BatterySyncPolicy.shouldPoll(charging = false, nowMs = 100_000L, lastPollAtMs = 0L))
        assertFalse(BatterySyncPolicy.shouldPoll(charging = false, nowMs = 100_000L, lastPollAtMs = 10_000L))
    }

    @Test
    fun `충전 중이고 한 번도 잰 적이 없으면 바로 폴링한다`() {
        assertTrue(BatterySyncPolicy.shouldPoll(charging = true, nowMs = 1_000L, lastPollAtMs = 0L))
        assertTrue(BatterySyncPolicy.shouldPoll(charging = true, nowMs = 50_000L, lastPollAtMs = 0L))
    }

    @Test
    fun `충전 중에는 마지막 조회에서 15초가 지났을 때만 폴링한다`() {
        val last = 100_000L
        assertFalse(BatterySyncPolicy.shouldPoll(charging = true, nowMs = last + 14_999L, lastPollAtMs = last))
        assertTrue(BatterySyncPolicy.shouldPoll(charging = true, nowMs = last + 15_000L, lastPollAtMs = last))
        assertTrue(BatterySyncPolicy.shouldPoll(charging = true, nowMs = last + 30_500L, lastPollAtMs = last))
        assertEquals(15_000L, BatterySyncPolicy.CHARGING_POLL_INTERVAL_MS)
    }

    // ------------------------------------------------------------ 변화 감지·강제 리드로

    @Test
    fun `잔량이나 충전 상태가 바뀐 것을 구분한다`() {
        val before = BatterySyncPolicy.Reading(percent = 67, charging = true)
        assertEquals(
            BatterySyncPolicy.Change.NONE,
            BatterySyncPolicy.changeBetween(before, before.copy()),
        )
        assertEquals(
            BatterySyncPolicy.Change.PERCENT,
            BatterySyncPolicy.changeBetween(before, before.copy(percent = 68)),
        )
        assertEquals(
            BatterySyncPolicy.Change.CHARGING,
            BatterySyncPolicy.changeBetween(before, before.copy(charging = false)),
        )
        assertEquals(
            BatterySyncPolicy.Change.BOTH,
            BatterySyncPolicy.changeBetween(before, BatterySyncPolicy.Reading(percent = 68, charging = false)),
        )
    }

    @Test
    fun `화면이 꺼진 AOD 에서 값이 바뀌면 강제 리드로가 필요하다`() {
        assertTrue(
            BatterySyncPolicy.needsForcedRedraw(BatterySyncPolicy.Change.PERCENT, screenInteractive = false),
        )
        assertTrue(
            BatterySyncPolicy.needsForcedRedraw(BatterySyncPolicy.Change.CHARGING, screenInteractive = false),
        )
        assertTrue(
            BatterySyncPolicy.needsForcedRedraw(BatterySyncPolicy.Change.BOTH, screenInteractive = false),
        )
    }

    @Test
    fun `화면이 켜져 있거나 값이 그대로면 강제 리드로가 필요 없다`() {
        assertFalse(
            BatterySyncPolicy.needsForcedRedraw(BatterySyncPolicy.Change.PERCENT, screenInteractive = true),
        )
        assertFalse(
            BatterySyncPolicy.needsForcedRedraw(BatterySyncPolicy.Change.NONE, screenInteractive = false),
        )
        assertFalse(
            BatterySyncPolicy.needsForcedRedraw(BatterySyncPolicy.Change.NONE, screenInteractive = true),
        )
    }
}
