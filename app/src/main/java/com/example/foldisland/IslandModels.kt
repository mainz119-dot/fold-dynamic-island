package com.example.foldisland

import android.app.PendingIntent
import android.graphics.Bitmap

/** 아일랜드가 보여 줄 수 있는 상태들. */
enum class IslandMode { IDLE, MUSIC, NOTIFICATION, TIMER, CHARGING, LIVE, BLUETOOTH, ALBUM }

/** 꾹 눌러 연 패널의 위쪽 탭. 앱 서랍과 상용구·메모를 한 번 탭으로 오갑니다. */
enum class DrawerTab { APPS, SNIPPETS }

/**
 * 화면에서 카메라 컷아웃(전면 카메라 홀)이 놓인 변 (v1.3.4).
 *
 * 세로 모드에서는 보통 `TOP`, 가로로 돌리면 커버 화면의 홀이 화면 **왼쪽/오른쪽 옆면**(`LEFT`/`RIGHT`)으로
 * 갑니다. 컷아웃이 없거나(메인 화면 UDC) 화면 변에 닿지 않으면 `NONE` 이고, 그때는 상단 중앙 기본값입니다.
 */
enum class CutoutSide { TOP, LEFT, RIGHT, BOTTOM, NONE }

/**
 * 알약을 그리는 방향 (v1.3.4).
 *
 * - [HORIZONTAL]: 지금까지의 가로 알약. 카메라 홀은 가운데 30dp 여백.
 * - [VERTICAL]: 가로 회전으로 홀이 옆면에 갈 때, 그 옆면에 붙는 세로 알약. v1.3.6 부터는 글자를
 *   **세워 한 글자씩 내려쓰는** 정방향 세로쓰기 기둥(34/36dp)이고, 설정의 `가로모드 아일랜드` 를
 *   끄면 쓰지 않습니다. v1.5.0 부터는 펼친 메인 화면 가로모드에서도 씁니다.
 */
enum class PillOrientation { HORIZONTAL, VERTICAL }

/**
 * 펼친 메인 화면을 가로로 돌렸을 때, 시스템이 컷아웃 좌표를 주지 않는 UDC(언더디스플레이 카메라)
 * 화면에서 아일랜드를 놓을 폴백 위치 (v1.5.0).
 *
 * - [FOLLOW_ROTATION]: 지금 디스플레이 회전(`Display.rotation`)을 따라 실제 UDC 카메라 쪽으로 갑니다
 *   (v1.5.1, 기본값). 90° → 왼쪽, 270° → 오른쪽.
 * - [LEFT] / [RIGHT]: 회전과 상관없이 화면 왼쪽·오른쪽 옆면에 붙는 세로 기둥
 * - [TOP]: 지금까지처럼 화면 위쪽 가운데의 가로 알약 유지
 *
 * 실제 컷아웃 사각형이 잡히면 이 설정과 상관없이 그 변을 따릅니다.
 */
enum class MainLandscapeFallback { FOLLOW_ROTATION, LEFT, RIGHT, TOP }

/** 내버게이션·배달·호출 알림의 종류. 왼쪽 아이콘(🧭/🛵/🚕)을 고를 때 씁니다. */
enum class LiveKind { NAVIGATION, DELIVERY, RIDE, TRANSPORT }

/**
 * 알림에 달린 액션 하나.
 *
 * - [isReply] 가 true 면 `RemoteInput`(빠른 답장)을 가진 액션이라, 아일랜드에서는
 *   오버레이 키보드 충돌을 피하기 위해 원터치 답장 칩으로 전송합니다.
 * - [replyKey] 는 `RemoteInput` 의 resultKey 입니다. 답장 결과를 넣을 때 필요합니다.
 */
data class IslandNotificationAction(
    val title: String,
    val actionIntent: PendingIntent? = null,
    val isReply: Boolean = false,
    val replyKey: String = "",
)

