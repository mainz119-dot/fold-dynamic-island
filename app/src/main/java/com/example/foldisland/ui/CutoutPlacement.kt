package com.example.foldisland.ui

import com.example.foldisland.CutoutSide
import com.example.foldisland.MainLandscapeFallback
import com.example.foldisland.PillOrientation
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 화면 회전 시 **실제 카메라 컷아웃 위치**를 판정하고 그 자리에 알약을 앉히는 순수 계산 (v1.3.4).
 *
 * 안드로이드 클래스(`Rect`·`WindowManager`)를 쓰지 않고 px 정수만 다루므로 JVM 단위 테스트로
 * 규칙을 고정할 수 있습니다(`CutoutPlacementTest`). 실제 컷아웃 사각형을 읽어 오는 일은
 * `IslandOverlayService.refreshCutout()` 이 맡고, 판정·좌표 계산은 모두 여기서 합니다.
 *
 * ## 판정 규칙
 * - 컷아웃 사각형 중 **화면 변에 닿아 있는 것**만 후보로 삼고, 그중 **면적이 가장 큰 것**을 전면 카메라로 봅니다.
 * - 닿은 변이 둘 이상이면(모서리 컷아웃) 사각형의 가로/세로 비율로 축을 정합니다.
 *   가로로 긴 홀은 위/아래 변, 세로로 긴 홀은 좌/우 옆면입니다.
 * - 변에 닿은 컷아웃이 없으면 `NONE` — 부르는 쪽이 상단 중앙 기본값으로 안전하게 폴백합니다.
 *
 * ## 배치 규칙
 * - 세로 모드(또는 컷아웃 없음): 부르는 쪽이 기존 사용자 보정값(X/Y)을 그대로 씁니다(이 파일은 관여하지 않음).
 * - 가로 + 위쪽 컷아웃: 가로 알약의 30dp 홀 중심을 컷아웃 중심(`centerX`, `centerY`)에 맞춥니다.
 * - 가로 + 옆면 컷아웃: 알약을 화면 옆면에 붙인 **세로 기둥**으로 그리고, 30dp 홀 중심을
 *   컷아웃 중심 높이에 맞춥니다. 확장 카드는 컷아웃 깊이만큼 화면 안쪽으로 들여 놓습니다.
 */

/** 화면 좌표계(px)의 사각형. `android.graphics.Rect` 대신 쓰는 값 객체입니다. */
data class CutoutRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val area: Long get() = width.toLong() * height.toLong()
    val centerX: Int get() = (left + right) / 2
    val centerY: Int get() = (top + bottom) / 2
}

/** 화면 전체 크기(px). 컷아웃이 어느 변에 있는지 비교하는 기준입니다. */
data class DisplayBounds(val widthPx: Int, val heightPx: Int)

/** 컷아웃 판정 결과 — 변과 그 사각형(없으면 null). */
data class CutoutInfo(val side: CutoutSide, val rect: CutoutRect?) {
    companion object {
        val NONE = CutoutInfo(CutoutSide.NONE, null)

        /** 컷아웃 사각형 목록에서 실제로 알약을 맞출 하나를 고릅니다. */
        fun of(rects: List<CutoutRect>, display: DisplayBounds, tolerancePx: Int): CutoutInfo =
            CutoutPlacement.detect(rects, display, tolerancePx)
    }
}

/**
 * Compose 가 알려 주는 알약 실제 크기와 **카메라 홀 중심**의 위치(오버레이 창 왼쪽 위 기준, dp).
 *
 * 세로 기둥은 내용 높이가 가변이라 목표값 대신 측정값을, 가로 알약은 기존처럼 목표 폭을 씁니다.
 */
