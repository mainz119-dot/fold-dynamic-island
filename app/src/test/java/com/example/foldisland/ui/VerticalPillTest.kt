package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.6 — 옆면 **정방향 세로쓰기** 기둥의 크기·글자 변환 검증.
 *
 * "34dp 폭 안에 두 줄 시계·날씨·배터리가 정방향으로 들어가는가 / 한글·영문·이모지가 한 글자씩
 * 제대로 내려쓰이는가 / 6글자를 넘으면 `⋮` 로 잘리는가 / 낮은 화면에서 줄 수가 줄어드는가"를
 * 실기기 없이 고정합니다.
 */
class VerticalPillTest {

    private val idle = IslandData(mode = IslandMode.IDLE)
    private val notification = IslandData(
        mode = IslandMode.NOTIFICATION,
        title = "안녕하세요 반갑습니다",
        appLabel = "카카오톡",
    )

    // ---------------------------------------------------------------- 폭·홀

    @Test
    fun `평소 기둥은 34dp, 카드가 있으면 36dp 다`() {
        assertEquals(34f, VerticalPill.widthDp(idle, 1f, 904), 0.01f)
        assertEquals(36f, VerticalPill.widthDp(notification, 1f, 904), 0.01f)
        // v1.3.5 의 회전 알약(32/36dp)만큼 날씬하고, v1.3.4 기둥(58/68dp)보다 훨씬 좁습니다.
        assertTrue(VerticalPill.widthDp(idle, 1f, 904) <= 36f)
        assertTrue(VerticalPill.widthDp(idle, 1f, 904) < 58f)
    }

    @Test
    fun `배율이 커지면 기둥 폭도 같은 비율로 커진다`() {
        val small = VerticalPill.widthDp(idle, 0.7f, 904)
        val normal = VerticalPill.widthDp(idle, 1f, 904)
        val large = VerticalPill.widthDp(idle, 1.35f, 904)

        assertEquals(VerticalPill.IDLE_WIDTH_DP * 0.7f, small, 0.01f)
        assertEquals(normal * 1.35f, large, 0.01f)
    }

    @Test
    fun `기둥은 화면 폭을 넘지 않는다`() {
        assertEquals(VerticalPill.COMPACT_WIDTH_DP, VerticalPill.widthDp(notification, 1f, 400), 0.01f)
        // 화면 폭 60dp 에 배율 1.35 면 36×1.35=48.6dp 이고, 여유 8dp 를 뺀 52dp 안에 들어갑니다.
        val narrow = VerticalPill.widthDp(notification, 1.35f, 60)
        assertEquals(VerticalPill.COMPACT_WIDTH_DP * 1.35f, narrow, 0.01f)
        assertTrue("좁은 화면($narrow dp)에서도 넘치지 않아야 합니다", narrow <= 52f)
        // 정말 좁은 화면(40dp)에서는 화면 폭 - 8dp 로 잘립니다.
        assertEquals(32f, VerticalPill.widthDp(notification, 1.35f, 40), 0.01f)
    }

    @Test
    fun `카메라 홀 자리는 배율에 비례해 항상 30dp 다`() {
        assertEquals(30f, VerticalPill.gapHeightDp(1f), 0.01f)
        assertEquals(30f * 0.7f, VerticalPill.gapHeightDp(0.7f), 0.01f)
        assertEquals(30f * 1.35f, VerticalPill.gapHeightDp(1.35f), 0.01f)
        assertEquals(30f * 1.35f, VerticalPill.gapHeightDp(3f), 0.01f)
    }

    @Test
    fun `34dp 폭 안에 100퍼센트 배터리가 들어간다`() {
        val scales = listOf(0.7f, 1f, 1.35f)
        for (s in scales) {
            val width = VerticalPill.widthDp(idle, s, 904)
            val needed = VerticalPill.minimumWidthForBattery(scale = s)
            assertTrue("배율 $s: 기둥($width dp)이 배터리(${needed}dp)보다 좁습니다", width >= needed)
        }
    }

    @Test
    fun `두 줄 시계는 한 글자 시계보다 폭이 넓고 34dp 안에 들어간다`() {
        val oneLine = VerticalPill.minimumWidthForClock(1, 1f)
        val twoLine = VerticalPill.minimumWidthForClock(2, 1f)
        assertTrue(twoLine > oneLine)
        assertEquals(
            2 * VerticalPill.CLOCK_CHAR_DP + VerticalPill.SIDE_PADDING_DP * 2f,
            twoLine,
            0.01f,
        )
        // `11` 두 글자는 34dp 폭에 여유 있게 들어갑니다.
        assertTrue(twoLine <= VerticalPill.IDLE_WIDTH_DP)
    }

    // ------------------------------------------------------------- 시각 두 줄

    @Test
    fun `시각은 시 위 분 아래 두 줄로 나뉜다`() {
        assertEquals(listOf("11", "08"), VerticalPill.clockLines("11:08"))
        assertEquals(listOf("9", "05"), VerticalPill.clockLines("9:05"))
        assertEquals(listOf("04", "32"), VerticalPill.clockLines("04:32"))
        // 한 자리 시각도 두 줄을 유지합니다.
        assertEquals(2, VerticalPill.clockLines("0:34").size)
    }

    @Test
    fun `콜론이 없거나 비어 있으면 규칙이 다르다`() {
        assertEquals(emptyList<String>(), VerticalPill.clockLines(""))
        assertEquals(emptyList<String>(), VerticalPill.clockLines("   "))
        assertEquals(listOf("타", "이", "머"), VerticalPill.clockLines("타이머"))
        // 끝에 콜론만 있는 이상한 값도 글자 단위로 안전하게 처리합니다.
        assertEquals(listOf("1", "2", ":"), VerticalPill.clockLines("12:"))
    }

