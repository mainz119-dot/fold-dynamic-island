package com.example.foldisland

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

/**
 * 다이나믹 아일랜드 **펼침·접힘 효과음 종류** (v1.6.7).
 *
 * - [EXPAND] — 접힌 알약에서 펼친 카드·앱 서랍·전자 앨범으로 열릴 때 ("삐욕~").
 * - [COLLAPSE] — 펼친 상태에서 접힌 알약으로 돌아갈 때 ("삐곡~").
 * - [NONE] — 상태 변화 없음, 설정 꺼짐, 무음·진동 모드라 울리지 않을 때.
 */
enum class IslandSoundEvent { NONE, EXPAND, COLLAPSE }

/**
 * 펼침·접힘 효과음을 **언제 울릴지** 정하는 순수 정책 (v1.6.7, v1.6.8 블루투스 오디오 연결 보완).
 *
 * 안드로이드 클래스 없이 계산만 하므로 JVM 단위 테스트(`IslandSoundPolicyTest`)로 규칙을 고정합니다.
 * 실제 재생은 [IslandSoundPlayer] 가 `SoundPool` 로 맡습니다.
 *
 * ## 규칙
 * 1. **실제 전이에서만** — 직전 펼침 상태와 지금 상태가 다를 때만 소리를 냅니다.
 *    같은 상태가 반복되면(리컴포지션·중복 콜백) [IslandSoundEvent.NONE] 이라 두 번 울리지 않습니다.
 * 2. **초기 상태는 조용히** — 직전 상태를 모르면([previousOpen] == null) 소리를 내지 않습니다.
 *    서비스가 막 켜졌을 때의 첫 상태는 그대로 기록만 합니다.
 * 3. **설정·소리 모드** — `펴고 접을 때 효과음` 이 켜져 있고, 기기가 **벨소리 모드**
 *    (`AudioManager.RINGER_MODE_NORMAL`)이거나 **블루투스 오디오 출력 기기**(이어폰·헤드셋·블루투스 스피커 등)가
 *    연결돼 있을 때만 울립니다(v1.6.8). 블루투스 연결이 없으면 무음(`RINGER_MODE_SILENT`)·진동
 *    (`RINGER_MODE_VIBRATE`) 모드에서는 조용히 넘어갑니다.
 * 4. **스트림 선택** — 블루투스 오디오가 연결돼 있거나 벨소리 모드가 아니면 [usesMediaStream] 이 true 라
 *    `USAGE_MEDIA` 스트림으로 재생해, 무음·진동 모드에서도 시스템 스트림 음소거에 막히지 않고 이어폰으로 들립니다.
 */
object IslandSoundPolicy {

    /** 이전 상태([previousOpen])에서 지금 상태([open])로 바뀌었을 때 낼 효과음. */
    fun eventFor(previousOpen: Boolean?, open: Boolean): IslandSoundEvent = when {
        previousOpen == null -> IslandSoundEvent.NONE
        previousOpen == open -> IslandSoundEvent.NONE
        open -> IslandSoundEvent.EXPAND
        else -> IslandSoundEvent.COLLAPSE
    }

    /** 소리 모드에서 실제로 들리는지 — 무음·진동 모드가 아닌 벨소리 모드만 해당합니다. */
    fun isRingerAudible(ringerMode: Int): Boolean = ringerMode == AudioManager.RINGER_MODE_NORMAL

