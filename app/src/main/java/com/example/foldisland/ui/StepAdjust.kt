package com.example.foldisland.ui

import java.util.Locale
import kotlin.math.roundToInt

/**
 * 설정 화면의 값 조절(슬라이더 드래그·미세 조절 칩) 계산 (v1.5.4).
 *
 * 슬라이더는 소수 그대로 손가락을 따라가고, **저장 단위**로만 반올림해 저장합니다. 정수 값(위치·홀
 * 자리, dp)은 1dp, 배율(크기·가로 길이)은 0.01 단위입니다. 같은 규칙을 칩 버튼과 드래그가 함께
 * 쓰므로 "슬라이더로 맞춘 값"과 "-1 버튼으로 맞춘 값"이 항상 같은 자리에 떨어집니다.
 *
 * 순수 계산이라 화면 없이 단위 테스트(`StepAdjustTest`)로 고정합니다.
 */
object StepAdjust {

    /** 위치·홀 자리 보정의 미세 조절 폭 — `-5 / -1 / +1 / +5` (dp). */
    val DEFAULT_STEPS = listOf(-5f, -1f, 1f, 5f)

    /** 배율(크기·가로 길이)의 미세 조절 폭 — `-0.1 / -0.01 / +0.01 / +0.1`. */
    val FINE_STEPS = listOf(-0.1f, -0.01f, 0.01f, 0.1f)

    /** 정수 dp 값을 쓰는 슬라이더의 저장 단위. */
    const val UNIT_INT = 1f

    /** 배율 슬라이더의 저장 단위. */
    const val UNIT_FINE = 0.01f

    /**
     * [value] 를 [range] 안으로 가두고 [unit] 단위로 반올림합니다.
     *
     * 반올림한 값이 범위를 조금 넘으면(예: 0.01 단위로 올린 끝값) 범위 끝으로 다시 가둡니다 —
     * `1.254 → 1.25`, `-0.004 → 0`.
     */
    fun quantize(value: Float, range: ClosedFloatingPointRange<Float>, unit: Float): Float {
        if (value.isNaN()) return range.start
        val clamped = value.coerceIn(range.start, range.endInclusive)
        if (unit <= 0f) return clamped
        val steps = (clamped / unit).roundToInt()
        return (steps * unit).coerceIn(range.start, range.endInclusive)
    }

    /** [value] 에서 [delta] 만큼 옮긴 값을 같은 규칙으로 가두고 반올림합니다(칩 버튼). */
    fun step(
        value: Float,
        delta: Float,
        range: ClosedFloatingPointRange<Float>,
        unit: Float = UNIT_INT,
    ): Float = quantize(value + delta, range, unit)

    /**
     * 칩에 쓸 짧은 글자 — `-5`, `+1`, `-0.05`, `+0.10` 처럼 부호를 붙이고 소수는 두 자리까지만
     * 보여 줍니다(끝의 0 은 지웁니다).
     */
    fun label(delta: Float): String {
        val text = if (delta == delta.toInt().toFloat()) {
            delta.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", delta).trimEnd('0').trimEnd('.')
        }
        return if (delta > 0f) "+$text" else text
    }
}
