package com.example.foldisland

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool

/**
 * 펼침·접힘 효과음("삐욕 / 삐곡")을 지연 없이 재생하는 경량 플레이어 (v1.6.7, v1.6.8 블루투스·무음 모드 보완).
 *
 * - `res/raw/island_expand.wav` · `res/raw/island_collapse.wav` (44.1kHz 16-bit mono PCM, 약 115ms) 를
 *   [SoundPool] 로 미리 읽어 두고 `play()` 한 번으로 바로 냅니다.
 * - **음악·영상을 멈추지 않도록** [SoundPool] 은 오디오 포커스를 요청하지 않습니다.
 * - v1.6.8 부터는 용도별로 `SoundPool` 을 두 개 둡니다.
 *   1. **시스템 스트림**(`USAGE_ASSISTANCE_SONIFICATION`) — 벨소리 모드 + 블루투스 없음일 때.
 *   2. **미디어 스트림**(`USAGE_MEDIA` + `CONTENT_TYPE_SONIFICATION`) — 블루투스 오디오 출력 기기가 연결돼
 *      있거나(v1.6.8: 연결된 이어폰·스피커로 라우팅) 무음·진동 모드일 때. 무음·진동 모드에서 시스템 스트림이
 *      0으로 음소거돼도 미디어 스트림은 살아 있어 이어폰으로 소리가 납니다.
 * - 블루투스 연결 여부는 BLUETOOTH_CONNECT 권한 없이 `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` 의
 *   출력 기기 종류로 판별합니다([IslandSoundPolicy.isBluetoothAudioDevice]).
 * - 재생 여부·스트림 선택은 [IslandSoundPolicy] 가 맡고, [playIfAllowed] 가 설정·소리 모드·블루투스 연결을
 *   함께 확인합니다.
 * - v1.6.9 부터는 재생 직전에 기준 스트림(미디어 스트림 → `STREAM_MUSIC`, 시스템 스트림 → `STREAM_SYSTEM`)의
 *   현재/최대 볼륨을 읽어 [IslandSoundPolicy.playVolume] 로 좌우 볼륨을 정합니다. 스트림 볼륨이 0이면
 *   소리를 내지 않고, 1 이상이면 기기 볼륨 비율 곡선 × 사용자 슬라이더 크기(`volumePercent`, 기본 60%)로
 *   재생하며 `SoundPool` 이 스트림 볼륨을 한 번 더 곱하는 것까지 감안해 곡선을 완만하게 잡았습니다.
 */
class IslandSoundPlayer(context: Context) {

    private val appContext = context.applicationContext

    /** 벨소리 모드 + 블루투스 없음: 시스템(sonification) 스트림. */
    private val sonificationVoice = ToneVoice(appContext, AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)

    /** 블루투스 연결(이어폰으로 라우팅) 또는 무음·진동 모드: 미디어 스트림. */
    private val mediaVoice = ToneVoice(appContext, AudioAttributes.USAGE_MEDIA)

    @Volatile
    private var released = false