data class IslandMetrics(
    val widthDp: Float,
    val heightDp: Float,
    val gapCenterXDp: Float,
    val gapCenterYDp: Float,
    /**
     * 가로 알약에서 창을 옮겨야 하는 보정값(dp, 오른쪽이 +). Idle 알약은 좌우 내용 폭이 달라
     * 30dp 홀이 알약 가운데가 아니므로 이만큼 창을 옮겨 홀을 실제 카메라 홀에 앉힙니다(v1.3.2).
     * 앱 서랍이 열려 창을 옮길 수 없을 때는 0 이고, 그때는 알약만 안쪽에서 옮깁니다.
     */
    val windowShiftDp: Float = 0f,
    /**
     * v1.6.3 — 지금 오버레이 창(Compose 루트 스테이지)이 실제로 감싸고 있는 크기(dp).
     *
     * 스프링이 도는 동안에는 오버슈트까지 담는 크기라 [widthDp]·[heightDp](목표)보다 클 수 있고,
     * 스프링이 멈추면 목표 크기로 돌아옵니다. 0 이면 [widthDp]·[heightDp] 와 같다고 봅니다.
     */
    val stageWidthDp: Float = 0f,
    val stageHeightDp: Float = 0f,
)

/** 오버레이 창의 가로 기준점. START=왼쪽 변, END=오른쪽 변, CENTER=화면 가운데. */
enum class HorizontalAnchor { START, END, CENTER }

/** 계산된 창 위치 — [anchorX] 에 따라 [xPx] 의 의미가 달라집니다(왼쪽/오른쪽 변에서의 거리). */
data class WindowPlacement(
    val anchorX: HorizontalAnchor,
    val xPx: Int,
    val yPx: Int,
)

/**
 * 세로 기둥이 30dp 홀 **위**와 **아래**로 쓸 수 있는 높이(px) (v1.5.4).
 *
 * 홀 중심을 실제 카메라 홀에 고정한 채로 위·아래 글자를 담을 칸을 나눕니다. 기둥이 화면 경계에
 * 닿으면 예전처럼 창을 통째로 밀어 올리는 대신, 이 칸 안에 들어가도록 글자 줄 수를 줄입니다.
 */
data class VerticalRoom(val abovePx: Int, val belowPx: Int)

object CutoutPlacement {

    /**
     * 디스플레이 회전 값 (v1.5.1). `android.view.Surface.ROTATION_*` 와 같은 정수입니다.
     *
     * 이 파일은 안드로이드 클래스를 쓰지 않고 JVM 단위 테스트로 규칙을 고정하므로, 회전도
     * 안드로이드 상수 대신 같은 값을 여기서 정의해 받습니다.
     */
    const val ROTATION_0 = 0
    const val ROTATION_90 = 1
    const val ROTATION_180 = 2
    const val ROTATION_270 = 3

    /** 컷아웃이 화면 변에 '닿았다'고 보는 거리(dp). 상태바 인셋·반올림 오차를 흡수합니다. */
    const val EDGE_TOLERANCE_DP = 6f

    /** 알약이 화면 밖으로 나가지 않게 남기는 최소 여유(dp). */
    const val SCREEN_MARGIN_DP = 2f

    /** 확장 카드를 옆면 컷아웃에서 더 띄우는 여유(dp). 컷아웃 깊이에 이 값을 더해 안쪽으로 들입니다. */
    const val EXPANDED_INSET_DP = 6f

    /**
     * 가로 알약에서 30dp 홀 중심이 놓여야 하는 세로 기준(dp, 배율 전) (v1.5.5).
     *
     * 알림·음악 알약(36dp)의 절반입니다. 평소 알약(32dp)은 높이가 달라서, 창을 `세로 위치(Y)` 에
     * 그대로 두면 홀 중심이 2dp 씩 어긋났습니다 — 실기기 제보 "알림 없을 때가 안 맞아, 알림이 길게
     * 오면 어느 정도 맞고"의 세로 성분입니다.
     */
    const val HORIZONTAL_HOLE_ANCHOR_DP = 18f

    /**
     * 가로 알약 창의 위쪽 y(px) — **30dp 홀 중심**이 `세로 위치 + 기준` 에 오도록 높이의 절반만큼 올립니다
     * (v1.5.5).
     *
     * 32dp(평소)·36dp(알림·음악) 알약이 서로 다른 높이여도 홀은 같은 화면 Y 에 머뭍니다. 펼친 카드처럼
     * 높이가 크게 바뀌는 몸통에는 쓰지 않고, 접힌 알약에만 씁니다([pillTopYPx] 가 그 판단을 맡습니다).
     */
    fun horizontalPillTopYPx(offsetYPx: Int, heightPx: Int, anchorPx: Int): Int =
        offsetYPx + anchorPx - heightPx / 2

