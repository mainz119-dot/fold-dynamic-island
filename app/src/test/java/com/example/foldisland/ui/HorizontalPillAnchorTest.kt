package com.example.foldisland.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * v1.5.5 — **접힌 가로 알약의 30dp 홀은 알약 높이가 달라도 같은 화면 Y 에 머문다**.
 *
 * 실기기 제보: "이번엔 알림 없을때가 안맞아 알림이 길게 오면 어느정도 맞고".
 *
 * 평소 알약(32dp)과 알림·음악 알약(36dp)은 높이가 다릅니다. v1.5.4 까지는 창 위쪽을 `세로 위치(Y)` 에
 * 그대로 맞춰, 알림이 오면 홀 중심이 2dp(배율 1.35 면 2.7dp) 내려갔습니다. 이제는 높이의 절반만큼
 * 창을 올려 홀 중심을 상태와 상관없이 같은 높이에 둡니다.
 */
class HorizontalPillAnchorTest {

    /** 화면 밀도(px/dp) — 커버 화면 실측 근사값. */
    private val density = 2.625f

    private fun holeScreenY(offsetYDp: Int, heightDp: Float): Float {
        val anchorPx = (CutoutPlacement.HORIZONTAL_HOLE_ANCHOR_DP * density).toInt()
        val topPx = CutoutPlacement.horizontalPillTopYPx(
            offsetYPx = (offsetYDp * density).toInt(),
            heightPx = (heightDp * density).toInt(),
            anchorPx = anchorPx,
        )
        return topPx + heightDp * density / 2f
    }

    @Test
    fun `평소 알약과 알림 알약의 홀 화면 Y 가 같다`() {
        val idleY = holeScreenY(offsetYDp = 4, heightDp = 32f)
        val compactY = holeScreenY(offsetYDp = 4, heightDp = 36f)

        assertEquals("32dp 와 36dp 알약의 홀 높이가 달라졌습니다", idleY, compactY, 1f)
    }

    @Test
    fun `배율을 키워도 두 알약의 홀 높이는 같다`() {
        for (scale in listOf(0.7f, 0.85f, 1f, 1.15f, 1.35f)) {
            val idle = holeScreenY(offsetYDp = 12, heightDp = 32f * scale)
            val compact = holeScreenY(offsetYDp = 12, heightDp = 36f * scale)
            assertEquals("배율 ${scale}×", idle, compact, 1f)
        }
    }

    @Test
    fun `알림 알약의 자리(세로 위치 + 18dp) 는 v1_5_4 와 똑같다`() {
        // 알림 알약은 높이가 기준과 같으므로 창 위쪽이 곧 `세로 위치(Y)` 입니다 — 기존과 동일.
        val topPx = CutoutPlacement.horizontalPillTopYPx(
            offsetYPx = (4 * density).toInt(),
            heightPx = (36f * density).toInt(),
            anchorPx = (18f * density).toInt(),
        )
        assertEquals((4 * density).toInt(), topPx)
    }

    @Test
    fun `평소 알약은 높이 차이의 절반만큼만 내려간다`() {
        val topPx = CutoutPlacement.horizontalPillTopYPx(
            offsetYPx = (4 * density).toInt(),
            heightPx = (32f * density).toInt(),
            anchorPx = (18f * density).toInt(),
        )
        // 18 − 16 = 2dp 아래에서 시작합니다(그래야 홀 중심이 알림 알약과 같은 높이).
        assertEquals((4 * density).toInt() + (2f * density).toInt(), topPx)
    }

    @Test
    fun `세로 위치를 바꾸면 두 알약의 홀도 같은 만큼 함께 움직인다`() {
        val base = holeScreenY(offsetYDp = 0, heightDp = 32f)
        val moved = holeScreenY(offsetYDp = 40, heightDp = 32f)
        assertEquals((40 * density), moved - base, 1f)

        val baseCompact = holeScreenY(offsetYDp = 0, heightDp = 36f)
        val movedCompact = holeScreenY(offsetYDp = 40, heightDp = 36f)
        assertEquals((40 * density), movedCompact - baseCompact, 1f)
    }
}
