package com.example.foldisland

import android.content.Context
import android.content.SharedPreferences
import com.example.foldisland.ui.CutoutPlacement
import com.example.foldisland.ui.ExpandedSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** `가로모드 아일랜드` 토글의 기본값 — 켜 둡니다 (v1.3.5). */
const val DEFAULT_LANDSCAPE_ISLAND = true

/**
 * `분리형 미니 버블` 토글의 기본값 — 켜 둡니다 (v1.3.8).
 *
 * 켜 두면 활동이 2개 이상일 때 2순위 활동이 알약 옆 작은 원으로 떨어져 뜨고,
 * 탭하면 그 활동이 메인으로 올라옵니다. 끄면 예전처럼 알약 하나만 뜨고
 * 좌우 스와이프로만 카드를 넘깁니다.
 */
const val DEFAULT_MINI_BUBBLE = true

/**
 * `알림 무지개 테두리` 토글의 기본값 — 켜 둡니다 (v1.4.0).
 *
 * 켜 두면 새 알림이 도착할 때 알약 외곽선을 따라 무지개 빛이 약 3.8초 돕니다.
 * 알림이 연달아 오면 타이머가 리셋됩니다.
 */
const val DEFAULT_RAINBOW_NOTIFICATION = true

/**
 * `음악 무지개 테두리` 토글의 기본값 — 켜 둡니다 (v1.4.0).
 *
 * 켜 두면 음악이 **재생 중**일 때 알약 둘레의 무지개 빛이 계속 돌고,
 * 일시정지·종료되면 느려지며 사라집니다.
 */
const val DEFAULT_RAINBOW_MUSIC = true

/**
 * `전체화면에서 자동 숨김` 토글의 기본값 — 켜 둡니다 (v1.5.0).
 *
 * 켜 두면 상태바가 숨겨진 게임·영상 전체화면일 때 알약과 미니 버블을 잠시 내립니다.
 */
const val DEFAULT_AUTO_HIDE_FULLSCREEN = true

/**
 * `스마트뷰·미러링 중 자동 숨김` 토글의 기본값 — 켜 둡니다 (v1.5.7).
 *
 * 켜 두면 스마트뷰(무선 미러링)나 케이블·DeX 로 폰 화면이 다른 기기에 비치는 동안 알약과 미니 버블을
 * 내립니다. 연결이 끊기면 지연 없이 다시 나옵니다.
 */
const val DEFAULT_AUTO_HIDE_MIRRORING = true

/**
 * `접근성 꺼짐 알림` 토글의 기본값 — 켜 둡니다 (v1.5.9).
 *
 * 켜 두면 접근성 오버레이(`IslandAccessibilityService`) 연결이 끊긴 채 이어질 때
 * 한 번만 알림을 띄우고, 알림을 탭하면 바로 접근성 설정으로 갑니다.
 */
const val DEFAULT_REMIND_ACCESSIBILITY_DROP = true

/**
 * `펴고 접을 때 효과음` 토글의 기본값 — 켜 둡니다 (v1.6.7).
 *
 * 켜 두면 알약을 눌러 펼칠 때 "삐욕~", 접을 때 "삐곡~" 짧은 효과음이 납니다.
 * 앱 서랍·전자 앨범을 열고 닫을 때도 한 번 울리며, 기기가 무음·진동 모드이면 울리지 않습니다.
 */
const val DEFAULT_EXPAND_SOUND = true

/**
 * `카메라 홀 가이드 원 표시` 토글의 기본값 — 꺼 둡니다 (v1.5.3).
 *
 * 켜면 알약 안 30dp 카메라 홀 자리 테두리에 하얀 원을 그려 위치를 맞추기 쉽게 합니다.
 * 설정 화면(`화면별 위치 보정`)이 열려 있는 동안에는 이 값과 상관없이 자동으로 보입니다.
 */
const val DEFAULT_SHOW_HOLE_GUIDE = false

/**
 * 메인 화면 가로모드(UDC, 컷아웃 없음) 폴백 위치 기본값 (v1.5.0 → v1.5.1).
 *
 * v1.5.1 부터는 **회전 따라 자동**이 기본입니다 — 폰을 어느 쪽으로 돌리든 실제 UDC 카메라가
 * 놓인 옆면(90° → 왼쪽, 270° → 오른쪽)으로 기둥이 따라갑니다. 고정 위치를 원하는 사용자는
 * `왼쪽 세로`/`오른쪽 세로`/`위쪽 가로` 중 하나를 고를 수 있습니다.
 */
val DEFAULT_MAIN_LANDSCAPE_FALLBACK = MainLandscapeFallback.FOLLOW_ROTATION

/**
 * 가로 길이 배율(`widthScale`)의 허용 범위 (v1.3.7).
 *
 * 알약의 **가로 폭에만** 곱해집니다 — 높이(32/36dp)·글자·아이콘 크기는 `scale` 만 따릅니다.
 */
const val WIDTH_SCALE_MIN = 0.7f
const val WIDTH_SCALE_MAX = 1.8f

/** 커버 화면 가로 길이 기본값 — 내용 폭 그대로 (v1.3.7). */
const val DEFAULT_COVER_WIDTH_SCALE = 1f

/** 메인 화면 가로 길이 기본값 — 펼친 화면은 넓으니 처음부터 조금 길게 (v1.3.7). */
const val DEFAULT_MAIN_WIDTH_SCALE = 1.25f

/** `카메라 홀 위치` 보정의 허용 범위(±dp, v1.3.7). */
const val CAMERA_GAP_OFFSET_LIMIT_DP = 40

/**
 * 가로모드 세로 기둥의 상하 위치 미세 조정 허용 범위(±dp, v1.5.1 → v1.5.2).
 *
 * 양수가 화면 **아래**, 음수가 화면 **위** 입니다. v1.5.1 에서는 메인 화면 90°·270° 공통 값이었고,
 * v1.5.2 부터는 회전 각도별([RotationProfile])로 따로 저장합니다.
 */
const val MAIN_LANDSCAPE_Y_LIMIT_DP = 240

