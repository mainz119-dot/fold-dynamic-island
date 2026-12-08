package com.example.foldisland.ui

import com.example.foldisland.CutoutSide

/**
 * 옆면에 붙는 **90° 회전 알약**의 크기 계산 (v1.3.5).
 *
 * v1.3.4 의 세로 기둥(`VerticalPill`)은 글씨를 정방향으로 둔 채 내용을 위아래로 **쌓아서**, 폭이
 * 시계·날씨·배터리가 한 줄로 들어가는 58~68dp 까지 뚱뚱해졌습니다. 카톡 사이드바처럼 화면 옆면에
 * 붙은 UI 를 그만큼 가렸습니다.
 *
 * v1.3.5 부터는 가로 알약(`IdleStatusCompact`·`CompactStatusContent`)을 **통째로 90° 돌려 세워**
 * 옆면에 붙입니다. 회전은 가로·세로를 맞바꾸므로 폭은 **가로 알약의 높이 그대로 32dp**(Compact
 * 36dp), 길이는 가로 알약의 폭(내용만큼, 최대 296dp)이 됩니다. 글씨는 돌아가지만 한 줄로 이어져
 * 읽히고, 알약이 차지하는 옆면 폭이 v1.3.4 의 절반 수준으로 줄어 화면을 덜 가립니다.
 *
 * ```
 *   가로 알약 (회전 전)                90° 회전 후 옆면 알약
 *   ┌──────────────────────────┐      ┌──┐
 *   │ 12:59      (홀 30)  ☁️8° │  →   │  │ ← 폭 32dp (가로 알약 높이)
 *   └──────────────────────────┘      │  │   길이 = 가로 알약 폭
 *                                     └──┘
 * ```
 *
 * 회전은 Compose `Layout` + `graphicsLayer { rotationZ }` 로 하고(회전 전 내용은 가로 알약 그대로
 * 잰 크기), 그 결과 상자의 폭·높이와 30dp 카메라 홀의 위치만 순수 함수로 뽑아 둡니다. 그래야 기기
 * 없이 단위 테스트로 "폭이 정말 32dp 인가 / 홀이 컷아웃 중심에 오는가"를 고정할 수 있습니다.
 */
object RotatedPill {

    /** 옆면 알약과 화면 위아래 변 사이 최소 여유(dp). */
    const val SCREEN_MARGIN_DP = 8f

    /** 90° 회전 알약을 그릴 수 있는 최소 길이(dp). 이보다 짧으면 v1.3.4 쌓기형으로 대체합니다. */
    const val MIN_HEIGHT_DP = 120f

    /** 홀(카메라 자리)은 회전 전 가로 알약의 가운데 30dp 입니다. */
    const val CAMERA_GAP_DP = IslandWidth.CAMERA_GAP_DP

    /**
     * 옆면에 붙일 때 돌릴 각도(도, 시계 방향이 +).
     *
     * - [CutoutSide.LEFT] → `+90f`: 글자가 위에서 아래로 읽힙니다(고개를 오른쪽으로 기울임).
     * - [CutoutSide.RIGHT] → `-90f`: 거울처럼 반대 방향으로 돌려, 두 경우 모두 알약이 화면 변 쪽으로
     *   눕습니다.
     * - 그 외(위/아래·없음)에는 옆면 알약을 쓰지 않으므로 값은 의미가 없고 `+90f` 를 돌려줍니다.
     */
    fun rotationFor(side: CutoutSide): Float = if (side == CutoutSide.RIGHT) -90f else 90f

    /**
     * 회전 후 **폭**(dp) = 회전 전 가로 알약의 **높이**.
     *
     * 평소(Idle) 32dp, Compact 36dp — 세로 모드 알약 높이와 같은 값이라 옆면에서도 날씬합니다.
     */
    fun widthDp(contentHeightDp: Float): Float =
        contentHeightDp.coerceIn(1f, 96f)

    /** 화면 위아래로 넘치지 않게 자른 **회전 전 가로 알약 폭**(dp). */
    fun contentWidthDp(contentWidthDp: Float, screenHeightDp: Int): Float {
        val limit = (screenHeightDp - SCREEN_MARGIN_DP * 2f).coerceAtLeast(1f)
        return contentWidthDp.coerceIn(1f, limit)
    }

    /** 회전 후 **길이**(dp) = (화면에 맞게 자른) 회전 전 가로 알약 폭. */
    fun heightDp(contentWidthDp: Float, screenHeightDp: Int): Float =
        contentWidthDp(contentWidthDp, screenHeightDp)

    /**
     * 이 화면 높이에서 90° 회전 알약을 그릴 수 있는지.
     *
     * 너무 낮은 화면(예: 위아래로 아주 짧은 멀티윈도우)에서는 회전 알약이 내용을 다 담지 못하므로,
     * 그때는 v1.3.4 쌓기형(`VerticalPill`)으로 대체합니다.
     */
    fun canRotate(contentWidthDp: Float, screenHeightDp: Int): Boolean {
        if (screenHeightDp <= 0) return false
        val limit = screenHeightDp - SCREEN_MARGIN_DP * 2f
        if (limit < MIN_HEIGHT_DP) return false
        return contentWidthDp(contentWidthDp, screenHeightDp) >= MIN_HEIGHT_DP
    }

    /** 회전 후 30dp 홀의 가로 중심(dp). 회전해도 홀은 알약 폭의 가운데입니다. */
    fun gapCenterXDp(rotatedWidthDp: Float): Float = rotatedWidthDp / 2f

    /**
     * 회전 후 30dp 홀의 세로 중심(dp, 알약 위쪽 기준).
     *
     * 회전 전 가로 알약에서 홀은 알약 가운데에서 [gapOffsetDp] 만큼 치우쳐 있었습니다
     * ([IslandWidth.gapOffsetDp] — Idle 은 좌우 내용 폭이 달라 가운데가 아님). 90° 돌리면 그 가로
     * 치우침이 세로 치우침으로 바뀝니다.
     *
     * - `+90f`: 회전 전 +x 가 +y 로 가므로 `길이/2 + gapOffset`
     * - `-90f`: 회전 전 +x 가 -y 로 가므로 `길이/2 - gapOffset`
     */
    fun gapCenterYDp(rotatedHeightDp: Float, gapOffsetDp: Float, rotationZ: Float): Float =
        if (rotationZ >= 0f) {
            rotatedHeightDp / 2f + gapOffsetDp
        } else {
            rotatedHeightDp / 2f - gapOffsetDp
        }

    /**
     * 회전 전 내용을 놓을 자리(px, 회전 후 상자 기준).
     *
     * `graphicsLayer` 는 기본적으로 **자기 중심**을 축으로 돌기 때문에, 회전 후 상자
     * (`rotatedWidthPx` × `rotatedHeightPx`) 가운데에 회전 전 내용(`rotatedHeightPx` × `rotatedWidthPx`)
     * 중심이 오도록 옮겨 놓습니다. 그래야 90° 회전 결과가 상자를 정확히 채웁니다.
     */
    fun contentOffsetPx(rotatedWidthPx: Int, rotatedHeightPx: Int): Pair<Int, Int> =
        (rotatedWidthPx - rotatedHeightPx) / 2 to (rotatedHeightPx - rotatedWidthPx) / 2
}
