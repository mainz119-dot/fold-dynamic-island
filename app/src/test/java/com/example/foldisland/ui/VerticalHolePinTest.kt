package com.example.foldisland.ui

import com.example.foldisland.CutoutSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.4 — **세로 기둥의 30dp 카메라 홀은 화면 경계 때문에 밀리지 않는다**.
 *
 * 실기기 제보: 가로모드에서 알림이 오면 기둥 아래에 `스크린샷저장됨` + `스크린…` + 배터리 + 페이지 점이
 * 길게 쌓여 기둥이 화면 바닥에 닿았고, `verticalPlacement` 의 clamp 가 창을 위로 밀어 올려 아래쪽 글자가
 * **실제 카메라 홀 자리**까지 올라와 가려졌습니다.
 *
 * 이 테스트는 그 자리에서 두 가지를 고정합니다.
 * 1. 위·아래 칸([CutoutPlacement.verticalRoom]) 안에 들어가도록 글자 줄 수를 줄이면, 긴 알림이 와도
 *    기둥 전체가 화면 안에 들어갑니다([VerticalPill.verticalFit]).
 * 2. 홀을 지키는 배치([CutoutPlacement.verticalPlacement] `pinHole = true`)에서는 긴 알림과 평소의
 *    **홀 화면 Y 좌표가 같고**, 목표한 실제 카메라 홀 높이와도 같습니다.
 * 3. 예전처럼 창을 화면 안에 가두던 방식(`pinHole = false`)이었다면 홀이 위로 밀렸다는 것도 함께
 *    확인해, 이 테스트가 제보된 버그를 실제로 잡는지 보입니다.
 */
class VerticalHolePinTest {

    // 커버 화면을 가로로 돌린 실측 크기(904×2312px, density 2.625 → 가로 높이 344dp).
    private val density = 2.625f
    private val displayHeightPx = 904
    private val marginPx = (CutoutPlacement.SCREEN_MARGIN_DP * density).toInt() // 5px
    private val gapPx = VerticalPill.GAP_DP * density // 78.75px
    private val scale = 1f

    // 사용자가 세로 위치·홀 자리를 건드리지 않은 기본 상태.
    private val yOffsetPx = 0
    private val gapOffsetPx = 0

    private val linePx = VerticalPill.TEXT_LINE_DP * scale * density
    private val subLinePx = VerticalPill.SUB_LINE_DP * scale * density
    private val chromeAbovePx = VerticalPill.TOP_CHROME_DP * scale * density
    private val chromeBelowPx = VerticalPill.BOTTOM_CHROME_DP * scale * density

    /** 옆면 컷아웃 중심 = 화면 세로 가운데. */
    private fun cutsoutCenterPx(): Int = displayHeightPx / 2

    private fun targetHoleCenterPx(): Int {
        val base = cutsoutCenterPx()
        return CutoutPlacement.verticalHoleCenterYPx(
            baseCenterYPx = base,
            yOffsetPx = yOffsetPx,
            gapOffsetPx = gapOffsetPx,
        )
    }

    /**
     * 주어진 글자 수로 그려졌을 때의 창 안 홀 중심(px) — 실제 Compose 배치와 같은 순서
     * (`위 글자 → (홀 보정 스페이서) → 30dp 홀 → 아래 글자`)를 흉내 냅니다.
     */
    private fun gapCenterInPillPx(
        topLines: Int,
        primaryLines: Int,
        secondaryLines: Int,
    ): Float {
        val top = chromeAbovePx + topLines * linePx
        val bottom = primaryLines * linePx +
            if (secondaryLines > 0) 2f * scale * density + secondaryLines * subLinePx else 0f
        // 창 전체 높이(px) — 창은 알약 + (아래 미니 원 등)을 감쌉니다. 여기서는 기둥만 봅니다.
        val pillHeight = top + gapPx + bottom + chromeBelowPx
        // 홀 중심은 기둥 위에서 top + gap/2 지점입니다.
        return (top + gapPx / 2f).also { holeCenter ->
            // sanity: 홀 중심이 기둥 높이 안에 있어야 합니다.
            assertTrue(holeCenter <= pillHeight + 0.5f)
        }
    }

