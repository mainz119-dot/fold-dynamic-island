package com.example.foldisland.ui

import com.example.foldisland.CutoutSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * v1.5.6 — **앱 서랍·확장 카드를 닫아도 아일랜드가 화면 위로 날아가지 않는다**.
 *
 * 실기기 제보: "다이나믹 아일랜드 앱서랍 실행 후 닫으면 아일랜드 자체가 사라짐".
 *
 * 원인은 닫는 순간의 **높이 불일치**였습니다. `closeDrawer()` 는 `drawerOpen = false` 로 바꾸자마자
 * 창 위치를 다시 잡는데, 그때 Compose 가 알려 준 높이는 아직 열려 있던 서랍의 높이(≈380dp)입니다.
 * v1.5.5 는 접힌 알약을 위해서만 `세로 위치 + 18dp − 높이/2` 로 창을 올렸기 때문에, 380dp 가 들어오면
 * `세로 위치 + 18 − 190 ≈ −172dp` — 화면 위 바깥으로 계산되어 알약이 통째로 사라졌습니다.
 *
 * v1.5.6 부터는 [CutoutPlacement.pillTopYPx] 가 **접힌 알약 높이일 때만** 그 보정을 적용합니다.
 */
class CollapsedPillCloseTest {

    /** 화면 밀도(px/dp) — 커버 화면 실측 근사값(HorizontalPillAnchorTest 와 같은 값). */
    private val density = 2.625f

    /** 서랍이 열려 있을 때 Compose 가 알려 주는 몸통 높이(dp) — 닫는 순간에도 잠시 이 값이 남습니다. */
    private val drawerHeightDp = 380f

    /** 확장 카드(알림·음악) 높이(dp) 예. */
    private val expandedHeightDp = 240f

    private fun px(dp: Float): Int = (dp * density).roundToInt()

    /** 세로 모드 기본값 — `세로 위치(Y)` 8dp. */
    private val baseYDp = 8

    private fun anchorPx(scale: Float = 1f): Int =
        px(CutoutPlacement.HORIZONTAL_HOLE_ANCHOR_DP * scale)

    /** 픽셀 반올림·정수 나눗셈 차이를 허용하는 비교. */
    private fun assertNearPx(message: String, expectedPx: Int, actualPx: Int, tolerancePx: Int = 2) {
        assertTrue(
            "$message (기대 ${expectedPx}px, 실제 ${actualPx}px)",
            abs(expectedPx - actualPx) <= tolerancePx,
        )
    }

    /** 서비스 `targetLayout()` 세로 분기와 같은 식으로 창 위쪽 y(px)를 구합니다. */
    private fun windowTopPx(
        heightDp: Float,
        scale: Float = 1f,
        expanded: Boolean = false,
        drawerOpen: Boolean = false,
    ): Int = CutoutPlacement.pillTopYPx(
        baseYPx = px(baseYDp.toFloat()),
        heightPx = px(heightDp),
        heightDp = heightDp,
        anchorPx = anchorPx(scale),
        scale = scale,
        expanded = expanded,
        drawerOpen = drawerOpen,
    )

    // ---------------------------------------------------------------- 회귀

    @Test
    fun `서랍을 닫는 순간(높이 380dp) 창이 화면 밖으로 튀지 않는다`() {
        val y = windowTopPx(heightDp = drawerHeightDp)

        assertEquals("닫는 순간 창이 `세로 위치(Y)` 에서 벗어났습니다", px(baseYDp.toFloat()), y)
        assertTrue("창 위쪽이 화면 밖(음수)으로 나갔습니다: $y", y >= 0)
    }

    @Test
    fun `v1_5_5 식이었다면 같은 순간 화면 위로 날아갔다`() {
        // 왜 높이 방어가 필요한지 고정해 둡니다(이 값이 양수가 되면 방어의 전제가 바뀐 것).
        val old = CutoutPlacement.horizontalPillTopYPx(
            offsetYPx = px(baseYDp.toFloat()),
            heightPx = px(drawerHeightDp),
            anchorPx = anchorPx(),
        )

        assertTrue("v1.5.5 식이 화면 밖으로 가지 않으면 이 회귀 테스트는 의미가 없습니다: $old", old < 0)
    }

