package com.example.foldisland.ui

import kotlin.math.min

/**
 * 알약을 눌러 **펼친 카드**(알림·음악·타이머·내비·상태·전자 앨범)의 가로·세로 크기 계산 (v1.6.6).
 *
 * v1.6.5 까지는 펼친 카드 크기가 `min(376dp × scale, 화면폭 − 16dp)` 가로 ·
 * `(카드별 기본 높이 208~242dp + 답장 칩 34dp) × scale` 세로로 고정이었습니다. v1.6.6 부터는
 * 설정의 **펼침 가로 크기**([widthFactor])·**펼침 세로 크기**([heightFactor]) 배율(0.75×~1.35×,
 * 기본 1.00×)을 각각 곱해 사용자가 슬라이더로 바로 조절합니다.
 *
 * - **기본값 1.00× 는 v1.6.5 와 같은 크기**입니다 — [box] 의 기본 결과가 기존 식과 같아야 합니다.
 * - 화면 밖으로 나가지 않도록 가로는 `화면폭 − 16dp`, 세로는 `화면높이 − 16dp` 를 넘지 않습니다.
 * - 안쪽 글자·아이콘·여백에 쓸 [ExpandedBox.contentScale] 은 **줄인 비율만큼만** 비례해 줄입니다
 *   (`min(1, 실제폭/기본폭, 실제높이/기본높이)`). 그래서 줄여도 내용이 잘리거나 겹치지 않고,
 *   키울 때는 내용 크기는 그대로 두고 카드 여백이 넓어집니다. 화면폭에 막혀 실제로 커지지 못한
 *   경우(예: 커버 화면에서 가로 1.35×)에는 내용 배율도 커지지 않습니다.
 *
 * 순수 계산이라 화면 없이 단위 테스트(`ExpandedSizeTest`)로 고정합니다.
 */
object ExpandedSize {

    /** v1.6.5 펼침 폭 기준(dp, 배율 전) — `IslandView` 가 쓰던 376dp 입니다. */
    const val BASE_WIDTH_DP = 376f

    /** 펼친 카드와 화면 좌우 변 사이에 남기는 여유(dp) — v1.6.5 의 `screenWidthDp − 16` 과 같습니다. */
    const val WIDTH_SCREEN_MARGIN_DP = 16f

    /** 펼친 카드가 아무리 좁은 화면이어도 이 값 아래로는 줄이지 않습니다(v1.6.5 의 `coerceAtLeast(200)`). */
    const val MIN_WIDTH_DP = 200f

    /** 펼친 카드와 화면 위·아래 변 사이에 남기는 여유(dp). */
    const val HEIGHT_SCREEN_MARGIN_DP = 16f

    /** 세로 클램프의 하한(dp) — 아주 낮은 화면에서도 카드가 0 이 되지 않게 합니다. */
    const val MIN_HEIGHT_DP = 120f

    /** 펼침 가로 크기 배율의 허용 범위 — 0.75× ~ 1.35× (기본 1.00×). */
    const val WIDTH_FACTOR_MIN = 0.75f
    const val WIDTH_FACTOR_MAX = 1.35f

    /** 펼침 세로 크기 배율의 허용 범위 — 0.75× ~ 1.35× (기본 1.00×). */
    const val HEIGHT_FACTOR_MIN = 0.75f
    const val HEIGHT_FACTOR_MAX = 1.35f

    /** 두 배율의 기본값 — 1.00× = v1.6.5 펼침 크기. */
    const val DEFAULT_WIDTH_FACTOR = 1f
    const val DEFAULT_HEIGHT_FACTOR = 1f

    /** 저장된 가로 배율이 범위를 벗어나도 0.75~1.35 로 자릅니다(NaN 은 기본 1.00). */
    fun clampWidthFactor(value: Float): Float =
        if (value.isNaN()) DEFAULT_WIDTH_FACTOR else value.coerceIn(WIDTH_FACTOR_MIN, WIDTH_FACTOR_MAX)

    /** 저장된 세로 배율이 범위를 벗어나도 0.75~1.35 로 자릅니다(NaN 은 기본 1.00). */
    fun clampHeightFactor(value: Float): Float =
        if (value.isNaN()) DEFAULT_HEIGHT_FACTOR else value.coerceIn(HEIGHT_FACTOR_MIN, HEIGHT_FACTOR_MAX)

