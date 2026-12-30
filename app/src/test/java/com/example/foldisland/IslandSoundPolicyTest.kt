package com.example.foldisland

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * v1.6.7 — 펼침·접힘 효과음("삐욕 / 삐곡") 정책 검증. v1.6.8 — 블루투스 오디오 연결 보완.
 * v1.6.9 — 기기 볼륨 비율 반영·효과음 크기 슬라이더(10~100%, 기본 60%)·볼륨 0 음소거.
 *
 * - 실제 상태 전이에서만 1회 (리컴포지션·중복 콜백·서비스 시작 초기 상태는 조용)
 * - 설정 OFF · 무음 · 진동 모드 차단, 벨소리 모드에서만 재생
 * - v1.6.8: 무음·진동 모드라도 블루투스 오디오 출력이 연결돼 있으면 재생 · 미디어 스트림 사용
 * - v1.6.9: 기준 스트림 볼륨 0이면 재생 안 함 · 지각 곡선(지수 1.3) + 30% 이하 약한 추가 감쇠 · 슬라이더 10~100
 * - `res/raw` WAV 두 개의 형식(16-bit PCM 모노) · 길이 · 클리핑 · 페이드 · 음높이 방향
 */
class IslandSoundPolicyTest {

    private val normal = AudioManager.RINGER_MODE_NORMAL
    private val silent = AudioManager.RINGER_MODE_SILENT
    private val vibrate = AudioManager.RINGER_MODE_VIBRATE

    // ------------------------------------------------ 전이 판정

    @Test
    fun `접힘에서 펼침으로 바뀔 때 펼침 소리, 펼침에서 접힘으로 바뀔 때 접힘 소리`() {
        assertEquals(
            IslandSoundEvent.EXPAND,
            IslandSoundPolicy.eventFor(previousOpen = false, open = true),
        )
        assertEquals(
            IslandSoundEvent.COLLAPSE,
            IslandSoundPolicy.eventFor(previousOpen = true, open = false),
        )
    }

    @Test
    fun `상태가 그대로면 소리를 내지 않는다`() {
        assertEquals(IslandSoundEvent.NONE, IslandSoundPolicy.eventFor(false, false))
        assertEquals(IslandSoundEvent.NONE, IslandSoundPolicy.eventFor(true, true))
        // 직전 상태를 모르는 첫 보고(서비스 시작 초기 상태)도 조용합니다.
        assertEquals(IslandSoundEvent.NONE, IslandSoundPolicy.eventFor(null, true))
        assertEquals(IslandSoundEvent.NONE, IslandSoundPolicy.eventFor(null, false))
    }