/** 가로모드 세로 기둥의 상하 위치를 ±200dp 로 자릅니다 (v1.5.1). */
fun clampMainLandscapeYOffsetDp(value: Int): Int =
    value.coerceIn(-MAIN_LANDSCAPE_Y_LIMIT_DP, MAIN_LANDSCAPE_Y_LIMIT_DP)

/**
 * `가장자리 여백 (좌우)` 의 허용 범위(±dp, v1.5.2).
 *
 * 옆면에 붙는 세로 기둥을 화면 변에서 **안쪽(+)** 또는 **바깥쪽(−)** 으로 옮깁니다. 음수는 기둥이
 * 화면 밖으로 조금 나가는 것을 뜻하며, 그만큼 카메라 홀이 화면 끝쪽으로 다가갑니다.
 */
const val MAIN_ROTATION_EDGE_LIMIT_DP = 40

/** `가장자리 여백 (좌우)` 를 ±40dp 로 자릅니다 (v1.5.2). */
fun clampMainRotationEdgeOffsetDp(value: Int): Int =
    value.coerceIn(-MAIN_ROTATION_EDGE_LIMIT_DP, MAIN_ROTATION_EDGE_LIMIT_DP)

/** 저장된 값이 범위를 벗어나도 알약이 깨지지 않게 0.7~1.8 로 자릅니다 (v1.3.7). */
fun clampWidthScale(value: Float): Float =
    if (value.isNaN()) 1f else value.coerceIn(WIDTH_SCALE_MIN, WIDTH_SCALE_MAX)

/** `카메라 홀 위치` 를 ±40dp 로 자릅니다 (v1.3.7). */
fun clampCameraGapOffsetDp(value: Int): Int =
    value.coerceIn(-CAMERA_GAP_OFFSET_LIMIT_DP, CAMERA_GAP_OFFSET_LIMIT_DP)

/**
 * 한 화면(커버 또는 메인)에 대한 위치/크기 보정값. X·Y·홀 위치는 dp, scale·widthScale 은 배율입니다.
 *
 * - `scale`: 알약 **전체**(높이·글자·아이콘·가로 폭) 배율.
 * - `widthScale`: **가로 길이만** 늘이는 배율 (v1.3.7, 0.7~1.8). 세로 두께는 그대로 둡니다.
 * - `cameraGapOffsetDp`: 알약 안 30dp 카메라 홀 자리의 좌우 미세 조정 (v1.3.7, −40~+40dp).
 *   양수면 홀이 알약 안에서 오른쪽으로, 음수면 왼쪽으로 갑니다(창이 홀을 따라 움직입니다).
 */
data class ScreenProfile(
    val offsetX: Int = 0,
    val offsetY: Int = 4,
    val scale: Float = 1f,
    val widthScale: Float = DEFAULT_COVER_WIDTH_SCALE,
    val cameraGapOffsetDp: Int = 0,
) {
    /** 커버 화면 기본값. */
    companion object {
        val COVER_DEFAULT = ScreenProfile(
            offsetX = 0,
            offsetY = 4,
            scale = 1f,
            widthScale = DEFAULT_COVER_WIDTH_SCALE,
            cameraGapOffsetDp = 0,
        )

        /** 메인(펼침) 화면 기본값 — 오른쪽 카메라 홀 기준 X +74dp, 가로는 1.25배. */
        val MAIN_DEFAULT = ScreenProfile(
            offsetX = 74,
            offsetY = 4,
            scale = 1f,
            widthScale = DEFAULT_MAIN_WIDTH_SCALE,
            cameraGapOffsetDp = 0,
        )

        fun defaultFor(isMainScreen: Boolean): ScreenProfile =
            if (isMainScreen) MAIN_DEFAULT else COVER_DEFAULT
    }
}

/**
 * 메인 화면을 가로로 돌렸을 때의 **회전 각도별 위치 보정값** (v1.5.2).
 *
 * 사용자 피드백: "왼쪽으로 회전시 카메라홀 위치가 잘 맞는데 오른쪽으로 회전시 카메라 홀이랑
 * 알약이랑 위치가 잘 안 맞네 — 동그란 카메라홀 위치를 0도 90도 270도 각자 내가 셋팅 가능하게".
 * 그래서 v1.5.1 의 `offsetX → 높이` 자동 변환은 **기본 기준으로만** 두고, 90°(왼쪽 가로)와
 * 270°(오른쪽 가로)마다 아래 세 값을 따로 저장해 그 위에 더합니다.
 *
 * - [yOffsetDp]: 세로 기둥 전체를 화면 위/아래로 (−200~+200dp, 양수 = 아래).
 *   자동 변환된 기준 높이에 더해집니다.
 * - [edgeOffsetDp]: 기둥을 화면 변에서 안쪽/바깥쪽으로 (−40~+40dp, 양수 = 안쪽).
 *   확장 카드가 컷아웃을 피해 들이는 여백 위에 더해집니다.
 * - [gapOffsetDp]: 알약 안 **동그란 카메라 홀 자리**를 알약 몸통 기준으로 옮깁니다 (−40~+40dp).
 *   홀이 카메라(또는 기준 높이)에 남아 있고 기둥 몸통이 그만큼 움직입니다.
 *
 * 0°(세로)는 기존 세로 프로필([ScreenProfile])의 X·Y·홀 위치를 그대로 씁니다.
 */
data class RotationProfile(
    val yOffsetDp: Int = 0,
    val edgeOffsetDp: Int = 0,
    val gapOffsetDp: Int = 0,
) {
    companion object {
        /** 보정 없는 기본값 — v1.5.1 까지와 똑같은 자리입니다. */
        val DEFAULT = RotationProfile()

        /** 저장값이 범위를 벗어나도 알약이 깨지지 않게 자릅니다. */
        fun sanitized(profile: RotationProfile): RotationProfile = RotationProfile(
            yOffsetDp = clampMainLandscapeYOffsetDp(profile.yOffsetDp),
            edgeOffsetDp = clampMainRotationEdgeOffsetDp(profile.edgeOffsetDp),
            gapOffsetDp = clampCameraGapOffsetDp(profile.gapOffsetDp),
        )
    }
}

