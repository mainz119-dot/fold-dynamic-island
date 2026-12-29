package com.example.foldisland.ui

import com.example.foldisland.CAMERA_GAP_OFFSET_LIMIT_DP
import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import com.example.foldisland.clampWidthScale as clampStoredWidthScale
import kotlin.math.abs
import kotlin.math.max

/**
 * 다이나믹 아일랜드 알약의 **동적 가로 폭** 계산 (v1.3.3).
 *
 * 폭 계산은 화면 없이도 검증할 수 있도록 순수 함수만 모았습니다(`IslandWidthTest`).
 *
 * - **Idle(평소)**: 실제로 그릴 글자(시각·날씨·배터리)를 글꼴 그대로 잰 폭 + 가운데 카메라 홀 30dp
 *   + 좌우 여백 + 안전 여유([IDLE_SLACK_DP])를 더해 **홀 양옆에 딱 붙는 타이트 폭**을 냅니다.
 *   (v1.3.1 까지 248~256dp 고정, v1.3.3 에서 시계 끝자리 잘림을 막는 여유를 12dp 로 확대)
 * - **Compact(알림·음악·타이머·내비·블루투스)**: 내용 글자 수에 따라 [COMPACT_BASE_DP] ~ [COMPACT_MAX_DP]
 *   사이에서 늘어납니다. 짧은 알림은 240dp, 긴 알림·곡 제목은 296dp.
 * - 두 값 사이는 스프링으로 오갑니다 — v1.6.2 [IslandMotion]: 펼침 0.55/145, 접힘 0.60/175.
 *
 * v1.3.7 — **가로 길이만** 늘이는 `widthScale`(0.7~1.8)과 **카메라 홀 위치** `manualGapDp`(−40~+40)를
 * 더했습니다. 폭에만 영향을 주므로 세로 두께·글자 크기는 `scale` 그대로입니다.
 */
object IslandWidth {

    /** 커버·메인 화면 가운데의 카메라 홀 자리(dp). 알약은 이만큼 비워 둡니다. */
    const val CAMERA_GAP_DP = 30f

    /** Idle 알약 좌우 여백(한쪽, dp). 모서리 곡률(높이 32dp → 반지름 16dp)만큼 둡니다. */
    const val IDLE_SIDE_PADDING_DP = 16f

    /**
     * 글꼴 측정값과 실제 배치(px 반올림·글꼴 대체·배율)의 차이로 시계 끝자리가 잘리지 않도록
     * 더하는 **전체** 여유(dp). v1.3.3 에서 2dp → 12dp 로 늘렸습니다.
     *
     * 여유는 알약 양 끝의 `Spacer(weight(1f))` 두 개가 반씩(±6dp) 나눠 가지므로
     * 카메라 홀 정렬에는 영향을 주지 않습니다([gapOffsetDp]).
     */
    const val IDLE_SLACK_DP = 12f

    /** Idle 알약 최소 폭 — 글자가 아주 짧아도 알약 모양이 유지되는 하한. */
    const val IDLE_MIN_DP = 112f

    /** Compact 알약의 기본(짧은 내용) 폭. */
    const val COMPACT_BASE_DP = 240f

    /** Compact 알약의 최대 폭(긴 알림·곡 제목). */
    const val COMPACT_MAX_DP = 296f

    /** Compact 알약이 내용 글자 수에 따라 늘어나는 비율(dp/글자). 12글자에서 최대 폭에 닿습니다. */
    const val COMPACT_CHAR_DP = 4.6667f

    /** 폭을 늘리는 글자 수의 상한(이 이상은 말줄임 `...` 로 줄입니다). */
    private const val COMPACT_CHAR_CAP = 12

    /** `카메라 홀 위치` 슬라이더가 움직일 수 있는 범위(±dp, v1.3.7). */
    const val GAP_OFFSET_LIMIT_DP = CAMERA_GAP_OFFSET_LIMIT_DP

    /** 가로 알약과 화면 변 사이에 남기는 여유(dp, 한쪽, v1.5.5). */
    const val HORIZONTAL_SCREEN_MARGIN_DP = 4f

    /**
     * 가로 길이를 아무리 줄여도 알약이 이만큼은 보이도록 두는 하한(dp, v1.5.5).
     *
     * 화면 끝으로 X 를 크게 옮겨 둔 경우 폭을 줄이는 것만으로는 홀을 제자리에 둘 수 없으므로,
     * 그때는 예전처럼 화면 폭까지만 제한하고 홀 자리를 양보합니다.
     */
    const val HORIZONTAL_MIN_FIT_DP = 120f

    /** 가로 길이 배율을 0.7~1.8 로 자릅니다 (v1.3.7). */
    fun clampWidthScale(widthScale: Float): Float = clampStoredWidthScale(widthScale)