    private fun pillHeightPx(topLines: Int, primaryLines: Int, secondaryLines: Int): Int {
        val top = chromeAbovePx + topLines * linePx
        val bottom = primaryLines * linePx +
            if (secondaryLines > 0) 2f * scale * density + secondaryLines * subLinePx else 0f
        return (top + gapPx + bottom + chromeBelowPx).toInt()
    }

    private fun fit(topLimit: Int = VerticalPill.APP_LABEL_MAX_CHARS): VerticalPill.VerticalFit {
        val target = targetHoleCenterPx()
        val room = CutoutPlacement.verticalRoom(
            holeCenterYPx = target,
            displayHeightPx = displayHeightPx,
            gapHeightPx = gapPx,
            marginPx = marginPx,
        )
        return VerticalPill.verticalFit(
            roomAboveDp = room.abovePx / density,
            roomBelowDp = room.belowPx / density,
            fixedAboveDp = chromeAbovePx / density,
            fixedBelowDp = chromeBelowPx / density,
            lineHeightDp = VerticalPill.TEXT_LINE_DP * scale,
            subLineHeightDp = VerticalPill.SUB_LINE_DP * scale,
            topLimit = topLimit,
            primaryLimit = VerticalPill.COMPACT_MAX_CHARS,
            secondaryLimit = VerticalPill.SUBTEXT_MAX_CHARS,
        )
    }

    // ---------------------------------------------------------------- 칸 계산

    @Test
    fun `홀 위·아래 칸은 목표 홀 중심에서 화면 끝까지다`() {
        val target = targetHoleCenterPx()
        val room = CutoutPlacement.verticalRoom(
            holeCenterYPx = target,
            displayHeightPx = displayHeightPx,
            gapHeightPx = gapPx,
            marginPx = marginPx,
        )
        val half = (gapPx / 2f).toInt()
        assertEquals(target - half - marginPx, room.abovePx)
        assertEquals(displayHeightPx - target - half - marginPx, room.belowPx)
        assertTrue(room.abovePx > 0 && room.belowPx > 0)
    }

    @Test
    fun `홀이 화면 끝에 붙어도 칸은 음수가 아니다`() {
        val room = CutoutPlacement.verticalRoom(
            holeCenterYPx = 10,
            displayHeightPx = displayHeightPx,
            gapHeightPx = gapPx,
            marginPx = marginPx,
        )
        assertEquals(0, room.abovePx)
        assertTrue(room.belowPx > 0)
    }

    // ------------------------------------------------ 긴 알림도 기둥이 화면 안에 들어간다

    @Test
    fun `긴 알림 제목과 부제가 들어와도 기둥이 화면 경계를 넘지 않는다`() {
        val f = fit()
        val room = CutoutPlacement.verticalRoom(
            holeCenterYPx = targetHoleCenterPx(),
            displayHeightPx = displayHeightPx,
            gapHeightPx = gapPx,
            marginPx = marginPx,
        )
        // 1) 위·아래 글자가 각각의 칸 안에 들어갑니다.
        assertTrue(
            "위 글자 ${f.topHeightDp}dp 는 위칸 ${room.abovePx / density}dp 를 넘지 않아야 합니다",
            f.topHeightDp + chromeAbovePx / density <= room.abovePx / density + 0.01f,
        )
        assertTrue(
            "아래 글자 ${f.bottomHeightDp}dp 는 아래칸 ${room.belowPx / density}dp 를 넘지 않아야 합니다",
            f.bottomHeightDp + chromeBelowPx / density <= room.belowPx / density + 0.01f,
        )

        // 2) 그래서 기둥 전체(고정 크롬 + 글자 + 30dp 홀)가 화면 안에 들어갑니다.
        val pillHeight = pillHeightPx(f.topChars, f.primaryChars, f.secondaryChars)
        assertTrue(
            "기둥 ${pillHeight}px 는 화면 ${displayHeightPx}px(여유 ${marginPx * 2}px) 안에 들어가야 합니다",
            pillHeight <= displayHeightPx - marginPx * 2,
        )
    }