/**
 * 회전 각도별 위치 보정값의 `SharedPreferences` 키 (v1.5.2).
 *
 * 세로(0°/180°)는 [ScreenProfile] 이 맡으므로 키를 두지 않습니다 — 저장하는 각도는 90°·270° 뿐입니다.
 */
/**
 * 화면 회전 값을 [CutoutPlacement.ROTATION_*] 상수로 맞춥니다 (v1.5.5).
 *
 * v1.5.4 까지 설정 화면(`MainScreen`)은 회전을 **각도 숫자**(`90`·`270`)로 넘겼는데,
 * 저장소(`MainRotationKeys`·`CoverRotationKeys`)와 오버레이 서비스는 안드로이드 상수
 * (`Surface.ROTATION_90 == 1`, `Surface.ROTATION_270 == 3`)를 기대했습니다. 그래서 90°·270° 에서
 * 슬라이더·버튼을 움직여도 `if (!isStoredRotation(90)) return` 에 걸려 **저장이 통째로 무시**됐습니다
 * (실기기 제보: "가로 모드에서는 전혀 조절이 안돼").
 *
 * 이 함수는 두 가지 표기를 모두 받아들여 하나로 맞춥니다 — 어디서 어떤 표기로 불러도 씹히지 않고,
 * 이미 저장된 값(1·3 키)과도 그대로 호환됩니다.
 *
 * - `90` · `ROTATION_90(1)` → `ROTATION_90`
 * - `270` · `ROTATION_270(3)` → `ROTATION_270`
 * - `180` · `ROTATION_180(2)` → `ROTATION_180`
 * - 그 밖(0, 알 수 없는 값) → `ROTATION_0`
 */
fun normalizeRotation(rotation: Int): Int = when (rotation) {
    90 -> CutoutPlacement.ROTATION_90
    270 -> CutoutPlacement.ROTATION_270
    180 -> CutoutPlacement.ROTATION_180
    CutoutPlacement.ROTATION_90 -> CutoutPlacement.ROTATION_90
    CutoutPlacement.ROTATION_270 -> CutoutPlacement.ROTATION_270
    CutoutPlacement.ROTATION_180 -> CutoutPlacement.ROTATION_180
    else -> CutoutPlacement.ROTATION_0
}

object MainRotationKeys {
    /**
     * 보정값을 따로 저장하는 각도인지(90°/270°).
     *
     * v1.5.5 부터는 각도 숫자(`90`·`270`)로 물어봐도 [normalizeRotation] 으로 맞춰 판단합니다.
     */
    fun isStoredRotation(rotation: Int): Boolean {
        val normalized = normalizeRotation(rotation)
        return normalized == CutoutPlacement.ROTATION_90 || normalized == CutoutPlacement.ROTATION_270
    }

    fun y(rotation: Int): String = "main_rot${normalizeRotation(rotation)}_y"
    fun edge(rotation: Int): String = "main_rot${normalizeRotation(rotation)}_edge"
    fun gap(rotation: Int): String = "main_rot${normalizeRotation(rotation)}_gap"
}

/**
 * 커버 화면(접힘) 회전 각도별 위치 보정값의 `SharedPreferences` 키 (v1.5.3).
 *
 * 커버 화면도 가로모드에서 실제 컷아웃 사각형이 살짝 어긋날 수 있어 90°·270° 보정값을 따로
 * 저장합니다(`coverRotation90`·`coverRotation270`). 메인 화면 키(`MainRotationKeys`)와 완전히
 * 분리되어 서로 섞이지 않습니다.
 */
object CoverRotationKeys {
    /** 보정값을 따로 저장하는 각도인지(90°/270°) — 각도 숫자로 물어봐도 됩니다 (v1.5.5). */
    fun isStoredRotation(rotation: Int): Boolean {
        val normalized = normalizeRotation(rotation)
        return normalized == CutoutPlacement.ROTATION_90 || normalized == CutoutPlacement.ROTATION_270
    }

    fun y(rotation: Int): String = "cover_rot${normalizeRotation(rotation)}_y"
    fun edge(rotation: Int): String = "cover_rot${normalizeRotation(rotation)}_edge"
    fun gap(rotation: Int): String = "cover_rot${normalizeRotation(rotation)}_gap"
}