    @Test
    fun `설정이 켜져 있고 벨소리 모드일 때만 재생한다`() {
        assertTrue(IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = normal))
        assertFalse("설정 OFF", IslandSoundPolicy.shouldPlay(enabled = false, ringerMode = normal))
        assertFalse("무음 모드", IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = silent))
        assertFalse("진동 모드", IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = vibrate))
        assertFalse(
            "설정 OFF + 무음",
            IslandSoundPolicy.shouldPlay(enabled = false, ringerMode = silent),
        )
    }

    @Test
    fun `decide 는 전이 방향과 설정·소리 모드를 모두 반영한다`() {
        assertEquals(
            IslandSoundEvent.EXPAND,
            IslandSoundPolicy.decide(false, true, enabled = true, ringerMode = normal),
        )
        assertEquals(
            IslandSoundEvent.COLLAPSE,
            IslandSoundPolicy.decide(true, false, enabled = true, ringerMode = normal),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(false, true, enabled = false, ringerMode = normal),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(false, true, enabled = true, ringerMode = silent),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(true, false, enabled = true, ringerMode = vibrate),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(true, true, enabled = true, ringerMode = normal),
        )
    }

    // ------------------------------------------------ v1.6.8 블루투스 오디오 연결 보완

    @Test
    fun `무음이나 진동 모드라도 블루투스 오디오가 연결돼 있으면 재생을 허용한다`() {
        assertTrue(
            "무음 + 블루투스",
            IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = silent, bluetoothConnected = true),
        )
        assertTrue(
            "진동 + 블루투스",
            IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = vibrate, bluetoothConnected = true),
        )
        assertTrue(
            "벨소리 + 블루투스",
            IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = normal, bluetoothConnected = true),
        )
        // 블루투스 연결이 없으면 무음·진동 모드는 그대로 조용합니다.
        assertFalse(
            "무음 + 블루투스 없음",
            IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = silent, bluetoothConnected = false),
        )
        assertFalse(
            "진동 + 블루투스 없음",
            IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = vibrate, bluetoothConnected = false),
        )
    }

    @Test
    fun `설정이 꺼져 있으면 블루투스 오디오가 연결돼 있어도 재생하지 않는다`() {
        assertFalse(
            "설정 OFF + 무음 + 블루투스",
            IslandSoundPolicy.shouldPlay(enabled = false, ringerMode = silent, bluetoothConnected = true),
        )
        assertFalse(
            "설정 OFF + 진동 + 블루투스",
            IslandSoundPolicy.shouldPlay(enabled = false, ringerMode = vibrate, bluetoothConnected = true),
        )
        assertFalse(
            "설정 OFF + 벨소리 + 블루투스",
            IslandSoundPolicy.shouldPlay(enabled = false, ringerMode = normal, bluetoothConnected = true),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(
                previousOpen = false,
                open = true,
                enabled = false,
                ringerMode = silent,
                bluetoothConnected = true,
            ),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(
                previousOpen = true,
                open = false,
                enabled = false,
                ringerMode = vibrate,
                bluetoothConnected = true,
            ),
        )
    }

    @Test
    fun `진동이나 무음 모드와 블루투스 연결에서는 펼침과 접힘 소리를 모두 허용한다`() {
        assertEquals(
            IslandSoundEvent.EXPAND,
            IslandSoundPolicy.decide(false, true, enabled = true, ringerMode = silent, bluetoothConnected = true),
        )
        assertEquals(
            IslandSoundEvent.COLLAPSE,
            IslandSoundPolicy.decide(true, false, enabled = true, ringerMode = silent, bluetoothConnected = true),
        )
        assertEquals(
            IslandSoundEvent.EXPAND,
            IslandSoundPolicy.decide(false, true, enabled = true, ringerMode = vibrate, bluetoothConnected = true),
        )
        assertEquals(
            IslandSoundEvent.COLLAPSE,
            IslandSoundPolicy.decide(true, false, enabled = true, ringerMode = vibrate, bluetoothConnected = true),
        )
        // 블루투스가 없으면 같은 전이도 조용합니다.
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(false, true, enabled = true, ringerMode = silent, bluetoothConnected = false),
        )
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(true, false, enabled = true, ringerMode = vibrate, bluetoothConnected = false),
        )
        // 전이가 아니면 블루투스가 있어도 조용합니다.
        assertEquals(
            IslandSoundEvent.NONE,
            IslandSoundPolicy.decide(true, true, enabled = true, ringerMode = vibrate, bluetoothConnected = true),
        )
    }

    @Test
    fun `블루투스 연결이 있으면 이어폰으로 라우팅되도록 항상 미디어 스트림을 쓴다`() {
        // 벨소리 + 블루투스 없음 → 시스템 sonification 스트림
        assertFalse(
            "벨소리 + 블루투스 없음",
            IslandSoundPolicy.usesMediaStream(ringerMode = normal, bluetoothConnected = false),
        )
        // 블루투스가 연결돼 있으면(벨소리 모드 포함) 미디어 스트림 → 연결된 이어폰·스피커로 나갑니다.
        assertTrue(
            "벨소리 + 블루투스",
            IslandSoundPolicy.usesMediaStream(ringerMode = normal, bluetoothConnected = true),
        )
        assertTrue(
            "무음 + 블루투스",
            IslandSoundPolicy.usesMediaStream(ringerMode = silent, bluetoothConnected = true),
        )
        assertTrue(
            "진동 + 블루투스",
            IslandSoundPolicy.usesMediaStream(ringerMode = vibrate, bluetoothConnected = true),
        )
        // 무음·진동 모드는 블루투스가 없어도(재생은 정책에서 막힘) 시스템 스트림 음소거를 피해 미디어 스트림입니다.
        assertTrue("무음", IslandSoundPolicy.usesMediaStream(ringerMode = silent, bluetoothConnected = false))
        assertTrue("진동", IslandSoundPolicy.usesMediaStream(ringerMode = vibrate, bluetoothConnected = false))
    }

    @Test
    fun `블루투스 오디오 출력 기기 종류만 판별하고 스피커폰과 유선 이어폰은 제외한다`() {
        val latest = Build.VERSION_CODES.TIRAMISU
        // 블루투스 오디오 출력 — 포함
        assertTrue("A2DP", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, latest))
        assertTrue("SCO", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLUETOOTH_SCO, latest))
        assertTrue("보청기", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_HEARING_AID, latest))
        assertTrue("BLE 헤드셋", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_HEADSET, latest))
        assertTrue("BLE 스피커", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_SPEAKER, latest))
        assertTrue(
            "BLE 브로드캐스트",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_BROADCAST, latest),
        )
        // 스피커폰(내장 스피커·수화부) · 유선 이어폰 · USB 오디오 — 제외
        assertFalse("내장 스피커", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, latest))
        assertFalse("수화부", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, latest))
        assertFalse("유선 헤드셋", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_WIRED_HEADSET, latest))
        assertFalse(
            "유선 이어폰",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, latest),
        )
        assertFalse("USB 헤드셋", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_USB_HEADSET, latest))
        assertFalse("알 수 없음", IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_UNKNOWN, latest))
    }

    @Test
    fun `BLE 기기 종류는 지원 API 버전에서만 블루투스 오디오로 판별한다`() {
        // API 26 (O) — A2DP·SCO 만
        assertTrue(IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, Build.VERSION_CODES.O))
        assertFalse(
            "O 에서 보청기 상수는 미지원",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_HEARING_AID, Build.VERSION_CODES.O),
        )
        // API 28 (P) — 보청기 추가, BLE 헤드셋·스피커는 아직
        assertTrue(
            "P 에서 보청기",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_HEARING_AID, Build.VERSION_CODES.P),
        )
        assertFalse(
            "P 에서 BLE 헤드셋 미지원",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_HEADSET, Build.VERSION_CODES.P),
        )
        // API 30 (R) — BLE 헤드셋·스피커 아직 미지원
        assertFalse(
            "R 에서 BLE 스피커 미지원",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_SPEAKER, Build.VERSION_CODES.R),
        )
        // API 31 (S) — BLE 헤드셋·스피커 추가, BLE 브로드캐스트는 아직
        assertTrue(
            "S 에서 BLE 헤드셋",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_HEADSET, Build.VERSION_CODES.S),
        )
        assertTrue(
            "S 에서 BLE 스피커",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_SPEAKER, Build.VERSION_CODES.S),
        )
        assertFalse(
            "S 에서 BLE 브로드캐스트 미지원",
            IslandSoundPolicy.isBluetoothAudioDevice(AudioDeviceInfo.TYPE_BLE_BROADCAST, Build.VERSION_CODES.S),
        )
        // API 33 (TIRAMISU) — BLE 브로드캐스트 추가
        assertTrue(
            "T 에서 BLE 브로드캐스트",
            IslandSoundPolicy.isBluetoothAudioDevice(
                AudioDeviceInfo.TYPE_BLE_BROADCAST,
                Build.VERSION_CODES.TIRAMISU,
            ),
        )
    }

    @Test
    fun `추적기는 무음·진동 + 블루투스 연결에서 전이를 기록하고 다음 전이도 맞게 낸다`() {
        val tracker = IslandExpandSoundTracker(initialOpen = false)

        // 무음 + 블루투스: 펼침 소리가 나고 상태는 열림으로 기록됩니다.
        assertEquals(
            IslandSoundEvent.EXPAND,
            tracker.onStateChanged(true, enabled = true, ringerMode = silent, bluetoothConnected = true),
        )
        assertTrue(tracker.isOpen)
        // 같은 상태 반복 보고는 블루투스가 있어도 조용합니다.
        assertEquals(
            IslandSoundEvent.NONE,
            tracker.onStateChanged(true, enabled = true, ringerMode = silent, bluetoothConnected = true),
        )
        // 진동 + 블루투스로 접으면 접힘 소리.
        assertEquals(
            IslandSoundEvent.COLLAPSE,
            tracker.onStateChanged(false, enabled = true, ringerMode = vibrate, bluetoothConnected = true),
        )
        assertFalse(tracker.isOpen)
        // 블루투스가 끊기고 무음 모드에서 펼치면 조용하지만 상태는 기록됩니다.
        assertEquals(
            IslandSoundEvent.NONE,
            tracker.onStateChanged(true, enabled = true, ringerMode = silent, bluetoothConnected = false),
        )
        assertTrue(tracker.isOpen)
        // 다시 블루투스가 붙어서 접으면 접힘 소리가 납니다.
        assertEquals(
            IslandSoundEvent.COLLAPSE,
            tracker.onStateChanged(false, enabled = true, ringerMode = silent, bluetoothConnected = true),
        )
    }

    // ------------------------------------------------ 추적기 — 1회 재생·중복 차단

    @Test
    fun `같은 상태가 반복 보고되어도 소리는 전이마다 한 번만 난다`() {
        val tracker = IslandExpandSoundTracker(initialOpen = false)

        // 시작 직후 접힘 상태 보고 — 초기 상태라 조용합니다.
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))

        // 펼침: 한 번만 울리고, 같은 상태가 다시 보고되면(리컴포지션·중복 콜백) 조용합니다.
        assertEquals(IslandSoundEvent.EXPAND, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = normal))

        // 접힘: 한 번만 울리고, 반복 보고는 조용합니다.
        assertEquals(IslandSoundEvent.COLLAPSE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))

        // 다시 펼치면 다시 울립니다.
        assertEquals(IslandSoundEvent.EXPAND, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        assertTrue(tracker.isOpen)
    }

    @Test
    fun `무음이나 진동 모드에서는 울리지 않지만 상태는 기록되어 다음 전이가 맞는 소리를 낸다`() {
        val tracker = IslandExpandSoundTracker(initialOpen = false)

        // 무음 모드에서 펼침 → 조용. 그래도 '펼쳐짐'으로 기억합니다.
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = silent))
        assertTrue(tracker.isOpen)

        // 그 상태에서 같은 '펼침' 보고가 벨소리 모드로 와도 새 전이가 아니므로 조용합니다.
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = normal))

        // 이제 벨소리 모드로 접으면 접힘 소리가 납니다.
        assertEquals(IslandSoundEvent.COLLAPSE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))

        // 진동 모드에서 다시 펼치면 조용하고,
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = vibrate))
        // 벨소리 모드로 접으면 접힘 소리가 납니다.
        assertEquals(IslandSoundEvent.COLLAPSE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))
    }

    @Test
    fun `설정을 끈 동안의 전이는 조용하고 설정을 켜도 새 전이가 없으면 울리지 않는다`() {
        val tracker = IslandExpandSoundTracker(initialOpen = false)
        // 설정 OFF 중 펼침 → 조용하지만 상태는 기록됩니다.
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = false, ringerMode = normal))
        // 설정을 다시 켜도 같은 상태면 새 전이가 아니라 조용합니다.
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        // 켠 뒤 접으면 접힘 소리가 납니다.
        assertEquals(IslandSoundEvent.COLLAPSE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))
    }

    @Test
    fun `통합 펼침 상태 — 펼친 카드에서 서랍으로 넘어가는 동안은 열림이 이어져 소리가 나지 않는다`() {
        // 서비스는 expanded || drawerOpen || albumActive 를 하나의 '펼침'으로 봅니다.
        val tracker = IslandExpandSoundTracker(initialOpen = false)

        // 접힌 알약 → 펼친 카드
        assertEquals(IslandSoundEvent.EXPAND, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        // 펼친 카드 → 앱 서랍 (expanded=false, drawerOpen=true → 여전히 열림): 소리 없음
        assertEquals(IslandSoundEvent.NONE, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        // 서랍 닫음 → 완전히 접힘: 접힘 소리 한 번
        assertEquals(IslandSoundEvent.COLLAPSE, tracker.onStateChanged(false, enabled = true, ringerMode = normal))
    }

    @Test
    fun `자동 숨김처럼 소리 없이 접을 때는 reset 으로 추적 상태만 맞춘다`() {
        val tracker = IslandExpandSoundTracker(initialOpen = false)
        assertEquals(IslandSoundEvent.EXPAND, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
        // 자동 숨김으로 소리 없이 접힘 → 상태만 false
        tracker.reset(false)
        assertFalse(tracker.isOpen)
        // 다음에 사용자가 다시 펼치면 펼침 소리가 납니다.
        assertEquals(IslandSoundEvent.EXPAND, tracker.onStateChanged(true, enabled = true, ringerMode = normal))
    }

    // ------------------------------------------------ v1.6.9 효과음 음량 조절

    @Test
    fun `효과음 크기 기본값은 60퍼센트이고 10에서 100 사이로 자른다`() {
        assertEquals(60, IslandSoundPolicy.DEFAULT_SOUND_VOLUME_PERCENT)
        assertEquals(10, IslandSoundPolicy.SOUND_VOLUME_MIN_PERCENT)
        assertEquals(100, IslandSoundPolicy.SOUND_VOLUME_MAX_PERCENT)
        assertEquals(60, IslandSettings().soundVolumePercent)

        assertEquals("0 → 하한 10", 10, IslandSoundPolicy.clampSoundVolumePercent(0))
        assertEquals("음수 → 하한 10", 10, IslandSoundPolicy.clampSoundVolumePercent(-5))
        assertEquals("경계 10", 10, IslandSoundPolicy.clampSoundVolumePercent(10))
        assertEquals("중간 35", 35, IslandSoundPolicy.clampSoundVolumePercent(35))
        assertEquals("경계 100", 100, IslandSoundPolicy.clampSoundVolumePercent(100))
        assertEquals("150 → 상한 100", 100, IslandSoundPolicy.clampSoundVolumePercent(150))
    }

    @Test
    fun `기준 스트림은 미디어 스트림이면 STREAM_MUSIC 아니면 STREAM_SYSTEM 이다`() {
        assertEquals(AudioManager.STREAM_MUSIC, IslandSoundPolicy.referenceStream(mediaStream = true))
        assertEquals(AudioManager.STREAM_SYSTEM, IslandSoundPolicy.referenceStream(mediaStream = false))
    }

    @Test
    fun `스트림 볼륨이 0이면 소리를 내지 않고 최대 볼륨이면 기기 감쇠는 없다`() {
        // 볼륨 0 — 재생하지 않는다(다른 스트림으로 새지 않도록 playVolume 자체가 0).
        assertEquals(0f, IslandSoundPolicy.streamVolumeFactor(0, 15), 0f)
        assertEquals(0f, IslandSoundPolicy.playVolume(100, 0, 15), 0f)
        assertEquals(0f, IslandSoundPolicy.playVolume(60, 0, 15), 0f)
        assertFalse(IslandSoundPolicy.isStreamAudible(0, 15))
        // 최대 볼륨도 0 이거나 읽지 못한 경우.
        assertEquals(0f, IslandSoundPolicy.streamVolumeFactor(5, 0), 0f)
        assertFalse(IslandSoundPolicy.isStreamAudible(5, 0))
        // 최대 볼륨 → 기기 감쇠 없음(1.0), 최종 볼륨은 슬라이더 값 그대로.
        assertEquals(1f, IslandSoundPolicy.streamVolumeFactor(15, 15), 0f)
        assertEquals(0.6f, IslandSoundPolicy.playVolume(60, 15, 15), 1e-4f)
        assertEquals(1f, IslandSoundPolicy.playVolume(100, 15, 15), 1e-4f)
        assertEquals(0.1f, IslandSoundPolicy.playVolume(10, 15, 15), 1e-4f)
        assertTrue(IslandSoundPolicy.isStreamAudible(1, 15))
    }

    @Test
    fun `기기 볼륨이 낮을수록 지각 곡선으로 완만하게 더 줄어들되 0은 아니다`() {
        // 지수 1.3 — 선형 비율보다 조금 낮게(지각 곡선) 접힌다.
        val half = IslandSoundPolicy.streamVolumeFactor(5, 10)
        val third = IslandSoundPolicy.streamVolumeFactor(3, 10)
        val low = IslandSoundPolicy.streamVolumeFactor(1, 10)
        assertTrue("50% ($half) 는 선형 0.5 보다 조금 낮다", half in 0.39f..0.42f)
        assertTrue("30% ($third) 는 선형 0.3 보다 낮다", third in 0.19f..0.22f)
        assertTrue("10% ($low) 도 0 보다 크다", low > 0f)
        assertTrue("10% < 30%", low < third)
        assertTrue("30% < 50%", third < half)
        // 30% 이하 추가 감쇠는 약하다 — 30% 이하 구간에서 지수 곡선 대비 최대 20% 까지.
        val curveOnly = Math.pow(0.1, IslandSoundPolicy.STREAM_VOLUME_CURVE_EXPONENT.toDouble()).toFloat()
        assertTrue("10% 추가 감쇠는 20% 이하", low <= curveOnly && low >= curveOnly * 0.8f)
        // 볼륨 0 만 0, 그 위 정수 단계는 모두 들릴 수 있는 값(> 0).
        for (v in 1..15) {
            assertTrue("볼륨 $v 단계는 0 보다 크다", IslandSoundPolicy.playVolume(60, v, 15) > 0f)
        }
        // 범위를 넘는 값도 0~1 로 자른다.
        assertEquals(1f, IslandSoundPolicy.streamVolumeFactor(20, 15), 0f)
    }

    @Test
    fun `최종 재생 볼륨은 슬라이더 크기 곱하기 기기 볼륨 곡선이고 기본 60퍼센트로 부드러워진다`() {
        // 기본 60% — v1.6.8 의 100% 보다 작다.
        val fullDefault = IslandSoundPolicy.playVolume(60, 15, 15)
        val fullMax = IslandSoundPolicy.playVolume(100, 15, 15)
        assertTrue(fullDefault < fullMax)
        assertEquals(0.6f, fullDefault, 1e-4f)

        // 슬라이더 값은 자동으로 10~100 으로 잘려 적용된다.
        assertEquals(
            IslandSoundPolicy.playVolume(100, 5, 15),
            IslandSoundPolicy.playVolume(300, 5, 15),
            0f,
        )
        assertEquals(
            IslandSoundPolicy.playVolume(10, 5, 15),
            IslandSoundPolicy.playVolume(0, 5, 15),
            0f,
        )
        // 낮은 기기 볼륨에서는 기본 설정이어도 최대 대비 충분히 작아진다.
        val lowDevice = IslandSoundPolicy.playVolume(60, 3, 15)
        assertTrue("30% 기기 볼륨 $lowDevice", lowDevice < fullDefault * 0.35f && lowDevice > 0f)
    }

    @Test
    fun `삼성 등에서 STREAM_SYSTEM 볼륨이 0인데 벨소리 모드면 시스템 스트림 재생을 하지 않는다`() {
        // 벨소리 모드 + 블루투스 없음 → 시스템 스트림.
        val ringer = normal
        val bluetooth = false
        assertTrue(IslandSoundPolicy.shouldPlay(enabled = true, ringerMode = ringer, bluetoothConnected = bluetooth))
        assertFalse(IslandSoundPolicy.usesMediaStream(ringer, bluetooth))
        val stream = IslandSoundPolicy.referenceStream(mediaStream = IslandSoundPolicy.usesMediaStream(ringer, bluetooth))
        assertEquals(AudioManager.STREAM_SYSTEM, stream)
        // STREAM_SYSTEM 이 0이면(시스템 소리 음소거·제조사별 분리 볼륨) 재생하지 않는다.
        assertEquals(0f, IslandSoundPolicy.playVolume(60, streamVolume = 0, streamMaxVolume = 7), 0f)
        assertFalse(IslandSoundPolicy.isStreamAudible(0, 7))
        // 1 이상이면 슬라이더 크기와 시스템 볼륨 곡선으로 재생한다.
        assertTrue(IslandSoundPolicy.playVolume(60, streamVolume = 1, streamMaxVolume = 7) > 0f)
        assertEquals(0.6f, IslandSoundPolicy.playVolume(60, streamVolume = 7, streamMaxVolume = 7), 1e-4f)

        // 블루투스 연결·무음/진동 → 미디어 스트림은 STREAM_MUSIC 볼륨을 따른다.
        assertTrue(IslandSoundPolicy.usesMediaStream(silent, bluetoothConnected = true))
        assertEquals(
            AudioManager.STREAM_MUSIC,
            IslandSoundPolicy.referenceStream(
                mediaStream = IslandSoundPolicy.usesMediaStream(silent, bluetoothConnected = true),
            ),
        )
        // 미디어 볼륨이 0이면 무음·진동+블루투스라도 소리를 내지 않는다.
        assertEquals(0f, IslandSoundPolicy.playVolume(60, streamVolume = 0, streamMaxVolume = 15), 0f)
    }

    @Test
    fun `효과음 크기 설정은 저장소에 쓰이고 읽히며 10에서 100으로 자른다`() {
        val storage = FakeSharedPreferences()
        IslandPrefs.attachStorageForTest(storage)
        try {
            assertEquals("기본값 60%", 60, IslandPrefs.settings.soundVolumePercent)

            IslandPrefs.setSoundVolumePercent(35)
            assertEquals(35, storage.getInt("sound_volume_percent", -1))
            assertEquals(35, IslandPrefs.settings.soundVolumePercent)

            IslandPrefs.setSoundVolumePercent(5)
            assertEquals("하한 10% 로 자른다", 10, storage.getInt("sound_volume_percent", -1))
            assertEquals(10, IslandPrefs.settings.soundVolumePercent)

            IslandPrefs.setSoundVolumePercent(150)
            assertEquals("상한 100% 로 자른다", 100, storage.getInt("sound_volume_percent", -1))
            assertEquals(100, IslandPrefs.settings.soundVolumePercent)

            // 다른 설정은 그대로다.
            assertTrue(IslandPrefs.settings.expandSound)
            assertTrue(IslandPrefs.settings.miniBubble)
        } finally {
            IslandPrefs.attachStorageForTest(FakeSharedPreferences())
        }
    }

    // ------------------------------------------------ 설정 저장

    @Test
    fun `펴고 접을 때 효과음 토글은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_EXPAND_SOUND)
        assertTrue(IslandSettings().expandSound)
        val off = IslandSettings().copy(expandSound = false)
        assertFalse(off.expandSound)
        // 다른 토글은 그대로입니다.
        assertTrue(off.miniBubble)
        assertTrue(off.rainbowNotification)
    }

    @Test
    fun `펴고 접을 때 효과음 저장은 실제 저장소에 쓰이고 읽힌다`() {
        val storage = FakeSharedPreferences()
        IslandPrefs.attachStorageForTest(storage)
        try {
            assertTrue("기본값은 켜짐", IslandPrefs.settings.expandSound)

            IslandPrefs.setExpandSound(false)

            assertFalse(storage.getBoolean("expand_sound", true))
            assertFalse(IslandPrefs.settings.expandSound)
            // 다른 토글은 기본값 그대로입니다.
            assertTrue(IslandPrefs.settings.miniBubble)
            assertTrue(IslandPrefs.settings.rainbowNotification)

            IslandPrefs.setExpandSound(true)
            assertTrue(storage.getBoolean("expand_sound", false))
            assertTrue(IslandPrefs.settings.expandSound)
        } finally {
            // 다른 테스트가 기본 설정으로 시작하도록 저장소를 새 가짜 저장소로 되돌립니다.
            IslandPrefs.attachStorageForTest(FakeSharedPreferences())
        }
    }

    // ------------------------------------------------ WAV 효과음 파일

    private data class Wav(
        val formatTag: Int,
        val channels: Int,
        val sampleRate: Int,
        val bitsPerSample: Int,
        val samples: ShortArray,
    )

    private fun le16(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8)

    private fun le32(b: ByteArray, o: Int): Int = le16(b, o) or (le16(b, o + 2) shl 16)

    /** 안드로이드 단위 테스트 클래스패스에는 javax.sound 가 없어 RIFF 청크를 직접 읽습니다. */
    private fun readWav(name: String): Wav {
        val candidates = listOf(
            File("src/main/res/raw/$name"),
            File("app/src/main/res/raw/$name"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("효과음 파일을 찾을 수 없습니다: $name (from ${File(".").absolutePath})")
        val bytes = file.readBytes()
        require(bytes.size > 12 && String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF") { "$name RIFF 아님" }
        require(String(bytes, 8, 4, Charsets.US_ASCII) == "WAVE") { "$name WAVE 아님" }

        var formatTag = 0
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var samples = ShortArray(0)
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = le32(bytes, pos + 4)
            val body = pos + 8
            when (id) {
                "fmt " -> {
                    formatTag = le16(bytes, body)
                    channels = le16(bytes, body + 2)
                    sampleRate = le32(bytes, body + 4)
                    bitsPerSample = le16(bytes, body + 14)
                }
                "data" -> {
                    val count = chunkSize / 2
                    samples = ShortArray(count) { i ->
                        le16(bytes, body + i * 2).toShort()
                    }
                }
            }
            pos = body + chunkSize + (chunkSize and 1)
        }
        return Wav(formatTag, channels, sampleRate, bitsPerSample, samples)
    }

    private fun zeroCrossings(samples: ShortArray, from: Int, to: Int): Int {
        var count = 0
        for (i in (from + 1) until to) {
            val a = samples[i - 1].toInt()
            val b = samples[i].toInt()
            if ((a < 0 && b >= 0) || (a >= 0 && b < 0)) count++
        }
        return count
    }

    @Test
    fun `효과음 WAV 두 개는 16bit PCM 모노로 약 115ms 이고 클리핑이나 딱딱거리는 끝이 없다`() {
        for (name in listOf("island_expand.wav", "island_collapse.wav")) {
            val wav = readWav(name)
            val samples = wav.samples
            assertEquals("$name 채널", 1, wav.channels)
            assertEquals("$name 샘플 크기", 16, wav.bitsPerSample)
            assertEquals("$name PCM(format tag 1)", 1, wav.formatTag)
            assertEquals("$name 샘플레이트", 44100, wav.sampleRate)

            val ms = samples.size * 1000f / wav.sampleRate
            assertTrue("$name 길이 ${ms}ms 은 80~150ms", ms in 80f..150f)

            // 클리핑(±32767) 없음 — 피크는 정상 범위이고 사인 합성 톤이라 너무 작지도 않습니다.
            val peak = samples.maxOf { abs(it.toInt()) }
            assertTrue("$name 피크 $peak 은 클리핑에 닿지 않는다", peak in 8000..30000)

            // 페이드 인/아웃 — 시작과 끝 샘플이 0 에서 출발하고 0 으로 끝납니다.
            assertTrue("$name 시작 샘플 ${samples.first()}", abs(samples.first().toInt()) <= 4)
            assertTrue("$name 끝 샘플 ${samples.last()}", abs(samples.last().toInt()) <= 4)

            // 첫 1ms 와 마지막 1ms 의 평균 진폭이 전체보다 작아야 부드럽게 여닫힙니다.
            val head = samples.copyOfRange(0, 44).maxOf { abs(it.toInt()) }
            val tail = samples.copyOfRange(samples.size - 44, samples.size).maxOf { abs(it.toInt()) }
            assertTrue("$name 시작이 부드럽다 (head=$head)", head < peak / 2)
            assertTrue("$name 끝이 부드럽다 (tail=$tail)", tail < peak / 2)
        }
    }

    @Test
    fun `펼침은 음이 올라가고 접힘은 내려간다`() {
        val expand = readWav("island_expand.wav").samples
        val collapse = readWav("island_collapse.wav").samples

        // 출발 직후 15% 구간과 끝나기 직전 15% 구간(둘 다 0.15n 길이)의 영교차 횟수(≈ 음높이)를 비교합니다.
        fun startEnd(samples: ShortArray): Pair<Int, Int> {
            val n = samples.size
            val a = n * 5 / 100
            val b = n * 20 / 100
            val c = n * 80 / 100
            val d = n * 95 / 100
            return zeroCrossings(samples, a, b) to zeroCrossings(samples, c, d)
        }
        // 0.15n 구간의 실제 길이(초) — 파일이 44.1kHz 115ms 라 약 0.01725초입니다.
        val windowSec = expand.size * 0.15 / readWav("island_expand.wav").sampleRate

        val (expandEarly, expandLate) = startEnd(expand)
        assertTrue(
            "펼침은 뒤쪽 음이 더 높아야 합니다 (early=$expandEarly, late=$expandLate)",
            expandLate > expandEarly,
        )
        val expandEarlyHz = expandEarly / windowSec / 2.0
        val expandLateHz = expandLate / windowSec / 2.0
        assertTrue("펼침 시작 음높이 ${expandEarlyHz}Hz", expandEarlyHz in 550.0..720.0)
        assertTrue("펼침 끝 음높이 ${expandLateHz}Hz", expandLateHz in 1050.0..1280.0)

        val (collapseEarly, collapseLate) = startEnd(collapse)
        assertTrue(
            "접힘은 뒤쪽 음이 더 낮아야 합니다 (early=$collapseEarly, late=$collapseLate)",
            collapseLate < collapseEarly,
        )
        val collapseEarlyHz = collapseEarly / windowSec / 2.0
        val collapseLateHz = collapseLate / windowSec / 2.0
        assertTrue("접힘 시작 음높이 ${collapseEarlyHz}Hz", collapseEarlyHz in 850.0..1050.0)
        assertTrue("접힘 끝 음높이 ${collapseLateHz}Hz", collapseLateHz in 430.0..600.0)
    }
}
