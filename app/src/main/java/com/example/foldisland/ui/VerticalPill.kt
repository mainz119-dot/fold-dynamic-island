package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import kotlin.math.floor

/**
 * 옆면(LEFT/RIGHT)에 놓이는 **정방향 세로쓰기 기둥**의 크기·글자 계산 (v1.3.6).
 *
 * 가로로 돌린 폴드 커버 화면처럼 카메라 홀이 화면 왼쪽/오른쪽 옆면으로 가면, 알약을 옆면에 붙은
 * 좁은 세로 기둥으로 그립니다. v1.3.5 는 가로 알약을 90° 돌려 글자까지 누워 있었는데(읽기 어렵다는
 * 피드백), v1.3.6 은 **글자를 세우고 한 글자씩 위에서 아래로** 내려씁니다 — 조선시대 상소문과 같은
 * 방향이라 고개를 기울이지 않고 읽힙니다. 회전(`rotationZ`)은 어디에도 쓰지 않습니다.
 *
 * ```
 *   ┌────┐   폭 34dp(Idle) / 36dp(Compact)
 *   │ 11 │  ← 시각: `11` 위 / `08` 아래 두 줄
 *   │ 08 │
 *   │ 🔇 │  ← 소리·비행기·Wi-Fi 미니 아이콘
 *   ├────┤
 *   │ 홀 │  ← 가운데 30dp 카메라 홀 자리 (여기는 비움, 컷아웃 중심에 맞춤)
 *   ├────┤
 *   │ 7° │  ← 날씨
 *   │ ⚡ │  ← 충전 중이면 초록 ⚡
 *   │61% │  ← 배터리
 *   └────┘
 * ```
 *
 * 앱 이름·알림 제목처럼 긴 글자는 `신\n한\n투\n자` 처럼 1글자씩 쌓고, 정해진 글자 수를 넘으면 마지막
 * 줄을 세로 말줄임 `⋮` 로 바꿉니다([toVerticalLines]). 화면이 낮으면(멀티윈도우) 세로 글자 줄 수를
 * 줄여 기둥이 화면을 넘지 않게 합니다([maxTextCharsForHeight]). v1.5.4 부터는 화면 높이를 반으로
 * 나누는 대신 **실제 카메라 홀이 있는 자리**를 기준으로 위·아래 칸을 나누고([verticalFit]), 홀은
 * 화면에서 움직이지 않은 채 글자만 그 칸에 맞춰 줄어듭니다 — 알림이 와도 홀이 밀리지 않습니다.
 *
 * 폭·글자 변환·줄 수는 화면 없이 검증할 수 있도록 모두 순수 함수로 두었습니다(`VerticalPillTest`).
 * 실제로 그린 높이와 홀 중심은 Compose 가 잰 값을 `IslandMetrics` 로 돌려줍니다.
 */
object VerticalPill {

    /** 카메라 홀 자리(위아래로 비우는 높이, dp). 가로 알약의 30dp 와 같은 크기입니다. */
    const val GAP_DP = IslandWidth.CAMERA_GAP_DP

    /** 평소(Idle) 기둥 폭 — 카톡 사이드바 같은 옆면 UI 를 거의 가리지 않는 날씬한 폭입니다. */
    const val IDLE_WIDTH_DP = 34f

    /** 알림·음악·내비 등 Compact 기둥 폭 — Idle 보다 2dp 넓혀 제목이 조금 더 편하게 들어갑니다. */
    const val COMPACT_WIDTH_DP = 36f

    /** 기둥 최대 폭 — 이보다 넓어지면 가로 알약과 다를 바 없어 화면을 가립니다. */
    const val MAX_WIDTH_DP = 48f

    /** 기둥과 화면 변 사이 최소 여유(dp). */
    const val SCREEN_MARGIN_DP = 8f

    /** 기둥 안쪽 좌우 여백(한쪽, dp) — 계산 기준일 뿐, 글자를 자르지는 않습니다. */
    const val SIDE_PADDING_DP = 4f

    /**
     * 기둥 위·아래 가장자리 여백(dp).
     *
     * 캡슐 반지름이 폭의 절반(17dp)이라 위/아래 끝에서는 안쪽 폭이 좁아집니다. 8dp 를 띄우면
     * 가장 좁은 줄(`100%` ≈ 25dp)도 둥근 모서리에 잘리지 않습니다.
     */
    const val EDGE_PADDING_DP = 8f

