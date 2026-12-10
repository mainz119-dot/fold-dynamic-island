package com.example.foldisland.ui

import kotlin.math.min

/**
 * 다이나믹 아일랜드의 **움직임 한 곳** (v1.3.9).
 *
 * 알약이 알림 카드로 펼쳐지고 접힐 때 쓰는 스프링·페이드 값과, 꾹 눌러 여는 **앱 서랍**의 크기를
 * 같은 값으로 맞추기 위해 모았습니다. 화면 없이 검증할 수 있도록 순수 값·순수 함수만 둡니다
 * (`IslandMotionTest`).
 *
 * ## v1.3.8 까지 서랍이 부자연스러웠던 이유
 * - **폭이 0ms 만에 튀었습니다**: 서랍은 288dp 고정 폭이라, 열리는 프레임에 오버레이 창
 *   (`WRAP_CONTENT`)이 알약 폭(~150dp)에서 288dp 로 한 번에 넓어졌습니다. 창은 화면 가운데
 *   정렬이므로 알약도 그 순간 좌우로 밀렸습니다.
 * - **창과 알약이 따로 움직였습니다**: 열리는 순간 창 보정값(`windowGapShift`)을 `gapShift → 0`
 *   으로 바꾸고 창은 260ms `ValueAnimator`(Decelerate)로
 *   미끄러뜨리는 동안, 알약은 Compose `offset` 으로 즉시 `gapShift` 만큼 튀었습니다 —
 *   서로 다른 두 애니메이션이 겹쳐 알약이 흔들렸습니다.
 * - **곡선이 달랐습니다**: 카드는 `spring(dampingRatio 0.78, stiffness 380)` 인데 서랍은
 *   `expandVertically(tween(190))`·`shrinkVertically(tween(150))`, 내용 페이드도
 *   `fadeIn(tween(140))`/`fadeOut(tween(90))` 로 시간·곡선이 달랐습니다(카드는 80ms 늦게
 *   220ms 동안 나타남).
 * - **가로(위쪽 컷아웃)에서는 창 폭을 서랍 폭으로 몰랐습니다**: 창 왼쪽을 컷아웃 중심에 맞추는
 *   배치라, 창이 서랍 폭만큼 넓어지는 순간 알약이 오른쪽으로 `(서랍폭-알약폭)/2` 만큼 튀었습니다.
 *
 * v1.3.9 는 서랍도 카드와 **같은 스프링·같은 페이드**로 알약 아래 가운데에서 자라고 접히게 하고,
 * 열기 시작 폭을 알약 폭으로 두어 창 폭이 튀지 않게 했습니다([drawerStartWidthDp]).
 */
object IslandMotion {

    // ---------------------------------------------------------- 알림 카드 = 서랍 공통
    /** 알약·카드·서랍이 함께 쓰는 스프링 감쇠비. 끝에서 덜 튀고 부드럽게 앉습니다. */
    const val SPRING_DAMPING_RATIO = 0.78f

    /** 알약·카드·서랍이 함께 쓰는 스프링 강성. 반응이 빠르고 약 300ms 안에 끝납니다. */
    const val SPRING_STIFFNESS = 380f

    /**
     * 앱 서랍 **높이**가 자라고 접힐 때 쓰는 스프링 감쇠비 — 1.0(임계 감쇠), 튀지 않음 (v1.4.0).
     *
     * 카드·알약은 0.78 로 끝에서 살짝 튀는 것이 자연스럽지만, 서랍은 높이가 큰(≈230dp) 패널이라
     * 그 탄성이 최종 높이를 넘겼다 돌아오면서 **위아래로 튀는** 모습으로 보였습니다. 게다가 서랍은
     * 오버레이 창(`WRAP_CONTENT`)의 높이를 그대로 키우므로, 넘쳤다 줄어드는 동안 창 서피스까지
     * 함께 커졌다 작아졌습니다. 감쇠비 1.0 은 넘치지 않으면서 스프링의 부드러운 가속·감속은
     * 그대로 유지합니다.
     */
    const val DRAWER_SPRING_DAMPING_RATIO = 1f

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

    /** 알약과 서랍 사이 간격(dp). */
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
     * 카드를 펼칠 때 알약 폭이 `animateDpAsState` 로 이어지듯, 서랍도 알약 폭에서 출발해야 창
     * 폭이 한 프레임에 튀지 않습니다(v1.3.8 의 가장 큰 문제).
     */
    fun drawerStartWidthDp(pillWidthDp: Float, fullWidthDp: Float): Float {
        val pill = if (pillWidthDp.isNaN()) 0f else pillWidthDp.coerceAtLeast(0f)
        val full = if (fullWidthDp.isNaN()) 0f else fullWidthDp.coerceAtLeast(0f)
        return min(pill, full)
    }

    /**
     * 서랍이 열린 상태의 **창 내용 상자**(폭·홀 중심·창 보정값).
     *
     * 알림 카드를 펼칠 때와 같은 규칙입니다 — 창은 알약 홀 자리에 그대로 있고, 내용 폭만 커집니다.
     * [windowShiftDp] 가 [gapShiftDp] 그대로인 것이 핵심입니다: 열고 닫는 동안 값이 바뀌지 않으므로
     * 서비스가 창을 따로 미끄러뜨리지 않고, 알약도 제자리에 남습니다.
     *
     * @param pillWidthDp 지금 알약 폭(dp)
     * @param drawerWidthDp 지금 서랍 폭(dp, 스프링이 도는 중이면 그 중간값)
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
