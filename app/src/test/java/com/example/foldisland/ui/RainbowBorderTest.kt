package com.example.foldisland.ui

import com.example.foldisland.IslandMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.4.0 — 무지개 테두리 빛의 **활성 조건**과 시간·색 계산 검증.
 *
 * 화면 없이 검증할 수 있도록 [RainbowBorder] 는 안드로이드·Compose 타입을 쓰지 않습니다.
 * 여기서 고정하는 것:
 * - 알림 펄스는 3.5~4초(3.8초) 안에 확실히 꺼지고, 밝기는 줄기만 한다.
 * - 음악 빛은 **재생 중일 때만** 돌고 일시정지·다른 모드에서는 꺼진다.
 * - 설정 토글과 접힘(펼친 카드·앱 서랍) 조건의 조합.
 * - 연달아 온 알림은 펄스 시작 시각을 새로 잡아 타이머를 리셋한다.
 * - 무지개 그라데이션 위치는 항상 정렬·0~1 안이고, 회전해도 이음매가 생기지 않는다.
 */
class RainbowBorderTest {

    // ------------------------------------------------------------ 알림 펄스 시간

    @Test
    fun `펄스는 3_5초에서 4초 사이에 끝난다`() {
        assertTrue(RainbowBorder.PULSE_DURATION_MS in 3_500L..4_000L)
        assertEquals(RainbowBorder.PULSE_HOLD_MS + RainbowBorder.PULSE_FADE_MS, RainbowBorder.PULSE_DURATION_MS)
        assertTrue(RainbowBorder.PULSE_FADE_MS > 0L)
    }

    @Test
    fun `펄스는 도착 직후부터 유지 시간까지 가득 차 있다`() {
        assertEquals(1f, RainbowBorder.pulseAlpha(0L), 0.0001f)
        assertEquals(1f, RainbowBorder.pulseAlpha(1L), 0.0001f)
        assertEquals(1f, RainbowBorder.pulseAlpha(RainbowBorder.PULSE_HOLD_MS), 0.0001f)
    }

    @Test
    fun `펄스는 사라지는 동안 줄기만 하고 끝에서 0 이 된다`() {
        var previous = 1f
        var t = RainbowBorder.PULSE_HOLD_MS
        while (t < RainbowBorder.PULSE_DURATION_MS) {
            val alpha = RainbowBorder.pulseAlpha(t)
            assertTrue("t=$t alpha=$alpha 는 이전($previous)보다 작거나 같아야 합니다", alpha <= previous + 0.0001f)
            assertTrue(alpha in 0f..1f)
            previous = alpha
            t += 50L
        }
        assertEquals(0f, RainbowBorder.pulseAlpha(RainbowBorder.PULSE_DURATION_MS), 0.0001f)
        assertEquals(0f, RainbowBorder.pulseAlpha(RainbowBorder.PULSE_DURATION_MS + 5_000L), 0.0001f)
    }

    @Test
    fun `펄스가 끝나기 전에는 반쯤 흐려져 있다`() {
        val middle = RainbowBorder.PULSE_HOLD_MS + RainbowBorder.PULSE_FADE_MS / 2
        val alpha = RainbowBorder.pulseAlpha(middle)
        assertTrue("중간 밝기 $alpha", alpha in 0.2f..0.8f)
    }

    @Test
    fun `시작 전(음수 경과)에는 펄스가 없다`() {
        assertEquals(0f, RainbowBorder.pulseAlpha(-1L), 0.0001f)
        assertEquals(0f, RainbowBorder.pulseAlpha(-10_000L), 0.0001f)
    }

    @Test
    fun `펄스 활성 여부는 시작 시각과 지금 시각으로 정해진다`() {
        val at = 1_000_000L
        assertTrue(RainbowBorder.pulseActive(at, at))
        assertTrue(RainbowBorder.pulseActive(at, at + RainbowBorder.PULSE_DURATION_MS - 1))
        assertFalse(RainbowBorder.pulseActive(at, at + RainbowBorder.PULSE_DURATION_MS))
        // 알림이 한 번도 없었으면(0) 항상 꺼져 있습니다.
        assertFalse(RainbowBorder.pulseActive(0L, 0L))
        assertFalse(RainbowBorder.pulseActive(0L, 1_000_000L))
    }