    /** `카메라 홀 위치` 를 ±40dp 로 자릅니다 (v1.3.7). */
    fun clampManualGapDp(manualGapDp: Float): Float = if (manualGapDp.isNaN()) {
        0f
    } else {
        manualGapDp.coerceIn(-GAP_OFFSET_LIMIT_DP.toFloat(), GAP_OFFSET_LIMIT_DP.toFloat())
    }

    /**
     * 홀을 옮길 때 알약 안에 덧붙이는 빈 자리(dp, v1.3.7).
     *
     * 홀을 오른쪽으로 `d` 만큼 옮긴다는 것은 **왼쪽 내용과 홀 사이**에 `2d` 를 넣는 것입니다
     * (`[여유] — [왼 내용] — [+2d] — [홀] — [오른 내용] — [여유]`). 홀 중심은 알약 중심에서 정확히
     * `d` 만큼 오른쪽으로 가고, 알약 폭도 `2d` 만큼 늘어나 오른쪽 끝(배터리)은 제자리에 남습니다.
     * 음수면 홀 오른쪽에 `2|d|` 를 넣어 왼쪽 끝이 제자리에 남습니다.
     */
    fun gapHoleSpacerDp(manualGapDp: Float): Float = 2f * abs(clampManualGapDp(manualGapDp))

    /** 배율은 IdleStatusCompact/Compact 와 같은 범위로 맞춥니다. */
    fun clampScale(scale: Float): Float = scale.coerceIn(0.7f, 1.35f)

    /**
     * Idle 알약이 **내용을 하나도 자르지 않고** 담기 위한 최소 폭(dp) (v1.6.6).
     *
     * `[좌우 여백 16dp × 2] + [카메라 홀 30dp] + [왼쪽 내용] + [오른쪽 내용] + [사용자가 옮긴 홀 자리 2|d|]`.
     * [IDLE_SLACK_DP] 여유와 `widthScale` 은 들어가지 않습니다 — 여유가 0이어도 실제로 그린 글자·아이콘이
     * 카메라 홀 여백이나 알약 끝에 걸리지 않는 선입니다.
     *
     * v1.6.5 까지는 `widthScale`(0.7~1.8)을 내용 추정 폭에도 곱해서 `widthScale < 1` 이면 알약이 실제
     * 내용보다 좁아졌고, 커버 화면에서 `17:47 + 무음 + 와이파이 꺼짐` 처럼 아이콘이 겹치면 오른쪽 아이콘과
     * 배터리 % 가 잘렸습니다(실기기 제보). v1.6.6 부터는 [idleWidthDp] 가 이 값을 폭의 하한으로 지킵니다.
     */
    fun idleContentFloorDp(
        leftContentDp: Float,
        rightContentDp: Float,
        scale: Float,
        manualGapDp: Float = 0f,
    ): Float {
        val s = clampScale(scale)
        val fixed = (CAMERA_GAP_DP + IDLE_SIDE_PADDING_DP * 2f) * s
        return max(leftContentDp, 0f) + max(rightContentDp, 0f) + fixed + gapHoleSpacerDp(manualGapDp)
    }

    /**
     * Idle(평소) 알약의 가로 폭(dp).
     *
     * @param leftContentDp  시각(+진동·비행기·Wi-Fi 미니 아이콘) 묶음의 실제 폭(dp, 배율 반영)
     * @param rightContentDp 전자 앨범 썸네일 + 날씨 + 배터리 묶음의 실제 폭(dp, 배율 반영)
     * @param widthScale 가로 길이만 늘이는 배율(v1.3.7, 0.7~1.8). 세로 두께에는 영향을 주지 않습니다.
     * @param manualGapDp 알약 안 카메라 홀 자리를 옮길 거리(dp, v1.3.7). 홀을 옮긴 만큼(2×) 폭도 늘려
     *   반대쪽 내용이 잘리지 않게 합니다([gapHoleSpacerDp]).
     * @param reserveDp 알약 오른쪽에 비워 둘 자리(dp, v1.3.8). 분리형 미니 원이 떠 있을 때
     *   그만큼 화면 폭을 덜 쓰게 해, 알약 + 간격 + 미니 원이 화면 밖으로 나가지 않습니다.
     */
    fun idleWidthDp(
        leftContentDp: Float,
        rightContentDp: Float,
        scale: Float,
        screenWidthDp: Int,
        widthScale: Float = 1f,
        manualGapDp: Float = 0f,
        reserveDp: Float = 0f,
    ): Float {
        val s = clampScale(scale)
        val w = clampWidthScale(widthScale)
        val fixed = (CAMERA_GAP_DP + IDLE_SIDE_PADDING_DP * 2f) * s + IDLE_SLACK_DP * s
        val raw = (max(leftContentDp, 0f) + max(rightContentDp, 0f) + fixed) * w +
            gapHoleSpacerDp(manualGapDp)
        // 가로 배율을 크게 줘도 화면 폭(좌우 4dp)을 넘지 않습니다.
        // v1.3.8: 미니 원 자리를 미리 빼 두어 둘이 함께 화면에 들어갑니다.
        val max = (screenWidthDp - 8f - max(reserveDp, 0f)).coerceAtLeast(1f)
        val min = minOf(IDLE_MIN_DP * s * w, max)
        // v1.6.6: `widthScale < 1` 이나 내용 추정이 조금 작게 나와도 실제 내용보다 좁아지지 않게
        // [idleContentFloorDp] 를 하한으로 지킵니다(아이콘·배터리 % 잘림 방지). 화면 폭은 넘지 않습니다.
        val floor = idleContentFloorDp(leftContentDp, rightContentDp, scale, manualGapDp)
        return maxOf(raw.coerceIn(min, max), floor).coerceAtMost(max)
    }

