package com.example.foldisland.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.9 앱 서랍 열기·닫기 전환 검증.
 *
 * 화면 없이 계산만으로 고정할 수 있는 것들을 확인합니다:
 * - 열기 시작 폭이 알약 폭과 같아 **창 폭이 한 프레임에 튀지 않는다**
 * - 다 열린 폭이 화면 안에 들어온다(가장자리에 둔 알약도 포함)
 * - 열고 닫는 동안 **창 보정값이 바뀌지 않아** 알약이 좌우로 움직이지 않는다
 * - 서랍이 알림 카드와 **같은 스프링·페이드**를 쓴다
 */
class IslandMotionTest {

    private val coverScreen = 360

    // ------------------------------------------------------------- 다 열린 폭

    @Test
    fun `다 열린 서랍은 최대 288dp 이고 화면 안에 들어온다`() {
        val width = IslandMotion.drawerFullWidthDp(
            scale = 1f,
            screenWidthDp = coverScreen,
            pillCenterXOnScreenDp = coverScreen / 2f,
        )
        assertEquals(IslandMotion.DRAWER_MAX_WIDTH_DP, width, 0.01f)
        assertTrue(width <= coverScreen - 2 * IslandMotion.DRAWER_SCREEN_MARGIN_DP)
    }

    @Test
    fun `알약 배율이 커지면 서랍도 같은 비율로 넓어진다`() {
        val normal = IslandMotion.drawerFullWidthDp(1f, 480, 240f)
        val bigger = IslandMotion.drawerFullWidthDp(1.25f, 480, 240f)
        assertEquals(IslandMotion.DRAWER_MAX_WIDTH_DP, normal, 0.01f)
        assertEquals(IslandMotion.DRAWER_MAX_WIDTH_DP * 1.25f, bigger, 0.01f)
    }

    @Test
    fun `가로 위치를 옮겨 둔 알약 아래에서도 서랍은 남은 자리에 맞춰 줄어든다`() {
        // 커버 화면(360dp)에서 알약을 오른쪽으로 140dp 옮긴 경우 — 오른쪽에 32dp 남았습니다.
        val width = IslandMotion.drawerFullWidthDp(
            scale = 1f,
            screenWidthDp = coverScreen,
            pillCenterXOnScreenDp = coverScreen / 2f + 140f,
        )
        // 다 열린 폭(288dp)으로는 화면을 넘으므로, 남은 자리에 맞춰 줄입니다.
        assertTrue(width < IslandMotion.DRAWER_MAX_WIDTH_DP)
        // 그래도 내용이 뭉개지지 않게 최소 폭은 지킵니다.
        assertTrue(width >= IslandMotion.DRAWER_MIN_WIDTH_DP)
    }

    @Test
    fun `조금만 옮겨 둔 알약은 서랍을 그대로 다 열 수 있다`() {
        // 메인 화면 기본값(X +74dp, 화면 725dp) — 양쪽에 충분한 자리가 있습니다.
        val width = IslandMotion.drawerFullWidthDp(
            scale = 1f,
            screenWidthDp = 725,
            pillCenterXOnScreenDp = 725 / 2f + 74f,
        )
        assertEquals(IslandMotion.DRAWER_MAX_WIDTH_DP, width, 0.01f)
    }

    @Test
    fun `아주 좁은 화면에서도 서랍은 최소 폭을 지킨다`() {
        val width = IslandMotion.drawerFullWidthDp(
            scale = 1f,
            screenWidthDp = 320,
            pillCenterXOnScreenDp = 160f,
        )
        assertTrue(width >= IslandMotion.DRAWER_MIN_WIDTH_DP)
        assertTrue(width <= 320 - 2 * IslandMotion.DRAWER_SCREEN_MARGIN_DP)
    }

    @Test
    fun `화면 폭을 모르면 서랍 폭을 0 으로 둔다`() {
        assertEquals(0f, IslandMotion.drawerFullWidthDp(1f, 0, 0f), 0.001f)
    }

    // --------------------------------------------------------------- 시작 폭

    @Test
    fun `서랍은 알약 폭에서 자라기 시작해 창 폭이 튀지 않는다`() {
        assertEquals(150f, IslandMotion.drawerStartWidthDp(pillWidthDp = 150f, fullWidthDp = 288f), 0.01f)
        assertEquals(288f, IslandMotion.drawerStartWidthDp(pillWidthDp = 300f, fullWidthDp = 288f), 0.01f)
        assertEquals(288f, IslandMotion.drawerStartWidthDp(pillWidthDp = 288f, fullWidthDp = 288f), 0.01f)
    }

    @Test
    fun `가로 옆면 세로 기둥에서도 서랍은 기둥 폭에서 자라기 시작한다`() {
        // 커버 화면을 가로로 돌리면 옆면 기둥 폭은 34dp(Idle)/36dp(Compact) 입니다.
        assertEquals(34f, IslandMotion.drawerStartWidthDp(pillWidthDp = 34f, fullWidthDp = 288f), 0.01f)
        val landscape = IslandMotion.drawerFullWidthDp(
            scale = 1f,
            screenWidthDp = 890,
            pillCenterXOnScreenDp = 890 / 2f,
        )
        assertEquals(IslandMotion.DRAWER_MAX_WIDTH_DP, landscape, 0.01f)
    }

    // ------------------------------------------------------------- 창 정렬

    @Test
    fun `닫힌 서랍의 창 상자는 알약 상자와 똑같다`() {
        val closed = IslandMotion.drawerBox(pillWidthDp = 151.5f, drawerWidthDp = 151.5f, gapShiftDp = 6.5f)
        assertEquals(151.5f, closed.contentWidthDp, 0.01f)
        assertEquals(151.5f / 2f - 6.5f, closed.holeCenterXDp, 0.01f)
        assertEquals(6.5f, closed.windowShiftDp, 0.01f)
    }