    @Test
    fun `연달아 온 알림은 펄스 시작 시각을 새로 잡는다`() {
        val first = 5_000L
        val second = RainbowBorder.nextPulseAt(first, first + 2_000L)
        assertEquals(first + 2_000L, second)
        assertTrue(second > first)
        // 새 알림 시점에서 타이머가 다시 가득 찬 상태로 시작합니다.
        assertEquals(1f, RainbowBorder.pulseAlpha(second - second), 0.0001f)

        // 같은 밀리초에 두 알림이 와도 값은 반드시 달라져야 합니다(Compose 가 새 펄스로 인식).
        val sameMs = RainbowBorder.nextPulseAt(7_000L, 7_000L)
        assertTrue(sameMs > 7_000L)
        assertTrue(RainbowBorder.nextPulseAt(sameMs, 7_000L) > sameMs)
    }

    // ------------------------------------------------------------ 음악 빛 조건

    @Test
    fun `음악 빛은 음악이 재생 중일 때만 돈다`() {
        assertTrue(RainbowBorder.musicActive(IslandMode.MUSIC, playing = true))
        assertFalse("일시정지는 멈춥니다", RainbowBorder.musicActive(IslandMode.MUSIC, playing = false))
        // 다른 모드에서는 재생 플래그와 상관없이 돌지 않습니다.
        assertFalse(RainbowBorder.musicActive(IslandMode.NOTIFICATION, playing = true))
        assertFalse(RainbowBorder.musicActive(IslandMode.IDLE, playing = true))
        assertFalse(RainbowBorder.musicActive(IslandMode.TIMER, playing = true))
        assertFalse(RainbowBorder.musicActive(IslandMode.ALBUM, playing = true))
    }

    @Test
    fun `음악 빛은 멈출수록 회전이 느려진다`() {
        assertEquals(1f, RainbowBorder.musicTurnSpeed(1f), 0.0001f)
        assertEquals(RainbowBorder.MUSIC_SLOWDOWN, RainbowBorder.musicTurnSpeed(0f), 0.0001f)
        assertTrue(RainbowBorder.musicTurnSpeed(0.5f) < RainbowBorder.musicTurnSpeed(1f))
        assertTrue(RainbowBorder.musicTurnSpeed(0.5f) > RainbowBorder.musicTurnSpeed(0f))
        // 범위를 벗어난 값도 안전합니다.
        assertEquals(1f, RainbowBorder.musicTurnSpeed(3f), 0.0001f)
        assertEquals(RainbowBorder.MUSIC_SLOWDOWN, RainbowBorder.musicTurnSpeed(-1f), 0.0001f)
        assertEquals(RainbowBorder.MUSIC_SLOWDOWN, RainbowBorder.musicTurnSpeed(Float.NaN), 0.0001f)
    }

    // ------------------------------------------------------ 설정 토글·펼침 조합

    @Test
    fun `접힌 알약일 때만 테두리를 그린다`() {
        assertTrue(RainbowBorder.collapsed(expanded = false, drawerOpen = false))
        assertFalse("펼친 카드에서는 숨깁니다", RainbowBorder.collapsed(expanded = true, drawerOpen = false))
        assertFalse("앱 서랍이 열리면 숨깁니다", RainbowBorder.collapsed(expanded = false, drawerOpen = true))
        assertFalse(RainbowBorder.collapsed(expanded = true, drawerOpen = true))
    }