    // --- 글자 크기(sp)와 줄 높이(dp) ---------------------------------------------------
    // 시각은 `11` / `08` 두 줄로 내려쓰므로 SemiBold 12.5sp, 줄 높이는 글자에 붙여 타이트하게 잡습니다.

    const val CLOCK_FONT_SP = 12.5f
    const val CLOCK_LINE_DP = 14f

    /** 12.5sp monospace 한 글자 폭 근사(dp) — `11` 두 글자 ≈ 15dp. */
    const val CLOCK_CHAR_DP = 7.5f

    const val WEATHER_FONT_SP = 11f
    const val WEATHER_LINE_DP = 13f

    const val BATTERY_FONT_SP = 10.5f
    const val BATTERY_LINE_DP = 12.5f

    /** 10.5sp monospace 한 글자 폭 근사(dp) — `100%` 네 글자 ≈ 25.2dp. */
    const val BATTERY_CHAR_DP = 6.3f

    /** 충전 중 ⚡ 아이콘 크기(dp)와 그 아래 간격(dp). */
    const val BATTERY_BOLT_DP = 10f
    const val BATTERY_BOLT_GAP_DP = 1f

    /** 앱 이름·알림 제목·곡 제목을 한 글자씩 내려쓸 때의 글자 크기·줄 높이 — 34dp 폭 안에 넉넉합니다. */
    const val TEXT_FONT_SP = 11f
    const val TEXT_LINE_DP = 12.5f

    /** 보낸 사람·가수 같은 보조 줄 — 조금 작고 흐리게 쌓습니다. */
    const val SUB_FONT_SP = 8.5f
    const val SUB_LINE_DP = 10f

    /** 앨범 썸네일 한 변(dp). */
    const val THUMB_DP = 18f

    /**
     * 세로 글자 최대 개수 — 넘치면 마지막 줄이 `⋮` 가 됩니다.
     *
     * Idle 은 짧은 앱 이름만, Compact 는 알림 제목이 길어 조금 더 쌓습니다.
     */
    const val IDLE_MAX_CHARS = 6
    const val COMPACT_MAX_CHARS = 8

    /** Compact 위쪽 앱 이름은 5글자까지만 — 위쪽이 길면 아래 제목 자리가 모자랍니다. */
    const val APP_LABEL_MAX_CHARS = 5

    /** 보낸 사람·가수 보조 줄은 4글자까지만 쌓습니다. */
    const val SUBTEXT_MAX_CHARS = 4

    /** 세로 말줄임 글자. 가로 `...` 대신 세로로 한 글자만 씁니다. */
    const val ELLIPSIS = "⋮"

    /**
     * Compact 기둥에서 **세로 글자 외에** 고정으로 드는 높이(dp)의 근사 —
     * 위 여백 + 앱 아이콘(16) + 간격 + 홀(30) + 배터리/⚡ + 아래 여백.
     * 화면 높이에 맞춰 세로 글자 줄 수를 줄일 때 씁니다.
     */
    const val COMPACT_CHROME_DP = 92f

    private const val ZWJ = 0x200D
    private const val ZWSP = 0x200B
    private const val KEYCAP = 0x20E3

    /**
     * 기둥 폭(dp). 평소는 [IDLE_WIDTH_DP], 카드가 있으면 [COMPACT_WIDTH_DP] 에서 시작합니다.
     *
     * 폭은 배율(`scale`)에 비례하고, 화면이 아주 좁으면 `화면 폭 - 8dp` 로 클램프합니다.
     */
    fun widthDp(data: IslandData, scale: Float, screenWidthDp: Int): Float {
        val s = IslandWidth.clampScale(scale)
        val base = if (data.mode == IslandMode.IDLE) IDLE_WIDTH_DP else COMPACT_WIDTH_DP
        val limit = (screenWidthDp - SCREEN_MARGIN_DP).coerceAtLeast(16f)
        val min = minOf(24f * s, limit)
        return (base * s).coerceIn(min, minOf(MAX_WIDTH_DP * s, limit))
    }

