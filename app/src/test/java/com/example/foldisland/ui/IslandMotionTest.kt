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
    fun `알약과 알림 카드는 펼침 스프링 0_55 와 145 를 쓴다`() {
        assertEquals(0.55f, IslandMotion.EXPAND_DAMPING_RATIO, 0.0001f)
        assertEquals(145f, IslandMotion.EXPAND_STIFFNESS, 0.0001f)
    }

    @Test
    fun `접힘 스프링은 0_60 과 175 로 펼침보다 단단하다`() {
        assertEquals(0.60f, IslandMotion.COLLAPSE_DAMPING_RATIO, 0.0001f)
        assertEquals(175f, IslandMotion.COLLAPSE_STIFFNESS, 0.0001f)
        assertTrue(IslandMotion.COLLAPSE_DAMPING_RATIO > IslandMotion.EXPAND_DAMPING_RATIO)
        assertTrue(IslandMotion.COLLAPSE_STIFFNESS > IslandMotion.EXPAND_STIFFNESS)
        // v1.6.1(250/300)·v1.6.0(520/600)보다 더 여유 있는 박자입니다.
        assertTrue(IslandMotion.EXPAND_STIFFNESS < 250f)
        assertTrue(IslandMotion.COLLAPSE_STIFFNESS < 300f)
    }

    // --------------------------------------- v1.4.1 서랍 = 카드와 같은 몸통

    @Test
    fun `서랍 몸통 높이는 내용 높이를 따르고 알약보다 작아지지 않는다`() {
        // 다 열린 서랍 내용(알약 자리 여백 38 + 탭 30 + 목록) 높이 그대로 몸통이 자랍니다.
        assertEquals(152f, IslandMotion.drawerBodyHeightDp(pillHeightDp = 32f, contentHeightDp = 152f), 0.01f)
        // 아직 내용을 재기 전(0)에는 알약 높이에 머뭅니다 — 다음 프레임에 이어서 자랍니다.
        assertEquals(32f, IslandMotion.drawerBodyHeightDp(pillHeightDp = 32f, contentHeightDp = 0f), 0.01f)
        // 내용이 알약보다 짧아도 카메라 홀이 있는 알약 높이는 지킵니다.
        assertEquals(36f, IslandMotion.drawerBodyHeightDp(pillHeightDp = 36f, contentHeightDp = 20f), 0.01f)
        assertEquals(0f, IslandMotion.drawerBodyHeightDp(Float.NaN, Float.NaN), 0.001f)
    }

    @Test
    fun `서랍도 알약·카드와 같은 스프링을 쓴다`() {
        // v1.4.0 까지 있던 서랍 전용 스프링(감쇠비 1.0)·별도 높이 애니메이션을 없애고,
        // 몸통 하나가 카드와 같은 스프링으로 자라고 접히도록 통일했습니다.
        // v1.6.1 부터 펼침·접힘 두 스프링을 방향에 따라 쓰고, v1.6.2 는 강성만 낮췄습니다(0.55/145 · 0.60/175).
        assertEquals(IslandMotion.specFor(expanding = true).dampingRatio, IslandMotion.EXPAND_DAMPING_RATIO, 0.0001f)
        assertEquals(IslandMotion.specFor(expanding = true).stiffness, IslandMotion.EXPAND_STIFFNESS, 0.0001f)
        assertEquals(IslandMotion.specFor(expanding = false).dampingRatio, IslandMotion.COLLAPSE_DAMPING_RATIO, 0.0001f)
        assertEquals(IslandMotion.specFor(expanding = false).stiffness, IslandMotion.COLLAPSE_STIFFNESS, 0.0001f)
    }

    @Test
    fun `서랍 내용은 카드처럼 120ms 늦게 420ms 동안 나타나고 185ms 만에 빠진다`() {
        assertEquals(420, IslandMotion.CONTENT_FADE_IN_MS)
        // v1.6.3: 185 → 120ms — 접힌 내용 페이드 아웃(170ms)보다 먼저 나타나기 시작해
        // 전환 도중 몸통 안이 비어 보이던 15ms 틈을 없앰다.
        assertEquals(120, IslandMotion.CONTENT_FADE_IN_DELAY_MS)
        assertTrue(IslandMotion.CONTENT_FADE_IN_DELAY_MS < IslandMotion.COLLAPSED_FADE_OUT_MS)
        assertEquals(185, IslandMotion.CONTENT_FADE_OUT_MS)
        assertEquals(315, IslandMotion.COLLAPSED_FADE_IN_MS)
        assertEquals(170, IslandMotion.COLLAPSED_FADE_OUT_MS)
        // v1.6.2: 미니 원도 더 느려진 스프링 박자를 따라 420ms 자리를 지키고 260ms 페이드로 빠집니다.
        assertEquals(420L, IslandMotion.MINI_BUBBLE_EXIT_MS)
        assertEquals(260, IslandMotion.MINI_BUBBLE_EXIT_FADE_MS)
    }

    // ------------------------------------------- v1.6.3 고정 스테이지(매 프레임 창 재배치 방지)

    @Test
    fun `스테이지 여유는 목표에 펼침 오버슈트와 안전 여유를 더하되 화면 상한을 넘지 않는다`() {
        // 펼침 오버슈트 12.63% + 1dp: 344dp → 344 * 1.1263 + 1 ≈ 388.4dp.
        assertEquals(344f * 1.1263f + 1f, IslandMotion.expandHeadroomDp(344f, 699f), 0.05f)
        // 화면 상한(커버 356dp)이 더 작으면 상한에서 멈춥니다.
        assertEquals(356f, IslandMotion.expandHeadroomDp(344f, 356f), 0.001f)
        // 상한이 목표보다 작아도 목표는 지킵니다.
        assertEquals(344f, IslandMotion.expandHeadroomDp(344f, 300f), 0.001f)
        // 접힌 알약 높이 32dp → 32 * 1.1263 + 1 ≈ 37.0dp.
        assertEquals(32f * 1.1263f + 1f, IslandMotion.expandHeadroomDp(32f, 636f), 0.05f)
        // 비정상 값은 0.
        assertEquals(0f, IslandMotion.expandHeadroomDp(0f, 356f), 0.001f)
        assertEquals(0f, IslandMotion.expandHeadroomDp(Float.NaN, 356f), 0.001f)
        // 안전 여유를 0 으로 줄 수 있습니다.
        assertEquals(344f * 1.1263f, IslandMotion.expandHeadroomDp(344f, 699f, padDp = 0f), 0.05f)
    }

    @Test
    fun `서랍 모양 값`() {
        assertEquals(288f, IslandMotion.DRAWER_MAX_WIDTH_DP, 0.01f)
        assertEquals(22f, IslandMotion.DRAWER_CORNER_RADIUS_DP, 0.01f)
        assertEquals(6f, IslandMotion.DRAWER_PILL_GAP_DP, 0.01f)
    }

    // ------------------------------------------- v1.6.1 스프링 물리(펼침·접힘)

    @Test
    fun `펼침 스프링은 목표를 한 번 12_6퍼센트 넘었다 앉는다`() {
        val spec = IslandMotion.specFor(expanding = true)
        assertEquals(0.1263f, spec.overshootFraction, 0.001f)
        // 첫 정점은 약 312ms — v1.6.1(238ms)보다 한 박자 더 천천히, 탄성(12.63%)은 그대로입니다.
        assertEquals(312f, spec.firstPeakMs, 2f)
        // 151 → 344dp 카드 폭: 정점에서 344 + 24.4dp = 368.4dp 까지 넘습니다.
        val valueAtPeak = IslandMotion.springValue(151f, 344f, spec, spec.firstPeakMs)
        assertEquals(368.4f, valueAtPeak, 0.5f)
        // 높이 32 → 236dp 도 정점에서 261.8dp 까지 넘습니다.
        val heightAtPeak = IslandMotion.springValue(32f, 236f, spec, spec.firstPeakMs)
        assertEquals(261.8f, heightAtPeak, 0.6f)
        // 안착: 900ms 뒤에는 목표에 1dp 안으로 들어와 있습니다(v1.6.1 은 700ms).
        assertEquals(344f, IslandMotion.springValue(151f, 344f, spec, 900f), 1f)
    }

    @Test
    fun `접힘 스프링은 9_5퍼센트만 스냅-바운스하고 여유 있게 멈춘다`() {
        val expand = IslandMotion.specFor(expanding = true)
        val collapse = IslandMotion.specFor(expanding = false)
        assertEquals(0.0948f, collapse.overshootFraction, 0.001f)
        assertEquals(297f, collapse.firstPeakMs, 2f)
        // 오버슈트·언더슈트 깊이: 펼침(12.63%)보다 접힘(9.48%)이 조금 얌전합니다.
        assertTrue(collapse.overshootFraction < expand.overshootFraction)
        // 344 → 151dp 로 접힐 때 정점에서 151 - 18.3dp = 132.7dp 까지 줄었다 돌아옵니다(클램프 전 원래 스프링 값).
        val collapsePeak = IslandMotion.springValue(344f, 151f, collapse, collapse.firstPeakMs)
        assertEquals(132.7f, collapsePeak, 0.6f)
        // 236 → 32dp 높이도 정점에서 12.7dp 까지 내려갔다 돌아옵니다 — 그래서 표시를 30dp(홀 높이)에서 막습니다.
        val collapseHeightPeak = IslandMotion.springValue(236f, 32f, collapse, collapse.firstPeakMs)
        assertEquals(12.7f, collapseHeightPeak, 0.6f)
    }

    @Test
    fun `스프링이 멈추는 시간은 접힘 780ms 안쪽이고 창 정착 시간과 맞다`() {
        val collapseSettle = IslandMotion.settleMs(IslandMotion.specFor(expanding = false), 200f)
        val expandSettle = IslandMotion.settleMs(IslandMotion.specFor(expanding = true), 200f)
        assertTrue("접힘 정착 ${collapseSettle}ms ≈ 755ms", kotlin.math.abs(collapseSettle - 755L) <= 2L)
        assertTrue("펼침 정착 ${expandSettle}ms ≈ 905ms", kotlin.math.abs(expandSettle - 905L) <= 2L)
        assertEquals(780L, IslandMotion.COLLAPSE_SETTLE_MS)
        assertTrue(IslandMotion.COLLAPSE_SETTLE_MS >= collapseSettle)
        // 창(터치 영역)을 줄이는 시점([OverlayWindowPolicy.SHRINK_SETTLE_MS])이 접힘 종료와 같습니다.
        assertEquals(IslandMotion.COLLAPSE_SETTLE_MS, com.example.foldisland.OverlayWindowPolicy.SHRINK_SETTLE_MS)
        // v1.6.1 접힘(0.60/300, 정착 577ms)보다 느려졌습니다.
        assertTrue(IslandMotion.settleMs(IslandMotion.SpringSettings(0.60f, 300f), 200f) < collapseSettle)
        // v1.6.0 접힘(0.70/600, 정착 350ms)보다도 느려졌습니다.
        assertTrue(IslandMotion.settleMs(IslandMotion.SpringSettings(0.70f, 600f), 200f) < collapseSettle)
    }

    // ------------------------------------------- v1.6.0 클리핑·찌그러짐 방지

    @Test
    fun `펼침 오버슈트는 화면 양끝 2dp 를 남긴 데까지만 커진다`() {
        // 커버 화면 360dp, 창이 화면 가운데면 356dp — 목표 344dp + 12dp 까지 넘을 수 있습니다.
        assertEquals(356f, IslandMotion.overshootMaxWidthDp(360, 0f), 0.01f)
        // 창이 x 만큼 옮겨져 있으면 그만큼 반대쪽 자리도 함께 줄어듭니다.
        assertEquals(336f, IslandMotion.overshootMaxWidthDp(360, 10f), 0.01f)
        assertEquals(336f, IslandMotion.overshootMaxWidthDp(360, -10f), 0.01f)
        // 메인 화면(725dp)에서는 목표 376dp 에 충분한 공간이 있습니다.
        assertTrue(IslandMotion.overshootMaxWidthDp(725, 11f) > 376f)
        assertEquals(0f, IslandMotion.overshootMaxWidthDp(0, 0f), 0.001f)
    }

    @Test
    fun `펼친 카드 창의 가로 위치는 서비스 규칙과 같다`() {
        assertEquals(0f, IslandMotion.expandedWindowXDp(360, 0, 344f), 0.01f)
        // 메인 화면: X 보정 74dp 의 15% = 11dp (회전 반올림).
        assertEquals(11f, IslandMotion.expandedWindowXDp(725, 74, 376f), 0.01f)
        // 커버 화면: 목표 폭 344dp 라 (360-344)/2 = 8dp 를 넘지 않습니다.
        assertEquals(8f, IslandMotion.expandedWindowXDp(360, 140, 344f), 0.01f)
    }

    @Test
    fun `표시 크기는 펼침에서 상한으로 접힘에서 스쿼시 하한으로 자른다`() {
        // 펼침: 151 → 344dp 스프링 정점 368.4dp 는 커버 화면 상한 356dp 에서 잘립니다(화면 밖 잘림 방지).
        val spec = IslandMotion.specFor(expanding = true)
        val rawPeak = IslandMotion.springValue(151f, 344f, spec, spec.firstPeakMs)
        assertEquals(
            356f,
            IslandMotion.displaySizeDp(rawPeak, targetDp = 344f, collapsing = false, maxDp = 356f, squashDp = 3f),
            0.01f,
        )
        // 메인 화면처럼 자리가 넓으면 오버슈트를 그대로 보여 줍니다.
        assertEquals(
            rawPeak,
            IslandMotion.displaySizeDp(rawPeak, targetDp = 344f, collapsing = false, maxDp = 699f, squashDp = 3f),
            0.01f,
        )
        // 펼치는 동안에는 하한(스쿼시)을 적용하지 않습니다 — 출발 알약 151dp 가 잘리지 않습니다.
        assertEquals(
            151f,
            IslandMotion.displaySizeDp(151f, targetDp = 344f, collapsing = false, maxDp = 356f, squashDp = 3f),
            0.01f,
        )
        // 접힘: 344 → 151dp 스프링 언더슈트 132.7dp 는 목표 - 3dp = 148dp 에서 멈춥니다.
        val collapse = IslandMotion.specFor(expanding = false)
        val rawUnder = IslandMotion.springValue(344f, 151f, collapse, collapse.firstPeakMs)
        assertEquals(
            148f,
            IslandMotion.displaySizeDp(rawUnder, targetDp = 151f, collapsing = true, maxDp = 356f, squashDp = 3f),
            0.01f,
        )
        // 높이: 236 → 32dp 언더슈트 12.7dp 는 30dp(카메라 홀 높이)에서 막힙니다.
        val rawHeightUnder = IslandMotion.springValue(236f, 32f, collapse, collapse.firstPeakMs)
        assertEquals(
            30f,
            IslandMotion.displaySizeDp(rawHeightUnder, targetDp = 32f, collapsing = true, maxDp = 640f, squashDp = 2f),
            0.01f,
        )
        // 목표보다 큰 값은 접힘에서도 상한으로 자르고, 목표값 자체는 언제나 보존합니다.
        assertEquals(344f, IslandMotion.displaySizeDp(344f, 344f, true, 344f, 3f), 0.001f)
        assertEquals(120f, IslandMotion.displaySizeDp(Float.NaN, 120f, false, 356f, 3f), 0.001f)
        // 목표 크기를 아직 모를 때(0)는 스프링 값을 쓰지 않고 0 을 돌려줍니다.
        assertEquals(0f, IslandMotion.displaySizeDp(50f, 0f, false, 356f, 3f), 0.001f)
    }

    // ------------------------------------------- v1.6.1 접힘 스케일 탄성

    @Test
    fun `접힘 끝자락 스케일 탄성은 정점에서 0_95 까지 눌렀다 1 로 돌아온다`() {
        val collapse = IslandMotion.specFor(expanding = false)
        val rawPeak = IslandMotion.springValue(344f, 151f, collapse, collapse.firstPeakMs)
        // 정점(스프링 언더슈트 100%)에서 몸통이 5% 눌립니다 — 1 → 0.95 → 1.
        assertEquals(
            1f - IslandMotion.COLLAPSE_BOUNCE_SCALE,
            IslandMotion.collapseBounceScale(rawPeak, targetDp = 151f, startDp = 344f, overshootFraction = collapse.overshootFraction),
            0.002f,
        )
        assertEquals(0.95f, 1f - IslandMotion.COLLAPSE_BOUNCE_SCALE, 0.0001f)
        // 정점 절반 지점에서는 절반만 눌립니다 — 진폭이 매끄럽게 자라고 줄어듭니다.
        val half = IslandMotion.collapseBounceScale(
            rawDp = 151f - (344f - 151f) * collapse.overshootFraction * 0.5f,
            targetDp = 151f,
            startDp = 344f,
            overshootFraction = collapse.overshootFraction,
        )
        assertEquals(1f - IslandMotion.COLLAPSE_BOUNCE_SCALE * 0.5f, half, 0.001f)
        // 목표에 닿으면(정착) 스케일은 1 로 돌아오고, 목표보다 큰 쪽(반동)은 1 을 넘기지 않습니다.
        assertEquals(1f, IslandMotion.collapseBounceScale(151f, 151f, 344f, collapse.overshootFraction), 0.0001f)
        assertEquals(1f, IslandMotion.collapseBounceScale(155f, 151f, 344f, collapse.overshootFraction), 0.0001f)
        // 높이 236 → 32dp 도 같은 비율(정점에서 0.95)로 눌립니다.
        val rawHeightPeak = IslandMotion.springValue(236f, 32f, collapse, collapse.firstPeakMs)
        assertEquals(
            0.95f,
            IslandMotion.collapseBounceScale(rawHeightPeak, 32f, 236f, collapse.overshootFraction),
            0.002f,
        )
        // 짧은 이동(Idle↔Compact 폭 변화 30dp)에는 더하지 않습니다 — 스프링 언더슈트가 이미 보입니다.
        assertEquals(1f, IslandMotion.collapseBounceScale(70f, 100f, 130f, collapse.overshootFraction), 0.0001f)
        // 240→151dp(89dp) 같은 Compact→Idle 폭 변화도 제외합니다.
        assertEquals(1f, IslandMotion.collapseBounceScale(140f, 151f, 240f, collapse.overshootFraction), 0.0001f)
        // 서랍 접힘(가로 137dp 이동)은 포함됩니다 — 정점 원값에서도 0.95.
        val drawerRawPeak = IslandMotion.springValue(288f, 151f, collapse, collapse.firstPeakMs)
        assertEquals(
            0.95f,
            IslandMotion.collapseBounceScale(drawerRawPeak, 151f, 288f, collapse.overshootFraction),
            0.002f,
        )
        // 시작값·원값이 비정상이면 1.
        assertEquals(1f, IslandMotion.collapseBounceScale(120f, 151f, Float.NaN, collapse.overshootFraction), 0.0001f)
        assertEquals(1f, IslandMotion.collapseBounceScale(Float.NaN, 151f, 344f, collapse.overshootFraction), 0.0001f)
    }
}