    @Test
    fun `접힌 알약 높이가 들어오면 정상 y 로 자리잡는다`() {
        assertEquals(
            "32dp 알약은 높이 차이의 절반(2dp)만큼 내려간 자리입니다",
            px(baseYDp + 2f),
            windowTopPx(heightDp = 32f),
        )
        assertEquals(
            "36dp 알약은 `세로 위치(Y)` 그대로입니다",
            px(baseYDp.toFloat()),
            windowTopPx(heightDp = 36f),
        )
    }

    @Test
    fun `닫히는 동안 어느 높이에서도 창은 화면 안에 머문다`() {
        // 스프링이 380dp → 32dp 로 줄어드는 동안의 높이들.
        val heights = listOf(380f, 340f, 260f, 180f, 120f, 80f, 60f, 48f, 36f, 32f)
        var previous = windowTopPx(heightDp = heights.first(), drawerOpen = true)
        for (height in heights) {
            val y = windowTopPx(heightDp = height)
            assertTrue("높이 ${height}dp 에서 창이 화면 밖으로 나갔습니다: $y", y >= 0)
            assertTrue(
                "높이 ${height}dp 에서 창이 `세로 위치(Y)` 보다 위로 올라갔습니다: $y",
                y >= px(baseYDp.toFloat()),
            )
            assertTrue("높이 ${height}dp 에서 y 가 갑자기 튀었습니다: $previous → $y", kotlin.math.abs(y - previous) <= px(3f))
            previous = y
        }
        // 마지막에는 접힌 알약 자리에 정확히 앉습니다.
        assertNearPx("닫힌 뒤 자리", px(baseYDp + 2f), previous)
    }

    @Test
    fun `접힌 알약의 30dp 홀은 세로 위치 + 18dp 에 앉는다`() {
        for (heightDp in listOf(32f, 36f)) {
            val y = windowTopPx(heightDp = heightDp)
            val holeCenterY = y + px(heightDp) / 2f
            assertNearPx(
                "${heightDp}dp 알약의 홀 중심이 어긋났습니다",
                px(baseYDp + CutoutPlacement.HORIZONTAL_HOLE_ANCHOR_DP),
                holeCenterY.roundToInt(),
                1,
            )
        }
    }

    @Test
    fun `서랍·확장 카드 본문에서는 보정하지 않는다`() {
        assertEquals(px(baseYDp.toFloat()), windowTopPx(heightDp = drawerHeightDp, drawerOpen = true))
        assertEquals(px(baseYDp.toFloat()), windowTopPx(heightDp = drawerHeightDp, expanded = true))
        assertEquals(px(baseYDp.toFloat()), windowTopPx(heightDp = expandedHeightDp))
    }

    @Test
    fun `확장 카드를 닫는 순간에도 화면 밖으로 나가지 않는다`() {
        // setExpanded(false) 직후 — 아직 카드 높이가 남아 있는 순간.
        val y = windowTopPx(heightDp = expandedHeightDp)

        assertEquals(px(baseYDp.toFloat()), y)
    }

    // ---------------------------------------------------------------- 배율

    @Test
    fun `보정은 창을 세로 위치 위로 올리지 않는다`() {
        // 18dp 앵커보다 높이가 커지면 식은 음수가 되지만, 하한(baseY)에 걸려 제자리에 남습니다.
        for (heightDp in listOf(38f, 44f, 52f, CutoutPlacement.COLLAPSED_PILL_MAX_HEIGHT_DP)) {
            assertEquals(
                "높이 ${heightDp}dp 에서 창이 세로 위치보다 위로 올라갔습니다",
                px(baseYDp.toFloat()),
                windowTopPx(heightDp = heightDp),
            )
        }
    }

    @Test
    fun `배율을 키워도 닫는 순간은 제자리이고 접힌 알약만 보정한다`() {
        for (scale in listOf(0.7f, 0.85f, 1f, 1.15f, 1.35f)) {
            assertEquals(
                "배율 ${scale}× — 닫는 순간이 튀었습니다",
                px(baseYDp.toFloat()),
                windowTopPx(heightDp = drawerHeightDp * scale, scale = scale),
            )
            // 36dp × 배율 알약은 `세로 위치(Y)` 그대로, 32dp × 배율은 2dp × 배율 만큼 아래.
            assertNearPx(
                "배율 ${scale}× — 36dp 알약",
                px(baseYDp.toFloat()),
                windowTopPx(heightDp = 36f * scale, scale = scale),
            )
            val idleY = windowTopPx(heightDp = 32f * scale, scale = scale)
            assertNearPx("배율 ${scale}× — 32dp 알약", px(baseYDp + 2f * scale), idleY)
        }
    }