    private fun audioManager(): AudioManager? = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    /** 지금 기기의 벨소리 모드 (`AudioManager.RINGER_MODE_*`). 읽지 못하면 벨소리 모드로 봅니다. */
    fun ringerMode(): Int {
        val audio = audioManager() ?: return AudioManager.RINGER_MODE_NORMAL
        return runCatching { audio.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
    }

    /**
     * 블루투스 오디오 출력 기기(이어폰·헤드셋·블루투스 스피커·보청기 등)가 연결돼 있는지 (v1.6.8).
     *
     * `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` 는 별도 권한이 필요 없고, 내장 스피커·수화부·유선
     * 이어폰·USB 오디오는 [IslandSoundPolicy.isBluetoothAudioDevice] 에서 제외합니다.
     */
    fun bluetoothAudioConnected(): Boolean {
        val audio = audioManager() ?: return false
        val devices = runCatching { audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull() ?: return false
        return devices.any { IslandSoundPolicy.isBluetoothAudioDevice(it.type) }
    }

    /**
     * 설정·소리 모드·블루투스 연결을 확인한 뒤 필요할 때만 효과음을 냅니다.
     * 실제로 재생을 시도했으면 true.
     *
     * @param volumePercent 효과음 크기(%) — 10~100 으로 자릅니다(기본 60%).
     */
    fun playIfAllowed(
        event: IslandSoundEvent,
        enabled: Boolean,
        volumePercent: Int = IslandSoundPolicy.DEFAULT_SOUND_VOLUME_PERCENT,
    ): Boolean {
        if (event == IslandSoundEvent.NONE) return false
        val ringer = ringerMode()
        val bluetooth = bluetoothAudioConnected()
        if (!IslandSoundPolicy.shouldPlay(enabled, ringer, bluetooth)) return false
        return play(
            event,
            mediaStream = IslandSoundPolicy.usesMediaStream(ringer, bluetooth),
            volumePercent = volumePercent,
        )
    }

    /**
     * 기준 스트림([IslandSoundPolicy.referenceStream])의 현재 볼륨과 최대 볼륨을 읽습니다 (v1.6.9).
     * 읽지 못하면 `(0, 0)` — 이때는 소리를 내지 않습니다.
     */
    fun streamVolumes(mediaStream: Boolean): Pair<Int, Int> {
        val audio = audioManager() ?: return 0 to 0
        val stream = IslandSoundPolicy.referenceStream(mediaStream)
        val current = runCatching { audio.getStreamVolume(stream) }.getOrDefault(0)
        val max = runCatching { audio.getStreamMaxVolume(stream) }.getOrDefault(0)
        return current to max
    }

    /**
     * 효과음을 바로 재생합니다. (설정·소리 모드 확인은 호출 쪽에서)
     *
     * 재생 직전에 기준 스트림의 기기 볼륨을 읽어 좌우 볼륨을 정합니다(v1.6.9) — 스트림 볼륨이 0이면
     * 소리를 내지 않고 `false` 를 돌려줍니다.
     *
     * @param mediaStream true 면 `USAGE_MEDIA` 스트림(블루투스 이어폰 라우팅·무음/진동 모드용),
     *   false 면 `USAGE_ASSISTANCE_SONIFICATION` 시스템 스트림으로 냅니다.
     * @param volumePercent 효과음 크기(%) — 10~100 으로 자릅니다(기본 60%).
     */
    fun play(
        event: IslandSoundEvent,
        mediaStream: Boolean = false,
        volumePercent: Int = IslandSoundPolicy.DEFAULT_SOUND_VOLUME_PERCENT,
    ): Boolean {
        if (released) return false
        if (event == IslandSoundEvent.NONE) return false
        val (current, max) = streamVolumes(mediaStream)
        val volume = IslandSoundPolicy.playVolume(volumePercent, current, max)
        // 스트림 볼륨 0(또는 읽기 실패) → 소리를 내지 않습니다. 다른 스트림으로 새지 않게 여기서 끝냅니다.
        if (volume <= 0f) return false
        val voice = if (mediaStream) mediaVoice else sonificationVoice
        return voice.play(event, volume)
    }

    /** 서비스·화면이 끝날 때 SoundPool 자원을 돌려줍니다. */
    fun release() {
        if (released) return
        released = true
        sonificationVoice.release()
        mediaVoice.release()
    }

    /** 하나의 용도(스트림)로 미리 읽어 둔 효과음 두 개를 재생하는 작은 SoundPool 묶음. */
    private class ToneVoice(context: Context, usage: Int) {
        private val pool: SoundPool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()

        private val expandId: Int = pool.load(context, R.raw.island_expand, 1)
        private val collapseId: Int = pool.load(context, R.raw.island_collapse, 1)

        fun play(event: IslandSoundEvent, volume: Float): Boolean {
            val id = when (event) {
                IslandSoundEvent.EXPAND -> expandId
                IslandSoundEvent.COLLAPSE -> collapseId
                IslandSoundEvent.NONE -> return false
            }
            val v = volume.coerceIn(0f, 1f)
            if (v <= 0f) return false
            return runCatching { pool.play(id, v, v, 1, 0, 1f) != 0 }
                .getOrDefault(false)
        }

        fun release() {
            runCatching { pool.release() }
        }
    }
}
