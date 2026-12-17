package com.example.foldisland.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.5 — **가로 길이(`widthScale`)를 바꿔도 30dp 카메라 홀은 화면에서 움직이지 않는다**.
 *
 * 실기기 제보: "커버든 메인이든 세로모드 가로모드 상관없이 가로 길이란 가로 위치가 같이 조절돼".
 *
 * 원인은 두 가지였습니다.
 * 1. v1.5.4 는 홀을 맞추려고 옮기는 **창 이동값을 화면 안으로 잘랐습니다**(`clampGapShiftDp`). 알약이
 *    길어져 화면 끝에 닿으면 그만큼 이동이 줄어 홀이 실제 카메라에서 밀려났습니다.
 * 2. 홀 자리를 글꼴·아이콘 폭 **추정값**으로 계산해, 그 오차의 절반만큼 홀이 어긋났습니다.
 *
 * 지금은 (a) 창 이동을 자르지 않고 **알약 폭을 먼저 멈추며**, (b) 홀 자리는 그려진 배치에서 **재서**
 * 씁니다. 이 테스트는 그 폭 계산이 0.70×~1.80× 전 구간에서 홀의 화면 X 를 1px 도 바꾸지 않는지,
 * 그리고 화면을 넘지 않는지 고정합니다.
 */
class HorizontalHoleAnchorTest {

    // 실측 근사값
    private val clockDp = 32f
    private val batteryDp = 22f
    private val weatherDp = 34f

    /** 알약 안 홀 중심(창 왼쪽 끝 기준) — `IslandView` 가 창에 알려 주는 값과 같은 식. */
    private fun holeCenterInPillDp(pillWidthDp: Float, holeOffsetDp: Float): Float =
        pillWidthDp / 2f + holeOffsetDp

    /**
     * 한 배율에서 실제로 놓이는 자리들 — 폭, 창 보정값, 홀의 화면 X.
     * `IslandView` 의 배치 순서(폭 계산 → 화면 맞춤 폭 제한 → 창 보정 = −홀 어긋남)를 그대로 따릅니다.
     */
    private fun layout(
        screenWidthDp: Int,
        offsetXDp: Float,
        widthScale: Float,
        leftDp: Float,
        rightDp: Float,
        manualGapDp: Float = 0f,
    ): FloatArray {
        val holeOffset = IslandWidth.gapOffsetDp(leftDp, rightDp, 1f, manualGapDp)
        val windowFitX = offsetXDp - holeOffset
        val fitMax = IslandWidth.maxPillWidthForHoleDp(screenWidthDp, windowFitX)
        val width = minOf(
            IslandWidth.idleWidthDp(
                leftContentDp = leftDp,
                rightContentDp = rightDp,
                scale = 1f,
                screenWidthDp = screenWidthDp,
                widthScale = widthScale,
                manualGapDp = manualGapDp,
            ),
            fitMax,
        )
        val shift = -holeOffset
        val windowX = offsetXDp + shift
        val holeX = IslandWidth.holeScreenXDp(
            screenWidthDp = screenWidthDp,
            windowXDp = windowX,
            pillWidthDp = width,
            pillHoleCenterDp = holeCenterInPillDp(width, holeOffset),
        )
        return floatArrayOf(width, shift, holeX)
    }

    @Test
    fun `가로 길이를 0_7에서 1_8까지 바꿔도 커버 화면 홀은 제자리다`() {
        val screen = 360
        val offsetX = 0f
        val left = clockDp
        val right = weatherDp + 6f + batteryDp
        val target = screen / 2f + offsetX

        for (w in listOf(0.7f, 0.85f, 1f, 1.1f, 1.25f, 1.4f, 1.55f, 1.7f, 1.8f)) {
            val holeX = layout(screen, offsetX, w, left, right)[2]
            assertEquals("가로 길이 ${w}× 에서 홀이 움직였습니다", target, holeX, 0.01f)
        }
    }