    /**
     * 알약 안에서 30dp 홀의 중심이 알약 중심에서 얼마나 벗어나는지(dp).
     *
     * Idle 배치(v1.3.3~)는 `[여유 절반] — [왼 내용] — [홀 30dp] — [오른 내용] — [여유 절반]` 이라
     * 좌우 여유가 서로 상쇄되어 홀 위치에 영향을 주지 않습니다. 따라서 좌우 내용 폭 차이만 봅니다.
     * 양수 = 홀이 알약 중심보다 오른쪽.
     *
     * `manualGapDp`(v1.3.7)는 사용자가 고른 `카메라 홀 위치` 로, 그대로 더해집니다(양수 = 오른쪽).
     */
    fun gapOffsetDp(
        leftContentDp: Float,
        rightContentDp: Float,
        @Suppress("UNUSED_PARAMETER") scale: Float,
        manualGapDp: Float = 0f,
    ): Float = (max(leftContentDp, 0f) - max(rightContentDp, 0f)) / 2f + clampManualGapDp(manualGapDp)

    /**
     * 홀을 실제 카메라 홀에 맞추기 위해 오버레이 창을 옮길 거리(dp). 양수 = 창을 오른쪽으로.
     *
     * 알약을 화면 가운데(`gravity CENTER_HORIZONTAL`)에 두면, 홀이 알약 중심에서 벗어난 만큼
     * ([gapOffsetDp]) 창을 반대로 옮겨 주면 됩니다.
     */
    fun gapShiftDp(
        leftContentDp: Float,
        rightContentDp: Float,
        scale: Float,
        manualGapDp: Float = 0f,
    ): Float = -gapOffsetDp(leftContentDp, rightContentDp, scale, manualGapDp)

    /**
     * 홀을 맞추려고 옮긴 창이 화면 밖으로 나가지 않도록 제한합니다.
     *
     * v1.5.5 부터 `IslandView` 는 이 함수로 **창 이동을 줄이지 않습니다** — 이동을 줄이면 홀이 실제
     * 카메라에서 함께 밀려 "가로 길이를 바꾸면 가로 위치(홀)도 같이 움직이는" 증상이 났기 때문입니다.
     * 대신 [maxPillWidthForHoleDp] 로 **알약 폭을 줄여** 창이 화면 안에 들어오게 합니다. 이 함수는
     * 값 계산 자체를 검증하려고 남겨 둡니다.
     */
    fun clampGapShiftDp(shiftDp: Float, pillWidthDp: Float, screenWidthDp: Int): Float {
        val room = ((screenWidthDp - pillWidthDp) / 2f).coerceAtLeast(0f)
        return shiftDp.coerceIn(-room, room)
    }

