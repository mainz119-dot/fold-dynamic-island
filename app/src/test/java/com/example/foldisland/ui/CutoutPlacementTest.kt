package com.example.foldisland.ui

import com.example.foldisland.CutoutSide
import com.example.foldisland.PillOrientation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.4 — 화면 회전 시 카메라 컷아웃 위치 판정과 그 자리에 알약을 앉히는 좌표 계산 검증.
 *
 * 실제 기기 없이도 "가로로 돌렸을 때 홀이 어느 변에 있는지 / 옆면 기둥의 30dp 홀이 컷아웃 중심에
 * 오는지 / 화면 밖으로 나가지 않는지"를 고정합니다.
 */
class CutoutPlacementTest {

    // 갤럭시 Z 폴드 커버 화면 근사: 세로 1080x2400, 가로 2400x1080 (density 2.5 → 432x960dp / 960x432dp)
    private val portrait = DisplayBounds(1080, 2400)
    private val landscape = DisplayBounds(2400, 1080)
    private val tolerancePx = 16

    // ---------------------------------------------------------------- 판정

    @Test
    fun `세로 모드 위쪽 펀치홀은 TOP 이다`() {
        val hole = CutoutRect(left = 480, top = 0, right = 600, bottom = 72)
        val info = CutoutPlacement.detect(listOf(hole), portrait, tolerancePx)

        assertEquals(CutoutSide.TOP, info.side)
        assertEquals(hole, info.rect)
    }

    @Test
    fun `가로로 돌렸을 때 왼쪽 옆면 홀은 LEFT 다`() {
        val hole = CutoutRect(left = 0, top = 480, right = 72, bottom = 600)
        val info = CutoutPlacement.detect(listOf(hole), landscape, tolerancePx)

        assertEquals(CutoutSide.LEFT, info.side)
    }

    @Test
    fun `가로로 돌렸을 때 오른쪽 옆면 홀은 RIGHT 다`() {
        val hole = CutoutRect(left = 2328, top = 480, right = 2400, bottom = 600)
        val info = CutoutPlacement.detect(listOf(hole), landscape, tolerancePx)

        assertEquals(CutoutSide.RIGHT, info.side)
    }

    @Test
    fun `아래쪽 변에 붙은 홀은 BOTTOM 이고 세로 기둥을 만들지 않는다`() {
        val hole = CutoutRect(left = 480, top = 2328, right = 600, bottom = 2400)
        val info = CutoutPlacement.detect(listOf(hole), portrait, tolerancePx)

        assertEquals(CutoutSide.BOTTOM, info.side)
        assertEquals(PillOrientation.HORIZONTAL, CutoutPlacement.orientationFor(info.side, landscape = true))
    }

    @Test
    fun `컷아웃이 없으면 NONE 이고 기준 사각형도 없다`() {
        val info = CutoutPlacement.detect(emptyList(), portrait, tolerancePx)

        assertEquals(CutoutSide.NONE, info.side)
        assertNull(info.rect)
    }

    @Test
    fun `화면 변에 닿지 않은 구멍은 컷아웃으로 쓰지 않는다`() {
        val floating = CutoutRect(left = 400, top = 400, right = 520, bottom = 480)
        val info = CutoutPlacement.detect(listOf(floating), portrait, tolerancePx)

        assertEquals(CutoutSide.NONE, info.side)
    }

    @Test
    fun `사각형이 여럿이면 변에 닿은 것 중 가장 큰 것을 고른다`() {
        val small = CutoutRect(left = 500, top = 0, right = 520, bottom = 20)
        val big = CutoutRect(left = 200, top = 2390, right = 880, bottom = 2400)
        val info = CutoutPlacement.detect(listOf(small, big), portrait, tolerancePx)

        assertEquals(CutoutSide.BOTTOM, info.side)
        assertEquals(big, info.rect)
    }

