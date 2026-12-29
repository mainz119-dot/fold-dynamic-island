package com.example.foldisland.ui

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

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
 *
 * ## v1.6.0 — iOS 다이나믹 아일랜드식 스프링 물리
 * v1.4.1 의 `spring(0.78/380)` 은 깔끔했지만 목표를 2% 밖에 넘지 않아 밋밋했습니다.
 * 이제 **펼침과 접힘을 다른 스프링**으로 나눕니다:
 * - **펼침**(축소 알약 → 알림 카드 · 앱 서랍): [EXPAND_DAMPING_RATIO] 0.62 / [EXPAND_STIFFNESS] 520 —
 *   목표를 한 번 **8.35%** 넘었다가(폭 151→344dp 면 +16dp, 높이 32→236dp 면 +17dp) 경쾌하게 앉습니다.
 * - **접힘**(카드 · 서랍 → 축소 알약): [COLLAPSE_DAMPING_RATIO] 0.70 / [COLLAPSE_STIFFNESS] 600 —
 *   **4.6%** 만 스냅-바운스하고 빠르게 멈춥니다(잔상·과한 흔들림 없음).
 *
 * 오버슈트가 그대로 창(Wrap Content) 밖으로 나가면 화면 끝·옆면에서 잘리거나, 반대로 접힐 때
 * 알약보다 작아져 시계·배터리가 찌그러집니다. 그래서 표시 크기만 [displaySizeDp] 로 자릅니다:
 * - 펼침: 화면 양끝에 [OVERSHOOT_EDGE_DP] 를 남긴 **안전 상한**([overshootMaxWidthDp])까지만 커짐.
 * - 접힘: 목표 알약보다 [COLLAPSE_SQUASH_WIDTH_DP]·[COLLAPSE_SQUASH_HEIGHT_DP] 만큼만 더 줄어듦
 *   (높이 32dp 알약 → 30dp = 카메라 홀 높이까지).
 */
object IslandMotion {

    // ---------------------------------------------------------- v1.6.0 펼침·접힘 스프링 물리
    /** 펼칠 때(축소 알약 → 알림 카드 · 앱 서랍) 스프링 감쇠비 — 한 번 8.35% 넘었다 앉습니다. */
    const val EXPAND_DAMPING_RATIO = 0.62f

    /** 펼칠 때 스프링 강성. √520 ≈ 22.8 rad/s — 첫 정점 ≈ 176ms, 약 0.42초에 앉습니다. */
    const val EXPAND_STIFFNESS = 520f

    /** 접을 때(카드 · 앱 서랍 → 축소 알약) 스프링 감쇠비 — 4.6% 만 스냅-바운스합니다. */
    const val COLLAPSE_DAMPING_RATIO = 0.70f

    /** 접을 때 스프링 강성. √600 ≈ 24.5 rad/s — 첫 정점 ≈ 180ms, 약 0.35초에 멈춥니다. */
    const val COLLAPSE_STIFFNESS = 600f

    /**
     * 접힘 스프링이 사실상 멈추는 시간(ms) — 오버레이 창(터치 영역)을 줄이는 시점의 기준입니다.
     * 접힘 스프링(0.70/600) 이 200dp 를 이동할 때 진폭이 0.5dp 아래로 내려오는 시점은 약 349ms 입니다.
     * ([com.example.foldisland.OverlayWindowPolicy.SHRINK_SETTLE_MS]).
     */
    const val COLLAPSE_SETTLE_MS = 360L

    /** 펼침 오버슈트가 화면 밖으로 잘리지 않도록 남기는 화면 변 여유(dp, 한쪽). */
    const val OVERSHOOT_EDGE_DP = 2f

    /** 접을 때 몸통 가로가 목표 알약보다 더 줄어들 수 있는 여유(dp, 배율 전). */
    const val COLLAPSE_SQUASH_WIDTH_DP = 3f

    /** 접을 때 몸통 세로가 목표 알약보다 더 낮아질 수 있는 여유(dp, 배율 전) — 32dp → 30dp(홀 높이). */
    const val COLLAPSE_SQUASH_HEIGHT_DP = 2f

    /** 분리형 미니 원이 사라질 때(2순위 활동 종료·승격) 자리를 지키며 접히는 시간(ms). */
    const val MINI_BUBBLE_EXIT_MS = 200L

    /** 한 방향 스프링의 감쇠비·강성. */
    data class SpringSettings(val dampingRatio: Float, val stiffness: Float) {
        /** 목표를 한 번 넘어서는 비율(0~1) — `exp(-πζ / √(1-ζ²))`. */
        val overshootFraction: Float
            get() {
                val z = dampingRatio.coerceIn(0f, 0.999f)
                return exp((-PI.toFloat() * z) / sqrt(1f - z * z))
            }

        /** 첫 오버슈트 정점까지의 시간(ms) — `π / (√k · √(1-ζ²))`. */
        val firstPeakMs: Float
            get() {
                val z = dampingRatio.coerceIn(0f, 0.999f)
                return (PI / (sqrt(stiffness) * sqrt(1f - z * z))).toFloat() * 1000f
            }
    }

    /** 펼침/접힘 방향에 맞는 스프링 값. */
    fun specFor(expanding: Boolean): SpringSettings = if (expanding) {
        SpringSettings(EXPAND_DAMPING_RATIO, EXPAND_STIFFNESS)
    } else {
        SpringSettings(COLLAPSE_DAMPING_RATIO, COLLAPSE_STIFFNESS)
    }

