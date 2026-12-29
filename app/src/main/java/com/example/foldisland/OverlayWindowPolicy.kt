package com.example.foldisland

import com.example.foldisland.ui.IslandMotion

/**
 * 오버레이 창(`WindowManager.LayoutParams`) 폭 정책 (v1.3.2).
 *
 * 알약이 알림·음악으로 늘어났다가 다시 작아질 때, 창(터치 영역)이 알약보다 넓게 남아 있으면
 * 그 투명한 여백이 아래 앱의 상단 버튼(뒤로가기·검색·메뉴) 터치를 가로막습니다.
 *
 * 그래서 창은 항상 `WRAP_CONTENT` 로 **알약과 정확히 같은 크기**를 유지하고(투명 여백 0),
 * 폭이 바뀐 뒤에는 [settleDelayMs] 시점에 한 번 더 창 크기를 다시 계산시켜 터치 영역을 맞춥니다.
 */
object OverlayWindowPolicy {

    /**
     * 접힘 스프링(dampingRatio 0.60 / stiffness 300, v1.6.1)이 멈춘다고 보는 시점.
     * [IslandMotion.COLLAPSE_SETTLE_MS] 와 같은 값입니다(진폭이 0.5dp 아래로 내려오는 약 577ms 뒤, 590ms).
     */
    const val SHRINK_SETTLE_MS = IslandMotion.COLLAPSE_SETTLE_MS

    /** `WindowManager.LayoutParams.WRAP_CONTENT` 와 같은 값 — 창을 내용 크기에 맞춥니다. */
    const val WRAP_CONTENT = -2

    /**
     * 알약 폭이 [previousWidthDp] → [newWidthDp] 로 바뀔 때 창 크기를 다시 맞출 시점(ms).
     *
     * - 커지거나 같으면 **0ms(즉시)**: 늘어나는 알약이 창 밖으로 잘리지 않게 창이 먼저 넓어져야 합니다.
     * - 작아지면 **[SHRINK_SETTLE_MS]**: 줄어드는 동안에는 창을 그대로 두고, 애니메이션이 끝난 뒤
     *   창(=터치 영역)을 실제 작은 알약 폭으로 맞춥니다.
     */
    fun settleDelayMs(previousWidthDp: Float, newWidthDp: Float): Long =
        if (newWidthDp >= previousWidthDp - 0.5f) 0L else SHRINK_SETTLE_MS
}