    /**
     * 알약 안 30dp 홀의 중심을 **화면 제자리**에 두면서 알약이 화면을 넘지 않는 최대 가로 폭(dp) (v1.5.5).
     *
     * 창은 `Gravity.CENTER_HORIZONTAL` 이고 창의 x 는 `X 보정 − 홀 어긋남`([windowXDp])입니다.
     * 알약 왼쪽 끝 = `화면가운데 − 폭/2 + x`, 오른쪽 끝 = `화면가운데 + 폭/2 + x` 이므로 화면 안에
     * 들어가려면 `폭 ≤ 화면 − 2×여유 − 2×|x|` 입니다. 이 값을 넘으면 창이 화면 밖으로 나가
     * 시스템이 창을 밀어 넣으면서 **홀까지 함께 밀립니다** — 그래서 폭을 여기서 멈춥니다.
     *
     * @param screenWidthDp 지금 화면 폭(dp)
     * @param windowXDp 창의 x(= `offsetX − 홀 중심 어긋남`)
     * @param marginDp 화면 변 여유(dp, 한쪽)
     * @param minimumDp 이보다 좁아져야 한다면 화면 폭 제한만 적용합니다(화면 끝으로 옮긴 극단값 보호)
     */
    fun maxPillWidthForHoleDp(
        screenWidthDp: Int,
        windowXDp: Float,
        marginDp: Float = HORIZONTAL_SCREEN_MARGIN_DP,
        minimumDp: Float = HORIZONTAL_MIN_FIT_DP,
    ): Float {
        if (screenWidthDp <= 0) return 0f
        val screen = screenWidthDp.toFloat()
        val plain = (screen - 2f * marginDp).coerceAtLeast(1f)
        val fitted = plain - 2f * abs(if (windowXDp.isNaN()) 0f else windowXDp)
        return if (fitted >= minimumDp) fitted else plain
    }

    /**
     * 지금 배치에서 알약 안 30dp 홀 중심이 실제로 앉는 **화면 X**(dp).
     *
     * `가로 위치 X` 를 맞춘 뒤 가로 길이(`widthScale`)를 움직여도 이 값이 **1px 도 변하지 않아야** 합니다
     * — v1.5.5 의 핵심 약속입니다(`IslandWidthTest` 가 0.7~1.8 전 구간에서 확인).
     *
     * @param windowXDp 창의 x(= `offsetX + 창 보정값`)
     * @param pillHoleCenterDp 알약 안 홀 중심(창 왼쪽 끝 기준 dp) — 보통 `폭/2 − 창 보정값`
     */
    fun holeScreenXDp(
        screenWidthDp: Int,
        windowXDp: Float,
        pillWidthDp: Float,
        pillHoleCenterDp: Float,
    ): Float = (screenWidthDp - pillWidthDp) / 2f + windowXDp + pillHoleCenterDp

    /**
     * Compact(알림·음악·타이머·내비·블루투스) 알약의 가로 폭(dp).
     *
     * [contentChars] 는 그 카드에서 가장 긴 글자 묶음의 글자 수입니다
     * ([compactContentChars]). 0글자 → 240dp, 12글자 이상 → 296dp.
     *
     * `widthScale`(v1.3.7)은 가로 폭에만 곱해지고, `manualGapDp` 는 홀을 옮긴 만큼(2×) 폭을 늘립니다.
     * `reserveDp`(v1.3.8)는 알약 오른쪽에 비워 둘 미니 원 자리입니다.
     */
    fun compactWidthDp(
        contentChars: Int,
        scale: Float,
        screenWidthDp: Int,
        widthScale: Float = 1f,
        manualGapDp: Float = 0f,
        reserveDp: Float = 0f,
    ): Float {
        val s = clampScale(scale)
        val w = clampWidthScale(widthScale)
        val chars = contentChars.coerceIn(0, COMPACT_CHAR_CAP)
        val raw = (COMPACT_BASE_DP + chars * COMPACT_CHAR_DP) * s * w +
            gapHoleSpacerDp(manualGapDp)
        // 가로 배율을 크게 줘도 화면 폭(좌우 8dp)을 넘지 않습니다(v1.3.7).
        // v1.3.8: 미니 원 자리를 함께 빼 두어 알약 + 원이 화면에 들어갑니다.
        val max = minOf(
            COMPACT_MAX_DP * s * w,
            (screenWidthDp - 16f - max(reserveDp, 0f)).coerceAtLeast(1f),
        )
        val min = minOf(COMPACT_BASE_DP * s * w, max)
        return raw.coerceIn(min, max)
    }

    /**
     * Compact 카드에서 폭을 결정하는 글자 수 — 알약 양쪽에 실제로 그려지는 글자 중 긴 쪽.
     * (`CompactLeading` / `CompactRight` 가 그리는 문자열과 같은 규칙)
     */
    fun compactContentChars(data: IslandData): Int = when (data.mode) {
        IslandMode.MUSIC -> data.title.substringBefore(" (").length
        IslandMode.NOTIFICATION -> max(data.title.length, data.appLabel.length)
        IslandMode.LIVE -> max(
            data.etaText.length + data.destination.length,
            data.appLabel.length,
        )
        IslandMode.BLUETOOTH -> max(
            data.title.length,
            if (data.batteryPercent >= 0) 4 else data.subtitle.length,
        )
        IslandMode.TIMER -> 5
        IslandMode.CHARGING -> 0
        IslandMode.ALBUM -> 8
        IslandMode.IDLE -> 0
    }
}