/** 아일랜드에 그릴 실제 내용. 동시에 여러 개가 살아 있을 수 있고, 좌우 스와이프로 고릅니다. */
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
    /** Idle 알약에 표시할 기기 상태(시계·배터리·날씨·Wi-Fi·소리·알람·비행기 모드). */
    val status: SystemStatus? = null,
    /**
     * 여러 카드 중에서 같은 카드를 계속 가리키기 위한 고유 키.
     * 예: `media:com.spotify.music`, `ntf:0|com.kakao.talk|42`, `live:com.skt.tmap.ku`, `timer`.
     */
    val key: String = "",
    /** '앱 열기 ↗' 로 실행할 패키지(내비·배달·알림). */
    val packageName: String = "",
    /** 내비·배달 진행률 0~1. -1 이면 진행률이 없는 알림입니다. */
    val progressFraction: Float = -1f,
    /** 남은 시간 텍스트(예: `12분`, `1:05`). */
    val etaText: String = "",
    /** 목적지·안내 요약(예: `강남역 3번 출구`). */
    val destination: String = "",
    /** 알림 액션(읽음·확인·답장 등). */
    val actions: List<IslandNotificationAction> = emptyList(),
    /** 내비 / 배달 / 호출 구분. LIVE 모드에서만 채웁니다. */
    val liveKind: LiveKind? = null,
    /** 원터치 답장을 보낸 직후의 피드백 문구(예: `"응" 전송됨`). */
    val replyFeedback: String = "",
    /** 전자 앨범 확장 화면을 꽉 채우는 사진. */
    val photo: Bitmap? = null,
    /** 전자 앨범 미니 썸네일(아일랜드 알약·스와이프 카드용). */
    val photoThumb: Bitmap? = null,
    /** 앨범에서 지금 보여 주는 사진 번호(0부터). */
    val photoIndex: Int = 0,
    /** 앨범에 담긴 사진 장수. */
    val photoCount: Int = 0,
)

/** 확장 화면에서 누르는 동작들. */
enum class IslandAction {
    CLOSE,
    /** 알림 카드의 본문·'앱 열기' — 알림의 `contentIntent` 로 그 화면을 엽니다. */
    OPEN_NOTIFICATION,
    /** 내비·배달 LIVE 카드의 본문·'앱 열기' — LIVE 알림의 `contentIntent` 로 그 화면을 엽니다. */
    OPEN_LIVE,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREVIOUS,
    /** 지금 재생 중인 앱(스포티파이 등)을 화면 앞으로 엽니다. */
    OPEN_MEDIA_APP,
    /** 카드의 패키지(내비·배달·알림 앱)를 화면 앞으로 엽니다. */
    OPEN_PACKAGE,
    TIMER_ADD_MINUTE,
    TIMER_STOP,
    TIMER_START,
    MINIMIZE,
    /** 전자 앨범을 확장 화면으로 엽니다. */
    OPEN_ALBUM,
}

