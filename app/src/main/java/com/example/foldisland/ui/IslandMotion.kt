package com.example.foldisland.ui

import kotlin.math.min

/**
 * 다이나믹 아일랜드의 **움직임 한 곳** (v1.3.9 → v1.4.1).
 *
 * 알약이 알림 카드·앱 서랍으로 커지고 접힐 때 쓰는 스프링·페이드 값과, 꾹 눌러 여는 **앱 서랍**의
 * 크기를 같은 값으로 맞추기 위해 모았습니다. 화면 없이 검증할 수 있도록 순수 값·순수 함수만 둡니다
 * (`IslandMotionTest`).
 *
 * ## v1.4.1 — 서랍을 카드와 **같은 몸통**으로
 * v1.3.9·v1.4.0 은 서랍을 알약 **아래 별도 패널**로 붙였습니다
 * (`AnimatedVisibility(visible = drawerOpen, enter = expandVertically, exit = shrinkVertically)`).
 * 그 패널은 알약과 **다른 애니메이션**으로 자기 높이·폭·곡률을 따로 움직였고, 알약 높이에 더해져
 * 오버레이 창(`WRAP_CONTENT`)의 높이를 또 한 번 흔들었습니다 — 실기기에서 "위아래로 엄청 튀고
 * 잔상이 생긴다"는 피드백이 v1.4.0 에서도 그대로였던 이유입니다.
 *
 * v1.4.1 은 서랍을 **없애고** 서랍 상태를 카드와 똑같이 만듭니다:
 * - 몸통(`IslandView` 의 알약 `Box`) 하나가 `targetWidth`·`targetHeight`·`targetRadius` 로 자라고,
 *   그 안에서 `CollapsedPillContent` ↔ `DrawerContent` 가 카드처럼 `fadeIn(220, delay 80)`/`fadeOut(80)`
 *   으로 전환됩니다([CONTENT_FADE_IN_MS]·[CONTENT_FADE_IN_DELAY_MS]·[CONTENT_FADE_OUT_MS]).
 * - 높이는 **다 열린 서랍 내용의 실제 높이**([drawerBodyHeightDp])이고, 폭은 [drawerFullWidthDp] 입니다.
 * - 창에는 목표 크기만 알려 주어 자라는 동안 창을 다시 잡지 않습니다(카드와 같은 규칙).
 */
object IslandMotion {

    // ---------------------------------------------------------- 알약 = 카드 = 서랍 공통
    /** 알약·카드·서랍이 함께 쓰는 스프링 감쇠비. 끝에서 덜 튀고 부드럽게 앉습니다. */
    const val SPRING_DAMPING_RATIO = 0.78f

    /** 알약·카드·서랍이 함께 쓰는 스프링 강성. 반응이 빠르고 약 300ms 안에 끝납니다. */
    const val SPRING_STIFFNESS = 380f

    /** 펼친 내용이 나타나는 시간(ms). */
    const val CONTENT_FADE_IN_MS = 220

    /** 펼친 내용이 크기 애니메이션을 따라가며 늦게 나타나는 시간(ms). */
    const val CONTENT_FADE_IN_DELAY_MS = 80

    /** 펼친 내용이 사라지는 시간(ms) — 접을 때는 빠르게 빠집니다. */
    const val CONTENT_FADE_OUT_MS = 80

    /** 접힌 알약 내용이 나타나는 시간(ms). */
    const val COLLAPSED_FADE_IN_MS = 160

    /** 접힌 알약 내용이 사라지는 시간(ms). */
    const val COLLAPSED_FADE_OUT_MS = 90

    // ---------------------------------------------------------------- 앱 서랍 크기
    /** 서랍이 다 열렸을 때의 최대 폭(dp, 배율 전). */
    const val DRAWER_MAX_WIDTH_DP = 288f

    /** 화면이 좁거나 알약이 가장자리에 있어도 유지하는 최소 폭(dp, 배율 전). */
    const val DRAWER_MIN_WIDTH_DP = 200f

    /** 서랍과 화면 변 사이 여유(dp, 한쪽). */
    const val DRAWER_SCREEN_MARGIN_DP = 8f

    /** 알약과 서랍 내용 사이 간격(dp) — 알약이 있던 자리(카메라 홀)를 비우는 여백의 일부입니다. */
    const val DRAWER_PILL_GAP_DP = 6f

    /** 다 열린 서랍의 모서리 곡률(dp, 배율 전). */
    const val DRAWER_CORNER_RADIUS_DP = 22f

