package com.example.foldisland.ui

import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.2 동적 가로 폭 계산 검증.
 *
 * 실기기 없이도 "평소 알약이 얼마나 좁아지는지 / 글자가 잘리지 않는지"를 확인할 수 있게
 * 폭 계산을 순수 함수로 분리했고, 여기서 그 규칙을 고정합니다.
 */
class IslandWidthTest {

    // 실측 근사값 — '0:34'(13sp monospace SemiBold), '80%'(12sp monospace), '☁️ 8°'(12sp)
    private val clockDp = 32f
    private val batteryDp = 22f
    private val weatherDp = 34f
    private val boltDp = 12.8f
    private val gapDp = IslandWidth.CAMERA_GAP_DP
    private val padDp = IslandWidth.IDLE_SIDE_PADDING_DP
    private val slackDp = IslandWidth.IDLE_SLACK_DP

    @Test
    fun `Idle 폭은 좌우 내용 + 카메라 홀 + 좌우 여백과 정확히 같다`() {
        val left = clockDp
        val right = weatherDp + 6f + batteryDp
        val width = IslandWidth.idleWidthDp(left, right, scale = 1f, screenWidthDp = 360)

        assertEquals(left + right + gapDp + padDp * 2 + slackDp, width, 0.01f)
    }

    @Test
    fun `날씨가 없으면 가장 좁고 날씨·충전이 붙으면 그만큼 넓어진다`() {
        val none = IslandWidth.idleWidthDp(clockDp, batteryDp, 1f, 360)
        val weather = IslandWidth.idleWidthDp(clockDp, weatherDp + 6f + batteryDp, 1f, 360)
        val charging = IslandWidth.idleWidthDp(
            clockDp,
            weatherDp + 6f + boltDp + 2f + batteryDp,
            1f,
            360,
        )

        assertTrue("날씨 없음($none) < 날씨 있음($weather)", none < weather)
        assertTrue("날씨 있음($weather) < 충전 중($charging)", weather < charging)
        // v1.3.1 의 248~256dp 고정 폭보다 확실히 좁아야 합니다.
        assertTrue("날씨 있음 알약이 200dp 미만이어야 합니다: $weather", weather < 200f)
        assertTrue("충전 중 알약이 210dp 미만이어야 합니다: $charging", charging < 210f)
    }

    @Test
    fun `자리수가 늘어난 11도 100퍼센트도 잘리지 않을 만큼 넓다`() {
        val left = clockDp
        val weatherWide = 40f // '☁️ 11°'
        val batteryFull = 30f // '100%'
        val width = IslandWidth.idleWidthDp(
            left,
            weatherWide + 6f + boltDp + 2f + batteryFull,
            1f,
            360,
        )

        val content = left + weatherWide + 6f + boltDp + 2f + batteryFull
        assertTrue("내용($content)이 알약에 다 들어가야 합니다", width > content)
    }

    @Test
    fun `글자가 아주 짧아도 최소 폭을 지킨다`() {
        assertEquals(IslandWidth.IDLE_MIN_DP, IslandWidth.idleWidthDp(4f, 4f, 1f, 360), 0.01f)
    }

    @Test
    fun `화면 폭보다 넓어지지 않는다`() {
        val width = IslandWidth.idleWidthDp(200f, 200f, 1f, 300)
        assertEquals(292f, width, 0.01f) // 300 - 8
    }

    @Test
    fun `배율은 0_7~1_35 로 제한되고 고정 여백에 반영된다`() {
        val wide = IslandWidth.idleWidthDp(0f, 0f, 2f, 360)
        assertEquals(IslandWidth.IDLE_MIN_DP * 1.35f, wide, 0.01f)

        val scaled = IslandWidth.idleWidthDp(clockDp * 1.35f, batteryDp * 1.35f, 1.35f, 360)
        val expected = (clockDp + batteryDp) * 1.35f + (gapDp + padDp * 2 + slackDp) * 1.35f
        assertEquals(expected, scaled, 0.01f)
    }

    @Test
    fun `홀 정렬값은 오른쪽 내용이 길면 오른쪽으로 간다`() {
        // 오른쪽이 60dp 더 길면 (60 - 2dp 여유) / 2 = 29dp 오른쪽으로
        assertEquals(29f, IslandWidth.gapShiftDp(clockDp, clockDp + 60f, 1f), 0.01f)
        // 좌우가 같으면 여유(2dp)의 절반만큼만 왼쪽으로
        assertEquals(-1f, IslandWidth.gapShiftDp(50f, 50f, 1f), 0.01f)
    }

    @Test
    fun `홀 위치와 창 보정값은 서로 반대 방향이다`() {
        val left = clockDp
        val right = clockDp + 60f
        assertEquals(
            -IslandWidth.gapOffsetDp(left, right, 1f),
            IslandWidth.gapShiftDp(left, right, 1f),
            0.01f,
        )
    }

    @Test
    fun `홀 정렬값은 창이 화면 밖으로 나가지 않게 제한된다`() {
        assertEquals(60f, IslandWidth.clampGapShiftDp(200f, 180f, 300), 0.01f)
        assertEquals(-60f, IslandWidth.clampGapShiftDp(-200f, 180f, 300), 0.01f)
        assertEquals(12f, IslandWidth.clampGapShiftDp(12f, 180f, 300), 0.01f)
    }

    @Test
    fun `Compact 는 짧은 내용 240dp 에서 긴 내용 296dp 까지 늘어난다`() {
        assertEquals(240f, IslandWidth.compactWidthDp(0, 1f, 360), 0.01f)
        assertEquals(240f + 6 * IslandWidth.COMPACT_CHAR_DP, IslandWidth.compactWidthDp(6, 1f, 360), 0.01f)
        assertEquals(296f, IslandWidth.compactWidthDp(12, 1f, 360), 0.01f)
        assertEquals(296f, IslandWidth.compactWidthDp(80, 1f, 360), 0.01f)
    }

    @Test
    fun `Compact 폭은 글자 수에 따라 단조 증가한다`() {
        var previous = 0f
        for (chars in 0..20) {
            val width = IslandWidth.compactWidthDp(chars, 1f, 360)
            assertTrue("chars=$chars 에서 줄어들면 안 됩니다", width >= previous)
            previous = width
        }
    }

    @Test
    fun `Compact 폭도 화면 폭을 넘지 않는다`() {
        assertEquals(284f, IslandWidth.compactWidthDp(20, 1f, 300), 0.01f) // 300 - 16
    }

    @Test
    fun `Compact 글자 수는 그 카드에서 실제로 그리는 글자를 센다`() {
        assertEquals(
            11,
            IslandWidth.compactContentChars(
                IslandData(mode = IslandMode.NOTIFICATION, title = "안녕하세요 반갑습니다", appLabel = "카카오톡"),
            ),
        )
        assertEquals(
            8,
            IslandWidth.compactContentChars(
                IslandData(mode = IslandMode.MUSIC, title = "Dynamite (feat. BTS)"),
            ),
        )
        assertEquals(
            6,
            IslandWidth.compactContentChars(
                IslandData(mode = IslandMode.LIVE, etaText = "12분", destination = "강남역", appLabel = "티맵"),
            ),
        )
        assertEquals(
            0,
            IslandWidth.compactContentChars(IslandData(mode = IslandMode.CHARGING)),
        )
    }
}
