package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import kotlin.math.max
import kotlin.math.min

/**
 * 분리형 미니 원(2순위 활동)의 배치 계산 (v1.3.8).
 *
 * 애플 다이나믹 아일랜드처럼, 살아 있는 활동이 **2개 이상**이면 1순위는 메인 알약이 맡고
 * 2순위는 알약 옆에 떨어진 **작은 원**으로 따로 떠 있습니다. 이 파일은 그 원을 어느 쪽에
 * 몇 dp 크기로 붙일지, 창(터치 영역)이 얼마나 넓어져야 하는지를 **화면 없이** 계산합니다
 * (`MiniBubbleTest`).
 *
 * ## 좌표 규칙
 * - Al약은 창의 왼쪽 끝에서 시작하고, 미니 원은 그 오른쪽(또는 왼쪽)에 [GAP_DP] 만큼 떨어집니다.
 * - 창은 화면 가운데 정렬(`Gravity.CENTER_HORIZONTAL`)이라, 창이 넓어진 만큼 알약이 왼쪽으로
 *   밀립니다. 그만큼 [MiniBubbleLayout.windowShiftDp] 를 오른쪽으로 더해 **카메라 홀 자리는
 *   그대로** 두고 알약 몸통만 옆으로 늘어나게 합니다.
 * - 홀이 화면에서 실제로 앉는 자리는 `화면 폭/2 + 사용자가 고른 X` 라고 봅니다
 *   ([IslandWidth.gapShiftDp] 보정이 홀을 그 자리에 되돌려 놓기 때문입니다).
 *
 * ## 좁은 화면 처리
 * - 알약 오른쪽에 자리가 없으면(커버 화면 좁은 폭·가로 길이 배율 1.8 등) **왼쪽**으로 옮깁니다.
 * - 그래도 자리가 모자라면 원을 [MIN_DIAMETER_DP] 까지 줄이고, 그보다 작아지면 그리지 않습니다.
 * - 알약 폭 계산 쪽([IslandWidth.idleWidthDp]·[IslandWidth.compactWidthDp])에는
 *   [reserveDp] 만큼 자리를 미리 비워 두라고 알려 줍니다.
 */
object MiniBubble {

    /** 미니 원의 지름(dp) — 알약 두께(32/36dp)보다 조금 작아 '따로 떨어진 점'으로 보입니다. */
    const val DIAMETER_DP = 30f

    /** 알약과 미니 원 사이 간격(dp). 브리프의 6~8dp 범위 가운데 값입니다. */
    const val GAP_DP = 7f

    /** 자리가 좁을 때 줄일 수 있는 최소 지름(dp). 이보다 작으면 그리지 않습니다. */
    const val MIN_DIAMETER_DP = 22f

    /** 미니 원이 화면 가장자리에서 최소로 남겨야 하는 여유(dp). */
    const val SCREEN_MARGIN_DP = 4f

    /** 미니 원으로 띄울 수 있는 모드 — 실제로 '진행 중'인 활동만. 앨범·평소(IDLE)는 제외합니다. */
    val ELIGIBLE_MODES: Set<IslandMode> = setOf(
        IslandMode.MUSIC,
        IslandMode.NOTIFICATION,
        IslandMode.TIMER,
        IslandMode.CHARGING,
        IslandMode.LIVE,
        IslandMode.BLUETOOTH,
    )

    /** 이 카드를 미니 원으로 띄울 수 있는지. */
    fun isEligible(data: IslandData?): Boolean = data != null && data.mode in ELIGIBLE_MODES

    /**
     * 메인 알약에 놓인 카드([activeIndex]) 말고, 미니 원으로 띄울 **2순위 카드의 위치**를 고릅니다.
     *
     * 카드 목록은 서비스가 우선순위대로 만들기 때문에(블루투스 → 내비·배달 → 알림 → 음악 → 타이머),
     * 목록에서 **앞쪽에 있으면서 지금 보지 않는** 카드가 곧 2순위입니다. 지금 보는 카드가 이미
     * 1순위면 그다음 카드가 올라옵니다.
     *
     * @param enabled 설정의 `분리형 미니 버블` 토글. 끄면 항상 null 입니다.
     * @return 미니 원으로 띄울 카드의 인덱스, 없으면 null.
     */
    fun secondaryIndex(
        items: List<IslandData>,
        activeIndex: Int,
        enabled: Boolean = true,
    ): Int? {
        if (!enabled || items.size < 2) return null
        val active = activeIndex.coerceIn(0, items.lastIndex)
        return items.indices.firstOrNull { index ->
            index != active && isEligible(items[index])
        }
    }

    /**
     * 알약 폭을 계산할 때 미리 비워 둘 자리(dp) — **양쪽에** 같은 여유를 둡니다.
     *
     * 카메라 홀은 화면 가운데에 고정되어 있어 알약도 홀을 중심으로 놓입니다. 그래서 한쪽에 미니 원이
     * 들어가려면 반대쪽에도 같은 만큼의 여유가 필요합니다 —
     * `알약/2 + (간격+지름) ≤ 화면/2 - 여백`.
     * `간격 + 최소 지름` 의 **2배**를 빼 두면, 가로 길이 배율을 크게 올린 넓은 알약에서도 작은 원이
     * 화면 안에 함께 들어갑니다. 실제 지름은 남는 자리에 맞춰
     * [MIN_DIAMETER_DP]~[DIAMETER_DP] 사이에서 정해집니다.
     */
    fun reserveDp(scale: Float): Float =
        2f * (GAP_DP + MIN_DIAMETER_DP) * IslandWidth.clampScale(scale)

