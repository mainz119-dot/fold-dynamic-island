package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.4 — 옆면 세로 쌓기형 기둥의 크기 검증.
 *
 * "시계 `12:59` 와 `⚡100%` 가 한 줄로 온전히 들어가는가 / 화면 폭을 넘지 않는가 / 카메라 홀 자리가
 * 30dp 로 유지되는가"를 실기기 없이 고정합니다.
 */
class VerticalPillTest {

    private val idle = IslandData(mode = IslandMode.IDLE)
    private val notification = IslandData(
        mode = IslandMode.NOTIFICATION,
        title = "안녕하세요 반갑습니다",
        appLabel = "카카오톡",
    )

    @Test
    fun `평소 기둥은 58dp, 카드가 있으면 68dp 에서 시작한다`() {
        assertEquals(VerticalPill.IDLE_WIDTH_DP, VerticalPill.widthDp(idle, 1f, 904), 0.01f)
        assertEquals(VerticalPill.COMPACT_WIDTH_DP, VerticalPill.widthDp(notification, 1f, 904), 0.01f)
    }

    @Test
    fun `배율이 커지면 기둥 폭도 같은 비율로 커진다`() {
        val small = VerticalPill.widthDp(idle, 0.7f, 904)
        val normal = VerticalPill.widthDp(idle, 1f, 904)
        val large = VerticalPill.widthDp(idle, 1.35f, 904)

        assertEquals(VerticalPill.IDLE_WIDTH_DP * 0.7f, small, 0.01f)
        assertEquals(normal * 1.35f, large, 0.01f)
    }

    @Test
    fun `시계 12시59분이 모든 배율에서 잘리지 않고 들어간다`() {
        val scales = listOf(0.7f, 0.85f, 1f, 1.15f, 1.25f, 1.35f)
        for (s in scales) {
            val width = VerticalPill.widthDp(idle, s, 904)
            val room = VerticalPill.clockRoomDp(width, s)
            val needed = VerticalPill.CLOCK_MAX_CHARS * VerticalPill.CLOCK_CHAR_DP * s
            assertTrue(
                "배율 $s: 안쪽 폭($room dp)이 시계(${needed}dp)보다 좁습니다",
                room >= needed,
            )
        }
    }

    @Test
    fun `충전 중 100퍼센트도 한 줄로 들어간다`() {
        val scales = listOf(0.7f, 1f, 1.35f)
        for (s in scales) {
            val width = VerticalPill.widthDp(idle, s, 904)
            val needed = VerticalPill.minimumWidthForBattery(charging = true, scale = s)
            assertTrue("배율 $s: 기둥($width dp)이 충전 배터리(${needed}dp)보다 좁습니다", width >= needed)
        }
    }

    @Test
    fun `기둥은 화면 폭을 넘지 않는다`() {
        // 화면이 넓으면 기본 폭 그대로입니다.
        assertEquals(VerticalPill.COMPACT_WIDTH_DP, VerticalPill.widthDp(notification, 1f, 400), 0.01f)
        // 화면이 좁으면(화면 폭 60dp) 화면 폭 - 8dp 로 잘림니다.
        val narrow = VerticalPill.widthDp(notification, 1.35f, 60)
        assertEquals(52f, narrow, 0.01f)
        assertTrue("좁은 화면($narrow dp)에서도 넘치지 않아야 합니다", narrow <= 52f)
    }

    @Test
    fun `카메라 홀 자리는 배율에 비례해 항상 30dp 다`() {
        assertEquals(30f, VerticalPill.gapHeightDp(1f), 0.01f)
        assertEquals(30f * 0.7f, VerticalPill.gapHeightDp(0.7f), 0.01f)
        assertEquals(30f * 1.35f, VerticalPill.gapHeightDp(1.35f), 0.01f)
        // 배율 제한(0.7~1.35) 밖의 값도 같은 범위로 잘립니다.
        assertEquals(30f * 1.35f, VerticalPill.gapHeightDp(3f), 0.01f)
    }

    @Test
    fun `필요 폭 계산은 글자 수에 따라 늘어난다`() {
        val three = VerticalPill.minimumWidthForClock(3, 1f)
        val five = VerticalPill.minimumWidthForClock(5, 1f)
        assertTrue(three < five)
        assertEquals(5 * VerticalPill.CLOCK_CHAR_DP + VerticalPill.SIDE_PADDING_DP * 2f, five, 0.01f)
    }

    @Test
    fun `IslandMetrics 는 창 보정값을 생략해도 홀 중심을 그대로 쓴다`() {
        val metrics = IslandMetrics(widthDp = 58f, heightDp = 120f, gapCenterXDp = 29f, gapCenterYDp = 75f)
        assertEquals(0f, metrics.windowShiftDp, 0.01f)
        assertEquals(29f, metrics.gapCenterXDp, 0.01f)
        assertEquals(75f, metrics.gapCenterYDp, 0.01f)
    }
}