    // --------------------------------------------------------- 세로쓰기 변환

    @Test
    fun `한글은 한 글자씩 위에서 아래로 내려쓴다`() {
        assertEquals(listOf("신", "한", "투", "자"), VerticalPill.toVerticalLines("신한투자"))
        assertEquals(
            listOf("장", "충", "코", "멘", "트"),
            VerticalPill.toVerticalLines("장충코멘트", maxChars = 6),
        )
    }

    @Test
    fun `공백은 줄을 차지하지 않는다`() {
        assertEquals(listOf("카", "카", "오", "톡"), VerticalPill.toVerticalLines(" 카카오 톡 "))
        assertEquals(listOf("배", "송", "조", "회"), VerticalPill.toVerticalLines("배송 조회"))
        assertEquals(emptyList<String>(), VerticalPill.toVerticalLines("   "))
        assertEquals(emptyList<String>(), VerticalPill.toVerticalLines(""))
    }

    @Test
    fun `영문과 숫자도 한 글자씩 쌓는다`() {
        assertEquals(
            listOf("G", "a", "l", "a", "x", "y"),
            VerticalPill.toVerticalLines("Galaxy", maxChars = 8),
        )
        assertEquals(listOf("S", "2", "4"), VerticalPill.toVerticalLines("S24"))
        assertEquals(listOf("6", "1", "%"), VerticalPill.toVerticalLines("61%"))
    }

    @Test
    fun `이모지는 한 덩어리로 유지한다`() {
        // 피부색이 붙은 손, 가족(ZWJ), 국기, 변형 선택자(❤️)
        assertEquals(listOf("👍🏽", "😀"), VerticalPill.toVerticalLines("👍🏽 😀"))
        assertEquals(listOf("👨‍👩‍👧", "!", "!"), VerticalPill.toVerticalLines("👨‍👩‍👧!!"))
        assertEquals(listOf("🇰🇷", "🇯🇵"), VerticalPill.toVerticalLines("🇰🇷🇯🇵"))
        assertEquals(listOf("❤️", "가"), VerticalPill.toVerticalLines("❤️가"))
    }

    @Test
    fun `최대 글자를 넘으면 마지막 줄이 세로 말줄임이 된다`() {
        val six = VerticalPill.toVerticalLines("가나다라마바사", maxChars = 6)
        assertEquals(6, six.size)
        assertEquals(listOf("가", "나", "다", "라", "마", VerticalPill.ELLIPSIS), six)

        val eight = VerticalPill.toVerticalLines("가나다라마바사아자차", maxChars = 8)
        assertEquals(8, eight.size)
        assertEquals(VerticalPill.ELLIPSIS, eight.last())

        // 딱 맞으면 말줄임이 붙지 않습니다.
        val exact = VerticalPill.toVerticalLines("가나다라마바", maxChars = 6)
        assertEquals(listOf("가", "나", "다", "라", "마", "바"), exact)
        // 아주 작은 제한에서도 빈 목록/예외 없이 안전합니다.
        assertEquals(listOf(VerticalPill.ELLIPSIS), VerticalPill.toVerticalLines("가나다", maxChars = 1))
        assertEquals(VerticalPill.IDLE_MAX_CHARS, 6)
        assertEquals(VerticalPill.COMPACT_MAX_CHARS, 8)
    }

    // ------------------------------------------------------------ 높이 클램프

    @Test
    fun `낮은 화면에서는 세로 글자 줄 수가 줄어든다`() {
        // 폴드 커버 가로(361dp)에서는 상한(8줄)까지 다 쓸 수 있습니다.
        val tall = VerticalPill.maxTextCharsForHeight(
            screenHeightDp = 361,
            fixedHeightDp = VerticalPill.gapHeightDp(1f) + VerticalPill.COMPACT_CHROME_DP,
            lineHeightDp = VerticalPill.TEXT_LINE_DP,
            limit = VerticalPill.COMPACT_MAX_CHARS,
        )
        assertEquals(VerticalPill.COMPACT_MAX_CHARS, tall)

        // 위아래가 짧은 멀티윈도우(140dp)에서는 몇 줄만 들어갑니다.
        val short = VerticalPill.maxTextCharsForHeight(
            screenHeightDp = 140,
            fixedHeightDp = VerticalPill.gapHeightDp(1f) + VerticalPill.COMPACT_CHROME_DP,
            lineHeightDp = VerticalPill.TEXT_LINE_DP,
            limit = VerticalPill.COMPACT_MAX_CHARS,
        )
        assertTrue("짧은 화면에서 $short 줄", short < tall)
        assertTrue("최소 한 줄은 남아야 합니다", short >= 1)
        // 화면 높이를 모르면(0) 줄이지 않고 상한을 그대로 씁니다.
        assertEquals(8, VerticalPill.maxTextCharsForHeight(0, 100f, 12.5f, 8))
        assertEquals(8, VerticalPill.maxTextCharsForHeight(361, 100f, 0f, 8))
    }

    @Test
    fun `IslandMetrics 는 창 보정값을 생략해도 홀 중심을 그대로 쓴다`() {
        val metrics = IslandMetrics(widthDp = 34f, heightDp = 210f, gapCenterXDp = 17f, gapCenterYDp = 92f)
        assertEquals(0f, metrics.windowShiftDp, 0.01f)
        assertEquals(17f, metrics.gapCenterXDp, 0.01f)
        assertEquals(92f, metrics.gapCenterYDp, 0.01f)
    }
}