    @Test
    fun `자리가 좁으면 보조 줄을 먼저 포기한다`() {
        // 아래칸을 아주 좁게(제목 2줄 정도) 줍니다.
        val tight = VerticalPill.verticalFit(
            roomAboveDp = 200f,
            roomBelowDp = 30f,
            fixedAboveDp = 32f,
            fixedBelowDp = 44f,
            lineHeightDp = 12.5f,
            subLineHeightDp = 10f,
        )
        assertTrue("한 줄도 못 들어가면 제목을 그리지 않습니다", tight.primaryChars == 0)
        assertEquals(0, tight.secondaryChars)
        assertEquals(0f, tight.bottomHeightDp, 0.01f)

        // 아래칸이 제목 3줄만큼이면 제목 3글자, 보조 줄은 없습니다.
        val three = VerticalPill.verticalFit(
            roomAboveDp = 200f,
            roomBelowDp = 44f + 12.5f * 3f,
            fixedAboveDp = 32f,
            fixedBelowDp = 44f,
            lineHeightDp = 12.5f,
            subLineHeightDp = 10f,
        )
        assertEquals(3, three.primaryChars)
        assertEquals(0, three.secondaryChars)

        // 아래칸이 넉넉하면 제목 8글자 + 보조 4글자까지 들어갑니다.
        val roomy = VerticalPill.verticalFit(
            roomAboveDp = 400f,
            roomBelowDp = 400f,
            fixedAboveDp = 32f,
            fixedBelowDp = 44f,
            lineHeightDp = 12.5f,
            subLineHeightDp = 10f,
        )
        assertEquals(VerticalPill.COMPACT_MAX_CHARS, roomy.primaryChars)
        assertEquals(VerticalPill.SUBTEXT_MAX_CHARS, roomy.secondaryChars)
        assertTrue(roomy.showsSecondary)
    }

    // ---------------------------------------------- 홀 화면 Y 가 평소와 똑같이 남는다

    @Test
    fun `긴 알림이 와도 30dp 홀의 화면 Y 는 IDLE 과 같다`() {
        val target = targetHoleCenterPx()

        // 평소(Idle) — 시계 두 줄, 날씨·배터리. 위·아래 글자가 짧습니다.
        val idleTopLines = 0
        val idleGapCenter = gapCenterInPillPx(idleTopLines, primaryLines = 0, secondaryLines = 0)
        val idlePlacement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = target,
            gapCenterYPx = idleGapCenter,
            windowHeightPx = pillHeightPx(idleTopLines, 0, 0),
            displayHeightPx = displayHeightPx,
            marginPx = marginPx,
            pinHole = true,
        )

        // v1.5.3 처럼 긴 알림을 그대로 쌓던 경우 — 아래칸을 넘쳐 기둥이 화면 바닥에 닿습니다.
        val longTopLines = 7
        val longGapCenter = gapCenterInPillPx(longTopLines, primaryLines = 8, secondaryLines = 4)
        val longHeight = pillHeightPx(longTopLines, 8, 4)