data class IslandSettings(
    val enabled: Boolean = false,
    val showCharging: Boolean = true,
    /** 음악·알림·타이머가 없을 때 시계·배터리·상태 아이콘 알약을 보여 줍니다. */
    val showStatusBarInIdle: Boolean = true,
    /**
     * 커버 화면을 가로로 돌렸을 때 옆면 90° 회전 알약을 쓸지 (v1.3.5, 기본 ON).
     *
     * - ON: 카메라 홀이 옆면으로 가면 가로 알약을 90° 돌린 32dp 날씬 알약을 옆면에 붙입니다.
     * - OFF: 가로로 돌려도 세로 모드와 같은 상단 가로 알약을 그대로 씁니다.
     *
     * 어느 쪽이든 **펼친 메인 화면**은 항상 가로 알약입니다.
     */
    val landscapeIsland: Boolean = DEFAULT_LANDSCAPE_ISLAND,
    /** 활동이 2개 이상일 때 2순위 활동을 알약 옆 작은 원으로 띄웁니다 (v1.3.8, 기본 ON). */
    val miniBubble: Boolean = DEFAULT_MINI_BUBBLE,
    /** 새 알림이 올 때 무지개 테두리 빛을 돌립니다 (v1.4.0, 기본 ON). */
    val rainbowNotification: Boolean = DEFAULT_RAINBOW_NOTIFICATION,
    /** 음악이 재생되는 동안 무지개 테두리 빛을 계속 돌립니다 (v1.4.0, 기본 ON). */
    val rainbowMusic: Boolean = DEFAULT_RAINBOW_MUSIC,
    /** 상태바가 숨겨진 전체화면(게임·영상)일 때 알약·미니 버블을 자동으로 숨깁니다 (v1.5.0, 기본 ON). */
    val autoHideFullscreen: Boolean = DEFAULT_AUTO_HIDE_FULLSCREEN,
    /** 스마트뷰(무선 미러링)·케이블/DeX 로 화면이 비칠 때 알약·미니 버블을 자동으로 숨깁니다 (v1.5.7, 기본 ON). */
    val autoHideMirroring: Boolean = DEFAULT_AUTO_HIDE_MIRRORING,
    /** 접근성 오버레이 연결이 끊기면 한 번만 알리고 탭으로 접근성 설정을 열어 줍니다 (v1.5.9, 기본 ON). */
    val remindAccessibilityDrop: Boolean = DEFAULT_REMIND_ACCESSIBILITY_DROP,
    /** 실행 중이면 아일랜드를 숨길 앱 패키지 목록 (v1.5.0). */
    val excludedPackages: List<String> = emptyList(),
    /** 메인 화면 가로모드에서 컷아웃이 없을 때(UDC) 놓을 폴백 위치 (v1.5.0). */
    val mainLandscapeFallback: MainLandscapeFallback = DEFAULT_MAIN_LANDSCAPE_FALLBACK,
    /**
     * 메인 화면 90°(왼쪽 가로) 위치 보정 (v1.5.2).
     *
     * 세로에서 맞춘 `offsetX` 가 회전에 따라 높이로 자동 변환된 값
     * ([CutoutPlacement.fallbackCenterYPx]) 위에 더해집니다.
     */
    val mainRotation90: RotationProfile = RotationProfile.DEFAULT,
    /** 메인 화면 270°(오른쪽 가로) 위치 보정 (v1.5.2). 90° 와 완전히 따로 저장됩니다. */
    val mainRotation270: RotationProfile = RotationProfile.DEFAULT,
    /** 커버 화면 90°(왼쪽 가로) 위치 보정 (v1.5.3). 실제 컷아웃 좌표에 더해집니다. */
    val coverRotation90: RotationProfile = RotationProfile.DEFAULT,
    /** 커버 화면 270°(오른쪽 가로) 위치 보정 (v1.5.3). 실제 컷아웃 좌표에 더해집니다. */
    val coverRotation270: RotationProfile = RotationProfile.DEFAULT,
    /** `카메라 홀 가이드 원 표시` 토글 (v1.5.3, 기본 OFF). */
    val showHoleGuide: Boolean = DEFAULT_SHOW_HOLE_GUIDE,
    /** `펴고 접을 때 효과음` 토글 (v1.6.7, 기본 ON). */
    val expandSound: Boolean = DEFAULT_EXPAND_SOUND,
    /**
     * 효과음 크기(%) (v1.6.9, 10~100 범위, 기본 60%).
     *
     * 기기 볼륨과 별도로 '삐욕·삐곡' 자체의 크기를 정합니다([IslandSoundPolicy.clampSoundVolumePercent]).
     */
    val soundVolumePercent: Int = IslandSoundPolicy.DEFAULT_SOUND_VOLUME_PERCENT,
    /**
     * 알약을 눌러 펼친 카드의 **가로 크기 배율** (v1.6.6, 0.75~1.35, 기본 1.00 = v1.6.5 크기).
     *
     * 커버·메인 화면 공통값입니다. 기본 `376dp × scale` 에 곱하고 `화면폭 − 16dp` 로 자릅니다.
     */
    val expandWidthScale: Float = ExpandedSize.DEFAULT_WIDTH_FACTOR,
    /**
     * 펼친 카드의 **세로 크기 배율** (v1.6.6, 0.75~1.35, 기본 1.00 = v1.6.5 크기).
     *
     * 카드 종류별 기본 높이(208~242dp)·답장 칩(34dp)에 `scale` 과 함께 곱하고
     * `화면높이 − 16dp` 로 자릅니다.
     */
    val expandHeightScale: Float = ExpandedSize.DEFAULT_HEIGHT_FACTOR,
    val cover: ScreenProfile = ScreenProfile.COVER_DEFAULT,
    val main: ScreenProfile = ScreenProfile.MAIN_DEFAULT,
    /** 꾹 눌러 여는 앱 서랍에 놓인 패키지들(최대 5개). */
    val drawerPackages: List<String> = emptyList(),
    /** 한 번이라도 기본값을 채웠는지. 전부 지운 뒤에도 다시 채우지 않습니다. */
    val drawerInitialized: Boolean = false,
    /** 마지막으로 보던 패널 탭. 다음에 꾹 누를 때 그 탭으로 바로 엽니다. */
    val drawerTab: DrawerTab = DrawerTab.APPS,
) {
    /**
     * 지금 디스플레이 회전에 맞는 메인 화면 위치 보정값 (v1.5.2).
     *
     * 90° → [mainRotation90], 270° → [mainRotation270], 그 외(0°/180°) → 보정 없음(세로 프로필이
     * X·Y 를 맡습니다).
     */
    fun rotationProfileFor(rotation: Int): RotationProfile = when (normalizeRotation(rotation)) {
        CutoutPlacement.ROTATION_90 -> mainRotation90
        CutoutPlacement.ROTATION_270 -> mainRotation270
        else -> RotationProfile.DEFAULT
    }

    /**
     * 지금 디스플레이 회전에 맞는 **커버 화면** 위치 보정값 (v1.5.3).
     *
     * 90° → [coverRotation90], 270° → [coverRotation270], 그 외(0°/180°) → 보정 없음(세로 프로필이
     * X·Y 를 맡습니다).
     */
    fun coverRotationProfileFor(rotation: Int): RotationProfile = when (normalizeRotation(rotation)) {
        CutoutPlacement.ROTATION_90 -> coverRotation90
        CutoutPlacement.ROTATION_270 -> coverRotation270
        else -> RotationProfile.DEFAULT
    }
}

/**
 * 커버 화면과 메인 화면의 보정값을 각각 독립 저장합니다.
 * 값이 바뀌면 StateFlow로 알려 오버레이가 즉시 위치를 다시 잡습니다.
 */
object IslandPrefs {