    /**
     * 접힌 알약 높이의 상한(dp, 배율 전) (v1.5.6).
     *
     * 평소 알약(32dp)·알림·음악 알약(36dp)은 여기에 들고, 앱 서랍(≈380dp)과 확장 카드는 크게 넘습니다.
     * 앱 서랍·확장 카드를 닫는 순간 Compose 는 아직 **닫히기 전 몸통 높이**를 알려 주므로, 높이만 보고
     * [horizontalPillTopYPx] 를 적용하면 창 위쪽이 `세로 위치 + 18dp − 몸통높이/2` 로 계산되어
     * 화면 위 바깥(예: −170dp)으로 날아갑니다 — v1.5.5 의 "서랍을 닫으면 아일랜드가 사라짐" 원인입니다.
     */
    const val COLLAPSED_PILL_MAX_HEIGHT_DP = 60f

    /**
     * 잰 높이(dp)가 **접힌 알약** 범위인지 (v1.5.6).
     *
     * 서랍·확장 카드 본문이나, 그것이 닫히는 동안의 과도기 높이는 false 입니다. 알약이 아니라
     * 아직 아무것도 못 잰 때(0 이하)도 false — 부르는 쪽이 안전한 기본값을 씁니다.
     */
    fun isCollapsedPillHeight(heightDp: Float, scale: Float = 1f): Boolean {
        if (heightDp <= 0f) return false
        val safeScale = if (scale > 0f) scale else 1f
        return heightDp <= COLLAPSED_PILL_MAX_HEIGHT_DP * safeScale
    }

    /**
     * 세로 모드(또는 컷아웃 없음) 가로 알약 창의 위쪽 y(px) (v1.5.6).
     *
     * 접힌 알약일 때만 30dp 홀 중심을 `세로 위치 + 기준` 에 맞추고([horizontalPillTopYPx]),
     * 앱 서랍·확장 카드와 **그것이 닫히는 과도기**에는 사용자가 고른 `세로 위치(Y)`([baseYPx])를
     * 그대로 씁니다. 접힌 알약에서 두 값의 차이는 2dp 뿐이라(32dp: +2dp, 36dp: 0) 닫히는 동안
     * 화면 밖으로 튀지 않고 제자리에 머뭅니다.
     *
     * @param baseYPx 사용자가 고른 세로 위치(px, 아래가 +)
     * @param heightPx 지금 창이 잡을 높이(px)
     * @param heightDp Compose 가 잰 몸통 높이(dp). 0 이면 접힌 알약으로 보지 않습니다.
     * @param anchorPx 30dp 홀 중심이 놓일 기준 거리(px) — [HORIZONTAL_HOLE_ANCHOR_DP] × 배율
     */
    fun pillTopYPx(
        baseYPx: Int,
        heightPx: Int,
        heightDp: Float,
        anchorPx: Int,
        scale: Float = 1f,
        expanded: Boolean = false,
        drawerOpen: Boolean = false,
    ): Int {
        if (expanded || drawerOpen) return baseYPx
        if (heightPx <= 0) return baseYPx
        if (!isCollapsedPillHeight(heightDp, scale)) return baseYPx
        // 홀 보정은 창을 사용자가 고른 `세로 위치(Y)` **위로는 올리지 않습니다** — 높이가 절반보다
        // 커지면(닫히는 과도기) 보정값이 음수가 되어 알약이 화면 위로 올라가기 때문입니다.
        // 접힌 알약(30·32·36dp)은 언제나 보정값이 0 이상이라 이 하한에 걸리지 않습니다.
        return horizontalPillTopYPx(baseYPx, heightPx, anchorPx).coerceAtLeast(baseYPx)
    }