        // v1.5.3 동작(clamp) 재현 — 창이 화면 안으로 밀려 홀이 위로 올라갑니다.
        val clamped = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = target,
            gapCenterYPx = longGapCenter,
            windowHeightPx = longHeight,
            displayHeightPx = displayHeightPx,
            marginPx = marginPx,
            pinHole = false,
        )
        val clampedHoleY = CutoutPlacement.holeScreenYPx(clamped, longGapCenter)
        assertTrue(
            "제보된 버그 재현: clamp 는 홀을 위로 밀어냅니다($clampedHoleY < $target)",
            clampedHoleY < target,
        )
        assertTrue("clamp 는 창을 화면 안에 가둡니다", clamped.yPx >= marginPx)

        // v1.5.4 — 글자를 아래칸에 맞춘 뒤에는 밀리지 않습니다.
        val f = fit()
        val fittedGapCenter = gapCenterInPillPx(f.topChars, f.primaryChars, f.secondaryChars)
        val pinned = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = target,
            gapCenterYPx = fittedGapCenter,
            windowHeightPx = pillHeightPx(f.topChars, f.primaryChars, f.secondaryChars),
            displayHeightPx = displayHeightPx,
            marginPx = marginPx,
            pinHole = true,
        )
        val pinnedHoleY = CutoutPlacement.holeScreenYPx(pinned, fittedGapCenter)

        assertEquals("긴 알림에서도 홀은 목표 자리에 그대로", target, pinnedHoleY)
        assertEquals(
            "IDLE 과 알림의 홀 화면 Y 가 같아야 합니다",
            CutoutPlacement.holeScreenYPx(idlePlacement, idleGapCenter),
            pinnedHoleY,
        )
        // 기둥 전체도 화면 안에 들어갑니다(아래로 넘치지 않음).
        assertTrue(
            "기둥 아래 끝(${pinned.yPx + pillHeightPx(f.topChars, f.primaryChars, f.secondaryChars)})이 " +
                "화면($displayHeightPx)을 넘지 않아야 합니다",
            pinned.yPx + pillHeightPx(f.topChars, f.primaryChars, f.secondaryChars) <= displayHeightPx,
        )
        assertTrue("기둥 위 끝도 화면 안", pinned.yPx >= 0)
    }

    @Test
    fun `세로 위치와 홀 자리 보정이 더해져도 그 자리를 지킨다`() {
        // 사용자가 세로 위치 -30dp, 홀 자리 +12dp 로 맞춘 상태.
        val yOff = (-30 * density).toInt()
        val gapOff = (12 * density).toInt()
        val target = CutoutPlacement.verticalHoleCenterYPx(cutsoutCenterPx(), yOff, gapOff)
        val room = CutoutPlacement.verticalRoom(target, displayHeightPx, gapPx, marginPx)
        val f = VerticalPill.verticalFit(
            roomAboveDp = room.abovePx / density,
            roomBelowDp = room.belowPx / density,
            fixedAboveDp = (chromeAbovePx + maxOf(gapOff, 0).toFloat()) / density,
            fixedBelowDp = (chromeBelowPx + maxOf(-gapOff, 0).toFloat()) / density,
            lineHeightDp = VerticalPill.TEXT_LINE_DP * scale,
            subLineHeightDp = VerticalPill.SUB_LINE_DP * scale,
        )
        // 양수 홀 자리는 홀 **위**에 빈 자리를 넣습니다 → 창 안 홀 중심이 그만큼 내려갑니다.
        val spacerAbove = maxOf(gapOff, 0).toFloat()
        val top = chromeAbovePx + spacerAbove + f.topChars * linePx
        val gapCenter = top + gapPx / 2f
        val height = top + gapPx +
            f.primaryChars * linePx +
            (if (f.secondaryChars > 0) 2f * density + f.secondaryChars * subLinePx else 0f) +
            chromeBelowPx
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.RIGHT,
            cutoutCenterYPx = target,
            gapCenterYPx = gapCenter,
            windowHeightPx = height.toInt(),
            displayHeightPx = displayHeightPx,
            marginPx = marginPx,
            pinHole = true,
        )
        assertEquals(target, CutoutPlacement.holeScreenYPx(placement, gapCenter))
        assertEquals(HorizontalAnchor.END, placement.anchorX)
    }

    @Test
    fun `아주 낮은 화면에서도 홀은 제자리이고 글자만 줄어든다`() {
        // 멀티윈도우처럼 세로가 200dp 밖에 안 되는 경우.
        val shortHeight = 200
        val target = shortHeight / 2
        val room = CutoutPlacement.verticalRoom(target, shortHeight, gapPx, marginPx)
        val f = VerticalPill.verticalFit(
            roomAboveDp = room.abovePx / density,
            roomBelowDp = room.belowPx / density,
            fixedAboveDp = chromeAbovePx / density,
            fixedBelowDp = chromeBelowPx / density,
            lineHeightDp = VerticalPill.TEXT_LINE_DP,
            subLineHeightDp = VerticalPill.SUB_LINE_DP,
        )
        // 칸이 크롬보다 좁으면 글자를 아예 그리지 않습니다 — 기둥은 고정 크롬만 남습니다.
        assertEquals(0, f.topChars)
        assertEquals(0, f.primaryChars)
        val gapCenter = chromeAbovePx + gapPx / 2f
        val placement = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = target,
            gapCenterYPx = gapCenter,
            windowHeightPx = (chromeAbovePx + gapPx + chromeBelowPx).toInt(),
            displayHeightPx = shortHeight,
            marginPx = marginPx,
            pinHole = true,
        )
        assertEquals(target, CutoutPlacement.holeScreenYPx(placement, gapCenter))
    }
}