    @Test
    fun `모서리에 걸친 홀은 가로세로 비율로 변을 정한다`() {
        // 왼쪽 위 모서리에 걸쳤지만 세로로 긴 홀 → 옆면(LEFT)
        val tall = CutoutRect(left = 0, top = 0, right = 60, bottom = 400)
        assertEquals(CutoutSide.LEFT, CutoutPlacement.detect(listOf(tall), portrait, tolerancePx).side)

        // 같은 모서리라도 가로로 긴 홀 → 위쪽(TOP)
        val wide = CutoutRect(left = 0, top = 0, right = 400, bottom = 60)
        assertEquals(CutoutSide.TOP, CutoutPlacement.detect(listOf(wide), portrait, tolerancePx).side)
    }

    @Test
    fun `가로 회전에서만 옆면 세로 기둥을 쓴다`() {
        assertEquals(PillOrientation.VERTICAL, CutoutPlacement.orientationFor(CutoutSide.LEFT, true))
        assertEquals(PillOrientation.VERTICAL, CutoutPlacement.orientationFor(CutoutSide.RIGHT, true))
        assertEquals(PillOrientation.HORIZONTAL, CutoutPlacement.orientationFor(CutoutSide.TOP, true))
        assertEquals(PillOrientation.HORIZONTAL, CutoutPlacement.orientationFor(CutoutSide.LEFT, false))
        // 메인 화면(UDC)처럼 컷아웃이 없으면 가로에서도 가로 알약입니다.
        assertEquals(PillOrientation.HORIZONTAL, CutoutPlacement.orientationFor(CutoutSide.NONE, true))
    }