    /**
     * 컷아웃 사각형 목록에서 전면 카메라 홀을 골라 어느 변에 있는지 판정합니다.
     *
     * @param rects 화면 좌표계(px) 컷아웃 사각형들 (`DisplayCutout.boundingRects`)
     * @param display 화면 전체 크기(px)
     * @param tolerancePx 변에 닿았다고 볼 거리(px)
     */
    fun detect(rects: List<CutoutRect>, display: DisplayBounds, tolerancePx: Int): CutoutInfo {
        if (display.widthPx <= 0 || display.heightPx <= 0) return CutoutInfo.NONE
        val valid = rects.filter { it.width > 0 && it.height > 0 }
        if (valid.isEmpty()) return CutoutInfo.NONE
        val tol = max(tolerancePx, 0)
        // 화면 변에 닿은 컷아웃만 후보로 삼습니다(떠 있는 구멍은 위치를 믿을 수 없음).
        val edgeRects = valid.filter { touchesEdge(it, display, tol) }
        if (edgeRects.isEmpty()) return CutoutInfo.NONE
        val rect = edgeRects.maxByOrNull { it.area } ?: return CutoutInfo.NONE
        val side = sideOfEdge(rect, display, tol)
        if (side == CutoutSide.NONE) return CutoutInfo.NONE
        return CutoutInfo(side, rect)
    }

    /**
     * 실제로 알약을 놓을 기준 변을 정합니다 (v1.5.0, v1.5.1 에서 회전 따라가기 추가).
     *
     * - 컷아웃이 잡혔으면(`side != NONE`) 언제나 그 변을 따릅니다.
     * - 펼친 메인 화면을 가로로 돌렸는데 컷아웃이 없으면(UDC) 설정의 폴백을 씁니다.
     *   [MainLandscapeFallback.FOLLOW_ROTATION] 은 [rotation] 을 따라 실제 카메라 쪽으로 갑니다
     *   ([sideForRotation]).
     *   [MainLandscapeFallback.TOP] 은 `NONE` — 기존처럼 위쪽 가운데 가로 알약을 유지합니다.
     * - 그 외(세로 모드·커버 화면의 컷아웃 없음)는 `NONE` 그대로입니다.
     *
     * @param rotation 지금 디스플레이의 회전(`Surface.ROTATION_*`, 이 객체의 `ROTATION_*` 상수).
     */
    fun effectiveSide(
        side: CutoutSide,
        landscape: Boolean,
        isMainScreen: Boolean,
        mainFallback: MainLandscapeFallback = MainLandscapeFallback.FOLLOW_ROTATION,
        rotation: Int = ROTATION_0,
    ): CutoutSide {
        if (side != CutoutSide.NONE) return side
        if (!landscape || !isMainScreen) return CutoutSide.NONE
        return when (mainFallback) {
            MainLandscapeFallback.FOLLOW_ROTATION -> sideForRotation(rotation)
            MainLandscapeFallback.LEFT -> CutoutSide.LEFT
            MainLandscapeFallback.RIGHT -> CutoutSide.RIGHT
            MainLandscapeFallback.TOP -> CutoutSide.NONE
        }
    }

    /**
     * 디스플레이 회전으로 UDC 카메라가 놓이는 화면 변 (v1.5.1).
     *
     * 세로 정방향의 위쪽이 `ROTATION_90` 이면 화면 왼쪽으로, `ROTATION_270` 이면 오른쪽으로 감깁니다.
     * 가로 비율인데 회전이 0/180 으로 오는 드문 경우는 왼쪽으로 폴백합니다(어느 쪽이든 카메라가
     * 사라지는 것보다 한쪽에 붙는 편이 낫습니다).
     */
    fun sideForRotation(rotation: Int): CutoutSide = when (rotation) {
        ROTATION_270 -> CutoutSide.RIGHT
        else -> CutoutSide.LEFT
    }

