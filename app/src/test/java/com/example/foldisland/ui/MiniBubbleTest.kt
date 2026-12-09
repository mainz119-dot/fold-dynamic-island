package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.8 — 분리형 미니 원(2순위 활동) 계산 검증.
 *
 * 1) 어떤 카드가 미니 원으로 올라오는지(2순위 고르기)
 * 2) 알약 옆 어느 쪽에 몇 dp 크기로 붙고, 창(터치 영역)이 얼마나 넓어지는지
 * 3) 좁은 화면·가로 길이 배율 최대에서도 알약 + 원이 화면 밖으로 나가지 않는지
 * 를 화면 없이 고정합니다.
 */
class MiniBubbleTest {

    private fun item(mode: IslandMode, key: String = mode.name): IslandData =
        IslandData(mode = mode, key = key)

    // ------------------------------------------------------- 2순위 고르기

    @Test
    fun `카드가 하나뿐이면 미니 원을 띄우지 않는다`() {
        assertNull(MiniBubble.secondaryIndex(listOf(item(IslandMode.MUSIC)), 0))
        assertNull(MiniBubble.secondaryIndex(emptyList(), 0))
    }

    @Test
    fun `지금 보는 카드를 뺀 가장 앞쪽 카드가 2순위로 올라온다`() {
        val items = listOf(
            item(IslandMode.NOTIFICATION, "ntf:1"),
            item(IslandMode.MUSIC, "media:spotify"),
            item(IslandMode.TIMER, "timer"),
        )
        // 음악이 메인 → 알림이 미니 원.
        assertEquals(0, MiniBubble.secondaryIndex(items, 1))
        // 알림이 메인 → 음악이 미니 원(타이머보다 우선).
        assertEquals(1, MiniBubble.secondaryIndex(items, 0))
        // 타이머가 메인 → 알림이 미니 원.
        assertEquals(0, MiniBubble.secondaryIndex(items, 2))
    }

    @Test
    fun `설정을 끄면 2순위를 고르지 않는다`() {
        val items = listOf(item(IslandMode.MUSIC), item(IslandMode.TIMER))
        assertNull(MiniBubble.secondaryIndex(items, 0, enabled = false))
        assertEquals(1, MiniBubble.secondaryIndex(items, 0, enabled = true))
    }

    @Test
    fun `전자 앨범과 평소 알약은 미니 원으로 띄우지 않는다`() {
        val items = listOf(
            item(IslandMode.MUSIC, "media:spotify"),
            item(IslandMode.ALBUM, "album"),
            item(IslandMode.IDLE, "idle"),
        )
        // 음악을 보는 중 — 앨범·평소 알약은 건너뛰므로 띄울 카드가 없습니다.
        assertNull(MiniBubble.secondaryIndex(items, 0))
        assertTrue(MiniBubble.isEligible(item(IslandMode.LIVE)))
        assertTrue(MiniBubble.isEligible(item(IslandMode.CHARGING)))
        assertEquals(false, MiniBubble.isEligible(item(IslandMode.ALBUM)))
        assertEquals(false, MiniBubble.isEligible(null))
    }

    // ---------------------------------------------------------- 가로 배치

    @Test
    fun `알약 오른쪽에 7dp 떨어져 붙고 창은 그만큼 넓어진다`() {
        val layout = MiniBubble.horizontalLayout(
            pillWidthDp = 200f,
            holeCenterInPillDp = 100f,
            scale = 1f,
            screenWidthDp = 368,
        )
        assertNotNull(layout)
        layout!!
        assertEquals(MiniBubbleSide.RIGHT, layout.side)
        assertEquals(MiniBubble.GAP_DP, layout.gapDp, 0.001f)
        assertEquals(MiniBubble.DIAMETER_DP, layout.diameterDp, 0.001f)
        assertEquals(200f + 7f + 30f, layout.contentWidthDp, 0.001f)
        assertEquals(0f, layout.pillLeftDp, 0.001f)
        assertEquals(100f, layout.holeCenterXDp, 0.001f)
        assertEquals(200f, layout.pillRightDp, 0.001f)
        // 창이 37dp 넓어진 만큼 절반(18.5dp)을 오른쪽으로 옮겨 홀을 제자리에 둡니다.
        assertEquals(237f / 2f - 100f, layout.windowShiftDp, 0.001f)
    }

