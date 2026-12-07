package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.3.2 오버레이 창 폭 동기화 규칙 검증. */
class OverlayWindowPolicyTest {

    @Test
    fun `창은 알약 크기에 맞추는 WRAP_CONTENT 를 쓴다`() {
        assertEquals(-2, OverlayWindowPolicy.WRAP_CONTENT)
    }

    @Test
    fun `알약이 커지면 창도 즉시 넓힌다`() {
        assertEquals(0L, OverlayWindowPolicy.settleDelayMs(previousWidthDp = 157f, newWidthDp = 268f))
    }

    @Test
    fun `알약이 작아지면 애니메이션이 끝난 뒤 창을 줄인다`() {
        assertEquals(
            OverlayWindowPolicy.SHRINK_SETTLE_MS,
            OverlayWindowPolicy.settleDelayMs(previousWidthDp = 268f, newWidthDp = 157f),
        )
        assertTrue(OverlayWindowPolicy.SHRINK_SETTLE_MS >= 300L)
    }

    @Test
    fun `폭이 그대로면 기다리지 않는다`() {
        assertEquals(0L, OverlayWindowPolicy.settleDelayMs(previousWidthDp = 157f, newWidthDp = 157f))
        assertEquals(0L, OverlayWindowPolicy.settleDelayMs(previousWidthDp = 157f, newWidthDp = 157.4f))
    }
}