    @Test
    fun `가로모드 아일랜드 토글을 끄면 커버 화면 가로에서도 가로 알약이다`() {
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(CutoutSide.LEFT, landscape = true, enabled = true),
        )
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(CutoutSide.LEFT, landscape = true, enabled = false),
        )
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(CutoutSide.RIGHT, landscape = true, enabled = false),
        )
    }

    @Test
    fun `펼친 메인 화면은 가로로 돌려도 세로 알약으로 바뀌지 않는다`() {
        // 카메라 홀이 옆면으로 가는 커버 화면과 같은 조건이라도, 메인 화면이면 항상 가로 알약입니다.
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(
                CutoutSide.LEFT,
                landscape = true,
                enabled = true,
                isMainScreen = true,
            ),
        )
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(
                CutoutSide.RIGHT,
                landscape = true,
                enabled = true,
                isMainScreen = true,
            ),
        )
        // 커버 화면(!isMainScreen)에서는 그대로 세로 알약입니다.
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.RIGHT,
                landscape = true,
                enabled = true,
                isMainScreen = false,
            ),
        )
    }

    @Test
    fun `옆면 컷아웃 깊이는 화면 가장자리에서 안쪽으로 파고든 거리다`() {
        val left = CutoutRect(0, 480, 72, 600)
        val right = CutoutRect(2328, 480, 2400, 600)
        val top = CutoutRect(480, 0, 600, 72)

        assertEquals(72, CutoutPlacement.depthPx(CutoutSide.LEFT, left, landscape))
        assertEquals(72, CutoutPlacement.depthPx(CutoutSide.RIGHT, right, landscape))
        assertEquals(72, CutoutPlacement.depthPx(CutoutSide.TOP, top, portrait))
        assertEquals(0, CutoutPlacement.depthPx(CutoutSide.NONE, top, portrait))
    }

    // ---------------------------------------------------------------- 배치

    @Test
    fun `왼쪽 세로 기둥은 왼쪽 변에 붙고 30dp 홀 중심이 컷아웃 중심에 온다`() {
        val hole = CutoutRect(0, 480, 72, 600) // centerY = 540
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = hole.centerY,
            gapCenterYPx = 80f, // 기둥 위쪽 블록 65dp + 홀 15dp = 80dp (density 1 가정)
            windowHeightPx = 360,
            displayHeightPx = landscape.heightPx,
            inwardInsetPx = 0,
            marginPx = 4,
        )

        assertEquals(HorizontalAnchor.START, placement.anchorX)
        assertEquals(0, placement.xPx)
        // 기둥의 홀 중심(y=80)이 화면 540 에 오려면 창 위쪽은 460.
        assertEquals(460, placement.yPx)
        // 그 결과 30dp 홀의 화면 중심은 정확히 컷아웃 중심과 같아야 합니다.
        assertEquals(hole.centerY, placement.yPx + 80)
    }

    @Test
    fun `오른쪽 세로 기둥은 오른쪽 변에 붙는다`() {
        val hole = CutoutRect(2328, 480, 2400, 600)
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.RIGHT,
            cutoutCenterYPx = hole.centerY,
            gapCenterYPx = 80f,
            windowHeightPx = 360,
            displayHeightPx = landscape.heightPx,
        )

        assertEquals(HorizontalAnchor.END, placement.anchorX)
        assertEquals(0, placement.xPx)
    }

    @Test
    fun `확장 카드는 컷아웃 깊이만큼 화면 안쪽으로 들어간다`() {
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = 540,
            gapCenterYPx = 80f,
            windowHeightPx = 700,
            displayHeightPx = landscape.heightPx,
            inwardInsetPx = 87, // 72px 깊이 + 6dp 여유(≈15px)
        )

        assertEquals(87, placement.xPx)
        // 들어간 만큼 카드가 컷아웃을 덮지 않습니다.
        assertTrue(placement.xPx > 72)
    }

    @Test
    fun `세로 기둥은 화면 위아래로 나가지 않게 가둔다`() {        val nearTop = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = 40,
            gapCenterYPx = 80f,
            windowHeightPx = 360,
            displayHeightPx = landscape.heightPx,
            marginPx = 4,
        )
        assertEquals(4, nearTop.yPx)

        val nearBottom = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = 1060,
            gapCenterYPx = 80f,
            windowHeightPx = 360,
            displayHeightPx = landscape.heightPx,
            marginPx = 4,
        )
        assertEquals(landscape.heightPx - 360 - 4, nearBottom.yPx)
    }

    @Test
    fun `앱 서랍이 열리면 그 높이만큼 위로 올려 화면 아래로 넘치지 않게 한다`() {
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = 540, // 화면 세로 가운데
            gapCenterYPx = 80f,
            windowHeightPx = 200,
            displayHeightPx = landscape.heightPx,
            marginPx = 4,
            reserveBelowPx = 480,
        )

        // 1080 - 200 - 4 - 480 = 396 까지만 내려갈 수 있습니다.
        assertEquals(396, placement.yPx)
        assertTrue(placement.yPx + 200 + 480 <= landscape.heightPx)
    }

    @Test
    fun `가로 모드 위쪽 컷아웃에는 알약의 홀 중심을 컷아웃 중심에 맞춘다`() {
        val hole = CutoutRect(1140, 0, 1260, 60) // centerX 1200, centerY 30
        val placement = CutoutPlacement.topPlacement(
            cutoutCenterXPx = hole.centerX,
            cutoutCenterYPx = hole.centerY,
            gapCenterXPx = 300f, // 알약 폭 600px 중 홀 중심이 왼쪽에서 300px
            gapCenterYPx = 40f,
            windowWidthPx = 600,
            windowHeightPx = 80,
            display = landscape,
            marginPx = 2,
        )

        assertEquals(HorizontalAnchor.START, placement.anchorX)
        assertEquals(900, placement.xPx)
        assertEquals(hole.centerX, placement.xPx + 300)
        // 세로는 컷아웃 중심(30) - 홀 중심(40) = -10 이므로 화면 위 끝(0)으로 가둡니다.
        assertEquals(0, placement.yPx)
    }

    @Test
    fun `가로 알약도 화면 밖으로 나가지 않는다`() {
        val placement = CutoutPlacement.topPlacement(
            cutoutCenterXPx = 40,
            cutoutCenterYPx = 30,
            gapCenterXPx = 300f,
            gapCenterYPx = 40f,
            windowWidthPx = 800,
            windowHeightPx = 90,
            display = landscape,
            marginPx = 2,
        )

        assertEquals(0, placement.xPx)
        assertTrue(placement.yPx >= 0)
    }
}