    @Test
    fun `창 보정을 반영해도 카메라 홀은 화면 가운데_또는 고른 X_에 그대로 있다`() {
        for (screen in listOf(368, 412, 673)) {
            for (offset in listOf(0f, 74f, -40f)) {
                val layout = MiniBubble.horizontalLayout(
                    pillWidthDp = 180f,
                    holeCenterInPillDp = 90f,
                    scale = 1f,
                    screenWidthDp = screen,
                    offsetXDp = offset,
                ) ?: continue
                val contentLeft = screen / 2f + offset + layout.windowShiftDp -
                    layout.contentWidthDp / 2f
                assertEquals(
                    "screen=$screen offset=$offset: 홀 중심이 제자리에 있어야 합니다",
                    screen / 2f + offset,
                    contentLeft + layout.holeCenterXDp,
                    0.01f,
                )
            }
        }
    }

    @Test
    fun `오른쪽 자리가 없으면 왼쪽에 붙는다`() {
        // 화면 368 · 홀을 60dp 오른쪽으로 옮긴 상태에서 300dp 알약 → 오른쪽은 화면 밖.
        val layout = MiniBubble.horizontalLayout(
            pillWidthDp = 300f,
            holeCenterInPillDp = 150f,
            scale = 1f,
            screenWidthDp = 368,
            offsetXDp = 60f,
        )
        assertNotNull(layout)
        assertEquals(MiniBubbleSide.LEFT, layout!!.side)
        assertEquals(7f + 30f, layout.pillLeftDp, 0.001f)
        // 창 안에서 홀은 알약 쪽(오른쪽)으로 밀려 있습니다.
        assertEquals(37f + 150f, layout.holeCenterXDp, 0.001f)
    }

    @Test
    fun `좁은 화면에서는 남는 자리에 맞춰 원이 조금 작아진다`() {
        // 커버 화면(368dp) 가운데 홀에 296dp 컴팩트 알약 → 남는 자리 32dp, 원은 25dp.
        val layout = MiniBubble.horizontalLayout(
            pillWidthDp = 296f,
            holeCenterInPillDp = 148f,
            scale = 1f,
            screenWidthDp = 368,
        )
        assertNotNull(layout)
        layout!!
        assertEquals(MiniBubbleSide.RIGHT, layout.side)
        assertEquals(25f, layout.diameterDp, 0.001f)
        assertTrue(layout.diameterDp >= MiniBubble.MIN_DIAMETER_DP)
        // 25dp 로 줄어도 알약과의 간격은 그대로입니다.
        assertEquals(MiniBubble.GAP_DP, layout.gapDp, 0.001f)
    }

    @Test
    fun `자리가 최소 지름보다 좁으면 아예 그리지 않는다`() {
        // 340dp 알약은 홀 양옆에 14dp 씩만 남아, 간격 7dp + 최소 22dp 가 들어가지 않습니다.
        assertNull(
            MiniBubble.horizontalLayout(
                pillWidthDp = 340f,
                holeCenterInPillDp = 170f,
                scale = 1f,
                screenWidthDp = 368,
            )
        )
        // 폭이 0 이하인 알약(아직 측정 전)도 그리지 않습니다.
        assertNull(MiniBubble.horizontalLayout(0f, 0f, 1f, 368))
    }

    @Test
    fun `배율이 커지면 간격과 지름도 같이 커진다`() {
        val layout = MiniBubble.horizontalLayout(
            pillWidthDp = 240f * 1.25f,
            holeCenterInPillDp = 150f,
            scale = 1.25f,
            screenWidthDp = 673,
        )
        assertNotNull(layout)
        layout!!
        assertEquals(7f * 1.25f, layout.gapDp, 0.001f)
        assertEquals(30f * 1.25f, layout.diameterDp, 0.001f)
    }

    // ------------------------------------------- 예약 폭 · 좁은 화면 보정