    /**
     * 가로 알약 옆에 붙는 미니 원의 배치.
     *
     * @param pillWidthDp 지금 알약의 가로 폭(dp, 배율 반영)
     * @param holeCenterInPillDp 알약 왼쪽 끝에서 30dp 카메라 홀 중심까지의 거리(dp)
     *   — `알약 폭/2 - gapShift` 로, Idle 알약처럼 홀이 가운데가 아닐 때도 정확합니다.
     * @param scale 알약 배율(0.7~1.35)
     * @param screenWidthDp 화면 폭(dp)
     * @param offsetXDp 사용자가 고른 화면별 X 보정(dp). 미니 원이 화면 밖으로 나가지 않는지
     *   판단할 때만 씁니다(창 위치는 서비스가 따로 더합니다).
     * @return 그릴 수 없으면 null.
     */
    fun horizontalLayout(
        pillWidthDp: Float,
        holeCenterInPillDp: Float,
        scale: Float,
        screenWidthDp: Int,
        offsetXDp: Float = 0f,
        screenMarginDp: Float = SCREEN_MARGIN_DP,
    ): MiniBubbleLayout? {
        if (pillWidthDp <= 0f || screenWidthDp <= 0) return null
        val s = IslandWidth.clampScale(scale)
        val gap = GAP_DP * s
        val full = DIAMETER_DP * s
        val margin = max(screenMarginDp, 0f)

        // 홀이 실제로 앉는 화면 좌표 — 사용자가 고른 X 까지 반영합니다.
        val holeOnScreen = screenWidthDp / 2f + offsetXDp
        val pillLeft = holeOnScreen - holeCenterInPillDp
        val pillRight = pillLeft + pillWidthDp
        val rightRoom = screenWidthDp - margin - pillRight
        val leftRoom = pillLeft - margin

        val side = when {
            rightRoom >= gap + full -> MiniBubbleSide.RIGHT
            leftRoom >= gap + full -> MiniBubbleSide.LEFT
            // 양쪽 모두 빠듯하면 더 넓은 쪽에 붙이고 원을 줄입니다(아래).
            rightRoom >= leftRoom -> MiniBubbleSide.RIGHT
            else -> MiniBubbleSide.LEFT
        }
        val room = when (side) {
            MiniBubbleSide.RIGHT -> rightRoom
            MiniBubbleSide.LEFT -> leftRoom
            MiniBubbleSide.BELOW -> 0f
        }
        val diameter = min(full, max(room - gap, 0f))
        if (diameter < MIN_DIAMETER_DP * s) return null

        val contentWidth = pillWidthDp + gap + diameter
        val pillLeftInContent = if (side == MiniBubbleSide.LEFT) gap + diameter else 0f
        val holeCenter = pillLeftInContent + holeCenterInPillDp
        return MiniBubbleLayout(
            side = side,
            diameterDp = diameter,
            gapDp = gap,
            contentWidthDp = contentWidth,
            pillLeftDp = pillLeftInContent,
            holeCenterXDp = holeCenter,
            // 창이 넓어진 만큼 오른쪽으로 밀어 홀은 제자리에, 원은 옆으로 나가게 합니다.
            windowShiftDp = contentWidth / 2f - holeCenter,
        )
    }

    /**
     * 가로로 돌린 옆면 세로 기둥(v1.3.6) 아래에 붙는 미니 원의 세로 길이(dp).
     * 기둥 폭(34/36dp)보다 원이 작으므로 가로 폭은 기둥 그대로입니다.
     */
    fun verticalExtraHeightDp(scale: Float): Float =
        (GAP_DP + DIAMETER_DP) * IslandWidth.clampScale(scale)

    /** 옆면 기둥 아래 미니 원의 지름(dp). */
    fun verticalDiameterDp(scale: Float): Float = DIAMETER_DP * IslandWidth.clampScale(scale)

    /** 옆면 기둥과 미니 원 사이 간격(dp). */
    fun verticalGapDp(scale: Float): Float = GAP_DP * IslandWidth.clampScale(scale)
}

/** 미니 원이 메인 알약의 어느 쪽에 붙는지. 옆면 세로 기둥은 [BELOW]. */
enum class MiniBubbleSide { RIGHT, LEFT, BELOW }

/**
 * 미니 원 하나의 배치 결과 (dp). 창(오버레이)은 이 값대로 넓어지고,
 * [windowShiftDp] 만큼 오른쪽으로 옮겨져 카메라 홀이 제자리에 남습니다.
 */
data class MiniBubbleLayout(
    val side: MiniBubbleSide,
    val diameterDp: Float,
    val gapDp: Float,
    /** 알약 + 간격 + 미니 원을 합친 창 내용 폭. */
    val contentWidthDp: Float,
    /** 창 내용 안에서 알약 왼쪽 끝의 위치(왼쪽에 붙을 때는 간격+지름). */
    val pillLeftDp: Float,
    /** 창 내용 안에서 30dp 카메라 홀 중심의 위치. */
    val holeCenterXDp: Float,
    /** 홀을 화면 제자리에 두기 위해 창을 옮길 거리(오른쪽이 +). */
    val windowShiftDp: Float,
) {
    /** 알약이 차지하는 가로 구간의 오른쪽 끝. */
    val pillRightDp: Float get() = pillLeftDp + contentWidthDp - gapDp - diameterDp
}
