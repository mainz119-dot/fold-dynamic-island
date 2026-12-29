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
        // 오른쪽이 60dp 더 길면 60 / 2 = 30dp 오른쪽으로
        assertEquals(30f, IslandWidth.gapShiftDp(clockDp, clockDp + 60f, 1f), 0.01f)
        // 좌우가 같으면 홀은 알약 정중앙 (v1.3.3: 여유는 양 끝이 반씩 가져가 홀을 흘리지 않음)
        assertEquals(0f, IslandWidth.gapShiftDp(50f, 50f, 1f), 0.01f)
    }

    /**
     * v1.3.3 회귀 테스트 — `6:39` 의 마지막 `9` 가 잘리지 않도록, 시계 칸에는 측정 폭 말고도
     * **양쪽 6dp 씩(IDLE_SLACK_DP/2)** 의 여유가 항상 남아 있어야 합니다.
     *
     * 예전(v1.3.2)에는 왼쪽 시계 칸이 weight(1f) 라서 오른쪽 묶음이 조금만 넓어져도 시계 칸이
     * 그만큼 줄었습니다. 이제는 양 끝 Spacer 가 남는 폭을 먹으므로 시계 칸은 측정 폭 그대로입니다.
     */
    @Test
    fun `시계 칸에는 배율과 시각에 관계없이 6dp 이상 여유가 남는다`() {
        val scales = listOf(0.7f, 0.85f, 1f, 1.15f, 1.25f, 1.35f)
        val clocks = listOf("0:07", "6:39", "9:59", "10:00", "12:59", "23:59")
        for (s in scales) {
            for (clock in clocks) {
                val clockW = widthOfClock(clock, s)
                val right = (weatherDp + 6f + boltDp + 2f + batteryDp) * s
                val width = IslandWidth.idleWidthDp(clockW, right, s, 360)
                val clockRoom = width - (gapDp + padDp * 2) * s - right
                assertTrue(
                    "배율 $s, '$clock': 시계 칸($clockRoom dp) 이 글자 폭($clockW dp) + 6dp 여유보다 좁습니다",
                    clockRoom >= clockW + 6f * s - 0.01f,
                )
            }
        }
    }

    /**
     * v1.3.3 회귀 테스트 — 글꼴 측정값이 실제 그려지는 폭보다 **10% 작게** 나와도(글꼴 대쳴·
     * 렌더링 오차) 두 자리 시각이 잘리지 않아야 합니다. v1.3.2 의 여유(2dp)로는 4글자 시각
     * (≈31dp)의 6% 만 커버되어 `9` 한 글자가 통째로 사라질 수 있었습니다.
     */
    @Test
    fun `측정값이 10퍼센트 작아도 시계는 잘리지 않는다`() {
        val scales = listOf(0.7f, 1f, 1.15f, 1.35f)
        for (s in scales) {
            for (clock in listOf("6:39", "10:00", "23:59")) {
                val actual = widthOfClock(clock, s)
                val underthe = actual * 0.9f
                val right = (weatherDp + 6f + batteryDp) * s * 0.9f
                val width = IslandWidth.idleWidthDp(underthe, right, s, 360)
                val clockRoom = width - (gapDp + padDp * 2) * s - right
                assertTrue(
                    "배율 $s, '$clock': 측정 오차 10% 에서 잘림 ($clockRoom < $actual)",
                    clockRoom >= actual - 0.01f,
                )
            }
        }
    }

    @Test
    fun `여유가 커져도 홀 정렬값은 좌우 내용 차이의 절반 그대로다`() {
        // 여유(12dp)를 키우기 전과 같은 값 — 여유는 양 끝이 반씩 가져가므로 홀이 흘지 않습니다.
        assertEquals(-20f, IslandWidth.gapOffsetDp(clockDp, clockDp + 40f, 1f), 0.01f)
        assertEquals(20f, IslandWidth.gapOffsetDp(clockDp + 40f, clockDp, 1f), 0.01f)
        assertEquals(0f, IslandWidth.gapOffsetDp(clockDp, clockDp, 1.35f), 0.01f)
    }

    /** 13sp monospace SemiBold 한 글자 ≈ 7.8dp (실측 근사). */
    private fun widthOfClock(clock: String, scale: Float): Float = clock.length * CLOCK_CHAR_DP * scale

    companion object {
        private const val CLOCK_CHAR_DP = 7.8f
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

    // ------------------------------------------------ v1.3.7 가로 길이·카메라 홀 위치

    @Test
    fun `가로 길이 배율은 알약 가로 폭에만 곱해진다`() {
        val left = clockDp
        val right = weatherDp + 6f + batteryDp
        val base = IslandWidth.idleWidthDp(left, right, 1f, 360)
        val long = IslandWidth.idleWidthDp(left, right, 1f, 360, 1.25f)
        val short = IslandWidth.idleWidthDp(left, right, 1f, 360, 0.7f)

        assertEquals(base * 1.25f, long, 0.01f)
        // v1.6.6: 0.7배는 내용(시계·배터리 등)이 잘리지 않는 하한에서 멈칫니다.
        assertEquals(IslandWidth.idleContentFloorDp(left, right, 1f), short, 0.01f)
        assertTrue("0.7배여도 내용보다 좁아지면 안 됩니다", short >= left + right + gapDp + padDp * 2 - 0.01f)
        // 1.25× 는 메인 화면 기본값 — 커버보다 25% 길다 (v1.3.7)
        assertTrue("메인 기본 알약이 커버보다 길어야 합니다", long > base)
    }

    @Test
    fun `가로 길이 배율은 0_7~1_8 로 제한된다`() {
        assertEquals(1.8f, IslandWidth.clampWidthScale(3f), 0.001f)
        assertEquals(0.7f, IslandWidth.clampWidthScale(0.1f), 0.001f)
        assertEquals(1.0f, IslandWidth.clampWidthScale(Float.NaN), 0.001f)
        // 배율을 크게 준 알약도 화면 폭(여백 8dp)을 넘지 않습니다.
        assertEquals(292f, IslandWidth.idleWidthDp(200f, 200f, 1f, 300, 1.8f), 0.01f)
    }

    @Test
    fun `Compact 가로 길이도 배율을 따르고 화면 폭에서 멈춘다`() {
        assertEquals(240f * 1.25f, IslandWidth.compactWidthDp(0, 1f, 400, 1.25f), 0.01f)
        assertEquals(296f * 1.25f, IslandWidth.compactWidthDp(20, 1f, 400, 1.25f), 0.01f)
        // 296 × 1.8 = 532.8dp 는 300dp 화면에서 284dp 로 잘립니다.
        assertEquals(284f, IslandWidth.compactWidthDp(20, 1f, 300, 1.8f), 0.01f)
    }

    @Test
    fun `카메라 홀 위치만큼 홀 중심과 창 보정값이 반대로 움직인다`() {
        // 좌우가 같으면 홀은 알약 가운데 — 사용자가 옮긴 값만큼 그대로 이동합니다.
        assertEquals(25f, IslandWidth.gapOffsetDp(50f, 50f, 1f, 25f), 0.01f)
        assertEquals(-25f, IslandWidth.gapShiftDp(50f, 50f, 1f, 25f), 0.01f)
        // 좌우 내용 차이(-20dp)와 사용자 보정(+10dp)이 함께 반영됩니다.
        assertEquals(-10f, IslandWidth.gapOffsetDp(clockDp, clockDp + 40f, 1f, 10f), 0.01f)
        // 보정을 주지 않으면 v1.3.6 까지와 똑같습니다.
        assertEquals(
            IslandWidth.gapOffsetDp(clockDp, clockDp + 40f, 1f),
            IslandWidth.gapOffsetDp(clockDp, clockDp + 40f, 1f, 0f),
            0.01f,
        )
    }

    @Test
    fun `카메라 홀 위치는 ±40dp 를 넘지 않는다`() {
        assertEquals(40f, IslandWidth.clampManualGapDp(120f), 0.01f)
        assertEquals(-40f, IslandWidth.clampManualGapDp(-120f), 0.01f)
        assertEquals(0f, IslandWidth.clampManualGapDp(0f), 0.01f)
        assertEquals(40f, IslandWidth.GAP_OFFSET_LIMIT_DP.toFloat(), 0.01f)
    }

    @Test
    fun `홀을 옮긴 만큼 폭이 2배로 늘어 반대쪽 글자가 잘리지 않는다`() {
        val left = clockDp
        val right = weatherDp + 6f + batteryDp
        val base = IslandWidth.idleWidthDp(left, right, 1f, 1000)
        assertEquals(base + 60f, IslandWidth.idleWidthDp(left, right, 1f, 1000, 1f, 30f), 0.01f)
        assertEquals(base + 60f, IslandWidth.idleWidthDp(left, right, 1f, 1000, 1f, -30f), 0.01f)
        assertEquals(60f, IslandWidth.gapHoleSpacerDp(30f), 0.01f)
        assertEquals(60f, IslandWidth.gapHoleSpacerDp(-30f), 0.01f)
        assertEquals(0f, IslandWidth.gapHoleSpacerDp(0f), 0.01f)
    }

    @Test
    fun `홀을 어느 쪽으로 옮겨도 시계 칸 폭은 그대로 남는다`() {
        val s = 1f
        val left = widthOfClock("9:59", s)
        val right = (weatherDp + 6f + boltDp + 2f + batteryDp) * s
        val fixed = (gapDp + padDp * 2 + slackDp) * s
        for (d in listOf(-40f, -25f, -6f, 0f, 6f, 25f, 40f)) {
            val width = IslandWidth.idleWidthDp(left, right, s, 1000, 1f, d)
            val clockRoom = width - right - fixed - IslandWidth.gapHoleSpacerDp(d)
            assertTrue(
                "홀 보정 ${d}dp: 시계 칸($clockRoom dp)이 글자 폭($left dp)보다 좁습니다",
                clockRoom >= left - 0.01f,
            )
        }
    }

    @Test
    fun `가로 길이는 글자·홀 자리를 바꾸지 않고 남는 폭만 늘린다`() {
        // 배치는 양 끝 `Spacer(weight(1f))` 가 남는 폭을 나눠 가지므로, 가로 배율을 키운 만큼은
        // 양 끝 여유로만 가고 카메라 홀 자리(30dp)와 글자 폭은 그대로입니다.
        val left = clockDp
        val right = weatherDp + 6f + batteryDp
        val base = IslandWidth.idleWidthDp(left, right, 1f, 360)
        for (w in listOf(0.7f, 1f, 1.25f, 1.8f)) {
            val width = IslandWidth.idleWidthDp(left, right, 1f, 360, w)
            // v1.6.6: 줄이는 배율은 내용이 잘리지 않는 하한에서 멈칫니다.
            val expected = maxOf(base * w, IslandWidth.idleContentFloorDp(left, right, 1f))
            assertEquals(expected, width, 0.01f)
            // 홀 중심은 알약 가운데(좌우 내용이 같으면 0) 그대로입니다.
            assertEquals(0f, IslandWidth.gapOffsetDp(left, left, 1f), 0.01f)
        }
    }

    // ------------------------------------------------ v1.6.6 내용 잘림 방지 하한

    @Test
    fun `내용 하한은 좌우 여백과 카메라 홀을 포함하고 홀 이동만큼 늘어난다`() {
        // 좌 32 + 우 62 + 여백 16×2 + 홀 30 = 156
        assertEquals(156f, IslandWidth.idleContentFloorDp(32f, 62f, 1f), 0.01f)
        // 홀을 10dp 옮기면 빈 자리 20dp 가 더해집니다.
        assertEquals(176f, IslandWidth.idleContentFloorDp(32f, 62f, 1f, 10f), 0.01f)
        assertEquals(176f, IslandWidth.idleContentFloorDp(32f, 62f, 1f, -10f), 0.01f)
        // 배율도 따라갑니다.
        assertEquals(156f * 1.25f, IslandWidth.idleContentFloorDp(40f, 77.5f, 1.25f), 0.01f)
        // 음수·0 은 깨끗하게 처리
        assertEquals(62f, IslandWidth.idleContentFloorDp(-10f, 0f, 1f), 0.01f)
    }

    @Test
    fun `커버 화면 시계+무음+와이파이 꺼짐+날씨+배터리는 어떤 가로 배율에서도 잘리지 않는다`() {
        // 실기기 제보(v1.6.6): 커버 화면에서 와이파이 꺼짐 아이콘 오른쪽이 잘림.
        val clock = widthOfClock("17:47", 1f)
        val left = clock + (4f + 11f) + (4f + 11f) // 시계 + 무음 + 와이파이 꺼짐
        val right = (18f + 5f) + (26f + 6f) + 22f // 썸네일 + 날씨 + 배터리 %
        val fixed = IslandWidth.CAMERA_GAP_DP + IslandWidth.IDLE_SIDE_PADDING_DP * 2f
        for (w in listOf(0.7f, 0.8f, 0.85f, 1f, 1.25f, 1.8f)) {
            val width = IslandWidth.idleWidthDp(left, right, 1f, 360, w)
            val contentRoom = width - fixed
            assertTrue(
                "가로 배율 $w: 내용 자리($contentRoom)가 좌우 내용(${left + right})보다 좁습니다",
                contentRoom >= left + right - 0.01f,
            )
            assertTrue(
                "가로 배율 $w: 하한(${IslandWidth.idleContentFloorDp(left, right, 1f)})보다 좁습니다 — $width",
                width >= IslandWidth.idleContentFloorDp(left, right, 1f) - 0.01f,
            )
        }
    }

    @Test
    fun `가로 배율을 줄여도 내용 하한에서 멈추고 화면 폭은 넘지 않는다`() {
        // 시계·아이콘 포함 내용이 좌 69 + 우 76
        val floor = IslandWidth.idleContentFloorDp(69f, 76f, 1f)
        assertEquals(207f, floor, 0.01f)
        // 0.7× 를 주어도 하한(207) 에서 멈칫니다.
        assertEquals(207f, IslandWidth.idleWidthDp(69f, 76f, 1f, 360, 0.7f), 0.01f)
        // 1.0× 이상은 그대로 배율을 따릅니다.
        assertEquals(219f, IslandWidth.idleWidthDp(69f, 76f, 1f, 360, 1f), 0.01f)
        assertEquals(219f * 1.25f, IslandWidth.idleWidthDp(69f, 76f, 1f, 360, 1.25f), 0.01f)
        // 아무리 내용이 넓어도 화면 폭(300 − 8)을 넘지 않습니다.
        assertEquals(292f, IslandWidth.idleWidthDp(200f, 200f, 1f, 300, 0.7f), 0.01f)
    }
}
