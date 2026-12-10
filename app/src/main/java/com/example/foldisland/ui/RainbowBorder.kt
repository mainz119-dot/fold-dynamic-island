package com.example.foldisland.ui

import com.example.foldisland.IslandMode

/**
 * 무지개 테두리 빛(엣지 라이팅) — **순수 계산** (v1.4.0).
 *
 * 알약(pill) 외곽선을 따라 무지개색 빛이 도는 기능의 시간·조건·색 계산만 모아 둡니다.
 * 화면 없이 검증할 수 있도록 안드로이드·Compose 타입을 쓰지 않습니다(`RainbowBorderTest`).
 *
 * 두 가지 빛이 있습니다.
 *
 * 1. **알림 펄스** — 새 알림이 도착하면 [PULSE_HOLD_MS] 동안 밝게 돌고, 이어서 [PULSE_FADE_MS] 동안
 *    부드럽게 사라집니다(합계 [PULSE_DURATION_MS] = 3.8초). 알림이 연달아 오면 [nextPulseAt] 이
 *    시작 시각을 새로 잡아 타이머가 리셋됩니다.
 * 2. **음악 빛** — 음악이 **재생 중**일 때 둘레를 계속 돕니다. 일시정지·종료되면 [MUSIC_STOP_MS] 동안
 *    회전이 느려지면서 함께 흐려집니다([musicTurnSpeed]).
 *
 * 빛은 알약 모서리 곡률을 따라 얇은 심([CORE_DP])과 은은한 글로우([GLOW_DP]·[HALO_DP])로 그립니다.
 * 펄스는 같은 무지개 둘레 위에 밝은 혜성 꼬리([cometEnvelope])를 하나 더 얹어 "돌아가는 빛"으로 보입니다.
 */
object RainbowBorder {

    // ---------------------------------------------------------------- 시간
    /** 펄스가 밝기를 유지하는 시간(ms). */
    const val PULSE_HOLD_MS = 2_900L

    /** 펄스가 사라지는 시간(ms). */
    const val PULSE_FADE_MS = 900L

    /** 펄스 전체 길이(ms) — 알림 한 번에 3.8초. */
    const val PULSE_DURATION_MS = PULSE_HOLD_MS + PULSE_FADE_MS

    /** 펄스 빛이 알약 둘레를 한 바퀴 도는 시간(ms) — 펄스 동안 약 2.7바퀴. */
    const val PULSE_TURN_MS = 1_400L

    /** 음악 빛이 한 바퀴 도는 시간(ms) — 알림 펄스보다 천천히 은은하게. */
    const val MUSIC_TURN_MS = 3_200L

    /** 음악 빛이 켜질 때 밝아지는 시간(ms). */
    const val MUSIC_FADE_IN_MS = 600

    /** 음악이 멈출 때(일시정지·종료) 빛이 사라지는 시간(ms). */
    const val MUSIC_STOP_MS = 800

    /**
     * 음악이 멈추는 동안 남는 회전 속도 비율(0.35 = 35%).
     *
     * 밝기가 0 에 가까워질수록 회전도 함께 느려져 "멈추며 사라지는" 느낌을 냅니다.
     */
    const val MUSIC_SLOWDOWN = 0.35f

    // ------------------------------------------------------------- 두께·밝기
    /** 맨 안쪽의 선명한 심 두께(dp). */
    const val CORE_DP = 1.2f

    /** 심 바깥의 부드러운 빛 두께(dp). */
    const val GLOW_DP = 2.6f

    /** 가장 바깥의 옅은 번짐 두께(dp). 알약 밖으로 나가지 않게 안쪽으로만 그립니다. */
    const val HALO_DP = 5f

    const val HALO_ALPHA = 0.12f
    const val GLOW_ALPHA = 0.26f
    const val CORE_ALPHA = 0.92f

    /** 펄스일 때 둘레 전체를 옅게 까는 무지개 밝기 — 그 위에 혜성이 돕니다. */
    const val PULSE_RIM_ALPHA = 0.5f

    /** 혜성 꼬리 길이(둘레 비율). 0.46 이면 둘레의 46%가 꼬리입니다. */
    const val COMET_TAIL = 0.46f

    /**
     * 혜성 머리에 섞는 흰빛의 최대 비율 (0.45 = 머리에서 45% 흰색).
     * 무지개색만으로는 회전하는 빛의 "머리"가 잘 안 보여, 머리만 살짝 하얗게 달굽니다.
     */
    const val COMET_WHITE = 0.45f

    /** 무지개 색상환을 몇 조각으로 나눠 그릴지. */
    const val HUE_STOPS = 14

    // ---------------------------------------------------------- 활성 조건

    /**
     * 펄스 밝기 (0~1).
     *
     * [elapsedMs] 는 **새 알림이 도착한 뒤 지난 시간**입니다. 0~[PULSE_HOLD_MS] 는 가득 차 있고,
     * 그 뒤 [PULSE_FADE_MS] 동안 smoothstep 으로 0 까지 부드럽게 꺼집니다.
     * 범위를 벗어난 값(음수·[PULSE_DURATION_MS] 이상)은 0 입니다.
     */
    fun pulseAlpha(elapsedMs: Long): Float {
        if (elapsedMs < 0L) return 0f
        if (elapsedMs >= PULSE_DURATION_MS) return 0f
        if (elapsedMs <= PULSE_HOLD_MS) return 1f
        val t = (elapsedMs - PULSE_HOLD_MS).toFloat() / PULSE_FADE_MS.toFloat()
        return 1f - smoothstep(t)
    }