    @Test
    fun `메인 화면 기본 X 74dp 에서도 가로 길이가 홀을 건드리지 않는다`() {
        val screen = 673 // 폴드8 펼친 화면(dp 근사)
        val offsetX = 74f
        val left = clockDp
        val right = weatherDp + 6f + batteryDp
        val target = screen / 2f + offsetX

        for (w in listOf(0.7f, 1f, 1.25f, 1.5f, 1.8f)) {
            val holeX = layout(screen, offsetX, w, left, right)[2]
            assertEquals("가로 길이 ${w}× 에서 홀이 움직였습니다", target, holeX, 0.01f)
        }
    }

    @Test
    fun `카메라 홀 위치를 옮겨도 가로 길이는 홀을 건드리지 않는다`() {
        val screen = 360
        val offsetX = 0f
        val left = clockDp
        val right = weatherDp + 6f + batteryDp

        for (gap in listOf(-40f, -25f, -6f, 0f, 6f, 25f, 40f)) {
            val target = screen / 2f + offsetX
            for (w in listOf(0.7f, 1f, 1.25f, 1.8f)) {
                val holeX = layout(screen, offsetX, w, left, right, manualGapDp = gap)[2]
                assertEquals("홀 보정 ${gap}dp · 가로 ${w}×", target, holeX, 0.01f)
            }
        }
    }

    @Test
    fun `알약이 화면 끝에 닿으면 가로 길이가 폭에서 먼저 멈춘다`() {
        val screen = 360
        val offsetX = 74f
        val left = clockDp
        val right = weatherDp + 6f + batteryDp

        // 가로 길이를 최대로 키워도 창은 화면 여유(4dp) 안에 머뭅니다.
        val wide = layout(screen, offsetX, 1.8f, left, right)
        val width = wide[0]
        val windowX = offsetX + wide[1]
        val leftEdge = (screen - width) / 2f + windowX
        val rightEdge = (screen + width) / 2f + windowX
        assertTrue("왼쪽 끝 $leftEdge 가 화면 밖으로 나갔습니다", leftEdge >= 4f - 0.01f)
        assertTrue("오른쪽 끝 $rightEdge 가 화면 밖으로 나갔습니다", rightEdge <= screen - 4f + 0.01f)
        // 그래도 홀은 목표 자리(화면 가운데 + 74dp)에 그대로입니다.
        assertEquals(screen / 2f + offsetX, wide[2], 0.01f)
        // 그리고 1.8× 라고 무작정 길어지지 않고, 화면이 허락하는 데서 멈춥니다.
        assertTrue("폭 $width dp 가 화면을 넘었습니다", width <= screen - 8f)
    }

    @Test
    fun `홀을 화면 끝으로 크게 옮긴 극단값에서도 폭이 사라지지 않는다`() {
        // X 를 ±360dp 까지 옮길 수 있으므로, 그때는 화면 폭 제한만 남기고 알약을 유지합니다.
        val extreme = IslandWidth.maxPillWidthForHoleDp(360, 320f)
        assertEquals(360f - 2f * IslandWidth.HORIZONTAL_SCREEN_MARGIN_DP, extreme, 0.01f)
        // 화면 폭이 0 이하인 비정상 값에서도 0 을 돌려줍니다.
        assertEquals(0f, IslandWidth.maxPillWidthForHoleDp(0, 0f), 0.01f)
    }

    @Test
    fun `알림 알약도 가로 길이에 홀이 흔들리지 않는다`() {
        val screen = 360
        val offsetX = 0f
        val target = screen / 2f + offsetX
        for (w in listOf(0.7f, 1f, 1.25f, 1.8f)) {
            val holeOffset = IslandWidth.gapOffsetDp(0f, 0f, 1f)
            val windowFitX = offsetX - holeOffset
            val fitMax = IslandWidth.maxPillWidthForHoleDp(screen, windowFitX)
            val width = minOf(
                IslandWidth.compactWidthDp(12, 1f, screen, w),
                fitMax,
            )
            val shift = -holeOffset
            val holeX = IslandWidth.holeScreenXDp(
                screenWidthDp = screen,
                windowXDp = offsetX + shift,
                pillWidthDp = width,
                pillHoleCenterDp = holeCenterInPillDp(width, holeOffset),
            )
            assertEquals("알림 알약 가로 ${w}×", target, holeX, 0.01f)
        }
    }
}
