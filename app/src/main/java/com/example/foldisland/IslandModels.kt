package com.example.foldisland

import android.graphics.Bitmap

/** 아일랜드가 보여 줄 수 있는 상태들. */
enum class IslandMode { IDLE, MUSIC, NOTIFICATION, TIMER, CHARGING }

/** 아일랜드에 그릴 실제 내용. 한 번에 한 상태만 표시합니다. */
data class IslandData(
    val mode: IslandMode = IslandMode.IDLE,
    val title: String = "",
    val subtitle: String = "",
    val badge: String = "",
    val glyph: String = "",
    val appLabel: String = "",
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val timerRemainingSec: Int = 0,
    val timerTotalSec: Int = 0,
    val batteryPercent: Int = -1,
    val charging: Boolean = false,
    val art: Bitmap? = null,
    val icon: Bitmap? = null,
    /** 음악일 때 재생 중인 앱 패키지(예: com.spotify.music). '앱 열기'에 사용합니다. */
    val mediaPackageName: String = "",
    /** Idle 알약에 표시할 기기 상태(시계·배터리·Wi-Fi·소리·알람·비행기 모드). null 이면 기존 점 알약입니다. */
    val status: SystemStatus? = null,
)

/** 확장 화면에서 누르는 동작들. */
enum class IslandAction {
    CLOSE,
    OPEN_NOTIFICATION,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREVIOUS,
    /** 지금 재생 중인 앱(스포티파이 등)을 화면 앞으로 엽니다. */
    OPEN_MEDIA_APP,
    TIMER_ADD_MINUTE,
    TIMER_STOP,
    TIMER_START,
    MINIMIZE,
}

/** 오버레이 창과 앱 내부 미리보기가 함께 쓰는 렌더링 상태. */
data class IslandUiState(
    val data: IslandData = IslandData(),
    val expanded: Boolean = false,
    val isMainScreen: Boolean = false,
    val screenWidthDp: Int = 360,
    val offsetX: Int = 0,
    val offsetY: Int = 4,
    val scale: Float = 1f,
)