/** 오버레이 창과 앱 내부 미리보기가 함께 쓰는 렌더링 상태. */
data class IslandUiState(
    val data: IslandData = IslandData(),
    val expanded: Boolean = false,
    val isMainScreen: Boolean = false,
    val screenWidthDp: Int = 360,
    /** 지금 화면 높이(dp). 옆면 세로쓰기 기둥의 글자 줄 수를 화면 높이에 맞춰 줄이는 데 씁니다(v1.3.6). */
    val screenHeightDp: Int = 640,
    val offsetX: Int = 0,
    val offsetY: Int = 4,
    val scale: Float = 1f,
    /**
     * 가로 길이만 늘이는 배율 (v1.3.7, 0.7~1.8).
     * 세로 두께(32/36dp)·글자·아이콘은 [scale] 만 따르고, Idle·Compact 알약의 **가로 폭**에만 곱합니다.
     */
    val widthScale: Float = 1f,
    /** 알약 안 30dp 카메라 홀 자리의 좌우 미세 조정 (v1.3.7, -40~+40dp). 양수 = 홀이 오른쪽. */
    val cameraGapOffsetDp: Int = 0,
    /**
     * 가로모드의 그 **회전 각도(90°/270°)에서만** 쓰는 홀 자리 보정 (v1.5.2 → v1.5.3 커버 포함, −40~+40dp).
     *
     * [cameraGapOffsetDp](세로 0° 값)와 따로 저장됩니다. 세로 기둥에서는 홀을 기둥 안에서 위/아래로
     * 옮겨 화면 위의 30dp 홀 자리와 가이드 원이 함께 움직입니다(v1.5.3). 가로 알약에서는 홀을
     * 좌우로 옮깁니다. 세로 모드에서는 늘 0 입니다.
     */
    val rotationGapOffsetDp: Int = 0,
    /**
     * 세로 기둥이 30dp 홀 **위**로 쓸 수 있는 높이(dp) (v1.5.4).
     *
     * 홀 중심을 실제 카메라 홀에 고정한 채 위칸에 담을 글자 줄 수를 정하는 데 씁니다. 0 이면
     * 아직 모르는 상태(설정 미리보기)라 화면 높이를 반으로 나눠 씁니다.
     */
    val holeRoomAboveDp: Float = 0f,
    /** 세로 기둥이 30dp 홀 **아래**로 쓸 수 있는 높이(dp) (v1.5.4). 0 이면 모르는 상태입니다. */
    val holeRoomBelowDp: Float = 0f,
    /**
     * 카메라 홀 가이드 원 표시 (v1.5.3).
     *
     * 설정의 `카메라 홀 가이드 원 표시` 토글이 켜져 있거나, 설정 화면(`화면별 위치 보정`)이
     * 포그라운드에 있는 동안 true 입니다. 가로 알약과 세로 기둥 모두 30dp 홀 자리 테두리에
     * 하얀 원을 그립니다.
     */
    val showHoleGuide: Boolean = false,
    /**
     * 알약을 눌러 펼친 카드의 **가로 크기 배율** (v1.6.6, 0.75~1.35, 기본 1.00).
     *
     * 기본 펼침 폭(376dp × scale)에 곱하고 화면폭 − 16dp 로 자릅니다. 1.00 이면 v1.6.5 와 같은 크기입니다.
     */
    val expandWidthScale: Float = 1f,
    /** 펼친 카드의 **세로 크기 배율** (v1.6.6, 0.75~1.35, 기본 1.00). 카드 종류별 기본 높이에 곱합니다. */
    val expandHeightScale: Float = 1f,
    /** 지금 살아 있는 카드 수(2개 이상이면 하단에 점 표시 + 좌우 스와이프). */
    val itemCount: Int = 1,
    /** 그중 지금 보여 주는 카드의 위치(0부터). */
    val activeIndex: Int = 0,
    /**
     * 메인 알약 옆에 분리해 띄우는 **2순위 활동**(v1.3.8).
     *
     * null 이면 미니 원을 그리지 않습니다. 서비스는 설정의 `분리형 미니 버블` 이 켜져 있고
     * 살아 있는 카드가 2개 이상일 때만 2순위 카드를 채웁니다. 탭하면 이 카드가 메인으로 올라와
     * 확장 카드가 열립니다(`IslandOverlayService.promoteSecondary`).
     */
    val secondary: IslandData? = null,
    /** 꾹 눌러 펼친 앱 서랍이 열려 있는지. */
    val drawerOpen: Boolean = false,
    /** 앱 서랍에 놓인 앱들(최대 5개). */
    val drawerApps: List<IslandAppShortcut> = emptyList(),
    /** 패널 위쪽에서 고른 탭(앱 서랍 / 상용구·메모). */
    val drawerTab: DrawerTab = DrawerTab.APPS,
    /** 상용구 목록(한 번 탭하면 복사). */
    val snippets: List<Snippet> = emptyList(),
    /** 빠른 메모 목록(최근 것이 위). */
    val memos: List<QuickMemo> = emptyList(),
    /** 메모 입력창이 열려 있는지(이때만 창이 키보드를 받습니다). */
    val memoEditing: Boolean = false,
    /** 수정 중인 메모 id. 새 메모면 null. */
    val memoEditingId: String? = null,
    /** 수정을 시작할 때 입력창에 채워 둘 기존 내용. */
    val memoEditingText: String = "",
    /**
     * 알약을 가로로 그릴지, 옆면에 붙는 세로 기둥으로 그릴지 (v1.3.4).
     * 가로 회전으로 카메라 홀이 화면 옆면(`LEFT`/`RIGHT`)에 갈 때만 `VERTICAL` 입니다.
     */
    val pillOrientation: PillOrientation = PillOrientation.HORIZONTAL,
    /** 지금 카메라 컷아웃이 놓인 변. 세로 기둥을 화면 어느 쪽에 붙일지 정하는 데 씁니다. */
    val cutoutSide: CutoutSide = CutoutSide.NONE,
    /**
     * 새 알림이 도착한 시각(ms) — 무지개 빛 펄스의 시작점 (v1.4.0).
     *
     * 0 이면 펄스가 없습니다. 값이 **바뀔 때마다** 알약이 펄스를 새로 시작하므로, 알림이 연달아
     * 오면 타이머가 리셋됩니다([com.example.foldisland.ui.RainbowBorder.nextPulseAt]).
     * 펄스가 끝나도 값을 지우지 않습니다 — 화면은 스스로 3.8초를 세고 꺼집니다.
     */
    val rainbowPulseAt: Long = 0L,
    /** 설정 `알림 무지개 테두리` (v1.4.0, 기본 ON) — 새 알림이 올 때 무지개 빛이 한 바퀴 돕니다. */
    val rainbowNotification: Boolean = true,
    /** 설정 `음악 무지개 테두리` (v1.4.0, 기본 ON) — 음악이 재생되는 동안 테두리가 계속 돕니다. */
    val rainbowMusic: Boolean = true,
    /** 화면이 가로로 돌아가 있는지. */
    val landscape: Boolean = false,
    /** 옆면 컷아웃이 화면 가장자리에서 안쪽으로 파고든 깊이(dp) — 확장 카드를 들이는 거리. */
    val cutoutInsetDp: Float = 0f,
)