    @Test
    fun `토글을 끄면 이벤트가 있어도 빛이 나오지 않는다`() {
        assertTrue(RainbowBorder.rimVisible(enabled = true, collapsed = true, active = true))
        assertFalse(RainbowBorder.rimVisible(enabled = false, collapsed = true, active = true))
        assertFalse(RainbowBorder.rimVisible(enabled = true, collapsed = true, active = false))
        assertFalse(RainbowBorder.rimVisible(enabled = true, collapsed = false, active = true))
        assertFalse(RainbowBorder.rimVisible(enabled = false, collapsed = false, active = false))
    }

    @Test
    fun `알림과 음악 토글은 서로 섞이지 않는다`() {
        // 알림 토글만 끈 경우: 펄스는 숨고 음악 빛은 그대로입니다.
        val pulseOff = RainbowBorder.rimVisible(
            enabled = false,
            collapsed = true,
            active = RainbowBorder.pulseActive(1_000L, 1_500L),
        )
        val musicOn = RainbowBorder.rimVisible(
            enabled = true,
            collapsed = true,
            active = RainbowBorder.musicActive(IslandMode.MUSIC, playing = true),
        )
        assertFalse(pulseOff)
        assertTrue(musicOn)
    }

    // ------------------------------------------------------------ 회전 위치

    @Test
    fun `회전 위치는 0과 1 사이를 반복한다`() {
        assertEquals(0f, RainbowBorder.turnPhase(0L, 1_000L), 0.0001f)
        assertEquals(0.5f, RainbowBorder.turnPhase(500L, 1_000L), 0.0001f)
        assertEquals(0f, RainbowBorder.turnPhase(1_000L, 1_000L), 0.0001f)
        assertEquals(0.25f, RainbowBorder.turnPhase(2_250L, 1_000L), 0.0001f)
        // 0 이하 시간·회전은 0 입니다.
        assertEquals(0f, RainbowBorder.turnPhase(-5L, 1_000L), 0.0001f)
        assertEquals(0f, RainbowBorder.turnPhase(500L, 0L), 0.0001f)
    }

    @Test
    fun `음악 빛은 알림 펄스보다 천천히 돈다`() {
        assertTrue(RainbowBorder.MUSIC_TURN_MS > RainbowBorder.PULSE_TURN_MS)
        // 펄스 한 번(3.8초)에 두 바퀴 이상 돕니다.
        assertTrue(RainbowBorder.PULSE_DURATION_MS / RainbowBorder.PULSE_TURN_MS >= 2L)
    }

    // ------------------------------------------------------------ 색·그라데이션

    @Test
    fun `그라데이션 위치는 항상 정렬되어 있고 0과 1을 포함한다`() {
        for (phase in listOf(0f, 0.13f, 0.5f, 0.77f, 1f, -0.4f, 3.2f)) {
            val offsets = RainbowBorder.sweepOffsets(phase)
            assertEquals("phase=$phase 시작은 0", 0f, offsets.first(), 0.0001f)
            assertEquals("phase=$phase 끝은 1", 1f, offsets.last(), 0.0001f)
            assertTrue("phase=$phase 는 조각이 넉넉해야 합니다", offsets.size >= RainbowBorder.HUE_STOPS)
            assertTrue(offsets.zipWithNext().all { (a, b) -> a < b })
            assertTrue(offsets.all { it in 0f..1f })
        }
    }

    @Test
    fun `그라데이션 위치는 회전해도 이음매가 없다`() {
        // 0 과 1 의 색이 같아야 둘레가 끊기지 않습니다.
        for (phase in listOf(0f, 0.2f, 0.35f, 0.5f, 0.9f)) {
            val hueAtStart = RainbowBorder.hueAt(0f, phase)
            val hueAtEnd = RainbowBorder.hueAt(1f, phase)
            assertEquals("phase=$phase", hueAtStart, hueAtEnd, 0.0001f)
        }
        // 회전하면 색이 실제로 옮겨 갑니다.
        assertEquals(0.5f, RainbowBorder.hueAt(0.75f, 0.25f), 0.0001f)
        assertEquals(0.9f, RainbowBorder.hueAt(0.1f, 0.2f), 0.0001f)
    }