    private const val FILE = "fold_island_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_SHOW_CHARGING = "show_charging"
    private const val KEY_SHOW_STATUS_IN_IDLE = "show_status_in_idle"
    private const val KEY_LANDSCAPE_ISLAND = "landscape_island"
    private const val KEY_MINI_BUBBLE = "mini_bubble"
    private const val KEY_RAINBOW_NOTIFICATION = "rainbow_notification"
    private const val KEY_RAINBOW_MUSIC = "rainbow_music"
    private const val KEY_AUTO_HIDE_FULLSCREEN = "auto_hide_fullscreen"
    private const val KEY_AUTO_HIDE_MIRRORING = "auto_hide_mirroring"
    private const val KEY_REMIND_ACCESSIBILITY_DROP = "remind_accessibility_drop"

    // v1.5.9 — 접근성 끊김 알림 정책 상태(사용자 설정이 아니라 연결 이력·알림 가드)
    private const val KEY_ACCESSIBILITY_ARMED = "accessibility_alert_armed"
    private const val KEY_ACCESSIBILITY_NOTIFIED = "accessibility_drop_notified"
    // v1.6.3 — 끊김을 처음 확인한 시각(ms). 앱 프로세스가 시스템에 의해 죽었다 다시 살아나도
    // 확인 시간을 이어서 세기 위해 저장합니다(전에는 메모리 변수만 있어 재시작 시 0 부터 다시 셈).
    private const val KEY_ACCESSIBILITY_DROP_SINCE = "accessibility_drop_since_ms"
    private const val KEY_EXCLUDED_PACKAGES = "excluded_packages"
    private const val KEY_MAIN_LANDSCAPE_FALLBACK = "main_landscape_fallback"
    private const val KEY_MAIN_LANDSCAPE_Y = "main_landscape_y_offset"
    private const val KEY_DRAWER_PACKAGES = "drawer_packages"
    private const val KEY_DRAWER_INIT = "drawer_initialized"
    private const val KEY_DRAWER_TAB = "drawer_tab"
    private const val KEY_SHOW_HOLE_GUIDE = "show_hole_guide"

    // v1.6.7 — 펼침·접힘 효과음("삐욕 / 삐곡") 토글
    private const val KEY_EXPAND_SOUND = "expand_sound"

    // v1.6.9 — 펼침·접힘 효과음 크기(%) 10~100, 기본 60
    private const val KEY_SOUND_VOLUME = "sound_volume_percent"

    // v1.6.6 — 펼친 카드(확장 상태) 가로·세로 크기 배율 (커버·메인 공통)
    private const val KEY_EXPAND_WIDTH_SCALE = "expand_width_scale"
    private const val KEY_EXPAND_HEIGHT_SCALE = "expand_height_scale"

    // v1.3.7 — 화면별 가로 길이 배율·카메라 홀 위치 (커버/메인 독립 저장)
    private const val KEY_COVER_WIDTH_SCALE = "cover_width_scale"
    private const val KEY_MAIN_WIDTH_SCALE = "main_width_scale"
    private const val KEY_COVER_GAP_X = "cover_gap_x"
    private const val KEY_MAIN_GAP_X = "main_gap_x"

    private var prefs: SharedPreferences? = null
    private val _flow = MutableStateFlow(IslandSettings())
    val flow: StateFlow<IslandSettings> = _flow.asStateFlow()

    /**
     * 설정 화면이 포그라운드에 있는 동안의 **임시** 가이드 원 표시 상태 (v1.5.3).
     *
     * [IslandSettings.showHoleGuide] 와 별개로 저장하지 않으며, `MainActivity` 가 ON_RESUME 에 켜고
     * ON_PAUSE·종료에 끕니다. 오버레이는 이 값이 true 인 동안에도 하얀 가이드 원을 보여 줍니다.
     */
    private val _guidePreview = MutableStateFlow(false)
    val guidePreview: StateFlow<Boolean> = _guidePreview.asStateFlow()

    val settings: IslandSettings get() = _flow.value

    /** 설정 화면이 앞에 있는지 알려 줍니다 — 저장하지 않는 임시 표시 스위치. */
    fun setGuidePreview(active: Boolean) {
        if (_guidePreview.value != active) _guidePreview.value = active
    }

    /** `카메라 홀 가이드 원 표시` 토글을 저장합니다 (v1.5.3). */
    fun setShowHoleGuide(show: Boolean) {
        commit { it.putBoolean(KEY_SHOW_HOLE_GUIDE, show) }
    }

    /** `펴고 접을 때 효과음` 토글을 저장합니다 (v1.6.7). */
    fun setExpandSound(enabled: Boolean) {
        commit { it.putBoolean(KEY_EXPAND_SOUND, enabled) }
    }

    /** 효과음 크기(%)를 10~100 으로 자른 뒤 저장합니다 (v1.6.9). */
    fun setSoundVolumePercent(percent: Int) {
        commit {
            it.putInt(
                KEY_SOUND_VOLUME,
                IslandSoundPolicy.clampSoundVolumePercent(percent),
            )
        }
    }

    /** 펼친 카드 가로 크기 배율을 0.75~1.35 로 자른 뒤 저장합니다 (v1.6.6). */
    fun setExpandWidthScale(value: Float) {
        commit { it.putFloat(KEY_EXPAND_WIDTH_SCALE, ExpandedSize.clampWidthFactor(value)) }
    }

    /** 펼친 카드 세로 크기 배율을 0.75~1.35 로 자른 뒤 저장합니다 (v1.6.6). */
    fun setExpandHeightScale(value: Float) {
        commit { it.putFloat(KEY_EXPAND_HEIGHT_SCALE, ExpandedSize.clampHeightFactor(value)) }
    }