    @Test
    fun `서랍이 열려도 알약 홀은 창 안 같은 자리에 남는다`() {
        val gapShift = 6.5f
        val closed = IslandMotion.drawerBox(151.5f, 151.5f, gapShift)
        val opening = IslandMotion.drawerBox(151.5f, 220f, gapShift)
        val open = IslandMotion.drawerBox(151.5f, 288f, gapShift)

        // 창 보정값이 바뀌지 않아야 서비스가 창을 따로 미끄러뜨리지 않습니다(알약이 흔들리지 않음).
        assertEquals(closed.windowShiftDp, opening.windowShiftDp, 0.001f)
        assertEquals(closed.windowShiftDp, open.windowShiftDp, 0.001f)

        // 홀은 창(내용) 가운데에서 gapShift 만큼 왼쪽 — 폭이 커져도 그 관계는 그대로입니다.
        assertEquals(-gapShift, closed.holeCenterXDp - closed.contentWidthDp / 2f, 0.001f)
        assertEquals(-gapShift, opening.holeCenterXDp - opening.contentWidthDp / 2f, 0.001f)
        assertEquals(-gapShift, open.holeCenterXDp - open.contentWidthDp / 2f, 0.001f)

        // 폭은 알약과 서랍 중 넓은 쪽을 따라 스프링처럼 커집니다.
        assertTrue(closed.contentWidthDp < opening.contentWidthDp)
        assertTrue(opening.contentWidthDp < open.contentWidthDp)
    }

    @Test
    fun `서랍 폭이 알약보다 좁으면 창은 알약 폭을 지킨다`() {
        val box = IslandMotion.drawerBox(pillWidthDp = 250f, drawerWidthDp = 120f, gapShiftDp = 0f)
        assertEquals(250f, box.contentWidthDp, 0.01f)
        assertEquals(0f, box.holeCenterXDp - 125f, 0.01f)
    }

    // ------------------------------------------------------- 카드와 같은 움직임

    @Test
    fun `알약과 알림 카드는 0_78 스프링을 쓴다`() {
        assertEquals(0.78f, IslandMotion.SPRING_DAMPING_RATIO, 0.0001f)
        assertEquals(380f, IslandMotion.SPRING_STIFFNESS, 0.0001f)
    }

    // --------------------------------------- v1.4.0 서랍 위아래 튐·잔상 수정

    @Test
    fun `서랍 높이 스프링은 튀지 않는다`() {
        // v1.3.9 는 카드용 0.78 을 그대로 쿼서, 높이 230dp 짜리 패널이 최종 높이를 넘겼다
        // 돌아오며 위아래로 튀었습니다(창 높이까지 함께 흔들림). 1.0(임계 감쇠)은 넘치지 않습니다.
        assertEquals(1f, IslandMotion.DRAWER_SPRING_DAMPING_RATIO, 0.0001f)
        assertTrue(IslandMotion.DRAWER_SPRING_DAMPING_RATIO >= 1f)
        // 카드·알약은 종전대로 끝에서 살짝 튀는 값입니다.
        assertTrue(IslandMotion.SPRING_DAMPING_RATIO < IslandMotion.DRAWER_SPRING_DAMPING_RATIO)
    }

    @Test
    fun `서랍 창 상자는 자라는 중간값이 아니라 목표 폭을 쓴다`() {
        // v1.4.0: 화면은 프레임마다 변하는 drawlerWidth 대신 **목표 폭**(다 열린 폭 또는 알약 폭)만
        // 서비스에 알려 줍니다. 그래서 자라는 동안 창 상자가 바뀌지 않습니다(창 재배치 없음).
        val opening = IslandMotion.drawerBox(
            pillWidthDp = 151.5f,
            drawerWidthDp = IslandMotion.drawerFullWidthDp(1f, coverScreen, coverScreen / 2f),
            gapShiftDp = 6.5f,
        )
        val open = IslandMotion.drawerBox(pillWidthDp = 151.5f, drawerWidthDp = 288f, gapShiftDp = 6.5f)
        // 열리는 첫 프레임부터 다 열린 상자와 같은 폭·홀 중심입니다(중간 프레임 없음).
        assertEquals(open.contentWidthDp, opening.contentWidthDp, 0.01f)
        assertEquals(open.holeCenterXDp, opening.holeCenterXDp, 0.01f)
        assertEquals(open.windowShiftDp, opening.windowShiftDp, 0.001f)
    }

    @Test
    fun `서랍 내용은 카드처럼 80ms 늦게 220ms 동안 나타나고 80ms 만에 빠진다`() {
        assertEquals(220, IslandMotion.CONTENT_FADE_IN_MS)
        assertEquals(80, IslandMotion.CONTENT_FADE_IN_DELAY_MS)
        assertEquals(80, IslandMotion.CONTENT_FADE_OUT_MS)
        assertTrue(IslandMotion.COLLAPSED_FADE_IN_MS > 0)
        assertTrue(IslandMotion.COLLAPSED_FADE_OUT_MS > 0)
    }

    @Test
    fun `서랍 모양 값`() {
        assertEquals(288f, IslandMotion.DRAWER_MAX_WIDTH_DP, 0.01f)
        assertEquals(22f, IslandMotion.DRAWER_CORNER_RADIUS_DP, 0.01f)
        assertEquals(6f, IslandMotion.DRAWER_PILL_GAP_DP, 0.01f)
    }
}