    /**
     * 가로 회전에서만 옆면 세로 알약을 씁니다. 세로에서는 항상 가로 알약입니다.
     *
     * v1.3.5 부터는 설정 토글을, v1.5.0 부터는 펼친 메인 화면 가로모드도 옆면 세로 기둥을 씁니다.
     *
     * @param enabled 설정의 `가로모드 아일랜드` 토글. 끄면 가로로 돌려도 상단 가로 알약 그대로입니다.
     * @param isMainScreen 펼친 메인 화면인지. 메인 화면은 카메라 컷아웃이 없는 UDC 가 많아,
     *   컷아웃이 없을 때는 [mainFallback] 으로 고른 자리(왼쪽/오른쪽 세로 기둥 또는 위쪽 가로 알약)를 씁니다.
     *   컷아웃이 잡히면 그 변을 따릅니다.
     */
    fun orientationFor(
        side: CutoutSide,
        landscape: Boolean,
        enabled: Boolean = true,
        isMainScreen: Boolean = false,
        mainFallback: MainLandscapeFallback = MainLandscapeFallback.FOLLOW_ROTATION,
        rotation: Int = ROTATION_0,
    ): PillOrientation {
        if (!enabled || !landscape) return PillOrientation.HORIZONTAL
        val effective = effectiveSide(side, landscape, isMainScreen, mainFallback, rotation)
        return if (effective == CutoutSide.LEFT || effective == CutoutSide.RIGHT) {
            PillOrientation.VERTICAL
        } else {
            PillOrientation.HORIZONTAL
        }
    }

    /**
     * 컷아웃이 없는 메인 화면 가로모드에서 세로 기둥을 놓을 기준 중심(px).
     *
     * 세로 정방향의 가운데가 기준입니다. 세로에서 UDC 카메라에 맞춘 `offsetX` 를 넘기면,
     * 회전에 따라 그 좌우 위치를 높이로 바꿔 줍니다 (v1.5.1).
     *
     * - `ROTATION_90`: 세로의 오른쪽(양수)이 화면 **위**로 감 → `h/2 - offsetX`
     * - `ROTATION_270`: 세로의 오른쪽(양수)이 화면 **아래**로 감 → `h/2 + offsetX`
     * - 그 외(0/180): 회전축이 달라지지 않으므로 가운데
     *
     * @param portraitOffsetXPx 세로 모드에서 쓰는 알약 X 보정(px, 오른쪽이 +)
     * @param rotation 지금 디스플레이 회전(`Surface.ROTATION_*`)
     * @param adjustPx 사용자가 설정한 상하 미세 조정(px, 아래가 +)
     */
    fun fallbackCenterYPx(
        displayHeightPx: Int,
        portraitOffsetXPx: Int = 0,
        rotation: Int = ROTATION_0,
        adjustPx: Int = 0,
    ): Int {
        val half = displayHeightPx / 2
        val turned = when (rotation) {
            ROTATION_90 -> -portraitOffsetXPx
            ROTATION_270 -> portraitOffsetXPx
            else -> 0
        }
        return half + turned + adjustPx
    }

    /**
     * 세로 기둥이 30dp 홀 위·아래로 쓸 수 있는 높이(px) (v1.5.4).
     *
     * 화면 위쪽 끝에서 홀 위까지, 홀 아래에서 화면 아래쪽 끝까지를 [marginPx] 만큼 떼어 냅니다.
     * [holeCenterYPx] 는 사용자 보정(세로 위치·홀 자리)까지 반영한 **목표 홀 중심**입니다.
     * 화면이 아주 낮아 칸이 0 이 되더라도 음수를 주지 않습니다 — 부르는 쪽이 최소 줄 수로 그립니다.
     */
    fun verticalRoom(
        holeCenterYPx: Int,
        displayHeightPx: Int,
        gapHeightPx: Float,
        marginPx: Int = 0,
    ): VerticalRoom {
        if (displayHeightPx <= 0) return VerticalRoom(0, 0)
        val half = (gapHeightPx / 2f).roundToInt()
        val margin = marginPx.coerceAtLeast(0)
        return VerticalRoom(
            abovePx = (holeCenterYPx - half - margin).coerceAtLeast(0),
            belowPx = (displayHeightPx - holeCenterYPx - half - margin).coerceAtLeast(0),
        )
    }