    /**
     * 출력 기기 종류([AudioDeviceInfo.type])가 **블루투스 오디오 출력**인지 판별합니다 (v1.6.8).
     *
     * - 포함: `BLUETOOTH_A2DP` · `BLUETOOTH_SCO` · `HEARING_AID`(API 28+) ·
     *   `BLE_HEADSET` · `BLE_SPEAKER`(API 31+) · `BLE_BROADCAST`(API 33+).
     * - 제외: 내장 스피커·수화부(스피커폰), 유선 이어폰·헤드셋, USB 오디오 등 블루투스가 아닌 출력 전체.
     *
     * @param sdkInt 테스트에서 버전별 동작을 고정하기 위해 주입할 수 있습니다.
     */
    fun isBluetoothAudioDevice(type: Int, sdkInt: Int = Build.VERSION.SDK_INT): Boolean = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
        AudioDeviceInfo.TYPE_HEARING_AID -> sdkInt >= Build.VERSION_CODES.P
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_BLE_SPEAKER -> sdkInt >= Build.VERSION_CODES.S
        AudioDeviceInfo.TYPE_BLE_BROADCAST -> sdkInt >= Build.VERSION_CODES.TIRAMISU
        else -> false
    }

    /**
     * 설정이 켜져 있고 **소리가 들릴 수 있는 상황**일 때만 true (v1.6.8).
     *
     * 벨소리 모드이거나, 무음·진동 모드라도 블루투스 오디오 출력 기기가 연결돼 있으면 재생을 허용합니다.
     */
    fun shouldPlay(
        enabled: Boolean,
        ringerMode: Int,
        bluetoothConnected: Boolean = false,
    ): Boolean = enabled && (isRingerAudible(ringerMode) || bluetoothConnected)

    /**
     * 재생에 `USAGE_MEDIA` 스트림을 쓸지 정합니다 (v1.6.8).
     *
     * - 블루투스 오디오가 연결돼 있으면 항상 미디어 스트림 → 연결된 이어폰·스피커로 라우팅됩니다.
     * - 벨소리 모드가 아니면(무음·진동) 시스템 스트림이 0으로 음소거될 수 있어 미디어 스트림으로 울립니다.
     * - 그 외(벨소리 모드 + 블루투스 없음)는 `USAGE_ASSISTANCE_SONIFICATION` 시스템 스트림을 씁니다.
     */
    fun usesMediaStream(ringerMode: Int, bluetoothConnected: Boolean): Boolean =
        bluetoothConnected || !isRingerAudible(ringerMode)

    /** 전이·설정·소리 모드·블루투스 연결을 모두 합쳐 지금 낼 효과음을 정합니다. */
    fun decide(
        previousOpen: Boolean?,
        open: Boolean,
        enabled: Boolean,
        ringerMode: Int,
        bluetoothConnected: Boolean = false,
    ): IslandSoundEvent {
        val event = eventFor(previousOpen, open)
        if (event == IslandSoundEvent.NONE) return IslandSoundEvent.NONE
        return if (shouldPlay(enabled, ringerMode, bluetoothConnected)) event else IslandSoundEvent.NONE
    }
}

/**
 * 펼친 패널(확장 카드 · 앱 서랍 · 전자 앨범)이 열려 있는지의 **마지막 상태**를 기억해,
 * 실제 전이가 일어난 순간에만 1회 효과음 이벤트를 돌려주는 추적기 (v1.6.7).
 *
 * 서비스는 카드 확장·서랍 열기/닫기·앨범 열기/닫기가 모두 이 추적기 하나에 통합 '펼침' 상태로
 * 들어오므로, 예를 들어 펼친 카드를 닫으면서 바로 서랍이 열리는 전환에서도 소리가 두 번 나지 않습니다.
 *
 * @param initialOpen 서비스 시작 시점의 상태 — 기본은 접힘(false). 시작 자체로는 소리가 나지 않습니다.
 */
class IslandExpandSoundTracker(initialOpen: Boolean = false) {

    /** 마지막으로 보고된 '펼침' 상태. */
    var isOpen: Boolean = initialOpen
        private set

    /** 상태를 소리 없이 맞춥니다(자동 숨김처럼 사용자 동작이 아닌 접힘에 씁니다). */
    fun reset(open: Boolean) {
        isOpen = open
    }

    /**
     * 지금 상태를 보고하고, 실제 전이가 있고 설정·소리 모드·블루투스 연결이 허용할 때만 효과음을 돌려줍니다.
     * 소리가 꺼져 있거나 무음·진동 모드여도 [isOpen] 은 항상 최신 상태로 기록합니다.
     */
    fun onStateChanged(
        open: Boolean,
        enabled: Boolean,
        ringerMode: Int,
        bluetoothConnected: Boolean = false,
    ): IslandSoundEvent {
        val event = IslandSoundPolicy.decide(isOpen, open, enabled, ringerMode, bluetoothConnected)
        isOpen = open
        return event
    }
}