    /** 펼친 가로·세로 크기를 둘 다 v1.6.5 기본(1.00×)으로 되돌립니다 (v1.6.6). */
    fun resetExpandSize() {
        commit {
            it.putFloat(KEY_EXPAND_WIDTH_SCALE, ExpandedSize.DEFAULT_WIDTH_FACTOR)
            it.putFloat(KEY_EXPAND_HEIGHT_SCALE, ExpandedSize.DEFAULT_HEIGHT_FACTOR)
        }
    }

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        _flow.value = read(p)
    }

    /**
     * 테스트에서 가짜 저장소를 붙입니다 (v1.5.5).
     *
     * 실기기 저장은 `SharedPreferences` 라서 JVM 단위 테스트가 `Context` 를 만들 수 없었습니다. 이 틈으로
     * 메모리 저장소를 넣어, "`setMainRotationProfile(90, …)` 이 정말 저장되고 `rotationProfileFor(1)` 로
     * 읽히는가" 같은 제보된 버그를 단위 테스트로 직접 검증합니다(`RotationStorageTest`).
     */
    internal fun attachStorageForTest(storage: SharedPreferences) {
        prefs = storage
        _flow.value = read(storage)
    }

    fun profileFor(isMainScreen: Boolean): ScreenProfile =
        if (isMainScreen) settings.main else settings.cover

    fun setEnabled(enabled: Boolean) {
        commit { it.putBoolean(KEY_ENABLED, enabled) }
    }

    fun setShowCharging(show: Boolean) {
        commit { it.putBoolean(KEY_SHOW_CHARGING, show) }
    }

    fun setShowStatusBarInIdle(show: Boolean) {
        commit { it.putBoolean(KEY_SHOW_STATUS_IN_IDLE, show) }
    }

    /** 커버 화면 가로 회전 시 옆면 90° 회전 알약을 쓸지 저장합니다. */
    fun setLandscapeIsland(enabled: Boolean) {
        commit { it.putBoolean(KEY_LANDSCAPE_ISLAND, enabled) }
    }

    /** 분리형 미니 버블(2순위 활동을 알약 옆 작은 원으로)을 쓸지 저장합니다 (v1.3.8). */
    fun setMiniBubble(enabled: Boolean) {
        commit { it.putBoolean(KEY_MINI_BUBBLE, enabled) }
    }

    /** 새 알림이 올 때 알약을 도는 무지개 테두리 빛을 쓸지 저장합니다 (v1.4.0). */
    fun setRainbowNotification(enabled: Boolean) {
        commit { it.putBoolean(KEY_RAINBOW_NOTIFICATION, enabled) }
    }

    /** 음악이 재생되는 동안 무지개 테두리 빛을 계속 돌릴지 저장합니다 (v1.4.0). */
    fun setRainbowMusic(enabled: Boolean) {
        commit { it.putBoolean(KEY_RAINBOW_MUSIC, enabled) }
    }

    /** 전체화면(게임·영상)일 때 알약·미니 버블을 자동으로 숨길지 저장합니다 (v1.5.0). */
    fun setAutoHideFullscreen(enabled: Boolean) {
        commit { it.putBoolean(KEY_AUTO_HIDE_FULLSCREEN, enabled) }
    }

    /** 스마트뷰·미러링(외부 화면 출력) 중 알약·미니 버블을 자동으로 숨길지 저장합니다 (v1.5.7). */
    fun setAutoHideMirroring(enabled: Boolean) {
        commit { it.putBoolean(KEY_AUTO_HIDE_MIRRORING, enabled) }
    }

    /** 접근성 오버레이가 끊기면 다시 켜도록 알릴지 저장합니다 (v1.5.9). */
    fun setRemindAccessibilityDrop(enabled: Boolean) {
        commit { it.putBoolean(KEY_REMIND_ACCESSIBILITY_DROP, enabled) }
    }

    /**
     * 접근성이 켜져 있을 것으로 기대하는 상태인지 (v1.5.9).
     *
     * 접근성 서비스가 연결될 때 true, 아일랜드를 앱에서 끌 때 false 가 됩니다.
     * [AccessibilityAlertPolicy] 의 `armed` 로 넘어가 새 설치 직후의 오탐 알림을 막습니다.
     */
    fun isAccessibilityAlertArmed(): Boolean =
        prefs?.getBoolean(KEY_ACCESSIBILITY_ARMED, false) ?: false

    fun setAccessibilityAlertArmed(armed: Boolean) {
        val p = prefs ?: return
        if (p.getBoolean(KEY_ACCESSIBILITY_ARMED, false) == armed) return
        p.edit().putBoolean(KEY_ACCESSIBILITY_ARMED, armed).apply()
    }

    /** 이번 접근성 끊김에 대해 이미 알림을 띄웠는지(같은 끊김 반복 알림 방지 가드, v1.5.9). */
    fun isAccessibilityDropNotified(): Boolean =
        prefs?.getBoolean(KEY_ACCESSIBILITY_NOTIFIED, false) ?: false

    fun setAccessibilityDropNotified(notified: Boolean) {
        val p = prefs ?: return
        if (p.getBoolean(KEY_ACCESSIBILITY_NOTIFIED, false) == notified) return
        p.edit().putBoolean(KEY_ACCESSIBILITY_NOTIFIED, notified).apply()
    }

    /**
     * 접근성 끊김을 처음 확인한 시각(ms, v1.6.3). 연결 중이거나 끊김 에피소드가 없으면 0.
     *
     * 전에는 서비스의 메모리 변수만 있어, 앱 프로세스가 시스템에 의해 죽었다 다시 살아나면
     * 끊김이 이미 2초 넘게 이어졌어도 확인 시간을 처음부터 다시 셋습니다. 이제 저장소에 두어
     * 프로세스가 살아나면 남은 확인 시간만 기다리고 바로 알림을 띄울 수 있습니다.
     */
    fun accessibilityDropSinceMs(): Long =
        prefs?.getLong(KEY_ACCESSIBILITY_DROP_SINCE, 0L) ?: 0L

    fun setAccessibilityDropSinceMs(sinceMs: Long) {
        val p = prefs ?: return
        val value = if (sinceMs > 0L) sinceMs else 0L
        if (p.getLong(KEY_ACCESSIBILITY_DROP_SINCE, 0L) == value) return
        p.edit().putLong(KEY_ACCESSIBILITY_DROP_SINCE, value).apply()
    }

    /** 제외 앱(실행 중 자동 숨김) 패키지 목록을 저장합니다 (v1.5.0). */
    fun setExcludedPackages(packages: List<String>) {
        commit {
            it.putString(
                KEY_EXCLUDED_PACKAGES,
                packages.map { pkg -> pkg.trim() }
                    .filter { pkg -> pkg.isNotBlank() }
                    .distinct()
                    .joinToString("\n"),
            )
        }
    }

    /** 메인 화면 가로모드(UDC) 폴백 위치를 저장합니다 (v1.5.0). */
    fun setMainLandscapeFallback(fallback: MainLandscapeFallback) {
        commit { it.putString(KEY_MAIN_LANDSCAPE_FALLBACK, fallback.name) }
    }

    /**
     * 메인 화면 회전 각도(90°/270°)별 위치 보정값을 저장합니다 (v1.5.2).
     *
     * 그 각도의 키 세 개만 씁니다 — 다른 각도·세로 값은 건드리지 않습니다.
     * 90°/270° 가 아니면 아무것도 저장하지 않습니다(세로는 [updateProfile] 이 맡습니다).
     */
    fun setMainRotationProfile(rotation: Int, profile: RotationProfile) {
        if (!MainRotationKeys.isStoredRotation(rotation)) return
        val angle = normalizeRotation(rotation)
        val safe = RotationProfile.sanitized(profile)
        commit {
            it.putInt(MainRotationKeys.y(angle), safe.yOffsetDp)
            it.putInt(MainRotationKeys.edge(angle), safe.edgeOffsetDp)
            it.putInt(MainRotationKeys.gap(angle), safe.gapOffsetDp)
        }
    }

    /** 그 각도의 보정값만 기본(0)으로 되돌립니다 — 다른 각도·세로 값은 그대로입니다 (v1.5.2). */
    fun resetMainRotationProfile(rotation: Int) {
        setMainRotationProfile(rotation, RotationProfile.DEFAULT)
    }

    /**
     * 커버 화면 회전 각도(90°/270°)별 위치 보정값을 저장합니다 (v1.5.3).
     *
     * 메인 화면 값과 완전히 따로 저장됩니다. 90°/270° 가 아니면 아무것도 저장하지 않습니다
     * (커버 세로 0° 는 [updateProfile] 이 맡습니다).
     */
    fun setCoverRotationProfile(rotation: Int, profile: RotationProfile) {
        if (!CoverRotationKeys.isStoredRotation(rotation)) return
        val angle = normalizeRotation(rotation)
        val safe = RotationProfile.sanitized(profile)
        commit {
            it.putInt(CoverRotationKeys.y(angle), safe.yOffsetDp)
            it.putInt(CoverRotationKeys.edge(angle), safe.edgeOffsetDp)
            it.putInt(CoverRotationKeys.gap(angle), safe.gapOffsetDp)
        }
    }

    /** 커버 화면 그 각도의 보정값만 기본(0)으로 되돌립니다 (v1.5.3). */
    fun resetCoverRotationProfile(rotation: Int) {
        setCoverRotationProfile(rotation, RotationProfile.DEFAULT)
    }

    /** 앱 서랍 바로가기를 통째로 저장합니다. 직접 고른 뒤에는 기본값으로 돌아가지 않습니다. */
    fun setDrawerPackages(packages: List<String>) {
        commit {
            it.putString(
                KEY_DRAWER_PACKAGES,
                packages.filter { pkg -> pkg.isNotBlank() }.distinct().take(5).joinToString("\n"),
            )
            it.putBoolean(KEY_DRAWER_INIT, true)
        }
    }

    /** 마지막으로 보던 패널 탭을 기억합니다. */
    fun setDrawerTab(tab: DrawerTab) {
        commit { it.putString(KEY_DRAWER_TAB, tab.name) }
    }

    fun updateProfile(isMainScreen: Boolean, profile: ScreenProfile) {
        val widthScale = clampWidthScale(profile.widthScale)
        val gapOffset = clampCameraGapOffsetDp(profile.cameraGapOffsetDp)
        commit {
            if (isMainScreen) {
                it.putInt("main_x", profile.offsetX)
                it.putInt("main_y", profile.offsetY)
                it.putFloat("main_scale", profile.scale)
                it.putFloat(KEY_MAIN_WIDTH_SCALE, widthScale)
                it.putInt(KEY_MAIN_GAP_X, gapOffset)
            } else {
                it.putInt("cover_x", profile.offsetX)
                it.putInt("cover_y", profile.offsetY)
                it.putFloat("cover_scale", profile.scale)
                it.putFloat(KEY_COVER_WIDTH_SCALE, widthScale)
                it.putInt(KEY_COVER_GAP_X, gapOffset)
            }
        }
    }

    fun resetProfile(isMainScreen: Boolean) {
        updateProfile(isMainScreen, ScreenProfile.defaultFor(isMainScreen))
    }

    private fun read(p: SharedPreferences): IslandSettings {
        // v1.5.1 의 `가로모드 UDC 상하 조정`(각도 공통)은 아래에서 90°·270° 로 물려줍니다.
        val legacyLandscapeY = clampMainLandscapeYOffsetDp(p.getInt(KEY_MAIN_LANDSCAPE_Y, 0))
        return IslandSettings(
            enabled = p.getBoolean(KEY_ENABLED, false),
            showCharging = p.getBoolean(KEY_SHOW_CHARGING, true),
            showStatusBarInIdle = p.getBoolean(KEY_SHOW_STATUS_IN_IDLE, true),
            landscapeIsland = p.getBoolean(KEY_LANDSCAPE_ISLAND, DEFAULT_LANDSCAPE_ISLAND),
            miniBubble = p.getBoolean(KEY_MINI_BUBBLE, DEFAULT_MINI_BUBBLE),
            rainbowNotification = p.getBoolean(KEY_RAINBOW_NOTIFICATION, DEFAULT_RAINBOW_NOTIFICATION),
            rainbowMusic = p.getBoolean(KEY_RAINBOW_MUSIC, DEFAULT_RAINBOW_MUSIC),
            autoHideFullscreen = p.getBoolean(KEY_AUTO_HIDE_FULLSCREEN, DEFAULT_AUTO_HIDE_FULLSCREEN),
            autoHideMirroring = p.getBoolean(KEY_AUTO_HIDE_MIRRORING, DEFAULT_AUTO_HIDE_MIRRORING),
            remindAccessibilityDrop = p.getBoolean(
                KEY_REMIND_ACCESSIBILITY_DROP,
                DEFAULT_REMIND_ACCESSIBILITY_DROP,
            ),
            excludedPackages = p.getString(KEY_EXCLUDED_PACKAGES, "")
                .orEmpty()
                .split("\n")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct(),
            mainLandscapeFallback = runCatching {
                MainLandscapeFallback.valueOf(
                    p.getString(KEY_MAIN_LANDSCAPE_FALLBACK, DEFAULT_MAIN_LANDSCAPE_FALLBACK.name)
                        .orEmpty(),
                )
            }.getOrDefault(DEFAULT_MAIN_LANDSCAPE_FALLBACK),
            mainRotation90 = readRotationProfile(p, CutoutPlacement.ROTATION_90, legacyLandscapeY),
            mainRotation270 = readRotationProfile(p, CutoutPlacement.ROTATION_270, legacyLandscapeY),
            coverRotation90 = readCoverRotationProfile(p, CutoutPlacement.ROTATION_90),
            coverRotation270 = readCoverRotationProfile(p, CutoutPlacement.ROTATION_270),
            showHoleGuide = p.getBoolean(KEY_SHOW_HOLE_GUIDE, DEFAULT_SHOW_HOLE_GUIDE),
            expandSound = p.getBoolean(KEY_EXPAND_SOUND, DEFAULT_EXPAND_SOUND),
            soundVolumePercent = IslandSoundPolicy.clampSoundVolumePercent(
                p.getInt(KEY_SOUND_VOLUME, IslandSoundPolicy.DEFAULT_SOUND_VOLUME_PERCENT),
            ),
            expandWidthScale = ExpandedSize.clampWidthFactor(
                p.getFloat(KEY_EXPAND_WIDTH_SCALE, ExpandedSize.DEFAULT_WIDTH_FACTOR),
            ),
            expandHeightScale = ExpandedSize.clampHeightFactor(
                p.getFloat(KEY_EXPAND_HEIGHT_SCALE, ExpandedSize.DEFAULT_HEIGHT_FACTOR),
            ),
            cover = ScreenProfile(
                offsetX = p.getInt("cover_x", ScreenProfile.COVER_DEFAULT.offsetX),
                offsetY = p.getInt("cover_y", ScreenProfile.COVER_DEFAULT.offsetY),
                scale = p.getFloat("cover_scale", ScreenProfile.COVER_DEFAULT.scale),
                widthScale = clampWidthScale(
                    p.getFloat(KEY_COVER_WIDTH_SCALE, DEFAULT_COVER_WIDTH_SCALE),
                ),
                cameraGapOffsetDp = clampCameraGapOffsetDp(p.getInt(KEY_COVER_GAP_X, 0)),
            ),
            main = ScreenProfile(
                offsetX = p.getInt("main_x", ScreenProfile.MAIN_DEFAULT.offsetX),
                offsetY = p.getInt("main_y", ScreenProfile.MAIN_DEFAULT.offsetY),
                scale = p.getFloat("main_scale", ScreenProfile.MAIN_DEFAULT.scale),
                widthScale = clampWidthScale(
                    p.getFloat(KEY_MAIN_WIDTH_SCALE, DEFAULT_MAIN_WIDTH_SCALE),
                ),
                cameraGapOffsetDp = clampCameraGapOffsetDp(p.getInt(KEY_MAIN_GAP_X, 0)),
            ),
            drawerPackages = p.getString(KEY_DRAWER_PACKAGES, "")
                .orEmpty()
                .split("\n")
                .filter { it.isNotBlank() },
            drawerInitialized = p.getBoolean(KEY_DRAWER_INIT, false),
            drawerTab = runCatching {
                DrawerTab.valueOf(p.getString(KEY_DRAWER_TAB, DrawerTab.APPS.name).orEmpty())
            }.getOrDefault(DrawerTab.APPS),
        )
    }

    /**
     * 저장된 회전 각도별 위치 보정값을 읽습니다 (v1.5.2).
     *
     * v1.5.1 의 `가로모드 UDC 상하 조정` 은 90°·270° 공통 값이었으므로, 각도별 키가 아직 없으면
     * ([legacyY]) 그 값을 두 각도의 상하 오프셋으로 물려받습니다 — 업데이트 직후 v1.5.1 에서 맞춰 둔
     * 위치가 그대로 유지되고, 그 위에서 90°/270° 를 따로 다듬을 수 있습니다.
     */
    private fun readRotationProfile(
        p: SharedPreferences,
        rotation: Int,
        legacyY: Int,
    ): RotationProfile {
        val angle = normalizeRotation(rotation)
        val yKey = MainRotationKeys.y(angle)
        val savedY = if (p.contains(yKey)) p.getInt(yKey, 0) else legacyY
        return RotationProfile.sanitized(
            RotationProfile(
                yOffsetDp = savedY,
                edgeOffsetDp = p.getInt(MainRotationKeys.edge(angle), 0),
                gapOffsetDp = p.getInt(MainRotationKeys.gap(angle), 0),
            ),
        )
    }

    /** 저장된 커버 화면 회전 각도별 위치 보정값을 읽습니다 (v1.5.3). */
    private fun readCoverRotationProfile(
        p: SharedPreferences,
        rotation: Int,
    ): RotationProfile {
        val angle = normalizeRotation(rotation)
        return RotationProfile.sanitized(
            RotationProfile(
                yOffsetDp = p.getInt(CoverRotationKeys.y(angle), 0),
                edgeOffsetDp = p.getInt(CoverRotationKeys.edge(angle), 0),
                gapOffsetDp = p.getInt(CoverRotationKeys.gap(angle), 0),
            ),
        )
    }

    private fun commit(block: (SharedPreferences.Editor) -> Unit) {
        val p = prefs ?: return
        val editor = p.edit()
        block(editor)
        editor.apply()
        _flow.value = read(p)
    }
}
