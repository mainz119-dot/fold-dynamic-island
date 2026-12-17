package com.example.foldisland.ui

import com.example.foldisland.CutoutSide
import com.example.foldisland.MainLandscapeFallback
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

    // ------------------------------------------------ v1.5.0 메인 화면 가로모드 · UDC 폴백

    @Test
    fun `펼친 메인 화면 가로에서 컷아웃이 잡히면 그 변을 따라 세로 알약이다`() {
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.LEFT,
                landscape = true,
                enabled = true,
                isMainScreen = true,
            ),
        )
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.RIGHT,
                landscape = true,
                enabled = true,
                isMainScreen = true,
            ),
        )
        // 커버 화면에서도 그대로 세로 알약입니다.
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
    fun `메인 화면 가로 UDC 폴백 기본값은 회전 따라 자동이다`() {
        // 회전을 주지 않으면(ROTATION_0) 왼쪽으로 폴백해 이전 기본값과 같은 결과가 됩니다.
        assertEquals(
            MainLandscapeFallback.FOLLOW_ROTATION,
            com.example.foldisland.DEFAULT_MAIN_LANDSCAPE_FALLBACK,
        )
        assertEquals(CutoutSide.LEFT, CutoutPlacement.effectiveSide(CutoutSide.NONE, true, true))
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = true,
                isMainScreen = true,
            ),
        )
    }

    @Test
    fun `회전 따라 자동은 90도에 왼쪽 270도에 오른쪽으로 간다`() {
        val left = CutoutPlacement.effectiveSide(
            CutoutSide.NONE,
            landscape = true,
            isMainScreen = true,
            mainFallback = MainLandscapeFallback.FOLLOW_ROTATION,
            rotation = CutoutPlacement.ROTATION_90,
        )
        assertEquals(CutoutSide.LEFT, left)
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = true,
                isMainScreen = true,
                mainFallback = MainLandscapeFallback.FOLLOW_ROTATION,
                rotation = CutoutPlacement.ROTATION_90,
            ),
        )

        val right = CutoutPlacement.effectiveSide(
            CutoutSide.NONE,
            landscape = true,
            isMainScreen = true,
            mainFallback = MainLandscapeFallback.FOLLOW_ROTATION,
            rotation = CutoutPlacement.ROTATION_270,
        )
        assertEquals(CutoutSide.RIGHT, right)
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = true,
                isMainScreen = true,
                mainFallback = MainLandscapeFallback.FOLLOW_ROTATION,
                rotation = CutoutPlacement.ROTATION_270,
            ),
        )
    }

    @Test
    fun `회전 따라 자동에서 회전이 0도나 180도로 오면 왼쪽으로 폴백한다`() {
        assertEquals(
            CutoutSide.LEFT,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE,
                true,
                true,
                MainLandscapeFallback.FOLLOW_ROTATION,
                CutoutPlacement.ROTATION_0,
            ),
        )
        assertEquals(
            CutoutSide.LEFT,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE,
                true,
                true,
                MainLandscapeFallback.FOLLOW_ROTATION,
                CutoutPlacement.ROTATION_180,
            ),
        )
        assertEquals(CutoutSide.LEFT, CutoutPlacement.sideForRotation(CutoutPlacement.ROTATION_0))
        assertEquals(CutoutSide.LEFT, CutoutPlacement.sideForRotation(CutoutPlacement.ROTATION_90))
        assertEquals(CutoutSide.LEFT, CutoutPlacement.sideForRotation(CutoutPlacement.ROTATION_180))
        assertEquals(CutoutSide.RIGHT, CutoutPlacement.sideForRotation(CutoutPlacement.ROTATION_270))
    }

    @Test
    fun `고정 폴백을 고르면 회전이 바뀌어도 그 자리를 지킨다`() {
        assertEquals(
            CutoutSide.LEFT,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE, true, true, MainLandscapeFallback.LEFT, CutoutPlacement.ROTATION_270,
            ),
        )
        assertEquals(
            CutoutSide.RIGHT,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE, true, true, MainLandscapeFallback.RIGHT, CutoutPlacement.ROTATION_90,
            ),
        )
        assertEquals(
            CutoutSide.NONE,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE, true, true, MainLandscapeFallback.TOP, CutoutPlacement.ROTATION_270,
            ),
        )
    }

    @Test
    fun `회전 따라 자동은 세로 모드와 커버 화면에서는 여전히 폴백을 쓰지 않는다`() {
        assertEquals(
            CutoutSide.NONE,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE, landscape = false, isMainScreen = true,
                mainFallback = MainLandscapeFallback.FOLLOW_ROTATION,
                rotation = CutoutPlacement.ROTATION_90,
            ),
        )
        assertEquals(
            CutoutSide.NONE,
            CutoutPlacement.effectiveSide(
                CutoutSide.NONE, landscape = true, isMainScreen = false,
                mainFallback = MainLandscapeFallback.FOLLOW_ROTATION,
                rotation = CutoutPlacement.ROTATION_270,
            ),
        )
        // 실제 컷아웃이 잡히면 회전·설정보다 그 변이 우선입니다.
        assertEquals(
            CutoutSide.TOP,
            CutoutPlacement.effectiveSide(
                CutoutSide.TOP, true, true, MainLandscapeFallback.FOLLOW_ROTATION, CutoutPlacement.ROTATION_270,
            ),
        )
    }

    @Test
    fun `메인 화면 가로 UDC 폴백을 오른쪽 세로·위쪽 가로로 고를 수 있다`() {
        assertEquals(
            CutoutSide.RIGHT,
            CutoutPlacement.effectiveSide(CutoutSide.NONE, true, true, MainLandscapeFallback.RIGHT),
        )
        assertEquals(
            PillOrientation.VERTICAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = true,
                isMainScreen = true,
                mainFallback = MainLandscapeFallback.RIGHT,
            ),
        )
        // 위쪽 가로 알약 유지 — effectiveSide 는 NONE 이라 기존 상단 보정값 배치를 그대로 씁니다.
        assertEquals(
            CutoutSide.NONE,
            CutoutPlacement.effectiveSide(CutoutSide.NONE, true, true, MainLandscapeFallback.TOP),
        )
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = true,
                isMainScreen = true,
                mainFallback = MainLandscapeFallback.TOP,
            ),
        )
    }

    @Test
    fun `메인 화면 가로에서도 토글을 끄면 가로 알약이고 실제 컷아웃이 폴백보다 우선한다`() {
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = false,
                isMainScreen = true,
            ),
        )
        // 컷아웃이 있으면 폴백 설정과 상관없이 그 변을 따릅니다.
        assertEquals(
            CutoutSide.TOP,
            CutoutPlacement.effectiveSide(CutoutSide.TOP, true, true, MainLandscapeFallback.LEFT),
        )
        assertEquals(
            CutoutSide.LEFT,
            CutoutPlacement.effectiveSide(CutoutSide.LEFT, true, true, MainLandscapeFallback.RIGHT),
        )
    }

    @Test
    fun `커버 화면과 세로 모드는 UDC 폴백을 쓰지 않는다`() {
        assertEquals(CutoutSide.NONE, CutoutPlacement.effectiveSide(CutoutSide.NONE, true, false))
        assertEquals(CutoutSide.NONE, CutoutPlacement.effectiveSide(CutoutSide.NONE, false, true))
        assertEquals(
            PillOrientation.HORIZONTAL,
            CutoutPlacement.orientationFor(
                CutoutSide.NONE,
                landscape = true,
                enabled = true,
                isMainScreen = false,
            ),
        )
    }

    @Test
    fun `UDC 폴백 세로 기둥은 화면 세로 가운데에 놓이고 화면 안에 들어온다`() {
        // 갤럭시 Z 폴드 메인 화면 가로 근사: 2160x1800 px
        val mainLand = DisplayBounds(2160, 1800)
        val centerY = CutoutPlacement.fallbackCenterYPx(mainLand.heightPx)
        assertEquals(900, centerY)

        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = centerY,
            gapCenterYPx = 300f,
            windowHeightPx = 600,
            displayHeightPx = mainLand.heightPx,
            marginPx = 8,
        )
        assertEquals(HorizontalAnchor.START, placement.anchorX)
        assertEquals(0, placement.xPx)
        // 기둥 30dp 홀 중심이 화면 세로 가운데(900)에 옵니다.
        assertEquals(900, placement.yPx + 300)
        assertTrue(CutoutPlacement.isWindowInsideDisplay(placement, 100, 600, mainLand))
    }

    @Test
    fun `UDC 세로 기둥 기준 높이는 세로에서 맞춘 X 를 회전에 따라 위아래로 옮긴다`() {
        val height = 1800
        val offsetX = 200 // 메인 화면 기본 X +74dp × density 2.7 ≒ 200px

        // ROTATION_90 — 세로의 오른쪽이 화면 위로 감
        assertEquals(
            900 - offsetX,
            CutoutPlacement.fallbackCenterYPx(
                height, portraitOffsetXPx = offsetX, rotation = CutoutPlacement.ROTATION_90,
            ),
        )
        // ROTATION_270 — 세로의 오른쪽이 화면 아래로 감
        assertEquals(
            900 + offsetX,
            CutoutPlacement.fallbackCenterYPx(
                height, portraitOffsetXPx = offsetX, rotation = CutoutPlacement.ROTATION_270,
            ),
        )
        // 0/180 도는 좌우가 높이로 바뀌지 않아 가운데
        assertEquals(900, CutoutPlacement.fallbackCenterYPx(height, 200, CutoutPlacement.ROTATION_0))
        assertEquals(900, CutoutPlacement.fallbackCenterYPx(height, 200, CutoutPlacement.ROTATION_180))
        // 세로 X 가 0 이면(왼쪽에 맞춘 경우) 어느 회전이나 가운데 그대로
        assertEquals(
            900,
            CutoutPlacement.fallbackCenterYPx(height, 0, CutoutPlacement.ROTATION_270),
        )
    }

    @Test
    fun `가로모드 UDC 상하 미세 조정은 자동 변환 위에 더해진다`() {
        val height = 1800
        val offsetX = 200
        assertEquals(
            900 - offsetX + 54,
            CutoutPlacement.fallbackCenterYPx(
                height, offsetX, CutoutPlacement.ROTATION_90, adjustPx = 54,
            ),
        )
        // 같은 양수 조정은 270도에서도 화면 아래로 갑니다.
        assertEquals(
            900 + offsetX + 54,
            CutoutPlacement.fallbackCenterYPx(
                height, offsetX, CutoutPlacement.ROTATION_270, adjustPx = 54,
            ),
        )
        assertEquals(
            900 - 54,
            CutoutPlacement.fallbackCenterYPx(
                height, 0, CutoutPlacement.ROTATION_90, adjustPx = -54,
            ),
        )
    }

    @Test
    fun `90도와 270도는 세로 X 를 기준으로 정확히 대칭이다`() {
        val height = 1800
        val offsetX = 200
        val at90 = CutoutPlacement.fallbackCenterYPx(height, offsetX, CutoutPlacement.ROTATION_90)
        val at270 = CutoutPlacement.fallbackCenterYPx(height, offsetX, CutoutPlacement.ROTATION_270)
        assertEquals(height, at90 + at270)
    }

    @Test
    fun `UDC 세로 기둥이 위아래로 밀려도 화면 밖으로 나가지 않는다`() {
        val mainLand = DisplayBounds(2160, 1800)
        // 기본 X +74dp(density 2.7 ≒ 200px) + 미세 조정 최대치(±200dp ≒ ±540px)
        listOf(
            CutoutPlacement.fallbackCenterYPx(
                mainLand.heightPx, 200, CutoutPlacement.ROTATION_90, adjustPx = -540,
            ),
            CutoutPlacement.fallbackCenterYPx(
                mainLand.heightPx, 200, CutoutPlacement.ROTATION_270, adjustPx = 540,
            ),
        ).forEach { centerY ->
            listOf(CutoutSide.LEFT, CutoutSide.RIGHT).forEach { side ->
                val placement = CutoutPlacement.verticalPlacement(
                    side = side,
                    cutoutCenterYPx = centerY,
                    gapCenterYPx = 300f,
                    windowHeightPx = 600,
                    displayHeightPx = mainLand.heightPx,
                    marginPx = 8,
                )
                assertTrue(
                    CutoutPlacement.isWindowInsideDisplay(placement, 100, 600, mainLand),
                )
            }
        }
    }

    @Test
    fun `메인 화면 가로 확장 카드와 앱 서랍은 좌우 어느 쪽이든 화면 밖으로 나가지 않는다`() {
        val mainLand = DisplayBounds(2160, 1800)
        val margin = 8
        val gapCenterY = 320f
        val expandedWidth = 1015 // 376dp × density 2.7
        val expandedHeight = 700
        val drawerWidth = 780
        val drawerHeight = 1400
        val reserveBelow = 626 // 232dp × 2.7

        listOf(CutoutSide.LEFT, CutoutSide.RIGHT).forEach { side ->
            val expanded = CutoutPlacement.verticalPlacement(
                side = side,
                cutoutCenterYPx = CutoutPlacement.fallbackCenterYPx(mainLand.heightPx),
                gapCenterYPx = gapCenterY,
                windowHeightPx = expandedHeight,
                displayHeightPx = mainLand.heightPx,
                inwardInsetPx = 16,
                marginPx = margin,
            )
            assertTrue(
                "확장 카드($side)가 화면 밖으로 나감",
                CutoutPlacement.isWindowInsideDisplay(
                    expanded,
                    expandedWidth,
                    expandedHeight,
                    mainLand,
                ),
            )
            val drawer = CutoutPlacement.verticalPlacement(
                side = side,
                cutoutCenterYPx = CutoutPlacement.fallbackCenterYPx(mainLand.heightPx),
                gapCenterYPx = gapCenterY,
                windowHeightPx = drawerHeight,
                displayHeightPx = mainLand.heightPx,
                inwardInsetPx = 16,
                marginPx = margin,
                reserveBelowPx = reserveBelow,
            )
            assertTrue(
                "앱 서랍($side)이 화면 밖으로 나감",
                CutoutPlacement.isWindowInsideDisplay(drawer, drawerWidth, drawerHeight, mainLand),
            )
        }
    }

    @Test
    fun `windowRect 는 START·END·CENTER 기준점을 화면 좌표로 옮긴다`() {
        val display = DisplayBounds(2000, 1000)
        val start = CutoutPlacement.windowRect(
            WindowPlacement(HorizontalAnchor.START, 16, 20),
            400,
            200,
            display,
        )
        assertEquals(CutoutRect(16, 20, 416, 220), start)
        val end = CutoutPlacement.windowRect(
            WindowPlacement(HorizontalAnchor.END, 16, 20),
            400,
            200,
            display,
        )
        assertEquals(CutoutRect(1584, 20, 1984, 220), end)
        val center = CutoutPlacement.windowRect(
            WindowPlacement(HorizontalAnchor.CENTER, 10, 20),
            400,
            200,
            display,
        )
        assertEquals(CutoutRect(810, 20, 1210, 220), center)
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

    // ---------------------------------------- v1.5.2 회전 각도별(90° / 270°) 위치

    @Test
    fun `90도와 270도는 각자 맞춘 상하 값으로 따로 움직인다`() {
        val height = 1800
        val offsetX = 200
        // 90° 는 위로 54px, 270° 는 아래로 81px — 한쪽을 맞춘 값이 다른 쪽에 새지 않습니다.
        val at90 = CutoutPlacement.fallbackCenterYPx(
            height, offsetX, CutoutPlacement.ROTATION_90, adjustPx = -54,
        )
        val at270 = CutoutPlacement.fallbackCenterYPx(
            height, offsetX, CutoutPlacement.ROTATION_270, adjustPx = 81,
        )
        assertEquals(900 - offsetX - 54, at90)
        assertEquals(900 + offsetX + 81, at270)
        // 270° 를 맞춘 뒤에도 90° 값은 그대로입니다.
        assertEquals(
            at90,
            CutoutPlacement.fallbackCenterYPx(
                height, offsetX, CutoutPlacement.ROTATION_90, adjustPx = -54,
            ),
        )
        assertTrue(at90 != at270)
    }

    @Test
    fun `가장자리 여백은 기둥을 화면 안쪽으로도 바깥쪽으로도 옮긴다`() {
        // 들이는 몫만 있을 때(기존)는 화면 끝에 붙습니다.
        assertEquals(0, CutoutPlacement.pillarInsetPx(expandedInsetPx = 0, edgeOffsetPx = 0))
        // 확장 카드는 컷아웃 깊이 + 여유만큼 안쪽으로
        assertEquals(87, CutoutPlacement.pillarInsetPx(expandedInsetPx = 87, edgeOffsetPx = 0))
        // ★ 사용자가 "안쪽 12dp" 를 고르면 그만큼 더 들어갑니다.
        assertEquals(99, CutoutPlacement.pillarInsetPx(expandedInsetPx = 87, edgeOffsetPx = 12))
        // ★ "바깥쪽 20dp" 는 화면 밖으로 나가는 만큼(음수)입니다.
        assertEquals(-20, CutoutPlacement.pillarInsetPx(expandedInsetPx = 0, edgeOffsetPx = -20))
    }

    @Test
    fun `바깥쪽 여백은 오른쪽 기둥을 화면 밖으로 내보낸다`() {
        val side = CutoutSide.RIGHT
        val display = DisplayBounds(2160, 1800)
        val placement = CutoutPlacement.verticalPlacement(
            side = side,
            cutoutCenterYPx = 900,
            gapCenterYPx = 300f,
            windowHeightPx = 600,
            displayHeightPx = display.heightPx,
            inwardInsetPx = CutoutPlacement.pillarInsetPx(0, -20),
            marginPx = 8,
        )
        // END 기준에서는 거리가 음수 = 화면 오른쪽 바깥으로 20px 나갑니다.
        assertEquals(HorizontalAnchor.END, placement.anchorX)
        assertEquals(-20, placement.xPx)
        // 안쪽으로 고르면 그만큼 화면 안으로 들어옵니다.
        val inward = CutoutPlacement.verticalPlacement(
            side = side,
            cutoutCenterYPx = 900,
            gapCenterYPx = 300f,
            windowHeightPx = 600,
            displayHeightPx = display.heightPx,
            inwardInsetPx = CutoutPlacement.pillarInsetPx(0, 25),
            marginPx = 8,
        )
        assertEquals(25, inward.xPx)
    }

    // ---------------------------------------- v1.5.3 홀 자리·커버 가로 보정

    @Test
    fun `카메라 홀 자리 보정은 홀의 실제 화면 Y 를 위아래로 움직인다`() {
        // v1.5.2 의 버그: 기둥 안 빈 자리(holeShift)로만 반영되고 window Y 가 측정된 홀 중심으로
        // 반대로 당겨져 홀의 화면 좌표가 제자리에 머물렀습니다. 이제 양수·음수 모두 움직여야 합니다.
        val baseCenter = 540
        val naturalGapCenter = 250f // 기둥 위에서 30dp 홀 중심까지의 거리(px)
        val windowHeight = 600
        val displayHeight = 2400
        val margin = 8
        for (gapPx in listOf(-60, -25, 0, 25, 60)) {
            // VerticalIslandPill 은 양수면 홀 위에, 음수면 홀 아래에 빈 자리를 넣습니다.
            val measuredGap = naturalGapCenter + CutoutPlacement.verticalPillHoleShiftPx(gapPx)
            val targetCenterY = CutoutPlacement.verticalHoleCenterYPx(
                baseCenterYPx = baseCenter,
                yOffsetPx = 0,
                gapOffsetPx = gapPx,
            )
            val placement = CutoutPlacement.verticalPlacement(
                side = CutoutSide.LEFT,
                cutoutCenterYPx = targetCenterY,
                gapCenterYPx = measuredGap,
                windowHeightPx = windowHeight,
                displayHeightPx = displayHeight,
                marginPx = margin,
            )
            val holeScreenY = placement.yPx + measuredGap
            // 홀의 실제 화면 Y = 기준 + 홀 자리 보정 — 상쇄 없이 그대로 움직입니다.
            assertEquals((baseCenter + gapPx).toFloat(), holeScreenY, 0.01f)
        }
    }

    @Test
    fun `세로 위치와 홀 자리를 함께 움직이면 두 변화가 그대로 더해진다`() {
        val base = 600
        val gap = 220f
        val target = CutoutPlacement.verticalHoleCenterYPx(
            baseCenterYPx = base,
            yOffsetPx = 120,
            gapOffsetPx = -40,
        )
        assertEquals(base + 120 - 40, target)
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.RIGHT,
            cutoutCenterYPx = target,
            gapCenterYPx = gap,
            windowHeightPx = 500,
            displayHeightPx = 2400,
            marginPx = 8,
        )
        assertEquals((base + 120 - 40).toFloat(), placement.yPx + gap, 0.01f)
    }

    @Test
    fun `커버 화면 가로 90도와 270도 보정은 실제 컷아웃 중심에 더해진다`() {
        // 커버 화면 가로: 왼쪽 옆면 컷아웃 (화면 좌표 2400x1080)
        val rect = CutoutRect(left = 0, top = 400, right = 90, bottom = 520)
        val info = CutoutPlacement.detect(listOf(rect), landscape, tolerancePx)
        assertEquals(CutoutSide.LEFT, info.side)
        val cutoutCenter = info.rect!!.centerY // 460
        // 사용자가 90° 에서 아래 +30px·홀 자리 +12px, 270° 에서 위 −18px·홀 자리 −8px 로 맞췄을 때
        val at90 = CutoutPlacement.verticalHoleCenterYPx(cutoutCenter, 30, 12)
        val at270 = CutoutPlacement.verticalHoleCenterYPx(cutoutCenter, -18, -8)
        assertEquals(cutoutCenter + 42, at90)
        assertEquals(cutoutCenter - 26, at270)
        assertTrue(at90 != at270)
        // 두 값 모두 실제 홀 화면 Y 로 그대로 나오는지 확인합니다.
        val gap = 200f
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = at90,
            gapCenterYPx = gap + CutoutPlacement.verticalPillHoleShiftPx(12),
            windowHeightPx = 600,
            displayHeightPx = landscape.heightPx,
            marginPx = 8,
        )
        assertEquals((cutoutCenter + 42).toFloat(), placement.yPx + gap + 12, 0.01f)
    }
}