    @Test
    fun `색상환 위치는 0과 1로 접힌다`() {
        assertEquals(0.25f, RainbowBorder.normalize01(0.25f), 0.0001f)
        assertEquals(0.25f, RainbowBorder.normalize01(1.25f), 0.0001f)
        assertEquals(0.75f, RainbowBorder.normalize01(-0.25f), 0.0001f)
        assertEquals(0f, RainbowBorder.normalize01(0f), 0.0001f)
        assertEquals(0f, RainbowBorder.normalize01(Float.NaN), 0.0001f)
    }

    @Test
    fun `무지개색은 빨강-초록-파랑 순서다`() {
        val red = RainbowBorder.rgbFromHue(0f)
        assertEquals(1f, red[0], 0.0001f)
        assertTrue(red[1] < 0.2f && red[2] < 0.2f)

        val green = RainbowBorder.rgbFromHue(1f / 3f)
        assertEquals(1f, green[1], 0.0001f)
        assertTrue(green[0] < 0.2f && green[2] < 0.2f)

        val blue = RainbowBorder.rgbFromHue(2f / 3f)
        assertEquals(1f, blue[2], 0.0001f)
        assertTrue(blue[0] < 0.2f && blue[1] < 0.2f)

        // 어떤 색이든 0~1 안입니다.
        for (i in 0..36) {
            val rgb = RainbowBorder.rgbFromHue(i / 36f)
            assertTrue(rgb.all { it in 0f..1f })
        }
    }

    @Test
    fun `혜성 꼬리는 머리에서 밝고 꼬리 끝에서 0 이다`() {
        assertEquals(1f, RainbowBorder.cometEnvelope(0f), 0.0001f)
        assertEquals(0f, RainbowBorder.cometEnvelope(RainbowBorder.COMET_TAIL), 0.0001f)
        assertEquals(0f, RainbowBorder.cometEnvelope(0.9f), 0.0001f)
        assertEquals(0f, RainbowBorder.cometEnvelope(1f), 0.0001f)
        // 꼬리 안쪽은 갈수록 어두워집니다.
        val near = RainbowBorder.cometEnvelope(0.1f)
        val far = RainbowBorder.cometEnvelope(0.35f)
        assertTrue(near > far)
        assertTrue(far > 0f)
    }

    @Test
    fun `빛의 두께는 얇은 심 안쪽에 글로우와 번짐이 겹친다`() {
        assertTrue(RainbowBorder.CORE_DP < RainbowBorder.GLOW_DP)
        assertTrue(RainbowBorder.GLOW_DP < RainbowBorder.HALO_DP)
        // 세 겹의 밝기는 심이 가장 밝고 번짐이 가장 옅습니다.
        assertTrue(RainbowBorder.HALO_ALPHA < RainbowBorder.GLOW_ALPHA)
        assertTrue(RainbowBorder.GLOW_ALPHA < RainbowBorder.CORE_ALPHA)
        assertTrue(RainbowBorder.CORE_ALPHA <= 1f)
        // 전체 빛은 알약 두께(32/36dp)에 비해 얇아야 글자·아이콘을 가리지 않습니다.
        assertTrue(RainbowBorder.HALO_DP <= 6f)
    }

    @Test
    fun `혜성 머리는 살짝 하얗게 달궈 회전하는 머리가 보인다`() {
        assertEquals(RainbowBorder.COMET_WHITE, RainbowBorder.cometWhiteness(0f), 0.0001f)
        assertEquals(0f, RainbowBorder.cometWhiteness(RainbowBorder.COMET_TAIL), 0.0001f)
        assertTrue(RainbowBorder.COMET_WHITE in 0f..1f)
        // 머리에서 멀어질수록 흰빛도 줄어듭니다.
        assertTrue(RainbowBorder.cometWhiteness(0.2f) < RainbowBorder.cometWhiteness(0.05f))
    }
}
