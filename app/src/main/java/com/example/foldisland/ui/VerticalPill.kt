package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode

/**
 * 옆면(LEFT/RIGHT)에 놓이는 **세로 쌓기형 알약**의 크기 계산 (v1.3.4).
 *
 * 가로로 돌린 폴드 커버 화면처럼 카메라 홀이 화면 왼쪽/오른쪽 옆면으로 가면, 알약을 옆면에 붙은
 * 세로 기둥으로 그립니다. 글씨는 회전시키지 않고 **정방향** 그대로 두고, 30dp 카메라 홀 자리를
 * 가운데 비운 채 위아래로 시계·날씨·배터리(평소) 또는 아이콘·제목·시간·배터리(알림 등)를 쌓습니다.
 *
 * ```
 *   ┌──────────┐
 *   │  12:59   │  ← 위: 시계 (+ 진동·비행기·Wi-Fi 미니 아이콘)
 *   ├──────────┤
 *   │  (홀 30) │  ← 가운데: 실제 카메라 홀 자리 (여기는 아무것도 그리지 않음)
 *   ├──────────┤
 *   │   🔊     │  ← 아래: 앨범 썸네일 · 날씨 기온 · 배터리 %(충전 ⚡)
 *   │  ☁️ 8°   │
 *   │  ⚡100%  │
 *   └──────────┘
 * ```
 *
 * 폭 계산은 화면 없이도 검증할 수 있도록 순수 함수로 두었습니다(`VerticalPillTest`).
 * 높이는 내용(제목 줄 수·썸네일 유무)에 따라 달라지므로 Compose 가 실제로 잰 값을
 * `IslandMetrics` 로 돌려주고, 그 값으로 창 세로 위치를 맞춥니다.
 */
object VerticalPill {

    /** 카메라 홀 자리(위아래로 비우는 높이, dp). 가로 알약의 30dp 와 같은 크기입니다. */
    const val GAP_DP = IslandWidth.CAMERA_GAP_DP

    /** 평소(Idle) 기둥 폭 — `12:59`(11.5sp monospace)와 `⚡100%` 가 한 줄로 온전히 들어갑니다. */
    const val IDLE_WIDTH_DP = 58f

    /** 알림·음악·내비 등 Compact 기둥 폭 — 아이콘·앱 이름·제목이 한 줄 더 들어가도록 조금 넓힙니다. */
    const val COMPACT_WIDTH_DP = 68f

    /** 기둥 최대 폭 — 이보다 넓어지면 가로 알약과 다를 바 없어 화면을 가립니다. */
    const val MAX_WIDTH_DP = 96f

    /** 기둥과 화면 변 사이 최소 여유(dp). */
    const val SCREEN_MARGIN_DP = 8f

    /** 기둥 안쪽 좌우 여백(한쪽, dp). */
    const val SIDE_PADDING_DP = 6f

    /** 기둥의 시계 글자 크기(sp) — 가로 알약 Idle(13sp)보다 한 단계 작게 잡아 폭을 지킵니다. */
    const val CLOCK_FONT_SP = 11.5f

    /** 11.5sp monospace SemiBold 한 글자 폭 근사(dp). `12:59` 5글자 ≈ 34.8dp. */
    const val CLOCK_CHAR_DP = 6.95f

    /** 시계가 보여 줄 수 있는 최대 글자 수(`12:59`). */
    const val CLOCK_MAX_CHARS = 5

    /** 배터리 글자 크기(sp·monospace). */
    const val BATTERY_FONT_SP = 10.5f

    /** 10.5sp monospace 한 글자 폭 근사(dp). `100%` 4글자 ≈ 25dp. */
    const val BATTERY_CHAR_DP = 6.3f

    /** 충전 중 ⚡ 아이콘 크기(dp)와 그 뒤 간격(dp). */
    const val BATTERY_BOLT_DP = 10f
    const val BATTERY_BOLT_GAP_DP = 2f

    /** 기둥 폭(dp). 평소는 [IDLE_WIDTH_DP], 카드가 있으면 [COMPACT_WIDTH_DP] 에서 시작합니다. */
    fun widthDp(data: IslandData, scale: Float, screenWidthDp: Int): Float {
        val s = IslandWidth.clampScale(scale)
        val base = if (data.mode == IslandMode.IDLE) IDLE_WIDTH_DP else COMPACT_WIDTH_DP
        val limit = (screenWidthDp - SCREEN_MARGIN_DP).coerceAtLeast(16f)
        val min = minOf(24f * s, limit)
        return (base * s).coerceIn(min, minOf(MAX_WIDTH_DP * s, limit))
    }

    /** 카메라 홀 자리 높이(dp). [scale] 이 커지면 알약 전체와 같은 비율로 커집니다. */
    fun gapHeightDp(scale: Float): Float = GAP_DP * IslandWidth.clampScale(scale)

    /** 시계가 들어갈 수 있는 안쪽 폭(dp). */
    fun clockRoomDp(widthDp: Float, scale: Float): Float =
        widthDp - SIDE_PADDING_DP * 2f * IslandWidth.clampScale(scale)

    /** `12:59` 처럼 [clockChars] 글자 시계가 잘리지 않도록 필요한 최소 폭(dp). */
    fun minimumWidthForClock(clockChars: Int, scale: Float): Float {
        val s = IslandWidth.clampScale(scale)
        val chars = clockChars.coerceIn(1, CLOCK_MAX_CHARS)
        return chars * CLOCK_CHAR_DP * s + SIDE_PADDING_DP * 2f * s
    }

    /** `⚡100%` 처럼 배터리(충전 아이콘 포함)가 잘리지 않도록 필요한 최소 폭(dp). */
    fun minimumWidthForBattery(charging: Boolean, scale: Float): Float {
        val s = IslandWidth.clampScale(scale)
        val text = 4 * BATTERY_CHAR_DP
        val bolt = if (charging) BATTERY_BOLT_DP + BATTERY_BOLT_GAP_DP else 0f
        return (text + bolt) * s + SIDE_PADDING_DP * 2f * s
    }
}
