package com.example.foldisland

/**
 * 시안(index.html)과 같은 모습의 테스트 장면을 만듭니다.
 * 앱 내부 미리보기와, 권한 없이 오버레이에서 눌러 보는 시뮬레이션 양쪽에서 사용합니다.
 */
object IslandSimulation {

    const val MUSIC = "music"
    const val NOTIFY = "notify"
    const val TIMER = "timer"
    const val CHARGE = "charge"

    fun music(
        playing: Boolean = true,
        positionMs: Long = 84_000L,
        durationMs: Long = 169_000L,
        title: String = "APT. (feat. Bruno Mars)",
        subtitle: String = "로제 (ROSÉ) · YouTube Music",
    ): IslandData = IslandData(
        mode = IslandMode.MUSIC,
        title = title,
        subtitle = subtitle,
        glyph = "🎧",
        isPlaying = playing,
        positionMs = positionMs,
        durationMs = durationMs,
    )

    fun notification(
        appLabel: String = "카카오톡",
        title: String = "아내",
        body: String = "저녁에 집에 오실 때 우유 하나 사다 주세요!",
    ): IslandData = IslandData(
        mode = IslandMode.NOTIFICATION,
        title = title,
        subtitle = body,
        badge = "방금",
        glyph = "💬",
        appLabel = appLabel,
    )

    fun timer(remainingSec: Int, totalSec: Int, batteryPercent: Int = 86): IslandData = IslandData(
        mode = IslandMode.TIMER,
        title = "타이머",
        subtitle = "동탄 장지동 · 타이머가 끝나면 알려 드립니다",
        badge = if (batteryPercent >= 0) "🔋 $batteryPercent%" else "",
        glyph = "⏱",
        timerRemainingSec = remainingSec.coerceAtLeast(0),
        timerTotalSec = totalSec.coerceAtLeast(1),
        batteryPercent = batteryPercent,
    )

    fun charging(percent: Int, charging: Boolean = true): IslandData = IslandData(
        mode = IslandMode.CHARGING,
        title = if (charging) "충전 중 · $percent%" else "배터리 $percent%",
        subtitle = "완충까지 잠시 남았습니다 · 전원에 연결됨",
        badge = if (charging) "충전" else "",
        glyph = "⚡",
        batteryPercent = percent,
        charging = charging,
    )

    fun of(
        scene: String?,
        timerRemainingSec: Int = 142,
        timerTotalSec: Int = 169,
        batteryPercent: Int = 86,
        playing: Boolean = true,
    ): IslandData = when (scene) {
        MUSIC -> music(playing = playing)
        NOTIFY -> notification()
        TIMER -> timer(timerRemainingSec, timerTotalSec, batteryPercent)
        CHARGE -> charging(if (batteryPercent >= 0) batteryPercent else 86)
        else -> IslandData()
    }
}
