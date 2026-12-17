package com.example.foldisland.ui

import com.example.foldisland.CAMERA_GAP_OFFSET_LIMIT_DP
import com.example.foldisland.MAIN_ROTATION_EDGE_LIMIT_DP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.4 — 설정 화면 값 조절(슬라이더 드래그·`-5 / -1 / +1 / +5` 칩)의 계산.
 *
 * 실기기 제보("조절하는 칸이 생기긴 했는데 움직이질 않아")에 대응해 슬라이더를 직접 그리게 되면서,
 * 드래그와 칩이 **같은 규칙**으로 값을 만들도록 순수 계산을 따로 두었습니다. 이 테스트는 칩이
 * 1dp 씩 정확히 움직이고 한계에서 멈추며, 배율 슬라이더는 0.01 단위로만 저장되는지 고정합니다.
 */
class StepAdjustTest {

    private val gapRange = -CAMERA_GAP_OFFSET_LIMIT_DP.toFloat()..CAMERA_GAP_OFFSET_LIMIT_DP.toFloat()
    private val edgeRange = -MAIN_ROTATION_EDGE_LIMIT_DP.toFloat()..MAIN_ROTATION_EDGE_LIMIT_DP.toFloat()

    @Test
    fun `+1 칩은 정확히 1dp 씩 옮긴다`() {
        assertEquals(-12f, StepAdjust.step(-13f, 1f, gapRange), 0.0001f)
        assertEquals(-29f, StepAdjust.step(-30f, 1f, gapRange), 0.0001f)
        assertEquals(0f, StepAdjust.step(-1f, 1f, gapRange), 0.0001f)
    }

    @Test
    fun `+5 와 -5 칩은 5dp 씩 옮긴다`() {
        assertEquals(5f, StepAdjust.step(0f, 5f, edgeRange), 0.0001f)
        assertEquals(-15f, StepAdjust.step(-10f, -5f, edgeRange), 0.0001f)
    }

    @Test
    fun `한계에서는 더 가지 않고 한계에 멈춘다`() {
        assertEquals(40f, StepAdjust.step(38f, 5f, gapRange), 0.0001f)
        assertEquals(-40f, StepAdjust.step(-38f, -5f, gapRange), 0.0001f)
        assertEquals(40f, StepAdjust.step(40f, 1f, gapRange), 0.0001f)
    }

    @Test
    fun `드래그 값은 정수 dp 로 반올림해 저장한다`() {
        // 0.3dp 같은 움직임은 0dp 로 — 같은 정수면 설정을 다시 저장하지 않아도 됩니다.
        assertEquals(0f, StepAdjust.quantize(0.3f, gapRange, StepAdjust.UNIT_INT), 0.0001f)
        assertEquals(1f, StepAdjust.quantize(0.6f, gapRange, StepAdjust.UNIT_INT), 0.0001f)
        assertEquals(-3f, StepAdjust.quantize(-3.4f, gapRange, StepAdjust.UNIT_INT), 0.0001f)
    }

    @Test
    fun `배율 슬라이더는 0_01 단위로만 저장한다`() {
        val scaleRange = 0.75f..1.25f
        assertEquals(1.03f, StepAdjust.quantize(1.0312f, scaleRange, StepAdjust.UNIT_FINE), 0.0001f)
        assertEquals(0.75f, StepAdjust.quantize(0.7001f, scaleRange, StepAdjust.UNIT_FINE), 0.0001f)
        assertEquals(1.25f, StepAdjust.quantize(1.2549f, scaleRange, StepAdjust.UNIT_FINE), 0.0001f)
        // 칩은 0.01 씩 정확히 움직입니다.
        assertEquals(1.01f, StepAdjust.step(1.00f, 0.01f, scaleRange, StepAdjust.UNIT_FINE), 0.0001f)
    }

    @Test
    fun `칩 글자는 부호와 함께 짧게 쓴다`() {
        assertEquals("-5", StepAdjust.label(-5f))
        assertEquals("-1", StepAdjust.label(-1f))
        assertEquals("+1", StepAdjust.label(1f))
        assertEquals("+5", StepAdjust.label(5f))
        assertEquals("-0.1", StepAdjust.label(-0.1f))
        assertEquals("+0.01", StepAdjust.label(0.01f))
        assertEquals("+0.1", StepAdjust.label(0.1f))
    }

    @Test
    fun `기본 칩 묶음은 위치용과 배율용 두 가지다`() {
        assertEquals(listOf(-5f, -1f, 1f, 5f), StepAdjust.DEFAULT_STEPS)
        assertEquals(listOf(-0.1f, -0.01f, 0.01f, 0.1f), StepAdjust.FINE_STEPS)
        assertTrue(StepAdjust.DEFAULT_STEPS.contains(-1f) && StepAdjust.DEFAULT_STEPS.contains(1f))
    }
}