    /** 카메라 홀 자리 높이(dp). [scale] 이 커지면 알약 전체와 같은 비율로 커집니다. */
    fun gapHeightDp(scale: Float): Float = GAP_DP * IslandWidth.clampScale(scale)

    /** 위아래 여백을 뺀 안쪽 높이(dp) — 글자를 이 안에 쌓습니다. */
    fun innerHeightDp(screenHeightDp: Int): Float =
        (screenHeightDp - SCREEN_MARGIN_DP * 2f).coerceAtLeast(1f)

    /**
     * 시각을 **정방향 두 줄**로 나눕니다 — `11:08` → `["11", "08"]`.
     *
     * 콜론이 없으면 한 글자씩 쌓고([graphemes]), 빈 문자열은 빈 목록입니다. 타이머의 `04:32`
     * 처럼 콜론이 들어간 짧은 시간 문자열에도 같은 규칙을 씁니다.
     */
    fun clockLines(clock: String): List<String> {
        val text = clock.trim()
        if (text.isEmpty()) return emptyList()
        val colon = text.indexOf(':')
        if (colon <= 0 || colon == text.lastIndex) return graphemes(text)
        val head = text.substring(0, colon).trim()
        val tail = text.substring(colon + 1).trim()
        if (head.isEmpty() || tail.isEmpty()) return graphemes(text)
        return listOf(head, tail)
    }

    /**
     * 글자를 **한 글자씩 위에서 아래로** 쌓은 줄 목록 (상소문식 세로쓰기).
     *
     * - 공백·줄바꿈은 줄을 차지하지 않습니다(`"신한 투자"` → 신·한·투·자).
     * - 이모지는 한 덩어리로 묶습니다 — ZWJ 결합(👨‍👩‍👧), 피부색, 변형 선택자, 국기(🇰🇷), 키캡.
     * - 영문·숫자도 글자 하나가 한 줄입니다(`"S24"` → S·2·4).
     * - [maxChars] 를 넘으면 앞에서 `maxChars - 1` 글자만 남기고 마지막 줄을 [ELLIPSIS] 로 바꿉니다.
     */
    fun toVerticalLines(
        text: String,
        maxChars: Int = IDLE_MAX_CHARS,
        ellipsis: String = ELLIPSIS,
    ): List<String> {
        val limit = maxChars.coerceAtLeast(1)
        val clusters = graphemes(text)
        if (clusters.size <= limit) return clusters
        if (limit == 1) return listOf(ellipsis)
        return clusters.take(limit - 1) + ellipsis
    }