    /** 지금 펄스가 살아 있는지. [pulseAt] 이 0 이면(도착한 알림 없음) 항상 false. */
    fun pulseActive(pulseAt: Long, now: Long): Boolean =
        pulseAt > 0L && pulseAlpha(now - pulseAt) > 0f

    /** 음악 빛의 조건 — **음악 모드이면서 실제로 재생 중**일 때만 돕니다. 일시정지는 멈춥니다. */
    fun musicActive(mode: IslandMode, playing: Boolean): Boolean =
        mode == IslandMode.MUSIC && playing

    /**
     * 알약이 접혀 있는 동안에만 테두리를 그립니다.
     *
     * 카드가 펼쳐지거나(`expanded`) 앱 서랍이 넓게 열리면(`drawerOpen`) 알약 모양이 아니게 되므로
     * 테두리를 숨겨 깨져 보이지 않게 합니다.
     */
    fun collapsed(expanded: Boolean, drawerOpen: Boolean): Boolean = !expanded && !drawerOpen

    /** 설정 토글·접힘·활성 상태를 모두 합친 최종 표시 여부. */
    fun rimVisible(enabled: Boolean, collapsed: Boolean, active: Boolean): Boolean =
        enabled && collapsed && active

    // ------------------------------------------------------------ 타이머·회전

    /**
     * 새 알림이 왔을 때 펄스의 새 시작 시각.
     *
     * 같은 밀리초에 알림이 두 개 오더라도 값이 **반드시 달라지도록**(Compose 가 새 펄스로 인식해
     * 타이머를 리셋) 이전 값보다 크게 잡습니다.
     */
    fun nextPulseAt(previousAt: Long, now: Long): Long =
        if (now > previousAt) now else previousAt + 1L

    /** 한 바퀴 중 지금 위치(0~1). [elapsedMs] 가 흘러도 0~1 을 반복합니다. */
    fun turnPhase(elapsedMs: Long, turnMs: Long): Float {
        if (elapsedMs <= 0L || turnMs <= 0L) return 0f
        return normalize01((elapsedMs % turnMs).toFloat() / turnMs.toFloat())
    }

    /** 밝기([level], 0~1)에 따른 회전 속도 배율 — 사라지는 동안 천천히 멈춥니다. */
    fun musicTurnSpeed(level: Float): Float {
        val l = if (level.isNaN()) 0f else level.coerceIn(0f, 1f)
        return MUSIC_SLOWDOWN + (1f - MUSIC_SLOWDOWN) * l
    }

    // ------------------------------------------------------------ 색·그라데이션

    /** 음수·넘치는 값을 0~1 한 바퀴로 접습니다. NaN 은 0. */
    fun normalize01(value: Float): Float {
        if (value.isNaN()) return 0f
        val wrapped = value % 1f
        return if (wrapped < 0f) wrapped + 1f else wrapped
    }

    /** 둘레 위치([offset])에서의 색상환 위치(0~1). [phase] 만큼 돌아갑니다. */
    fun hueAt(offset: Float, phase: Float): Float = normalize01(offset - phase)

    /**
     * 무지개 그라데이션이 쓸 **정렬된 위치 목록**(0~1, 오름차순, 중복 없음).
     *
     * 0 과 1 을 반드시 포함해 둘레가 끊기지 않고(이음매 없음), [phase] 만큼 회전합니다.
     * [count] 조각([HUE_STOPS] 기본)으로 색을 나눕니다.
     */
    fun sweepOffsets(phase: Float, count: Int = HUE_STOPS): List<Float> {
        val n = count.coerceAtLeast(3)
        val p = normalize01(phase)
        val out = ArrayList<Float>(n + 2)
        out += 0f
        for (i in 0 until n) out += normalize01(i / n.toFloat() + p)
        out += 1f
        return out.distinct().sorted()
    }

    /**
     * 혜성 꼬리 밝기(0~1). [distance] 는 **머리에서 꼬리 쪽으로 잰 거리**(둘레 비율, 0~1).
     *
     * 0(머리)에서 1, [COMET_TAIL] 에서 0 이 되도록 smoothstep 으로 부드럽게 줄어듭니다.
     */
    fun cometEnvelope(distance: Float): Float {
        val d = when {
            distance.isNaN() -> 1f
            else -> distance.coerceIn(0f, 1f)
        }
        if (d >= COMET_TAIL) return 0f
        val h = 1f - d / COMET_TAIL
        return smoothstep(h)
    }

    /**
     * 색상환 위치([hue], 0~1)를 RGB(0~1) 세 값으로. 채도 0.92·명도 1 의 진한 무지개색입니다.
     *
     * 0 → 빨강, 1/3 → 초록, 2/3 → 파랑.
     */
    fun rgbFromHue(hue: Float): FloatArray {
        val h = normalize01(hue) * 6f
        val sector = h.toInt() % 6
        val f = h - h.toInt()
        val saturation = 0.88f
        val p = 1f - saturation
        val q = 1f - saturation * f
        val t = 1f - saturation * (1f - f)
        return when (sector) {
            0 -> floatArrayOf(1f, t, p)
            1 -> floatArrayOf(q, 1f, p)
            2 -> floatArrayOf(p, 1f, t)
            3 -> floatArrayOf(p, q, 1f)
            4 -> floatArrayOf(t, p, 1f)
            else -> floatArrayOf(1f, p, q)
        }
    }

    /** 혜성 머리에 섞을 흰빛 비율(0~[COMET_WHITE]) — 머리에서 가장 밝고 꼬리로 갈수록 0. */
    fun cometWhiteness(distance: Float): Float = cometEnvelope(distance) * COMET_WHITE

    /** 0~1 을 부드럽게 잇는 곡선. */
    private fun smoothstep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }
}