    /**
     * 놓인 창([placement])에서 30dp 홀 중심이 실제로 앉는 **화면 Y**(px).
     *
     * [gapCenterYPx] 는 Compose 가 잰 창 안 홀 중심입니다. 이 값이 [verticalHoleCenterYPx] 가 고른
     * 목표와 같으면 홀이 실제 카메라 홀 위에 있습니다 — v1.5.4 단위 테스트가 이 등식을 확인합니다.
     */
    fun holeScreenYPx(placement: WindowPlacement, gapCenterYPx: Float): Int =
        placement.yPx + gapCenterYPx.roundToInt()

    /**
     * 세로 기둥의 30dp 홀 중심이 놓여야 할 화면 Y(px) (v1.5.3).
     *
     * 기준 높이(컷아웃 중심 또는 UDC 폴백)에 사용자가 맞춘 `세로 위치(Y)`([yOffsetPx])와
     * `카메라 홀 자리`([gapOffsetPx])를 더합니다. v1.5.2 까지는 `카메라 홀 자리`가 기둥 안 빈 자리로만
     * 반영되고 [verticalPlacement] 가 측정된 홀 중심(`gapCenterYPx`)으로 창을 반대로 당겨, 홀의 실제
     * 화면 좌표가 제자리에 머무는 상쇄가 있었습니다. v1.5.3 부터는 목표 홀 중심 자체에
     * [gapOffsetPx] 를 더해 홀(과 가이드 원)이 화면에서 바로 위/아래로 움직입니다.
     */
    fun verticalHoleCenterYPx(
        baseCenterYPx: Int,
        yOffsetPx: Int = 0,
        gapOffsetPx: Int = 0,
    ): Int = baseCenterYPx + yOffsetPx + gapOffsetPx

    /**
     * `VerticalIslandPill` 이 `홀 자리` 보정([gapOffsetPx])을 기둥 안 빈 자리로 옮기는 양(px) (v1.5.3).
     *
     * 양수면 홀 **위**에 그만큼 빈 자리를 넣어 기둥 안 홀 중심이 아래로 내려가고([gapCenterYPx] 가
     * 그만큼 커짐), 음수면 홀 **아래**에 빈 자리를 넣어 기둥만 아래로 길어집니다(기둥 위 기준 홀
     * 중심은 그대로). 어느 쪽이든 [verticalHoleCenterYPx] 와 [verticalPlacement] 를 합치면 홀의
     * 화면 Y 는 `기준 + 세로 위치 + 홀 자리` 가 됩니다 — 상쇄가 없습니다.
     */
    fun verticalPillHoleShiftPx(gapOffsetPx: Int): Int = max(gapOffsetPx, 0)

    /**
     * 창 위치([WindowPlacement])와 창 크기(px)로 화면 좌표계의 실제 사각형을 구합니다.
     * 확장 카드·앱 서랍·세로 기둥이 화면 밖으로 삐져나오지 않는지 검증하는 데 씁니다.
     *
     * - START: 왼쪽 변에서 [WindowPlacement.xPx] 만큼 안쪽.
     * - END: 오른쪽 변에서 [WindowPlacement.xPx] 만큼 안쪽.
     * - CENTER: 화면 가운데에서 [WindowPlacement.xPx] 만큼 오른쪽.
     */
    fun windowRect(
        placement: WindowPlacement,
        windowWidthPx: Int,
        windowHeightPx: Int,
        display: DisplayBounds,
    ): CutoutRect {
        val left = when (placement.anchorX) {
            HorizontalAnchor.START -> placement.xPx
            HorizontalAnchor.END -> display.widthPx - placement.xPx - windowWidthPx
            HorizontalAnchor.CENTER -> (display.widthPx - windowWidthPx) / 2 + placement.xPx
        }
        val top = placement.yPx
        return CutoutRect(left, top, left + windowWidthPx, top + windowHeightPx)
    }