    /** 펼친 카드가 화면 가로 안에 들어가는 최대 폭(dp) — v1.6.5 와 같은 `화면폭 − 16dp` (최소 200dp). */
    fun maxWidthDp(screenWidthDp: Int): Float =
        (screenWidthDp - WIDTH_SCREEN_MARGIN_DP).coerceAtLeast(MIN_WIDTH_DP)

    /** 펼친 카드가 화면 세로 안에 들어가는 최대 높이(dp). */
    fun maxHeightDp(screenHeightDp: Int): Float =
        (screenHeightDp - HEIGHT_SCREEN_MARGIN_DP).coerceAtLeast(MIN_HEIGHT_DP)

    /**
     * 펼친 카드의 실제 가로·세로 크기(dp)와 내용 배율([ExpandedBox.contentScale]).
     *
     * @param baseWidthDp 가로 기준(dp, 배율 전) — [BASE_WIDTH_DP]
     * @param baseHeightDp 세로 기준(dp, 배율 전) — 카드 종류별 기본 높이(208~242dp) + 답장 칩(34dp)
     * @param scale 알약 크기 배율(설정의 `알약 크기 (Scale)`, 0.7~1.35)
     * @param widthFactor 펼침 가로 배율(0.75~1.35, 기본 1)
     * @param heightFactor 펼침 세로 배율(0.75~1.35, 기본 1)
     * @param screenWidthDp 지금 화면 가로(dp)
     * @param screenHeightDp 지금 화면 세로(dp)
     */
    fun box(
        baseWidthDp: Float = BASE_WIDTH_DP,
        baseHeightDp: Float,
        scale: Float,
        widthFactor: Float,
        heightFactor: Float,
        screenWidthDp: Int,
        screenHeightDp: Int,
    ): ExpandedBox {
        val s = IslandWidth.clampScale(scale)
        val wf = clampWidthFactor(widthFactor)
        val hf = clampHeightFactor(heightFactor)
        val baseW = if (baseWidthDp.isNaN() || baseWidthDp <= 0f) BASE_WIDTH_DP else baseWidthDp
        val baseH = if (baseHeightDp.isNaN() || baseHeightDp <= 0f) 0f else baseHeightDp

        val maxW = maxWidthDp(screenWidthDp)
        val maxH = maxHeightDp(screenHeightDp)
        // v1.6.5 기본 크기(1.00×) — 사용자가 줄인 비율을 재는 기준입니다.
        val defaultW = min(baseW * s, maxW)
        val defaultH = min(baseH * s, maxH)
        // 슬라이더 배율을 곱한 뒤 화면 밖으로 나가지 않도록 자릅니다.
        val width = min(baseW * s * wf, maxW).coerceAtLeast(0f)
        val height = min(baseH * s * hf, maxH).coerceAtLeast(0f)

        val wRatio = if (defaultW > 0f) width / defaultW else 1f
        val hRatio = if (defaultH > 0f) height / defaultH else 1f
        // 줄인 쪽이 있으면 그 비율만큼 내용(글자·아이콘·여백)도 함께 줄입니다. 키운 쪽은 1.0 으로 막습니다.
        val contentRatio = min(1f, min(wRatio, hRatio)).coerceAtLeast(0f)
        return ExpandedBox(
            widthDp = width,
            heightDp = height,
            contentScale = s * contentRatio,
            widthRatio = wRatio,
            heightRatio = hRatio,
        )
    }
}

/**
 * 펼친 카드 한 장의 크기 결과 (v1.6.6).
 *
 * - [widthDp] · [heightDp]: 몸통(오버레이 창)에 알려 줄 목표 크기(dp).
 * - [contentScale]: 안쪽 카드 내용에 넘길 배율 — 알약 배율에 "줄인 비율"을 곱한 값입니다.
 * - [widthRatio] · [heightRatio]: v1.6.5 기본 크기 대비 실제 비율(1.0 = 그대로, 화면 클램프 포함).
 */
data class ExpandedBox(
    val widthDp: Float,
    val heightDp: Float,
    val contentScale: Float,
    val widthRatio: Float,
    val heightRatio: Float,
)
