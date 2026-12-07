package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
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
 * - 두 값 사이는 `animateDpAsState + spring(dampingRatio 0.78, stiffness 380)` 이 부드럽게 오갑니다.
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

    /** 배율은 IdleStatusCompact/Compact 와 같은 범위로 맞춥니다. */
    fun clampScale(scale: Float): Float = scale.coerceIn(0.7f, 1.35f)

    /**
     * Idle(평소) 알약의 가로 폭(dp).
     *
     * @param leftContentDp  시각(+진동·비행기·Wi-Fi 미니 아이콘) 묶음의 실제 폭(dp, 배율 반영)
     * @param rightContentDp 전자 앨범 썸네일 + 날씨 + 배터리 묶음의 실제 폭(dp, 배율 반영)
     */
    fun idleWidthDp(
        leftContentDp: Float,
        rightContentDp: Float,
        scale: Float,
        screenWidthDp: Int,
    ): Float {
        val s = clampScale(scale)
        val fixed = (CAMERA_GAP_DP + IDLE_SIDE_PADDING_DP * 2f) * s + IDLE_SLACK_DP * s
        val raw = max(leftContentDp, 0f) + max(rightContentDp, 0f) + fixed
        val min = IDLE_MIN_DP * s
        val max = (screenWidthDp - 8f).coerceAtLeast(min)
        return raw.coerceIn(min, max)
    }

    /**
     * 알약 안에서 30dp 홀의 중심이 알약 중심에서 얼마나 벗어나는지(dp).
     *
     * Idle 배치(v1.3.3~)는 `[여유 절반] — [왼 내용] — [홀 30dp] — [오른 내용] — [여유 절반]` 이라
     * 좌우 여유가 서로 상쇄되어 홀 위치에 영향을 주지 않습니다. 따라서 좌우 내용 폭 차이만 봅니다.
     * 양수 = 홀이 알약 중심보다 오른쪽.
     */
    fun gapOffsetDp(leftContentDp: Float, rightContentDp: Float, @Suppress("UNUSED_PARAMETER") scale: Float): Float =
        (max(leftContentDp, 0f) - max(rightContentDp, 0f)) / 2f

    /**
     * 홀을 실제 카메라 홀에 맞추기 위해 오버레이 창을 옮길 거리(dp). 양수 = 창을 오른쪽으로.
     *
     * 알약을 화면 가운데(`gravity CENTER_HORIZONTAL`)에 두면, 홀이 알약 중심에서 벗어난 만큼
     * ([gapOffsetDp]) 창을 반대로 옮겨 주면 됩니다.
     */
    fun gapShiftDp(leftContentDp: Float, rightContentDp: Float, scale: Float): Float =
        -gapOffsetDp(leftContentDp, rightContentDp, scale)

    /** 홀을 맞추려고 옮긴 창이 화면 밖으로 나가지 않도록 제한합니다. */
    fun clampGapShiftDp(shiftDp: Float, pillWidthDp: Float, screenWidthDp: Int): Float {
        val room = ((screenWidthDp - pillWidthDp) / 2f).coerceAtLeast(0f)
        return shiftDp.coerceIn(-room, room)
    }

    /**
     * Compact(알림·음악·타이머·내비·블루투스) 알약의 가로 폭(dp).
     *
     * [contentChars] 는 그 카드에서 가장 긴 글자 묶음의 글자 수입니다
     * ([compactContentChars]). 0글자 → 240dp, 12글자 이상 → 296dp.
     */
    fun compactWidthDp(contentChars: Int, scale: Float, screenWidthDp: Int): Float {
        val s = clampScale(scale)
        val chars = contentChars.coerceIn(0, COMPACT_CHAR_CAP)
        val raw = (COMPACT_BASE_DP + chars * COMPACT_CHAR_DP) * s
        val min = COMPACT_BASE_DP * s
        val max = minOf(COMPACT_MAX_DP * s, (screenWidthDp - 16f).coerceAtLeast(min))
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