    /** 창이 화면(0,0)~(display.width, display.height) 안에 꼭 들어가는지. */
    fun isWindowInsideDisplay(
        placement: WindowPlacement,
        windowWidthPx: Int,
        windowHeightPx: Int,
        display: DisplayBounds,
    ): Boolean {
        if (windowWidthPx <= 0 || windowHeightPx <= 0) return false
        val r = windowRect(placement, windowWidthPx, windowHeightPx, display)
        return r.left >= 0 && r.top >= 0 && r.right <= display.widthPx && r.bottom <= display.heightPx
    }

    /** 옆면 컷아웃이 화면 가장자리에서 안쪽으로 파고든 깊이(px). 확장 카드를 들이는 거리입니다. */
    fun depthPx(side: CutoutSide, rect: CutoutRect, display: DisplayBounds): Int = when (side) {
        CutoutSide.LEFT -> rect.right.coerceAtLeast(0)
        CutoutSide.RIGHT -> (display.widthPx - rect.left).coerceAtLeast(0)
        CutoutSide.TOP -> rect.bottom.coerceAtLeast(0)
        CutoutSide.BOTTOM -> (display.heightPx - rect.top).coerceAtLeast(0)
        CutoutSide.NONE -> 0
    }

    /**
     * 세로 기둥을 화면 변에서 안쪽으로 들이는 거리(px) (v1.5.2).
     *
     * 확장 카드·앱 서랍이 컷아웃을 덮지 않도록 들이는 몫([expandedInsetPx])에 사용자가 맞춘
     * `가장자리 여백`([edgeOffsetPx])을 더합니다. 결과가 **음수면 기둥이 화면 변 밖으로** 그만큼
     * 나갑니다 — 홀이 화면 끝쪽에 더 가까워집니다.
     */
    fun pillarInsetPx(expandedInsetPx: Int, edgeOffsetPx: Int): Int =
        expandedInsetPx.coerceAtLeast(0) + edgeOffsetPx

    /**
     * 옆면(LEFT/RIGHT) 세로 기둥의 창 위치.
     *
     * - 가로 기준점: LEFT 는 화면 왼쪽 변(`START`), RIGHT 는 오른쪽 변(`END`)에 붙입니다.
     * - [inwardInsetPx]: 확장 카드·앱 서랍이 컷아웃을 덮지 않도록 화면 안쪽으로 들이는 거리.
     *   접힌 기둥은 0 이라 화면 끝에 딱 붙습니다. v1.5.2 부터는 사용자가 맞춘 `가장자리 여백` 이
     *   여기에 더해지며, **음수면 기둥이 화면 밖으로 그만큼 나갑니다**(홀이 화면 끝쪽으로 다가감).
     * - 세로 위치: 30dp 홀 중심이 [cutoutCenterYPx] 에 오도록 놓고, 화면 밖으로 나가지 않게 가둡니다.
     *   [reserveBelowPx] 는 알약 아래에 함께 뜨는 앱 서랍처럼 창에 같이 들어 있지만 [windowHeightPx]
     *   에는 안 들어가는 부분의 높이입니다 — 그만큼 위로 올려 화면 아래로 넘치지 않게 합니다.
     * - [pinHole] 이 true 면 **화면 경계로 창을 밀지 않습니다**(v1.5.4). 접힌 세로 기둥이 알림·음악으로
     *   길어져 화면 아래에 닿아도 30dp 홀은 실제 카메라 홀 자리에 그대로 남습니다. 길어지는 몫은
     *   부르는 쪽이 위·아래 칸([verticalRoom])에 맞춰 글자 줄 수를 줄여 감당합니다. 펼친 카드·서랍처럼
     *   기둥보다 큰 몸통은 예전처럼 화면 안에 가둡니다(false) — v1.5.6 부터는 서랍·카드가 **닫히는
     *   과도기**에도 같은 이유로 false 가 됩니다(부르는 쪽이 접힌 기둥 높이일 때만 true 를 넘깁니다).
     */
    fun verticalPlacement(
        side: CutoutSide,
        cutoutCenterYPx: Int,
        gapCenterYPx: Float,
        windowHeightPx: Int,
        displayHeightPx: Int,
        inwardInsetPx: Int = 0,
        marginPx: Int = 0,
        reserveBelowPx: Int = 0,
        pinHole: Boolean = false,
    ): WindowPlacement {
        val margin = marginPx.coerceAtLeast(0)
        val y = (cutoutCenterYPx - gapCenterYPx).roundToInt()
        val anchor = if (side == CutoutSide.RIGHT) HorizontalAnchor.END else HorizontalAnchor.START
        if (pinHole) {
            // v1.5.4: 홀 자리를 지키는 것이 우선입니다. 내용은 verticalRoom 안에 맞춰 그리므로
            // 여기서 창을 위로 밀면 오히려 홀이 실제 카메라에서 벗어납니다.
            return WindowPlacement(anchorX = anchor, xPx = inwardInsetPx, yPx = y)
        }
        val maxY = (displayHeightPx - windowHeightPx - margin - reserveBelowPx.coerceAtLeast(0))
            .coerceAtLeast(margin)
        return WindowPlacement(
            anchorX = anchor,
            xPx = inwardInsetPx,
            yPx = y.coerceIn(margin, maxY),
        )
    }