    /**
     * 문자열을 **글자 덩어리(grapheme cluster 근사)** 로 나눕니다. 공백은 버립니다.
     *
     * 유니코드 전체 표(table) 대신, 세로쓰기에서 실제로 문제가 되는 결합만 묶습니다:
     * ZWJ 결합, 변형 선택자(FE00~FE0F), 피부색(1F3FB~1F3FF), 태그 문자, 키캡, 국기 두 글자.
     */
    fun graphemes(text: String): List<String> {
        val out = ArrayList<String>(text.length)
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            i += Character.charCount(cp)
            if (isBlank(cp)) continue
            val sb = StringBuilder()
            sb.appendCodePoint(cp)
            // 국기(지역 표시 문자)는 두 글자가 붙어야 한 깃발입니다.
            if (isRegionalIndicator(cp) && i < text.length) {
                val next = text.codePointAt(i)
                if (isRegionalIndicator(next)) {
                    sb.appendCodePoint(next)
                    i += Character.charCount(next)
                }
            }
            while (i < text.length) {
                val next = text.codePointAt(i)
                if (next == ZWJ) {
                    // ZWJ 다음 글자까지 한 덩어리로 묶습니다(👨‍👩‍👧, 🏳️‍🌈).
                    sb.appendCodePoint(next)
                    i += Character.charCount(next)
                    if (i < text.length) {
                        val joined = text.codePointAt(i)
                        sb.appendCodePoint(joined)
                        i += Character.charCount(joined)
                    }
                } else if (isExtender(next)) {
                    sb.appendCodePoint(next)
                    i += Character.charCount(next)
                } else {
                    break
                }
            }
            out += sb.toString()
        }
        return out
    }

    /**
     * 화면 높이 안에 쌓을 수 있는 세로 글자 줄 수.
     *
     * 기둥은 가운데 30dp 홀을 컷아웃 중심에 맞추므로 위아래로 `(화면 높이 - 여백) / 2` 씩 쓸 수
     * 있습니다. [fixedHeightDp] 는 홀·아이콘·배터리처럼 글자 외에 고정으로 드는 높이입니다.
     */
    fun maxTextCharsForHeight(
        screenHeightDp: Int,
        fixedHeightDp: Float,
        lineHeightDp: Float,
        limit: Int = COMPACT_MAX_CHARS,
    ): Int {
        val cap = limit.coerceAtLeast(1)
        if (screenHeightDp <= 0 || lineHeightDp <= 0f) return cap
        val room = innerHeightDp(screenHeightDp) - fixedHeightDp
        val fits = floor(room / lineHeightDp).toInt()
        return fits.coerceIn(1, cap)
    }

    // ---------------------------------------------------- 위·아래 칸에 맞춘 글자 (v1.5.4)

    /** Compact 기둥 위쪽에서 글자 **외에** 드는 높이(dp) — 위 여백 + 앱 아이콘 + 간격 + 아래 여백. */
    const val TOP_CHROME_DP = 32f

    /** Compact 기둥 아래쪽에서 글자 **외에** 드는 높이(dp) — 여백 + 배터리(⚡ 포함) + 간격. */
    const val BOTTOM_CHROME_DP = 44f

    /** 페이지 점 줄(간격 + 점) 높이(dp). 카드가 2개 이상일 때만 붙습니다. */
    const val PAGE_DOTS_DP = 9f

    /**
     * 세로 기둥 위·아래 칸에 담을 글자 수와 그때의 높이(dp) (v1.5.4).
     *
     * [topChars] 는 위쪽 앱 이름, [primaryChars] 는 아래쪽 제목, [secondaryChars] 는 보낸 사람·가수
     * 줄입니다. [secondaryChars] 가 0 이면 보조 줄을 **그리지 않습니다** — 자리가 없을 때 예전처럼
     * 화면 밖으로 넘치거나 홀이 밀리는 대신 조용히 줄입니다.
     */
    data class VerticalFit(
        val topChars: Int,
        val primaryChars: Int,
        val secondaryChars: Int,
        val topHeightDp: Float,
        val bottomHeightDp: Float,
    ) {
        val showsSecondary: Boolean get() = secondaryChars > 0
    }

    /**
     * 실제 홀 위치를 모를 때(설정 미리보기) 화면 높이를 위·아래 같은 칸으로 나눕니다.
     *
     * 홀을 화면 가운데에 두는 것이 기본이라 v1.3.6 의 [maxTextCharsForHeight] 와 같은 결과가
     * 나오도록 `(화면 높이 - 여백) / 2 - 홀 반` 을 돌려줍니다.
     */
    fun symmetricRoomDp(
        screenHeightDp: Int,
        gapHeightDp: Float = GAP_DP,
        marginDp: Float = SCREEN_MARGIN_DP,
    ): Float = ((screenHeightDp - marginDp * 2f) / 2f - gapHeightDp / 2f).coerceAtLeast(0f)

    /**
     * 세로 기둥의 위·아래 칸 높이(dp)에 맞춰 글자 줄 수를 고릅니다 (v1.5.4).
     *
     * - 위쪽은 글자 줄만, 아래쪽은 `제목 → 보낸 사람` 순서로 **자리가 닿는 만큼만** 담습니다.
     * - 자리가 모자라면 보조 줄을 먼저 포기하고, 그래도 모자라면 제목을 `⋮` 로 줄입니다.
     * - 어떤 경우에도 결과 높이는 넘긴 칸을 넘지 않습니다 — 홀이 실제 카메라 홀에서 밀리지 않는
     *   이유가 여기에 있습니다(창을 화면 경계로 밀지 않음).
     *
     * @param roomAboveDp 홀 위로 쓸 수 있는 높이(dp)
     * @param roomBelowDp 홀 아래로 쓸 수 있는 높이(dp)
     * @param fixedAboveDp 위쪽에서 글자 외에 드는 높이(여백·아이콘·홀 보정 스페이서)
     * @param fixedBelowDp 아래쪽에서 글자 외에 드는 높이(여백·배터리·페이지 점·썸네일)
     * @param lineHeightDp 제목 한 줄 높이(dp)
     * @param subLineHeightDp 보조 줄 한 줄 높이(dp)
     * @param topLimit 위쪽 앱 이름 최대 글자 수
     * @param primaryLimit 아래쪽 제목 최대 글자 수
     * @param secondaryLimit 보조 줄 최대 글자 수
     * @param subGapDp 보조 줄 앞 간격(dp)
     */
    fun verticalFit(
        roomAboveDp: Float,
        roomBelowDp: Float,
        fixedAboveDp: Float,
        fixedBelowDp: Float,
        lineHeightDp: Float,
        subLineHeightDp: Float,
        topLimit: Int = APP_LABEL_MAX_CHARS,
        primaryLimit: Int = COMPACT_MAX_CHARS,
        secondaryLimit: Int = SUBTEXT_MAX_CHARS,
        subGapDp: Float = 2f,
    ): VerticalFit {
        val topCap = topLimit.coerceAtLeast(1)
        val primaryCap = primaryLimit.coerceAtLeast(1)
        val secondaryCap = secondaryLimit.coerceAtLeast(0)
        val line = lineHeightDp.coerceAtLeast(0.01f)
        val subLine = subLineHeightDp.coerceAtLeast(0.01f)

        // 위쪽 — 앱 이름 줄만 쌓습니다. 한 줄도 못 들어가면 0 이고, 부르는 쪽이 이름을 건너뜁니다.
        val above = (roomAboveDp - fixedAboveDp).coerceAtLeast(0f)
        val topLines = if (above < line) 0 else floor(above / line).toInt().coerceIn(1, topCap)

        // 아래쪽 — 제목을 먼저 채우고, 남는 자리에 보조 줄을 넣습니다.
        val below = (roomBelowDp - fixedBelowDp).coerceAtLeast(0f)
        val primaryLines = if (below < line) 0 else floor(below / line).toInt().coerceIn(1, primaryCap)
        val left = below - primaryLines * line - subGapDp
        val secondaryLines = if (secondaryCap <= 0 || left < subLine) {
            0
        } else {
            floor(left / subLine).toInt().coerceIn(1, secondaryCap)
        }

        val bottomHeight = primaryLines * line +
            if (secondaryLines > 0) subGapDp + secondaryLines * subLine else 0f
        return VerticalFit(
            topChars = topLines,
            primaryChars = primaryLines,
            secondaryChars = secondaryLines,
            topHeightDp = topLines * line,
            bottomHeightDp = bottomHeight,
        )
    }

    /** `11` 두 글자 시계가 잘리지 않도록 필요한 최소 폭(dp). */
    fun minimumWidthForClock(clockChars: Int, scale: Float): Float {
        val s = IslandWidth.clampScale(scale)
        val chars = clockChars.coerceIn(1, 2)
        return chars * CLOCK_CHAR_DP * s + SIDE_PADDING_DP * 2f * s
    }

    /** `100%` 처럼 배터리가 잘리지 않도록 필요한 최소 폭(dp). ⚡ 는 위에 쌓으므로 폭에 더하지 않습니다. */
    fun minimumWidthForBattery(scale: Float): Float {
        val s = IslandWidth.clampScale(scale)
        return (4 * BATTERY_CHAR_DP) * s + SIDE_PADDING_DP * 2f * s
    }

    private fun isBlank(cp: Int): Boolean =
        Character.isWhitespace(cp) || Character.isSpaceChar(cp) || cp == ZWSP

    private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF

    private fun isExtender(cp: Int): Boolean {
        if (cp == 0xFE0F || cp == 0xFE0E || cp == KEYCAP) return true
        if (cp in 0x1F3FB..0x1F3FF) return true
        if (cp in 0xE0020..0xE007F) return true
        return when (Character.getType(cp)) {
            Character.NON_SPACING_MARK.toInt(),
            Character.COMBINING_SPACING_MARK.toInt(),
            Character.ENCLOSING_MARK.toInt(),
            -> true
            else -> false
        }
    }
}