    // ------------------------------------------------------- 높이 판정 상한

    @Test
    fun `접힌 알약 높이 상한은 60dp 이고 배율을 따라간다`() {
        assertTrue(CutoutPlacement.isCollapsedPillHeight(32f))
        assertTrue(CutoutPlacement.isCollapsedPillHeight(36f))
        assertTrue("상한값 자체는 접힌 알약으로 봅니다", CutoutPlacement.isCollapsedPillHeight(60f))
        assertFalse("서랍·카드 높이는 접힌 알약이 아닙니다", CutoutPlacement.isCollapsedPillHeight(61f))
        assertFalse(CutoutPlacement.isCollapsedPillHeight(drawerHeightDp))

        // 배율 1.35 면 상한도 81dp 까지 올라갑니다(몸통이 그만큼 커지므로).
        assertTrue(CutoutPlacement.isCollapsedPillHeight(36f * 1.35f, scale = 1.35f))
        assertTrue(CutoutPlacement.isCollapsedPillHeight(80f, scale = 1.35f))
        assertFalse(CutoutPlacement.isCollapsedPillHeight(82f, scale = 1.35f))
        // 배율 0(비정상 값)은 1로 봅니다.
        assertTrue(CutoutPlacement.isCollapsedPillHeight(32f, scale = 0f))
        assertFalse(CutoutPlacement.isCollapsedPillHeight(drawerHeightDp, scale = 0f))
    }

    @Test
    fun `아직 높이를 못 쟀으면 보정하지 않는다`() {
        // heightDp 0 + 창 높이 0 — 첫 배치 전.
        assertEquals(
            px(baseYDp.toFloat()),
            CutoutPlacement.pillTopYPx(
                baseYPx = px(baseYDp.toFloat()),
                heightPx = 0,
                heightDp = 0f,
                anchorPx = anchorPx(),
            ),
        )
        // metrics 가 비어 창 높이(view.height)만 남은 경우에도 0 으로 나누지 않고 제자리.
        assertEquals(
            px(baseYDp.toFloat()),
            CutoutPlacement.pillTopYPx(
                baseYPx = px(baseYDp.toFloat()),
                heightPx = px(32f),
                heightDp = 0f,
                anchorPx = anchorPx(),
            ),
        )
    }

    // ---------------------------------------------------- 세로 기둥(가로 회전)

    @Test
    fun `가로 회전 세로 기둥도 닫히는 과도기에는 창을 화면 안에 가둔다`() {
        // pinHole=false(서비스가 접힌 기둥 높이일 때만 true 를 넘깁니다) — 닫히는 동안의 큰 몸통.
        val bodyHeightPx = px(drawerHeightDp)
        val holeCenterYPx = px(300f)
        val tall = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = holeCenterYPx,
            gapCenterYPx = bodyHeightPx / 2f,
            windowHeightPx = bodyHeightPx,
            displayHeightPx = px(1100f),
            marginPx = px(CutoutPlacement.SCREEN_MARGIN_DP),
            pinHole = false,
        )
        assertTrue("닫히는 과도기에 창이 화면 위로 나갔습니다: ${tall.yPx}", tall.yPx >= 0)

        // 접힌 기둥(32dp)에서는 홀을 카메라 홀에 고정합니다.
        val collapsed = CutoutPlacement.verticalPlacement(
            side = CutoutSide.LEFT,
            cutoutCenterYPx = holeCenterYPx,
            gapCenterYPx = px(16f).toFloat(),
            windowHeightPx = px(32f),
            displayHeightPx = px(1100f),
            marginPx = px(CutoutPlacement.SCREEN_MARGIN_DP),
            pinHole = true,
        )
        assertEquals(holeCenterYPx - px(16f), collapsed.yPx)
    }
}
