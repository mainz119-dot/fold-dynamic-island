package com.example.foldisland.ui

import com.example.foldisland.CutoutSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.5 — 옆면 90° 회전 알약의 크기·홀 위치 검증.
 *
 * "가로 알약을 돌리면 정말 32dp 로 날씬해지는가 / 카메라 홀 자리가 컷아웃 중심에 오는가 /
 * 화면 위아래로 넘치지 않는가 / 어느 쪽으로 돌리는가"를 실기기 없이 고정합니다.
 */
class RotatedPillTest {

    // 갤럭시 Z 폴드 커버 화면 가로 근사: 924 × 361dp
    private val coverLandscapeHeightDp = 361

    // 가로 알약의 실제 크기(v1.3.2~): Idle 날씨 있음 ~151dp, 충전 ~164dp, Compact 최대 296dp
    private val idleWidthDp = 151f
    private val compactMaxWidthDp = 296f

    @Test
    fun `회전 알약 폭은 가로 알약 높이 그대로 32dp 다`() {
        // Idle 알약 높이 32dp → 회전 후 폭 32dp
        assertEquals(32f, RotatedPill.widthDp(32f), 0.01f)
        // Compact 알약 높이 36dp → 36dp (32~36dp 범위)
        assertEquals(36f, RotatedPill.widthDp(36f), 0.01f)
        // 시계·배터리를 끈 작은 알약(30dp)도 같은 규칙입니다.
        assertEquals(30f, RotatedPill.widthDp(30f), 0.01f)
        // v1.3.4 쌓기형(58·68dp)보다 절반 수준으로 날씬합니다.
        assertTrue(RotatedPill.widthDp(32f) < VerticalPill.IDLE_WIDTH_DP / 2f + 4f)
    }

    @Test
    fun `회전 알약 길이는 가로 알약 폭이고 화면 높이를 넘지 않는다`() {
        assertEquals(idleWidthDp, RotatedPill.heightDp(idleWidthDp, coverLandscapeHeightDp), 0.01f)
        assertEquals(
            compactMaxWidthDp,
            RotatedPill.heightDp(compactMaxWidthDp, coverLandscapeHeightDp),
            0.01f,
        )
        // 배율 1.35 로 커져 가로 알약이 화면 높이(361dp)를 넘으려 하면 여유(8dp×2)를 남기고 자릅니다.
        val clamped = RotatedPill.heightDp(400f, coverLandscapeHeightDp)
        assertEquals(coverLandscapeHeightDp - RotatedPill.SCREEN_MARGIN_DP * 2f, clamped, 0.01f)
        assertTrue("회전 알약이 화면 세로를 넘으면 안 됩니다", clamped <= coverLandscapeHeightDp)
    }

    @Test
    fun `카메라 홀은 회전 알약 가로 가운데에 있다`() {
        assertEquals(16f, RotatedPill.gapCenterXDp(32f), 0.01f)
        assertEquals(18f, RotatedPill.gapCenterXDp(36f), 0.01f)
    }

    @Test
    fun `카메라 홀의 세로 위치는 회전 방향에 따라 좌우 내용 폭만큼 옮겨진다`() {
        val length = 151f
        // 왼쪽(시계) 내용이 6dp 더 넓어 홀이 알약 가운데에서 3dp 오른쪽에 있던 경우
        val offset = 3f
        // +90 회전(LEFT): 회전 전 가로 치우침이 세로 치우침으로 그대로 넘어옵니다.
        assertEquals(
            length / 2f,
            RotatedPill.gapCenterYDp(length, gapOffsetDp = 0f, rotationZ = 90f),
            0.01f,
        )
        assertEquals(
            length / 2f + offset,
            RotatedPill.gapCenterYDp(length, gapOffsetDp = offset, rotationZ = 90f),
            0.01f,
        )
        // -90 회전(RIGHT): 부호가 반대입니다.
        assertEquals(
            length / 2f - offset,
            RotatedPill.gapCenterYDp(length, gapOffsetDp = offset, rotationZ = -90f),
            0.01f,
        )
    }

    @Test
    fun `왼쪽 옆면은 시계 방향, 오른쪽 옆면은 반시계 방향으로 돌린다`() {
        assertEquals(90f, RotatedPill.rotationFor(CutoutSide.LEFT), 0.01f)
        assertEquals(-90f, RotatedPill.rotationFor(CutoutSide.RIGHT), 0.01f)
    }

    @Test
    fun `회전한 내용이 상자를 꼭 채우도록 가운데로 옮겨 놓는다`() {
        // 폭 32dp·길이 151dp (density 2.5 → 80px × 378px)
        val (x, y) = RotatedPill.contentOffsetPx(rotatedWidthPx = 80, rotatedHeightPx = 378)
        assertEquals((80 - 378) / 2, x)
        assertEquals((378 - 80) / 2, y)
        // 옮긴 뒤 중심이 상자 중심과 같아야 회전 결과가 상자를 정확히 덮습니다.
        assertEquals(40, x + 378 / 2)
        assertEquals(189, y + 80 / 2)
    }

    @Test
    fun `화면이 너무 낮으면 회전 알약을 쓰지 않는다`() {
        assertTrue(RotatedPill.canRotate(idleWidthDp, coverLandscapeHeightDp))
        assertTrue(RotatedPill.canRotate(compactMaxWidthDp, coverLandscapeHeightDp))
        // 멀티윈도우처럼 위아래가 아주 짧은 화면에서는 v1.3.4 쌓기형으로 대체합니다.
        assertFalse(RotatedPill.canRotate(compactMaxWidthDp, 130))
        assertFalse(RotatedPill.canRotate(idleWidthDp, 0))
    }
}