    /**
     * 가로 모드 위쪽 컷아웃에 맞춘 가로 알약의 창 위치.
     *
     * 화면 왼쪽 위를 원점으로 놓고, 알약의 30dp 홀 중심이 컷아웃 중심에 오도록 창을 옮깁니다.
     * 화면 밖으로 나가지 않게 가둡니다.
     */
    fun topPlacement(
        cutoutCenterXPx: Int,
        cutoutCenterYPx: Int,
        gapCenterXPx: Float,
        gapCenterYPx: Float,
        windowWidthPx: Int,
        windowHeightPx: Int,
        display: DisplayBounds,
        @Suppress("UNUSED_PARAMETER") marginPx: Int = 0,
    ): WindowPlacement {
        val maxX = (display.widthPx - windowWidthPx).coerceAtLeast(0)
        val maxY = (display.heightPx - windowHeightPx).coerceAtLeast(0)
        return WindowPlacement(
            anchorX = HorizontalAnchor.START,
            xPx = (cutoutCenterXPx - gapCenterXPx).roundToInt().coerceIn(0, maxX),
            yPx = (cutoutCenterYPx - gapCenterYPx).roundToInt().coerceIn(0, maxY),
        )
    }

    /** 사각형이 화면 네 변 중 하나에 [tolerancePx] 안으로 닿아 있는지. */
    private fun touchesEdge(rect: CutoutRect, display: DisplayBounds, tolerancePx: Int): Boolean =
        rect.top <= tolerancePx ||
            rect.left <= tolerancePx ||
            display.heightPx - rect.bottom <= tolerancePx ||
            display.widthPx - rect.right <= tolerancePx

    /**
     * 사각형이 실제로 닿은 변(TOP/BOTTOM/LEFT/RIGHT)을 고릅니다.
     *
     * 모서리에 걸친 컷아웃은 두 변에 동시에 닿으므로, 사각형 비율로 축을 먼저 정합니다.
     * 가로로 긴 홀(상태바 노치)은 위/아래 변, 세로로 긴 홀(옆면 홀)은 좌/우 옆면입니다.
     */
    private fun sideOfEdge(rect: CutoutRect, display: DisplayBounds, tolerancePx: Int): CutoutSide {
        val horizontal = listOfNotNull(
            if (rect.top <= tolerancePx) CutoutSide.TOP to rect.top else null,
            if (display.heightPx - rect.bottom <= tolerancePx) {
                CutoutSide.BOTTOM to (display.heightPx - rect.bottom)
            } else {
                null
            },
        )
        val vertical = listOfNotNull(
            if (rect.left <= tolerancePx) CutoutSide.LEFT to rect.left else null,
            if (display.widthPx - rect.right <= tolerancePx) {
                CutoutSide.RIGHT to (display.widthPx - rect.right)
            } else {
                null
            },
        )
        val preferred = if (rect.width >= rect.height) {
            horizontal.ifEmpty { vertical }
        } else {
            vertical.ifEmpty { horizontal }
        }
        return preferred.minByOrNull { it.second }?.first ?: CutoutSide.NONE
    }
}
