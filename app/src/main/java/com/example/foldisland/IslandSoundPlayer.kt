package com.example.foldisland

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool

/**
 * 펼침·접힘 효과음("삐욕 / 삐곡")을 지연 없이 재생하는 경량 플레이어 (v1.6.7).
 *
 * - `res/raw/island_expand.wav` · `res/raw/island_collapse.wav` (44.1kHz 16-bit mono PCM, 약 115ms) 를
 *   [SoundPool] 로 미리 읽어 두고 `play()` 한 번으로 바로 냅니다.
 * - **음악·영상을 멈추지 않도록** `USAGE_ASSISTANCE_SONIFICATION` + `CONTENT_TYPE_SONIFICATION` 으로 재생합니다.
 *   이 용도는 오디오 포커스를 요청하지 않아 재생 중인 음악·영상을 일시정지시키지 않습니다.
 * - 무음·진동 모드 판단은 [IslandSoundPolicy] 가 맡고, [playIfAllowed] 가 설정·소리 모드를 함께 확인합니다.
 */
class IslandSoundPlayer(context: Context) {

    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val expandId: Int = soundPool.load(appContext, R.raw.island_expand, 1)
    private val collapseId: Int = soundPool.load(appContext, R.raw.island_collapse, 1)

    @Volatile
    private var released = false

    /** 지금 기기의 벨소리 모드 (`AudioManager.RINGER_MODE_*`). 읽지 못하면 벨소리 모드로 봅니다. */
    fun ringerMode(): Int {
        val audio = runCatching {
            appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        }.getOrNull() ?: return AudioManager.RINGER_MODE_NORMAL
        return runCatching { audio.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
    }

    /**
     * 설정과 소리 모드를 확인한 뒤 필요할 때만 효과음을 냅니다.
     * 실제로 재생을 시도했으면 true.
     */
    fun playIfAllowed(event: IslandSoundEvent, enabled: Boolean): Boolean {
        if (event == IslandSoundEvent.NONE) return false
        if (!IslandSoundPolicy.shouldPlay(enabled, ringerMode())) return false
        return play(event)
    }

    /** 효과음을 바로 재생합니다. (설정·소리 모드 확인은 호출 쪽에서) */
    fun play(event: IslandSoundEvent): Boolean {
        if (released) return false
        val id = when (event) {
            IslandSoundEvent.EXPAND -> expandId
            IslandSoundEvent.COLLAPSE -> collapseId
            IslandSoundEvent.NONE -> return false
        }
        return runCatching { soundPool.play(id, VOLUME, VOLUME, 1, 0, 1f) != 0 }
            .getOrDefault(false)
    }

    /** 서비스·화면이 끝날 때 SoundPool 자원을 돌려줍니다. */
    fun release() {
        if (released) return
        released = true
        runCatching { soundPool.release() }
    }

    private companion object {
        /** WAV 자체가 낮은 진폭(피크 ≈ 0.5)이라 배율은 1.0 그대로 둡니다. */
        const val VOLUME = 1f
    }
}