    /**
     * 질량 1·초기 속도 0 인 감쇠 스프링이 [timeMs] 뒤에 출발점에서 목표까지 얼마나 왔는지(0→1).
     *
     * Compose `spring(dampingRatio, stiffness)` 와 같은 해석해(감쇠 진동)입니다. 1 을 넘으면
     * 오버슈트, 0 아래로 내려가면 언더슈트입니다. 화면 없이 스프링 느낌을 검증하는 데 씁니다.
     */
    fun springProgress(settings: SpringSettings, timeMs: Float): Float {
        val z = settings.dampingRatio
        val w0 = sqrt(settings.stiffness)
        val t = timeMs / 1000f
        val decay = exp(-z * w0 * t)
        if (z >= 1f) return 1f - decay * (1f + w0 * t)
        val wd = w0 * sqrt(1f - z * z)
        return 1f - decay * (cos(wd * t) + (z * w0 / wd) * sin(wd * t))
    }

    /** [startDp] → [targetDp] 스프링이 [timeMs] 뒤에 가 있는 값(dp). */
    fun springValue(startDp: Float, targetDp: Float, settings: SpringSettings, timeMs: Float): Float =
        startDp + (targetDp - startDp) * springProgress(settings, timeMs)

    /**
     * 스프링이 **사실상 멈춘다고 보는 시간(ms)** — 진폭이 [thresholdDp] 아래로 내려오는 시점
     * `ln(이동거리 / 문턱) / (ζ·√k)`.
     */
    fun settleMs(settings: SpringSettings, travelDp: Float = 200f, thresholdDp: Float = 0.5f): Long {
        if (travelDp <= thresholdDp || thresholdDp <= 0f) return 0L
        val z = settings.dampingRatio.coerceAtLeast(0.01f)
        val rate = z * sqrt(settings.stiffness)
        val ms = ln(travelDp / thresholdDp) / rate * 1000.0
        return ceil(ms).toLong()
    }

    // ---------------------------------------------------- v1.6.0 클리핑·찌그러짐 방지 클램프
    /**
     * 펼친 몸통이 **화면 밖으로 잘리지 않으면서** 오버슈트로 넘칠 수 있는 최대 폭(dp).
     *
     * 가로 알약의 창은 `Gravity.CENTER_HORIZONTAL` + x 보정이라 창 중심이 화면 가운데에서
     * [windowXDp] 만큼(오른쪽 +) 옮겨져 있습니다. 몸통은 창 가운데에 그려지므로 화면 양끝에
     * [edgeDp] 씩 여유를 두면 `화면폭 − 2(|x| + edge)` 까지 커질 수 있습니다.
     */
    fun overshootMaxWidthDp(
        screenWidthDp: Int,
        windowXDp: Float,
        edgeDp: Float = OVERSHOOT_EDGE_DP,
    ): Float {
        if (screenWidthDp <= 0) return 0f
        val x = if (windowXDp.isNaN()) 0f else abs(windowXDp)
        return (screenWidthDp - 2f * (x + edgeDp)).coerceAtLeast(1f)
    }

    /**
     * 펼친 카드 창의 가로 위치(화면 가운데 기준 dp) — 서비스 `targetXFor()` 와 같은 규칙입니다.
     * `가로 위치 X` 보정의 15% 만 반영하고, 목표 폭이 화면에 들어가도록 ±(화면−목표폭)/2 로 자릅니다.
     */
    fun expandedWindowXDp(screenWidthDp: Int, offsetXDp: Int, targetWidthDp: Float): Float {
        if (screenWidthDp <= 0) return 0f
        val wanted = (offsetXDp * 0.15f).roundToInt().toFloat()
        val limit = ((screenWidthDp - targetWidthDp) / 2f).coerceAtLeast(0f)
        return wanted.coerceIn(-limit, limit)
    }

    /**
     * 스프링이 목표를 넘어선 **표시 크기**를 안전 범위로 자릅니다.
     *
     * - 펼침([collapsing] = false): 목표보다 커진 오버슈트만 [maxDp] 로 자릅니다(화면 밖 잘림 방지).
     * - 접힘([collapsing] = true): 목표보다 작아진 언더슈트만 [squashDp] 까지만 허용합니다
     *   (알약보다 작아져 시계·배터리·카메라 홀이 잘리는 일 방지).
     *
     * 목표값 자체는 언제나 보존합니다. 크기가 아직 없으면(0 이하·NaN) 목표값을 돌려줍니다.
     */
    fun displaySizeDp(
        rawDp: Float,
        targetDp: Float,
        collapsing: Boolean,
        maxDp: Float,
        squashDp: Float,
    ): Float {
        if (rawDp.isNaN() || targetDp <= 0f) return targetDp
        val ceiling = maxOf(targetDp, if (maxDp.isNaN()) targetDp else maxDp)
        return if (collapsing) {
            val floor = (targetDp - squashDp.coerceAtLeast(0f)).coerceAtLeast(0f)
            rawDp.coerceAtLeast(floor).coerceAtMost(ceiling)
        } else {
            rawDp.coerceAtMost(ceiling)
        }
    }

    // ---------------------------------------------------------- 공통 페이드 시간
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