    /**
     * 다 열린 서랍의 폭(dp).
     *
     * 서랍은 **알약 중심**을 그대로 쓰므로 알약 아래 가운데에서 좌우로 함께 자랍니다. 창은 화면
     * 가운데 정렬이라 알약은 한 픽셀도 움직이지 않습니다. 다만 알약을 화면 가장자리로 옮겨 두었다면
     * (`가로 위치 X` 보정) 그쪽 자리가 모자라므로, 남은 자리의 두 배까지만 넓혀 서랍이 화면 밖으로
     * 나가지 않게 합니다.
     *
     * @param scale 알약 배율(0.7~1.35)
     * @param screenWidthDp 화면 폭(dp)
     * @param pillCenterXOnScreenDp 알약 중심이 놓이는 화면 X 좌표(dp) — `화면폭/2 + X보정 + 홀보정`
     */
    fun drawerFullWidthDp(
        scale: Float,
        screenWidthDp: Int,
        pillCenterXOnScreenDp: Float,
    ): Float {
        if (screenWidthDp <= 0) return 0f
        val s = IslandWidth.clampScale(scale)
        val screen = screenWidthDp.toFloat()
        val margin = DRAWER_SCREEN_MARGIN_DP
        val center = if (pillCenterXOnScreenDp.isNaN()) {
            screen / 2f
        } else {
            pillCenterXOnScreenDp.coerceIn(0f, screen)
        }
        val widest = min(DRAWER_MAX_WIDTH_DP * s, screen - 2f * margin).coerceAtLeast(0f)
        val room = min(center - margin, screen - margin - center).coerceAtLeast(0f)
        val floor = min(DRAWER_MIN_WIDTH_DP * s, widest)
        return (2f * room).coerceAtLeast(floor).coerceAtMost(widest)
    }

    /**
     * 서랍이 **열리기 시작하는** 폭(dp) — 지금 알약 폭 그대로입니다.
     *
     * v1.4.1 에서는 몸통 하나가 알약 폭에서 자라므로 이 값이 곧 몸통의 출발 폭입니다(카드가 알약 폭에서
     * 자라듯). 그래서 열리는 첫 프레임에 창 폭이 튀지 않습니다.
     */
    fun drawerStartWidthDp(pillWidthDp: Float, fullWidthDp: Float): Float {
        val pill = if (pillWidthDp.isNaN()) 0f else pillWidthDp.coerceAtLeast(0f)
        val full = if (fullWidthDp.isNaN()) 0f else fullWidthDp.coerceAtLeast(0f)
        return min(pill, full)
    }

    /**
     * 서랍이 열렸을 때의 몸통 **높이**(dp).
     *
     * [contentHeightDp] 는 다 열린 서랍 내용의 실제 높이(알약이 있던 자리 여백 + 탭 + 목록)이고,
     * 아직 재기 전에는 0 이라 알약 높이에 머뭅니다 — 다음 프레임에 재지면 그 값으로 스프링이
     * **이어서** 자라므로 튀는 프레임이 없습니다. 알약보다 작아질 수는 없습니다(카메라 홀이 잘리지 않게).
     */
    fun drawerBodyHeightDp(pillHeightDp: Float, contentHeightDp: Float): Float {
        val pill = if (pillHeightDp.isNaN()) 0f else pillHeightDp.coerceAtLeast(0f)
        val content = if (contentHeightDp.isNaN()) 0f else contentHeightDp.coerceAtLeast(0f)
        return maxOf(pill, content)
    }

    /**
     * 몸통이 열린 상태의 **창 내용 상자**(폭·홀 중심·창 보정값).
     *
     * 알림 카드·서랍이 **같은 규칙**을 씁니다 — 창은 알약 홀 자리에 그대로 있고, 내용 폭만 커집니다.
     * [windowShiftDp] 가 [gapShiftDp] 그대로인 것이 핵심입니다: 열고 닫는 동안 값이 바뀌지 않으므로
     * 서비스가 창을 따로 미끄러뜨리지 않고, 알약도 제자리에 남습니다.
     *
     * @param pillWidthDp 지금 그리는 몸통의 목표 폭(dp)
     * @param drawerWidthDp 다 열린 서랍의 목표 폭(dp) — 알약보다 좁으면 알약 폭을 지킵니다
     * @param gapShiftDp 홀을 화면 제자리에 앉히는 창 보정값(dp)
     */
    fun drawerBox(
        pillWidthDp: Float,
        drawerWidthDp: Float,
        gapShiftDp: Float,
    ): IslandBox {
        val width = maxOf(
            if (pillWidthDp.isNaN()) 0f else pillWidthDp,
            if (drawerWidthDp.isNaN()) 0f else drawerWidthDp,
            0f,
        )
        return IslandBox(
            contentWidthDp = width,
            holeCenterXDp = width / 2f - gapShiftDp,
            windowShiftDp = gapShiftDp,
        )
    }
}

/**
 * 창(오버레이) 내용 상자 — 폭, 그 안에서 30dp 카메라 홀 중심의 위치, 창을 옮길 보정값(모두 dp).
 *
 * 알약만 있을 때와 서랍이 열렸을 때가 **같은 규칙**으로 계산되는지 단위 테스트로 고정합니다.
 */
data class IslandBox(
    val contentWidthDp: Float,
    val holeCenterXDp: Float,
    val windowShiftDp: Float,
)