    @Test
    fun `예약 폭은 홀 양옆 여유를 함께 고려한다`() {
        // 홀이 가운데 고정이라 원이 한쪽에 들어가려면 반대쪽에도 같은 여유가 필요합니다.
        assertEquals(
            2f * (MiniBubble.GAP_DP + MiniBubble.MIN_DIAMETER_DP),
            MiniBubble.reserveDp(1f),
            0.001f,
        )
        assertTrue(MiniBubble.reserveDp(1.25f) > MiniBubble.reserveDp(1f))
        // 배율이 범위를 벗어나도 0.7~1.35 로 잘립니다.
        assertEquals(MiniBubble.reserveDp(1.35f), MiniBubble.reserveDp(9f), 0.001f)
    }

    @Test
    fun `가로 길이 배율을 최대로 올려도 알약과 미니 원이 화면 안에 들어간다`() {
        val screen = 368
        for (scale in listOf(0.75f, 1f, 1.25f, 1.35f)) {
            val reserve = MiniBubble.reserveDp(scale)
            val pill = IslandWidth.compactWidthDp(
                contentChars = 12,
                scale = scale,
                screenWidthDp = screen,
                widthScale = 1.8f,
                manualGapDp = 0f,
                reserveDp = reserve,
            )
            val layout = MiniBubble.horizontalLayout(
                pillWidthDp = pill,
                holeCenterInPillDp = pill / 2f,
                scale = scale,
                screenWidthDp = screen,
            )
            assertNotNull("scale=$scale: 미니 원이 그려져야 합니다", layout)
            layout!!
            val contentLeft = screen / 2f - layout.contentWidthDp / 2f + layout.windowShiftDp
            assertTrue("scale=$scale: 왼쪽으로 넘치지 않습니다", contentLeft >= -0.01f)
            assertTrue(
                "scale=$scale: 오른쪽으로 넘치지 않습니다 (${contentLeft + layout.contentWidthDp})",
                contentLeft + layout.contentWidthDp <= screen + 0.01f,
            )
        }
    }

    @Test
    fun `예약 폭을 주지 않으면 예전 폭 계산과 똑같다`() {
        val base = IslandWidth.compactWidthDp(12, 1f, 368, 1.2f, 0f)
        assertEquals(base, IslandWidth.compactWidthDp(12, 1f, 368, 1.2f, 0f, 0f), 0.001f)
        val idle = IslandWidth.idleWidthDp(60f, 60f, 1f, 368, 1.2f, 10f)
        assertEquals(idle, IslandWidth.idleWidthDp(60f, 60f, 1f, 368, 1.2f, 10f, 0f), 0.001f)
    }

    @Test
    fun `예약 폭은 알약 최대 폭만 줄이고 최소 폭은 건드리지 않는다`() {
        // 긴 내용 + 큰 배율 → 예약 폭만큼만 짧아집니다.
        val wide = IslandWidth.compactWidthDp(12, 1f, 368, 1.8f)
        val reserved = IslandWidth.compactWidthDp(12, 1f, 368, 1.8f, 0f, 58f)
        assertEquals(wide - 58f, reserved, 0.01f)
        // 짧은 내용은 화면이 넓으면 예약 폭의 영향을 받지 않습니다.
        assertEquals(
            IslandWidth.compactWidthDp(0, 1f, 673, 1f),
            IslandWidth.compactWidthDp(0, 1f, 673, 1f, 0f, 58f),
            0.01f,
        )
    }

    // ------------------------------------------------------ 옆면 세로 기둥

    @Test
    fun `옆면 기둥 아래 원은 기둥 폭 안에 들어간다`() {
        assertEquals(7f, MiniBubble.verticalGapDp(1f), 0.001f)
        assertEquals(30f, MiniBubble.verticalDiameterDp(1f), 0.001f)
        assertEquals(37f, MiniBubble.verticalExtraHeightDp(1f), 0.001f)
        // 기둥 폭(34dp)보다 원이 작아 가로로 삐져나오지 않습니다.
        assertTrue(MiniBubble.verticalDiameterDp(1f) <= 34f)
        assertTrue(MiniBubble.verticalDiameterDp(1.35f) <= 34f * 1.35f)
    }
}
