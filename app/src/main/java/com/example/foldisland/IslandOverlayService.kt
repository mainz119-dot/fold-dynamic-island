package com.example.foldisland

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.MediaRouter
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.Surface
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.foldisland.ui.CutoutPlacement
import com.example.foldisland.ui.CutoutRect
import com.example.foldisland.ui.DisplayBounds
import com.example.foldisland.ui.FoldIslandTheme
import com.example.foldisland.ui.HorizontalAnchor
import com.example.foldisland.ui.IslandMetrics
import com.example.foldisland.ui.IslandView
import com.example.foldisland.ui.MiniBubble
import com.example.foldisland.ui.RainbowBorder
import com.example.foldisland.ui.VerticalPill
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import java.io.File

/**
 * 화면 맨 위에 다이나믹 아일랜드를 띄우는 상시 실행 서비스.
 *
 * - 접근성 서비스(IslandAccessibilityService)가 켜져 있으면 그 WindowManager 의
 *   TYPE_ACCESSIBILITY_OVERLAY 창으로 상태바 맨 위에서도 터치를 직접 받습니다.
 *   꺼져 있으면 기존 TYPE_APPLICATION_OVERLAY 창으로 자동 폴백합니다. (두 창이 동시에 뜨지 않음)
 * - 접힘(커버)/펼침(메인) 화면을 screenWidthDp 로 자동 감지해 각각 저장된 보정값을 적용합니다.
 * - 음악·알림·타이머·충전·내비·블루투스를 **카드 목록**으로 모아 하나의 알약에 보여 주고,
 *   좌우 스와이프로 카드를 넘깁니다. (`IslandRepository`)
 */
class IslandOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.foldisland.action.START"
        const val ACTION_STOP = "com.example.foldisland.action.STOP"
        const val ACTION_SIMULATE = "com.example.foldisland.action.SIMULATE"
        const val ACTION_CLEAR_SIMULATION = "com.example.foldisland.action.CLEAR_SIMULATION"
        const val ACTION_TIMER_START = "com.example.foldisland.action.TIMER_START"
        const val ACTION_TIMER_STOP = "com.example.foldisland.action.TIMER_STOP"
        const val EXTRA_SCENES = "scenes"
        const val EXTRA_SCENE = "scene"
        const val EXTRA_MINUTES = "minutes"

        private const val CHANNEL_ID = "island_overlay"
        private const val NOTIFICATION_ID = 9101

        /** v1.5.9 — 접근성 오버레이가 끊겼을 때의 원탭 복구 알림 채널·ID. */
        const val ACCESSIBILITY_CHANNEL_ID = "island_accessibility_alert"
        const val ACCESSIBILITY_NOTIFICATION_ID = 9102
        private const val ACCESSIBILITY_ALERT_REQUEST_CODE = 9102

        /** 로그 태그 — 자동 실행·포그라운드 실패 진단용. */
        private const val TAG = "IslandOverlayService"

        /** `Display.getType()` — 공개 API 가 아니라 리플렉션으로만 읽을 수 있어 한 번만 찾아 둡니다. */
        private val DISPLAY_TYPE_METHOD: java.lang.reflect.Method? = runCatching {
            Display::class.java.getMethod("getType")
        }.getOrNull()

        /** 확장 상태에서 가로 오프셋을 반영하는 비율(가운데 기준으로 자연스럽게 펼쳐지도록). */
        private const val EXPANDED_X_FACTOR = 0.15f

        /** 확장 시 알약 최대 폭(dp). 창 폭을 아직 재지 못했을 때의 화면 밖 넘침 방지 기준입니다. */
        private const val EXPANDED_MAX_WIDTH_DP = 376f

        /** 알림 화면을 연 뒤, 카드·상태바 알림을 정리하기까지의 짧은 여유. */
        private const val OPEN_DISMISS_DELAY_MS = 400L

        /** 내비·배달 알림이 갱신되지 않은 채 이만큼 지나면 낡은 카드로 보고 내립니다. */
        private const val LIVE_STALE_MS = 30 * 60 * 1000L

        /** 블루투스 연결 팝업이 떠 있는 시간. */
        private const val BLUETOOTH_POPUP_MS = 5_000L

        /** 원터치 답장 결과를 보여 주는 시간. */
        private const val REPLY_FEEDBACK_MS = 2_500L

        /** 전자 앨범이 스스로 다음 사진으로 넘어가는 간격. */
        private const val ALBUM_INTERVAL_MS = 10_000L

        /**
         * 가로 회전에서 세로 기둥 아래로 펼쳐지는 앱 서랍의 대략 높이(dp) — 화면 아래로 넘치지 않게
         * 기둥을 위로 올려 둘 때 씁니다. (서랍은 알약과 같은 창에 들어 있어 따로 잴 수 없습니다)
         */
        private const val DRAWER_RESERVE_DP = 232f

        /** 전자 앨범 카드의 키([IslandData.key]). 닫을 때 이 키로 시선을 옮깁니다. */
        private const val ALBUM_KEY = "album"

        fun start(context: Context) = send(context, ACTION_START, null)

        fun stop(context: Context) = send(context, ACTION_STOP, null)

        /** 켜 둘 테스트 장면 목록을 통째로 넘깁니다(여러 개면 스와이프로 넘겨 볼 수 있습니다). */
        fun simulate(context: Context, scenes: Collection<String>) {
            val intent = Intent(context, IslandOverlayService::class.java)
                .setAction(ACTION_SIMULATE)
                .putStringArrayListExtra(EXTRA_SCENES, ArrayList(scenes))
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun clearSimulation(context: Context) = send(context, ACTION_CLEAR_SIMULATION, null)

        fun startTimer(context: Context, minutes: Int) {
            val intent = Intent(context, IslandOverlayService::class.java)
                .setAction(ACTION_TIMER_START)
                .putExtra(EXTRA_MINUTES, minutes)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stopTimer(context: Context) = send(context, ACTION_TIMER_STOP, null)

        /**
         * 지금 오버레이 서비스가 살아 있는지 (v1.4.2).
         *
         * 재부팅·앱 업데이트·알림 리스너 연결 뒤 자동 실행이 **중복으로** 서비스를 켜지 않도록
         * [IslandAutoStart] 가 이 값을 먼저 확인합니다.
         */
        fun isRunning(): Boolean = running

        /**
         * 접근성 끊김 알림을 거둡니다 (v1.5.9).
         *
         * 오버레이 서비스가 떠 있지 않아도 접근성 서비스([IslandAccessibilityService.onServiceConnected])
         * 가 재연결 순간 바로 부를 수 있도록 동반 객체에 둡니다.
         */
        fun cancelAccessibilityAlert(context: Context) {
            runCatching { NotificationManagerCompat.from(context).cancel(ACCESSIBILITY_NOTIFICATION_ID) }
        }

        /** 서비스 인스턴스가 살아 있는 동안 true — onCreate 에서 켜고 onDestroy 에서 내립니다. */
        @Volatile
        private var running = false

        private fun send(context: Context, action: String, scene: String?) {
            val intent = Intent(context, IslandOverlayService::class.java).setAction(action)
            if (scene != null) intent.putExtra(EXTRA_SCENE, scene)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }

    private lateinit var windowManager: WindowManager
    private lateinit var overlayOwner: OverlayLifecycleOwner
    private var composeView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    /** 지금 composeView 를 붙여 둔 WindowManager (일반 오버레이 또는 접근성 오버레이). */
    private var hostManager: WindowManager? = null

    /** 접근성 서비스가 켜지고 꺼질 때 창을 다시 붙이도록 알림을 받습니다. */
    private val accessibilityListener: () -> Unit = {
        mainHandler.post {
            rebindOverlay()
            updateFullscreenSignal()
            refreshVisibility()
            // v1.5.9: 접근성이 끊기거나 다시 붙는 순간 바로 알림 정책을 평가합니다.
            evaluateAccessibilityDrop()
        }
    }

    /**
     * 접근성 연결을 처음 확인한 시각(ms, v1.6.3) — 끊김 에피소드 도중의 짧은 재연결('튐')을
     * 구분하는 데 씁니다. 연결이 끊기면 0 으로 돌아갑니다.
     */
    private var accessibilityConnectedSince = 0L

    // ------------------------------------------------- 전체화면·제외 앱 자동 숨김 (v1.5.0)
    /** 접근성 서비스가 추적한 포그라운드 앱 패키지(시스템·자체 앱이면 null). */
    private var foregroundPackage: String? = null
    /** 자체 설정 앱이 포그라운드인지. */
    private var ownAppForeground = false
    /** 상태바가 숨겨진 전체화면 신호(원신호). */
    private var fullscreenSignal = false
    /** 전체화면 신호가 참으로 이어진 시작 시각(ms). 참이 아니면 0. */
    private var fullscreenSince = 0L
    /** 시스템 팝업·권한 창을 본 뒤 이 시각까지는 전체화면 숨김을 미룹니다(ms). */
    private var visibilityGraceUntil = 0L
    /** 자동 숨김으로 오버레이 창을 WindowManager 에서 내린 상태인지. */
    private var overlayHidden = false

    private val foregroundListener: (String?, Boolean) -> Unit = { pkg, own ->
        mainHandler.post {
            foregroundPackage = pkg
            ownAppForeground = own
            refreshVisibility()
        }
    }

    private val systemWindowListener: () -> Unit = {
        mainHandler.post {
            visibilityGraceUntil = maxOf(
                visibilityGraceUntil,
                System.currentTimeMillis() + OverlayAutoHide.SYSTEM_GRACE_MS,
            )
            refreshVisibility()
        }
    }

    private val fullscreenHintListener: (Boolean) -> Unit = { hidden ->
        mainHandler.post {
            updateFullscreenSignal(hiddenHint = hidden)
            refreshVisibility()
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val uiState = MutableStateFlow(IslandUiState())

    // ------------------------------------------ 펼침·접힘 효과음 (v1.6.7)
    /** "삐욕 / 삐곡" 효과음을 내는 SoundPool 플레이어. 생성에 실패하면 null 이고 조용히 넘어갑니다. */
    private var soundPlayer: IslandSoundPlayer? = null
    /**
     * 통합 '펼침' 상태(확장 카드 · 앱 서랍 · 전자 앨범 중 하나라도 열림)의 마지막 값을 기억해
     * 실제 전이에서만 한 번 소리를 냅니다. 서비스 시작 시점은 접힘(false)이라 첫 상태로 울리지 않습니다.
     */
    private val expandSoundTracker = IslandExpandSoundTracker(initialOpen = false)

    private var expanded = false
    private var simulatedScenes = linkedSetOf<String>()
    private var simulatedPlaying = true
    /**
     * 무지개 빛 펄스의 시작 시각(ms) (v1.4.0).
     *
     * 새 알림이 도착할 때마다 값이 **새로 잡혀** 알약의 3.8초 타이머가 리셋됩니다.
     * 펄스가 끝난 뒤에도 값을 지우지 않습니다 — 지우면 화면이 같은 시각을 다시 받을 때
     * 펄스가 다시 시작되므로, 화면이 스스로 세고 꺼지는 편이 안전합니다.
     */
    private var rainbowPulseAt = 0L
    private var timerEndAt = 0L
    private var timerTotalSec = 0
    private var batteryPercent = -1
    private var charging = false
    /** 마지막으로 배터리를 직접 조회한 시각(ms) — 충전 중 15초 폴링 간격의 기준 (v1.5.8). */
    private var lastChargingBatteryPollAt = 0L
    /** 배터리 값이 막 바뀌어 Idle 시계·배터리 알약의 상태 캐시도 바로 다시 읽어야 하는지 (v1.5.8). */
    private var batteryStatusDirty = false
    /** AOD 강제 다시 그리기 요청 세대 — 늦게 도착한 확인 작업이 뒤 요청을 덮지 않게 합니다 (v1.5.8). */
    private var redrawToken = 0
    private var isMainScreen = false
    private var screenWidthDp = 360
    /** 화면 높이(dp) — 옆면 90° 회전 알약의 길이를 화면 안으로 가두는 데 씁니다(v1.3.5). */
    private var screenHeightDp = 640

    // ------------------------------------------------- 알약 폭·창 크기 동기화 (v1.3.2)
    /** Compose 알약이 알려 준 목표 가로 폭(dp) — 창(터치 영역)을 이 폭에 맞춥니다. */
    private var islandWidthDp = 0f
    /** Idle 알약의 30dp 홀을 실제 카메라 홀에 맞추기 위한 창 X 보정값(dp). 오른쪽이 +입니다. */
    private var gapShiftDp = 0f
    /** Compose 가 알려 준 알약 크기·카메라 홀 중심(창 왼쪽 위 기준, dp). 컷아웃 정렬에 씁니다. */
    private var islandMetrics = IslandMetrics(0f, 0f, 0f, 0f)
    /** 창 크기를 다시 계산시키는 예약(축소 애니메이션이 끝난 뒤). */
    private var windowSettleJob: Job? = null
    /**
     * 위치 이동 애니메이터 (v1.5.6).
     *
     * 서랍·확장 카드를 닫을 때 시작한 260ms 애니메이터를 취소하지 않으면, 그 뒤에 창 위치를 다시
     * 계산해도 애니메이터가 끝날 때까지 `params.y` 를 예전 목표(화면 밖 음수)로 덮어씁니다.
     * `applyWindowPosition` 은 들어오는 즉시 이 애니메이터를 멈춥니다.
     */
    private var positionAnimator: ValueAnimator? = null

    // ------------------------------------------ 카메라 컷아웃 추적 (v1.3.4)
    /** 지금 카메라 홀이 놓인 화면 변. */
    private var cutoutSide: CutoutSide = CutoutSide.NONE
    /**
     * 실제로 알약을 놓을 기준 변 (v1.5.0).
     * 메인 화면 가로모드에서 컷아웃이 없으면(UDC) 설정의 폴백 위치가 들어갑니다.
     */
    private var cutoutEffectiveSide: CutoutSide = CutoutSide.NONE
    /** 전면 카메라 컷아웃 사각형(화면 좌표 px). 없으면 null. */
    private var cutoutRect: CutoutRect? = null
    /** 화면 전체 크기(px) — 컷아웃이 어느 변에 있는지 비교하는 기준. */
    private var displayBounds = DisplayBounds(0, 0)
    /** 화면이 가로로 돌아가 있는지. */
    private var landscape = false
    /**
     * 지금 디스플레이 회전(`Surface.ROTATION_*`) (v1.5.1).
     *
     * UDC 메인 화면은 컷아웃 좌표가 없어서, 설정이 `회전 따라 자동` 이면 이 값으로 알약을 놓을
     * 옆면을 고릅니다. 180° 뒤집기(`ROTATION_90`↔`ROTATION_270`)는 `onConfigurationChanged` 가
     * 오지 않을 수 있어 [displayListener] 가 즉시 [refreshCutout] 을 부릅니다.
     */
    private var displayRotation = Surface.ROTATION_0
    private var displayManager: DisplayManager? = null
    /**
     * 지금 스마트뷰·케이블·DeX 로 화면이 다른 기기에 비치고 있는지 (v1.5.7).
     *
     * [displayListener](디스플레이 추가·제거·변경)와 2초 tick 이 [refreshMirroringState] 로 갱신하고,
     * [refreshVisibility] 가 판단에 씁니다.
     */
    private var mirroringActive = false
    /** 지금 알약을 가로로 그릴지, 옆면 90° 회전 알약으로 그릴지. */
    private var pillOrientation = PillOrientation.HORIZONTAL
    /** 옆면 컷아웃 깊이(px) — 확장 카드를 화면 안쪽으로 들이는 거리. */
    private var cutoutDepthPx = 0
    /** 창 인셋 리스너가 알려 준 컷아웃(창 메트릭이 비어 있을 때의 보조 자료). */
    private var insetCutoutRects: List<CutoutRect> = emptyList()
    private var media: MediaSnapshot? = null
    private var mediaMonitor: MediaMonitor? = null
    private val weatherMonitor by lazy { WeatherMonitor(this) }
    private val statusMonitor by lazy { SystemStatusMonitor(this) { weatherMonitor.snapshot() } }
    private var bluetoothMonitor: BluetoothMonitor? = null
    private var bluetoothDevice: BluetoothDeviceInfo? = null
    private var bluetoothPopupUntil = 0L

    // ------------------------------------------ 디스플레이 회전 감시 (v1.5.1)
    /**
     * 화면 회전 값이 바뀌면 바로 컷아웃 배치를 다시 계산합니다.
     *
     * 가로 상태에서 폰을 180° 뒤집으면(`ROTATION_90` ↔ `ROTATION_270`) 화면 비율(configuration)이
     * 그대로라 `onConfigurationChanged` 가 오지 않습니다. 그때도 UDC 카메라 쪽을 따라가도록
     * `onDisplayChanged` 에서 회전 값이 달라졌을 때만 일합니다(2초 tick 보다 훨씬 빠름).
     */
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            // 스마트뷰·케이블 연결이 붙는 순간입니다 — 2초 tick 을 기다리지 않고 바로 판정합니다 (v1.5.7).
            refreshMirroringState()
            refreshVisibility()
        }

        override fun onDisplayRemoved(displayId: Int) {
            // 미러링이 끊긴 순간입니다 — 지연 없이 바로 다시 보여 줍니다 (v1.5.7).
            refreshMirroringState()
            refreshVisibility()
        }

        override fun onDisplayChanged(displayId: Int) {
            // 연결·해제 과도기에 디스플레이 속성(플래그·유효성)이 바뀌는 경우까지 따라갑니다 (v1.5.7).
            refreshMirroringState()
            refreshVisibility()
            if (displayId != Display.DEFAULT_DISPLAY) return
            val rotation = readDisplayRotation()
            if (rotation == displayRotation) return
            displayRotation = rotation
            // 이전 방향에서 인셋 리스너가 알려 준 사각형은 지금 방향에 맞지 않습니다.
            insetCutoutRects = emptyList()
            refreshCutout()
            applyWindowPosition(animated = false)
        }
    }

    // --------------------------------------------------- 앱 서랍 / 전자 앨범
    /** 꾹 눌러 펼친 앱 서랍이 열려 있는지. */
    private var drawerOpen = false
    /** 앱 서랍에 그릴 아이콘·이름(최대 5개). */
    private var drawerShortcuts: List<IslandAppShortcut> = emptyList()
    /** 패널 위쪽에서 고른 탭. 마지막으로 본 탭을 기억해 다음에 그 탭으로 엽니다. */
    private var drawerTab = DrawerTab.APPS
    /** 빠른 메모 입력창이 열려 있는지. */
    private var memoEditing = false
    private var memoEditingId: String? = null
    private var memoEditingText = ""
    /** 메모 입력 때문에 오버레이 창에서 FLAG_NOT_FOCUSABLE 을 잠시 풀어 둔 상태인지. */
    private var keyboardFocused = false
    /** 등록된 전자 앨범 사진 파일들(순서대로). */
    private var albumPhotos: List<File> = emptyList()
    /** 전자 앨범을 확장해 보고 있는 중인지. 새 알림이 오면 꺼집니다. */
    private var albumActive = false
    private var albumIndex = 0
    private var albumLastAdvance = 0L
    private var albumPreview: Bitmap? = null
    private var albumPreviewPath: String = ""
    private var albumPreviewLoading = false
    private var albumPreviewFailed: String = ""
    private var albumThumb: Bitmap? = null
    private var albumThumbPath: String = ""

    /** 새 카드가 들어오면 그 카드로 바로 넘어가도록 잠시 기억합니다. */
    private var pendingSelectKey: String? = null

    /** 사용자가 '닫기' 로 내린 내비·배달 카드(앱 알림이 사라지면 자동 해제). */
    private val hiddenLiveKeys = mutableSetOf<String>()

    /**
     * 지금까지 아일랜드가 본 알림 키 / LIVE 키.
     *
     * '새 알림인지'를 `IslandRepository.items` 가 아니라 이 집합으로 판단합니다. 앨범을 보는 동안에는
     * `IslandRepository` 에 `ALBUM` 한 장만 들어 있어 `items.none { … }` 이 항상 true 가 되고,
     * 같은 알림의 내용 갱신·다른 알림의 삭제만으로도 앨범이 접히던 v1.2.0 버그의 원인입니다.
     */
    private val notificationKeys = AlertKeyTracker()
    private val liveKeys = AlertKeyTracker()

    /** 원터치 답장 결과 표시: 알림 키 → (문구, 만료 시각). */
    private val replyFeedback = mutableMapOf<String, Pair<String, Long>>()

    /** 시뮬레이션 장면에서 누른 버튼의 결과 표시: 모드 → (문구, 만료 시각). */
    private val simFeedback = mutableMapOf<IslandMode, Pair<String, Long>>()

    private var tick = 0

    private val ticker = object : Runnable {
        override fun run() {
            syncScreenFromMetrics()
            // 전체화면(상태바 숨김) 신호를 읽고 자동 숨김·복원을 판단합니다 (v1.5.0).
            updateFullscreenSignal()
            // v1.5.9: 접근성 오버레이가 끊긴 채 이어지는지 확인해 한 번만 다시 켜도록 알립니다.
            evaluateAccessibilityDrop()
            // 디스플레이 리스너 이벤트를 놓쳤을 때를 대비해 2초(4 tick) 마다 미러링 상태도 다시 읽습니다 (v1.5.7).
            if (tick % 4 == 0) refreshMirroringState()
            refreshVisibility()
            // 회전·접힘/펼침 직후 ComponentCallbacks 가 늦게 와도 2초 안에 컷아웃 위치를 따라잡습니다.
            if (tick % 4 == 0) refreshCutout()
            if (timerEndAt > 0L && System.currentTimeMillis() >= timerEndAt) {
                timerEndAt = 0L
                timerTotalSec = 0
                simulatedScenes.remove(IslandSimulation.TIMER)
                vibrateOnce()
            }
            // v1.5.8: 충전 중일 때만 15초마다 배터리 잔량을 직접 다시 읽습니다 — AOD 에서도 숫자가 맞도록.
            val batteryNow = System.currentTimeMillis()
            if (BatterySyncPolicy.shouldPoll(charging, batteryNow, lastChargingBatteryPollAt)) {
                pollBatteryFromSystem(now = batteryNow)
            }
            refreshIsland()
            tick++
            // 전자 앨범을 보고 있는 동안에는 10초마다 다음 사진으로 넘어갑니다.
            if (albumActive && albumPhotos.isNotEmpty()) {
                val now = System.currentTimeMillis()
                if (now - albumLastAdvance >= ALBUM_INTERVAL_MS) {
                    albumIndex = (albumIndex + 1) % albumPhotos.size
                    albumLastAdvance = now
                }
            }
            // 블루투스 권한을 나중에 허용해도 다음 tick 에서 리시버가 붙도록 합니다(멱등).
            if (tick % 10 == 0) bluetoothMonitor?.start()
            // 위치 권한을 나중에 허용하면 곧 현재 동네 날씨로 바뀝니다(30분 캐시 유지).
            if (tick % 20 == 0) runCatching { weatherMonitor.refreshIfStale() }
            mainHandler.postDelayed(this, 500L)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    pollBatteryFromSystem()
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    leaveAlbumForAlert()
                    pollBatteryFromSystem(forceRefresh = true)
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    pollBatteryFromSystem(forceRefresh = true)
                }
                Intent.ACTION_SCREEN_ON -> {
                    // v1.5.8: 화면이 다시 켜지면 즉시 최신 배터리 상태를 한 번 읽습니다.
                    pollBatteryFromSystem(forceRefresh = true)
                }
                Intent.ACTION_SCREEN_OFF -> {
                    // v1.5.8: 화면이 꺼지는 순간의 값을 기준선으로 잡고 15초 충전 폴링을 시작합니다.
                    pollBatteryFromSystem()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = true
        IslandPrefs.init(this)
        AlbumStore.init(this)
        SnippetStore.init(this)
        AppDrawer.ensureDefaults(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        soundPlayer = runCatching { IslandSoundPlayer(this) }.getOrNull()
        displayRotation = readDisplayRotation()
        registerDisplayListener()
        // 앱이 켜질 때 이미 스마트뷰·DeX 로 비치고 있었어도 첫 프레임부터 숨깁니다 (v1.5.7).
        refreshMirroringState()
        IslandAccessibilityService.addConnectionListener(accessibilityListener)
        IslandAccessibilityService.addForegroundListener(foregroundListener)
        IslandAccessibilityService.addSystemWindowListener(systemWindowListener)
        IslandAccessibilityService.addFullscreenHintListener(fullscreenHintListener)

        val config = resources.configuration
        val (main, widthDp, heightDp) = computeScreen(config)
        isMainScreen = main
        screenWidthDp = widthDp
        screenHeightDp = heightDp

        val profile = IslandPrefs.profileFor(isMainScreen)
        drawerTab = IslandPrefs.settings.drawerTab
        uiState.value = IslandUiState(
            isMainScreen = isMainScreen,
            screenWidthDp = screenWidthDp,
            screenHeightDp = screenHeightDp,
            offsetX = profile.offsetX,
            offsetY = profile.offsetY,
            scale = profile.scale,
            widthScale = profile.widthScale,
            cameraGapOffsetDp = profile.cameraGapOffsetDp,
            rotationGapOffsetDp = rotationGapOffsetDp(),
            showHoleGuide = holeGuideVisible(),
            expandWidthScale = IslandPrefs.settings.expandWidthScale,
            expandHeightScale = IslandPrefs.settings.expandHeightScale,
            drawerTab = drawerTab,
            snippets = SnippetStore.snippets.value,
            memos = SnippetStore.memos.value,
            rainbowNotification = IslandPrefs.settings.rainbowNotification,
            rainbowMusic = IslandPrefs.settings.rainbowMusic,
        )

        registerComponentCallbacks(this)
        createChannel()
        startAsForeground()
        showOverlay()
        observeSettings()
        observeGuidePreview()
        observeBridge()
        observeAlbum()
        observeSnippets()
        refreshDrawerShortcuts()
        registerBattery()
        startMediaMonitor()
        startWeather()
        startBluetooth()
        mainHandler.post(ticker)
        // v1.6.3: 프로세스가 새로 살아났을 때(One UI 메모리 정리·'모두 닫기' 뒤 자동 재시작) 끊김이
        // 이미 진행 중이면 첫 tick 을 기다리지 않고 바로 판단해 알림을 띄웁니다.
        mainHandler.post { evaluateAccessibilityDrop() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        IslandPrefs.init(this)
        when (intent?.action) {
            ACTION_STOP -> {
                stopEverything()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                showOverlay()
                refreshIsland()
                evaluateAccessibilityDrop()
            }
            ACTION_SIMULATE -> {
                val previous = simulatedScenes.toSet()
                val scenes = intent.getStringArrayListExtra(EXTRA_SCENES)?.toSet()
                    ?: intent.getStringExtra(EXTRA_SCENE)?.let { setOf(it) }
                    ?: emptySet()
                simulatedScenes.clear()
                simulatedScenes.addAll(scenes)
                simulatedPlaying = true
                // 새 테스트 카드를 켜면 전자 앨범·앱 서랍은 닫혀 원래 알림 표시로 돌아갑니다.
                leaveAlbumForAlert()
                closeDrawer()
                if (scenes.contains(IslandSimulation.TIMER) && timerEndAt == 0L) {
                    startTimerSeconds(142)
                }
                if (!scenes.contains(IslandSimulation.TIMER) &&
                    previous.contains(IslandSimulation.TIMER)
                ) {
                    stopTimer()
                }
                // 방금 새로 켠 장면으로 화면을 옮겨, 버튼을 누른 즉시 그 카드가 보이게 합니다.
                val added = scenes.firstOrNull { !previous.contains(it) }
                if (added != null) pendingSelectKey = IslandSimulation.keyFor(added)
                setExpanded(false)
                refreshIsland()
            }
            ACTION_CLEAR_SIMULATION -> {
                simulatedScenes.clear()
                refreshIsland()
            }
            ACTION_TIMER_START -> {
                simulatedScenes.remove(IslandSimulation.TIMER)
                startTimerSeconds(intent.getIntExtra(EXTRA_MINUTES, 1) * 60)
            }
            ACTION_TIMER_STOP -> {
                simulatedScenes.remove(IslandSimulation.TIMER)
                stopTimer()
            }
            else -> Unit
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val (main, widthDp, heightDp) = computeScreen(newConfig)
        isMainScreen = main
        screenWidthDp = widthDp
        screenHeightDp = heightDp
        val profile = IslandPrefs.profileFor(main)
        uiState.update {
            it.copy(
                isMainScreen = main,
                screenWidthDp = screenWidthDp,
                screenHeightDp = screenHeightDp,
                offsetX = profile.offsetX,
                offsetY = profile.offsetY,
                scale = profile.scale,
                widthScale = profile.widthScale,
                cameraGapOffsetDp = profile.cameraGapOffsetDp,
                rotationGapOffsetDp = rotationGapOffsetDp(),
                showHoleGuide = holeGuideVisible(),
                expandWidthScale = IslandPrefs.settings.expandWidthScale,
                expandHeightScale = IslandPrefs.settings.expandHeightScale,
            )
        }
        // 화면을 돌리면 카메라 홀이 옆면으로 갈 수 있습니다 — 컷아웃을 다시 읽고 그 자리에 맞춥니다.
        // (인셋 리스너가 알려 준 이전 방향의 사각형은 버립니다)
        insetCutoutRects = emptyList()
        refreshCutout()
        applyWindowPosition(animated = false)
        updateFullscreenSignal()
        refreshVisibility()
        refreshIsland()
    }

    override fun onDestroy() {
        positionAnimator?.cancel()
        positionAnimator = null
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { unregisterComponentCallbacks(this) }
        unregisterDisplayListener()
        runCatching { unregisterReceiver(batteryReceiver) }
        runCatching {
            val view = composeView
            if (view != null) {
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(view.windowToken, 0)
            }
        }
        keyboardFocused = false
        memoEditing = false
        mediaMonitor?.stop()
        bluetoothMonitor?.stop()
        runCatching { weatherMonitor.stop() }
        IslandAccessibilityService.removeConnectionListener(accessibilityListener)
        IslandAccessibilityService.removeForegroundListener(foregroundListener)
        IslandAccessibilityService.removeSystemWindowListener(systemWindowListener)
        IslandAccessibilityService.removeFullscreenHintListener(fullscreenHintListener)
        composeView?.let { view -> runCatching { if (view.parent != null) activeWindowManager.removeView(view) } }
        composeView = null
        hostManager = null
        if (::overlayOwner.isInitialized) overlayOwner.destroy()
        soundPlayer?.release()
        soundPlayer = null
        scope.cancel()
        running = false
        super.onDestroy()
    }

    // ------------------------------------------------------------------ 창

    private fun showOverlay() {
        if (composeView != null) return
        if (!canShowOverlay()) return

        // 접근성 서비스가 연결되어 있으면 그 WindowManager(TYPE_ACCESSIBILITY_OVERLAY)에 붙입니다.
        val host = hostWindowManager()

        // ComposeView 는 ViewTreeLifecycleOwner 와 ViewTreeSavedStateRegistryOwner 를 모두 요구합니다.
        // 하나라도 없으면 컴포지션을 만드는 순간 IllegalStateException 으로 프로세스가 죽습니다.
        val owner = OverlayLifecycleOwner()
        owner.onCreate()

        val view = ComposeView(this)
        view.setViewTreeLifecycleOwner(owner)
        view.setViewTreeSavedStateRegistryOwner(owner)
        view.setContent {
            val ui by uiState.collectAsState()
            FoldIslandTheme {
                IslandView(
                    ui = ui,
                    onToggleExpanded = {
                        if (drawerOpen) closeDrawer() else setExpanded(!expanded)
                    },
                    onAction = { handleAction(it) },
                    onSwipe = { direction -> swipe(direction) },
                    onReply = { text -> handleQuickReply(text) },
                    onNotificationAction = { index -> handleNotificationAction(index) },
                    onLongPress = { toggleDrawer() },
                    onLaunchApp = { packageName -> launchApp(packageName) },
                    onCloseDrawer = { closeDrawer() },
                    onOpenAlbum = { openAlbum() },
                    onAlbumStep = { delta -> albumStep(delta) },
                    onSelectDrawerTab = { tab -> selectDrawerTab(tab) },
                    onCopySnippet = { id -> copySnippet(id) },
                    onCopyMemo = { id -> copyMemo(id) },
                    onNewMemo = { beginMemoEditing(null, "") },
                    onEditMemo = { id ->
                        SnippetStore.memo(id)?.let { beginMemoEditing(it.id, it.text) }
                    },
                    onSaveMemo = { text -> saveMemo(text) },
                    onCancelMemo = { endMemoEditing() },
                    onDeleteMemo = { id -> SnippetStore.removeMemo(id) },
                    onIslandMetrics = { metrics -> onIslandMetrics(metrics) },
                    onMiniTap = { promoteSecondary() },
                )
            }
        }

        val profile = IslandPrefs.profileFor(isMainScreen)
        // 창이 붙는 순간 컴포지션이 바로 시작되도록 addView 전에 RESUMED 까지 올려 둡니다.
        owner.resume()

        var params = buildParams(profile, overlayType())
        var addedHost: WindowManager? = host
        if (runCatching { host.addView(view, params) }.isFailure) {
            addedHost = null
            // 접근성 창이 기기에서 거부되면 '다른 앱 위에 표시' 권한이 있을 때 일반 오버레이로 폴백합니다.
            val fallbackType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            if (Settings.canDrawOverlays(this) && (host !== windowManager || params.type != fallbackType)) {
                params = buildParams(profile, fallbackType)
                if (runCatching { windowManager.addView(view, params) }.isSuccess) {
                    addedHost = windowManager
                }
            }
        }
        val added = addedHost
        if (added == null) {
            owner.destroy()
            return
        }

        overlayOwner = owner
        composeView = view
        layoutParams = params
        hostManager = added

        // 창 인셋이 바뀔 때(회전·컷아웃 변경)마다 컷아웃을 다시 읽습니다.
        view.setOnApplyWindowInsetsListener { _, insets ->
            runCatching {
                val compat = WindowInsetsCompat.toWindowInsetsCompat(insets, view)
                val cutout = compat.displayCutout
                if (cutout != null) {
                    val rects = cutout.boundingRects.map {
                        CutoutRect(it.left, it.top, it.right, it.bottom)
                    }
                    if (rects != insetCutoutRects) {
                        insetCutoutRects = rects
                        mainHandler.post { refreshCutout() }
                    }
                }
            }
            insets
        }
        mainHandler.post { refreshCutout() }
        mainHandler.post {
            updateFullscreenSignal()
            refreshVisibility()
        }
    }

    private fun buildParams(
        profile: ScreenProfile,
        type: Int,
    ): WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        type,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        x = dpToPx(profile.offsetX)
        y = dpToPx(profile.offsetY)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    /**
     * 접근성 서비스가 켜지거나 꺼질 때 창을 다시 붙입니다.
     * 두 방식은 상호 배타적이라, 한 번에 하나의 창만 유지합니다.
     */
    private fun rebindOverlay() {
        val view = composeView
        val params = layoutParams
        if (view == null || params == null) {
            showOverlay()
            refreshIsland()
            return
        }
        val desiredType = overlayType()
        val desiredHost = hostWindowManager()
        if (hostManager === desiredHost && params.type == desiredType) return

        runCatching { if (view.parent != null) activeWindowManager.removeView(view) }
        // 새 창은 다시 FLAG_NOT_FOCUSABLE 로 붙으므로 키보드 상태도 초기화합니다.
        keyboardFocused = false
        params.type = desiredType
        hostManager = desiredHost

        // 자동 숨김으로 창을 내린 상태면 다시 붙이지 않고, 필요할 때 [attachOverlayView] 가 붙입니다.
        if (overlayHidden) {
            refreshIsland()
            return
        }

        val added = runCatching { desiredHost.addView(view, params) }.isSuccess
        if (!added && ::overlayOwner.isInitialized) {
            // 옛 방식의 권한까지 모두 빠졌다면 창을 버리고, 권한이 있으면 새로 만듭니다.
            composeView = null
            layoutParams = null
            hostManager = null
            overlayOwner.destroy()
            if (canShowOverlay()) showOverlay()
        }
        refreshIsland()
    }

    // ------------------------------------------------- 전체화면·제외 앱 자동 숨김 (v1.5.0)

    /**
     * 창 메트릭 인셋으로 상태바가 숨겨졌는지 읽습니다(API 30+).
     * 상태바가 보이지 않고 위쪽 인셋도 0일 때만 전체화면으로 칩니다. 읽을 수 없는 기기에서는 null.
     */
    private fun readStatusBarsHidden(): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val candidates = listOfNotNull(hostManager, windowManager).distinct()
        for (manager in candidates) {
            val hidden = runCatching {
                val insets = manager.currentWindowMetrics.windowInsets
                val bars = WindowInsets.Type.statusBars()
                !insets.isVisible(bars) && insets.getInsets(bars).top <= 0
            }.getOrNull()
            if (hidden != null) return hidden
        }
        return null
    }

    /**
     * 전체화면 원신호를 갱신합니다. 신호가 참으로 이어지는 동안 시작 시각([fullscreenSince])을
     * 유지해, [OverlayAutoHide.FULLSCREEN_HIDE_DELAY_MS] 만큼 이어질 때만 숨기도록 합니다.
     * 해제되면 시작 시각을 지워 즉시 복원합니다.
     */
    private fun updateFullscreenSignal(
        hiddenHint: Boolean? = null,
        now: Long = System.currentTimeMillis(),
    ) {
        val hidden = readStatusBarsHidden() ?: hiddenHint ?: false
        fullscreenSignal = hidden
        if (!hidden) {
            fullscreenSince = 0L
        } else if (fullscreenSince == 0L) {
            fullscreenSince = now
        }
    }

    /** 지금 상태로 오버레이를 숨겨야 하는지 판단해 창을 내리거나 다시 붙입니다. */
    private fun refreshVisibility(now: Long = System.currentTimeMillis()) {
        if (!IslandAccessibilityService.isConnected()) {
            // 접근성 추적이 끊기면 포그라운드 앱을 잊습니다(제외 앱 숨김을 풀고, 전체화면은 인셋으로만 판단).
            foregroundPackage = null
            ownAppForeground = false
        }
        val settings = IslandPrefs.settings
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = foregroundPackage,
                ownAppForeground = ownAppForeground,
                excludedPackages = settings.excludedPackages.toSet(),
                autoHideMirroring = settings.autoHideMirroring,
                mirroringActive = mirroringActive,
                autoHideFullscreen = settings.autoHideFullscreen,
                fullscreenSignal = fullscreenSignal,
                fullscreenSinceMs = fullscreenSince,
                nowMs = now,
                graceUntilMs = visibilityGraceUntil,
                ownUiBusy = drawerOpen || expanded || memoEditing,
            )
        )
        applyOverlayHidden(decision.hide)
    }

    /**
     * 스마트뷰(무선 미러링)·케이블/DeX 같은 **외부 화면 출력**이 켜져 있는지 다시 읽습니다 (v1.5.7).
     *
     * `DisplayManager.getDisplays()` 와 `DISPLAY_CATEGORY_PRESENTATION` 목록을 [DisplayInfo] 로 옮겨
     * [MirroringPolicy] 에 넘깁니다. 판정 규칙(기본 디스플레이·비공개 가상 디스플레이 제외, `TYPE_WIFI`·
     * `TYPE_EXTERNAL`·`FLAG_PRESENTATION` 포함)은 모두 그쪽 순수 함수에 있어 단위 테스트로 고정되어
     * 있습니다. 디스플레이 목록을 읽지 못하면 마지막 값(`mirroringActive`)을 유지합니다.
     */
    private fun refreshMirroringState() {
        val manager = displayManager ?: run {
            val found = runCatching {
                getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            }.getOrNull()
            displayManager = found
            found
        } ?: return
        val displays = runCatching { manager.displays.orEmpty().toList() }.getOrNull() ?: return
        val presentation = runCatching {
            manager.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).orEmpty().toList()
        }.getOrDefault(emptyList())
        val snapshot = MirroringPolicy.snapshot(
            displays.map { it.toDisplayInfo() },
            presentation.map { it.toDisplayInfo() },
            mediaRouterPresentationDisplays().map { it.toDisplayInfo() },
        )
        mirroringActive = MirroringPolicy.isMirroringActive(snapshot)
    }

    /**
     * 안드로이드 디스플레이를 판정용 순수 스냅샷으로 옮깁니다 (v1.5.7).
     *
     * `type` 은 공개 API 에 없어(`Display.getType()` 은 숨김 API) 리플렉션으로 읽고, 막히면
     * [MirroringPolicy.TYPE_UNKNOWN] 으로 둡니다. 그때도 `FLAG_PRESENTATION`·프레젠테이션 디스플레이
     * 목록·MediaRouter 신호로 스마트뷰를 잡습니다.
     */
    private fun Display.toDisplayInfo(): DisplayInfo = DisplayInfo(
        displayId = displayId,
        flags = flags,
        type = displayTypeCompat(),
        name = name,
        isValid = isValid,
    )

    /** `Display.getType()`(숨김 API) 을 리플렉션으로 읽습니다 — 실패하면 알 수 없음(0). */
    private fun Display.displayTypeCompat(): Int = runCatching {
        DISPLAY_TYPE_METHOD?.invoke(this) as? Int
    }.getOrNull() ?: MirroringPolicy.TYPE_UNKNOWN

    /**
     * MediaRouter 가 **지금 선택해 둔 라이브 비디오 경로**의 프레젠테이션 디스플레이 (v1.5.7).
     *
     * 스마트뷰처럼 미디어 라우터를 거쳐 외부 화면으로 내보내는 경로는 디스플레이 목록에 늦게 잡히거나
     * 빠질 수 있어 보조 신호로 함께 봅니다. 폰에서 재생하기만 하는 기본 경로는 프레젠테이션
     * 디스플레이가 없어(null) 오탐이 없습니다.
     */
    @Suppress("DEPRECATION")
    private fun mediaRouterPresentationDisplays(): List<Display> = runCatching {
        val router = getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter ?: return emptyList()
        listOfNotNull(router.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_VIDEO)?.presentationDisplay)
    }.getOrDefault(emptyList())

    /**
     * 자동 숨김 상태를 반영합니다. 숨길 때는 창 자체를 WindowManager 에서 내려
     * 알약·미니 버블이 터치를 막지 않게 하고, 보여 줄 때는 같은 ComposeView 를 다시 붙입니다.
     */
    private fun applyOverlayHidden(hide: Boolean) {
        if (hide == overlayHidden) return
        overlayHidden = hide
        if (hide) {
            collapseForHide()
            val view = composeView
            runCatching { if (view?.parent != null) activeWindowManager.removeView(view) }
        } else {
            val view = composeView ?: run {
                showOverlay()
                return
            }
            if (view.parent == null) attachOverlayView()
        }
    }

    /** 숨기기 직전에 열려 있던 서랍·카드·앨범·키보드를 접습니다. */
    private fun collapseForHide() {
        if (drawerOpen) {
            drawerOpen = false
            if (memoEditing) {
                memoEditing = false
                memoEditingId = null
                memoEditingText = ""
            }
            keyboardFocused = false
            uiState.update {
                it.copy(
                    drawerOpen = false,
                    memoEditing = false,
                    memoEditingId = null,
                    memoEditingText = "",
                )
            }
        }
        if (expanded) {
            expanded = false
            uiState.update { it.copy(expanded = false) }
        }
        if (albumActive) albumActive = false
        // 자동 숨김은 사용자 동작이 아니므로 접힘 효과음 없이 추적 상태만 맞춥니다 (v1.6.7).
        syncExpandSound(silent = true)
    }

    /** 숨겼던 창을 지금 권한·접근성 상태에 맞는 WindowManager 에 다시 붙입니다. */
    private fun attachOverlayView() {
        val view = composeView ?: return
        val params = layoutParams ?: return
        if (view.parent != null) return
        if (!canShowOverlay()) return
        val desiredHost = hostWindowManager()
        val desiredType = overlayType()
        params.type = desiredType
        val added = runCatching { desiredHost.addView(view, params) }.isSuccess
        if (added) {
            hostManager = desiredHost
            refreshCutout()
            applyWindowPosition(animated = false)
            settleWindowSize()
            refreshIsland()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            Settings.canDrawOverlays(this) &&
            desiredHost !== windowManager
        ) {
            // 접근성 창이 거부되면 '다른 앱 위에 표시' 권한이 있을 때 일반 오버레이로 폴백합니다.
            params.type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            if (runCatching { windowManager.addView(view, params) }.isSuccess) {
                hostManager = windowManager
                refreshCutout()
                applyWindowPosition(animated = false)
                settleWindowSize()
                refreshIsland()
            }
        }
    }

    /** 오버레이를 띄울 수 있는지: 접근성 서비스 또는 '다른 앱 위에 표시' 권한 중 하나면 됩니다. */
    private fun canShowOverlay(): Boolean =
        IslandAccessibilityService.isConnected() || Settings.canDrawOverlays(this)

    /** 창을 붙일 WindowManager: 접근성이 연결되어 있으면 접근성 서비스 것을 우선합니다. */
    private fun hostWindowManager(): WindowManager =
        IslandAccessibilityService.overlayWindowManager() ?: windowManager

    private val activeWindowManager: WindowManager get() = hostManager ?: windowManager

    private fun overlayType(): Int = when {
        IslandAccessibilityService.isConnected() ->
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else -> {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun dpToPx(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun dpToPx(value: Float): Int =
        (value * resources.displayMetrics.density).roundToInt()

    /**
     * Compose 알약이 알려 준 목표 폭·카메라 홀 정렬값이 바뀌면 부릅니다 (v1.3.2).
     *
     * 1. **홀 정렬**: Idle 알약은 좌우 내용 폭이 달라서 30dp 홀 자리가 알약 가운데가 아닙니다.
     *    알려 준 만큼 창을 옮겨 홀이 실제 카메라 홀에 앉게 합니다(펼친 화면은 0).
     * 2. **창 폭 동기화**: 창은 항상 `WRAP_CONTENT` 라 알약과 정확히 같은 크기(투명 여백 0)입니다.
     *    폭이 줄어드는 중에는 알약이 다 줄어들 때까지 기다렸다가(≈320ms) 창 크기를 다시 계산시켜,
     *    작아진 알약 바깥을 투명 영역이 덮어 아래 앱의 상단 버튼(뒤로가기·검색·메뉴) 터치를
     *    가로막는 일이 없게 합니다. 커질 때는 즉시 맞춥니다(잘림 방지).
     */
    private fun onIslandMetrics(metrics: IslandMetrics) {
        if (metrics.widthDp <= 0f) return
        val previousWidth = islandWidthDp
        val shiftChanged = abs(metrics.windowShiftDp - gapShiftDp) >= 0.5f
        val placementChanged =
            abs(metrics.gapCenterXDp - islandMetrics.gapCenterXDp) >= 0.5f ||
                abs(metrics.gapCenterYDp - islandMetrics.gapCenterYDp) >= 0.5f ||
                abs(metrics.heightDp - islandMetrics.heightDp) >= 0.5f ||
                abs(metrics.widthDp - islandMetrics.widthDp) >= 0.5f
        islandWidthDp = metrics.widthDp
        gapShiftDp = metrics.windowShiftDp
        islandMetrics = metrics
        if (cutoutAligned() && placementChanged) {
            // 컷아웃에 맞추는 동안에는 홀 중심·기둥 높이가 바뀔 때마다 즉시 맞춥니다(애니메이션 없이).
            applyWindowPosition(animated = false)
        } else if (placementChanged && !expanded && !drawerOpen &&
            CutoutPlacement.isCollapsedPillHeight(
                metrics.heightDp,
                IslandPrefs.profileFor(isMainScreen).scale,
            )
        ) {
            // v1.5.6: 서랍·확장 카드가 닫혀 **접힌 알약 높이**가 들어온 순간에는 세로 모드에서도
            // 자리를 다시 잡습니다. 전에는 `windowShiftDp` 가 그대로라 아래 분기도 타지 않아,
            // 닫을 때 계산한 자리가 그대로 남았습니다. 값이 같으면 창을 다시 붙이지 않습니다.
            applyWindowPosition(animated = false)
        } else if (shiftChanged && !expanded) {
            applyWindowPosition(animated = true)
        }

        windowSettleJob?.cancel()
        windowSettleJob = scope.launch {
            val wait = OverlayWindowPolicy.settleDelayMs(previousWidth, metrics.widthDp)
            if (wait > 0L) delay(wait)
            settleWindowSize()
        }
    }

    /** 오버레이 창 폭·높이를 실제 알약에 다시 맞춥니다(= 알약 바깥 투명 영역 제거). */
    private fun settleWindowSize() {
        val view = composeView ?: return
        val params = layoutParams ?: return
        if (params.width == OverlayWindowPolicy.WRAP_CONTENT &&
            params.height == OverlayWindowPolicy.WRAP_CONTENT
        ) {
            // 이미 알약 크기입니다. 창 위치(X)를 다시 계산해 터치 영역을 현재 크기로 확정합니다.
            applyWindowPosition(animated = false)
            return
        }
        params.width = OverlayWindowPolicy.WRAP_CONTENT
        params.height = OverlayWindowPolicy.WRAP_CONTENT
        runCatching { activeWindowManager.updateViewLayout(view, params) }
        applyWindowPosition(animated = false)
    }

    /**
     * 지금 화면·회전에서 쓸 **회전 각도별 위치 보정값** (v1.5.2 → v1.5.3).
     *
     * 펼친 메인 화면은 `mainRotation90/270`, 커버 화면은 `coverRotation90/270` 의 90°/270° 값을
     * 씁니다(v1.5.3). 커버 화면 가로모드에서도 실제 컷아웃 중심에 사용자가 맞춘 보정을 더해
     * "살짝 안 맞는" 카메라 홀을 맞출 수 있습니다. 세로(0°/180°)는 보정 없음([RotationProfile.DEFAULT])
     * 이고 세로 프로필([ScreenProfile])이 맡습니다.
     */
    private fun activeRotationProfile(): RotationProfile {
        val settings = IslandPrefs.settings
        return if (isMainScreen) {
            settings.rotationProfileFor(displayRotation)
        } else {
            settings.coverRotationProfileFor(displayRotation)
        }
    }

    /**
     * 그 회전 각도의 **`홀 자리` 보정값** (v1.5.2 → v1.5.3 커버 포함).
     *
     * 가로모드(커버·메인 모두)에서만 값이 있습니다. `IslandView` 는 이 값을 세로 기둥의
     * 홀 자리(기둥 안에서 홀을 위/아래로)와 가로 알약의 홀 위치에 더합니다 — 세로(0°)에서 맞춘
     * `cameraGapOffsetDp` 와는 별개로 저장되므로, 가로에서만 따로 미세 조정할 수 있습니다.
     */
    private fun rotationGapOffsetDp(): Int =
        if (landscape) activeRotationProfile().gapOffsetDp else 0

    /** 카메라 홀 가이드 원을 지금 보여 줄지 — 설정 토글 또는 설정 화면 포그라운드 (v1.5.3). */
    private fun holeGuideVisible(): Boolean =
        IslandPrefs.settings.showHoleGuide || IslandPrefs.guidePreview.value

    /**
     * 세로 기둥이 30dp 홀 **위·아래**로 쓸 수 있는 높이(dp) (v1.5.4).
     *
     * 목표 홀 중심([CutoutPlacement.verticalHoleCenterYPx] — 컷아웃 중심 + 세로 위치 + 홀 자리)을
     * 기준으로 화면 위·아래 칸을 나누고 화면 가장자리 여유를 뺍니다. Compose 는 이 칸에 맞춰 앱
     * 이름·제목·보낸 사람 줄 수를 줄이므로, 알림이 와도 창이 화면 아래에 부딪혀 홀이 위로 밀리는
     * 일이 없습니다. 세로 기둥을 쓰지 않을 때는 0 입니다(Compose 가 화면 높이로 반으로 나눔).
     */
    private fun verticalRoomsDp(): Pair<Float, Float> {
        if (pillOrientation != PillOrientation.VERTICAL || !cutoutAligned()) return 0f to 0f
        val bounds = displayBounds
        if (bounds.heightPx <= 0) return 0f to 0f
        val density = resources.displayMetrics.density.takeIf { it > 0f } ?: 1f
        val profile = IslandPrefs.profileFor(isMainScreen)
        val rotationProfile = activeRotationProfile()
        // targetLayout 과 **같은 식**으로 목표 홀 중심을 구해야 칸과 실제 놓인 자리가 맞습니다.
        val baseCenterY = cutoutRect?.centerY ?: CutoutPlacement.fallbackCenterYPx(
            displayHeightPx = bounds.heightPx,
            portraitOffsetXPx = dpToPx(profile.offsetX),
            rotation = displayRotation,
        )
        val centerY = CutoutPlacement.verticalHoleCenterYPx(
            baseCenterYPx = baseCenterY,
            yOffsetPx = dpToPx(rotationProfile.yOffsetDp),
            gapOffsetPx = dpToPx(rotationProfile.gapOffsetDp),
        )
        val room = CutoutPlacement.verticalRoom(
            holeCenterYPx = centerY,
            displayHeightPx = bounds.heightPx,
            gapHeightPx = VerticalPill.gapHeightDp(profile.scale) * density,
            marginPx = dpToPx(CutoutPlacement.SCREEN_MARGIN_DP),
        )
        return room.abovePx / density to room.belowPx / density
    }

    /**
     * 지금 기준 변에 맞춰 창을 직접 놓는 중인지(가로 회전 + 컷아웃 또는 메인 화면 UDC 폴백).
     * 폴백 TOP 은 `cutoutEffectiveSide == NONE` 이라 여기 걸리지 않고 기존 보정값을 그대로 씁니다.
     */
    private fun cutoutAligned(): Boolean =
        landscape && cutoutEffectiveSide != CutoutSide.NONE && cutoutEffectiveSide != CutoutSide.BOTTOM &&
            displayBounds.widthPx > 0 && displayBounds.heightPx > 0 &&
            (cutoutRect != null || isMainScreen)

    /** 창이 가져야 할 gravity·x·y. */
    private data class WindowTarget(val gravity: Int, val x: Int, val y: Int)

    private fun gravityOf(anchor: HorizontalAnchor): Int = when (anchor) {
        HorizontalAnchor.START -> Gravity.TOP or Gravity.START
        HorizontalAnchor.END -> Gravity.TOP or Gravity.END
        HorizontalAnchor.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
    }

    /**
     * 지금 상태에서 창이 놓여야 할 자리 (v1.3.4).
     *
     * 1. **가로 + 옆면 컷아웃**: 알약을 화면 옆면에 붙이고, 30dp 홀 중심을 컷아웃 중심 높이에 맞춥니다.
     *    확장 카드·앱 서랍이 열리면 컷아웃 깊이 + 6dp 만큼 화면 안쪽으로 들여 카드가 가려지지 않게 합니다.
     * 2. **가로 + 위쪽 컷아웃**: 가로 알약의 홀 중심을 컷아웃 중심에 정확히 앉힙니다.
     * 3. 그 외(세로·컷아웃 없음): 지금까지처럼 사용자가 고른 X/Y 보정 + 홀 정렬 보정을 씁니다.
     */
    private fun targetLayout(view: View, profile: ScreenProfile): WindowTarget {
        val density = resources.displayMetrics.density
        val metrics = islandMetrics
        val rect = cutoutRect
        val bounds = displayBounds
        val marginPx = dpToPx(CutoutPlacement.SCREEN_MARGIN_DP)
        val widthPx = if (metrics.widthDp > 0f) {
            (metrics.widthDp * density).roundToInt()
        } else {
            view.width
        }
        val heightPx = if (metrics.heightDp > 0f) {
            (metrics.heightDp * density).roundToInt()
        } else {
            view.height
        }
        // 지금 몸통 높이(dp) — 접힌 알약(32/36dp)인지 서랍·카드(≈380dp)인지 가르는 기준 (v1.5.6).
        val measuredHeightDp = if (metrics.heightDp > 0f) metrics.heightDp else heightPx / density
        val gapX = metrics.gapCenterXDp * density
        val gapY = metrics.gapCenterYDp * density
        // v1.5.2: 메인 화면은 회전 각도(90°/270°)마다 사용자가 따로 맞춘 값으로 미세 조정합니다.
        // 커버 화면은 실제 컷아웃을 그대로 따르므로 보정값이 0(기본)입니다.
        val rotationProfile = activeRotationProfile()

        if (cutoutAligned() && widthPx > 0 && heightPx > 0) {
            if (pillOrientation == PillOrientation.VERTICAL) {
                // 확장 카드·서랍은 컷아웃을 덮지 않도록 그 깊이만큼 안쪽으로 들이고, v1.5.2 부터는
                // 그 각도에서 사용자가 맞춘 `가장자리 여백`을 더합니다(음수 = 화면 밖으로).
                val inward = CutoutPlacement.pillarInsetPx(
                    expandedInsetPx = if (expanded || drawerOpen) {
                        cutoutDepthPx + dpToPx(CutoutPlacement.EXPANDED_INSET_DP)
                    } else {
                        0
                    },
                    edgeOffsetPx = dpToPx(rotationProfile.edgeOffsetDp),
                )
                // 컷아웃이 잡히면 그 중심을, UDC 폴백이면 세로에서 맞춘 X 보정을 회전에 따라
                // 높이로 바꾼 자리를 기준으로 삼습니다 (v1.5.0 → v1.5.1). 그 위에 그 각도에서
                // 사용자가 맞춘 상하 보정을 더합니다 (v1.5.2).
                val baseCenterY = rect?.centerY ?: CutoutPlacement.fallbackCenterYPx(
                    displayHeightPx = bounds.heightPx,
                    portraitOffsetXPx = dpToPx(profile.offsetX),
                    rotation = displayRotation,
                )
                // v1.5.3: 세로 위치(Y)와 카메라 홀 자리를 **목표 홀 중심**에 함께 더합니다. v1.5.2 는
                // 홀 자리를 기둥 안 빈 자리(holeShift)로만 넣어, 측정된 홀 중심(gapCenterYPx)으로 창을
                // 반대로 당기면 홀의 실제 화면 좌표가 그대로 남았습니다(상쇄). 이제 홀 자리를 더하면
                // 홀(과 하얀 가이드 원)이 화면에서 바로 위/아래로 움직입니다.
                val centerY = CutoutPlacement.verticalHoleCenterYPx(
                    baseCenterYPx = baseCenterY,
                    yOffsetPx = dpToPx(rotationProfile.yOffsetDp),
                    gapOffsetPx = dpToPx(rotationProfile.gapOffsetDp),
                )
                val placement = CutoutPlacement.verticalPlacement(
                    side = cutoutEffectiveSide,
                    cutoutCenterYPx = centerY,
                    gapCenterYPx = gapY,
                    windowHeightPx = heightPx,
                    displayHeightPx = bounds.heightPx,
                    inwardInsetPx = inward,
                    marginPx = marginPx,
                    // 앱 서랍은 알약 아래에 따로 펼쳐지므로 그 높이만큼 위를 비워 둡니다.
                    reserveBelowPx = if (drawerOpen) dpToPx(DRAWER_RESERVE_DP) else 0,
                    // v1.5.4: 접힌 세로 기둥은 화면 경계로 홀을 밀지 않습니다. 알림·음악으로 길어지면
                    // Compose 가 위·아래 칸에 맞춰 글자를 줄이므로, 창은 목표 홀 중심에 그대로 둡니다.
                    // 펼친 카드·서랍처럼 기둥보다 큰 몸통만 예전처럼 화면 안에 가둡니다.
                    // v1.5.6: 닫히는 과도기 높이도 '큰 몸통'으로 봅니다 — 그때 홀을 고정하면 창 위쪽이
                    // 몸통 높이의 절반만큼 화면 밖으로 나갑니다(pinHole=false 면 화면 안으로 가둠).
                    pinHole = !expanded && !drawerOpen &&
                        CutoutPlacement.isCollapsedPillHeight(measuredHeightDp, profile.scale),
                )
                return WindowTarget(gravityOf(placement.anchorX), placement.xPx, placement.yPx)
            }
            if (cutoutEffectiveSide == CutoutSide.TOP && rect != null) {
                val placement = CutoutPlacement.topPlacement(
                    cutoutCenterXPx = rect.centerX,
                    cutoutCenterYPx = rect.centerY + dpToPx(rotationProfile.yOffsetDp),
                    gapCenterXPx = gapX,
                    gapCenterYPx = gapY,
                    windowWidthPx = widthPx,
                    windowHeightPx = heightPx,
                    display = bounds,
                    marginPx = marginPx,
                )
                return WindowTarget(gravityOf(placement.anchorX), placement.xPx, placement.yPx)
            }
        }

        // 세로 모드·컷아웃 없음(또는 위쪽 가로 폴백) — 사용자가 고른 보정값 그대로.
        // 가로로 돌린 메인 화면이면 그 각도에서 맞춘 상하 보정을 더합니다 (v1.5.2).
        val x = if (!expanded) dpToPx(profile.offsetX) + dpToPx(gapShiftDp) else targetXFor(view, profile.offsetX)
        // v1.5.5: 접힌 알약은 높이(32dp/36dp)와 상관없이 **30dp 홀 중심**을 같은 화면 Y 에 둡니다.
        // (v1.5.4 까지는 창 위쪽을 `세로 위치(Y)` 에 맞춰, 알림이 오면 홀이 2dp 씩 내려갔습니다.)
        // v1.5.6: 그 보정은 **접힌 알약 높이일 때만** 씁니다. 서랍·확장 카드를 닫는 순간에는 Compose 가
        // 아직 닫히기 전 몸통 높이(≈380dp)를 알려 주므로, 높이만 보고 보정하면 창 위쪽이 화면 밖
        // 음수(예: −170dp)로 계산되어 아일랜드가 통째로 사라졌습니다.
        val baseY = dpToPx(profile.offsetY) + dpToPx(rotationProfile.yOffsetDp)
        val y = CutoutPlacement.pillTopYPx(
            baseYPx = baseY,
            heightPx = heightPx,
            heightDp = measuredHeightDp,
            anchorPx = dpToPx(CutoutPlacement.HORIZONTAL_HOLE_ANCHOR_DP * profile.scale),
            scale = profile.scale,
            expanded = expanded,
            drawerOpen = drawerOpen,
        )
        return WindowTarget(Gravity.TOP or Gravity.CENTER_HORIZONTAL, x, y)
    }

    private fun applyWindowPosition(animated: Boolean) {
        // v1.5.6: 앞서 시작한 위치 애니메이터를 먼저 멈춥니다(early return 보다 앞).
        // 세로 모드에서 서랍을 닫으면 `applyWindowPosition(animated = true)` 가 화면 밖 좌표를 향해
        // 애니메이터를 켜고, 뒤이어 메트릭이 접힌 알약 높이로 들어와도 그 애니메이터가 끝날 때까지
        // y 를 계속 음수로 덮어써 아일랜드가 사라졌습니다.
        positionAnimator?.cancel()
        positionAnimator = null
        val view = composeView ?: return
        val params = layoutParams ?: return
        // 가로 알약 ↔ 세로 기둥으로 모양이 바뀐 직후에는 새 크기를 아직 못 받았을 수 있습니다.
        // 그때 예전 크기로 창을 놓으면 엉뚱한 자리로 튀므로, 메트릭이 올 때까지 기다립니다.
        if (cutoutAligned() && islandMetrics.widthDp <= 0f) return
        val profile = IslandPrefs.profileFor(isMainScreen)
        val target = targetLayout(view, profile)

        if (params.gravity != target.gravity) {
            // gravity 가 바뀌면 x/y 의 의미가 달라집니다 — 중간값 없이 한 번에 맞춥니다.
            params.gravity = target.gravity
            params.x = target.x
            params.y = target.y
            runCatching { activeWindowManager.updateViewLayout(view, params) }
            return
        }

        val targetX = target.x
        val targetY = target.y

        if (!animated) {
            // v1.4.0: 바뀐 것이 없으면 창을 다시 잡지 않습니다.
            // v1.3.9 는 서랍이 자라는 동안 `onIslandMetrics` 가 프레임마다 `settleWindowSize()` 를
            // 불러 여기까지 왔고, 값이 같은데도 `updateViewLayout` 을 호출해 창을 다시 배치했습니다.
            // 그 반복되는 창 재배치가 서랍의 위아래 튐·잔상의 원인이었습니다.
            if (params.x == targetX && params.y == targetY) return
            params.x = targetX
            params.y = targetY
            runCatching { activeWindowManager.updateViewLayout(view, params) }
            return
        }

        val startX = params.x
        val startY = params.y
        // 움직일 거리가 없으면 260ms 애니메이터를 돌리지 않습니다(프레임마다 updateViewLayout 방지).
        if (startX == targetX && startY == targetY) return
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 260L
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener { animation ->
            val fraction = animation.animatedValue as Float
            params.x = (startX + (targetX - startX) * fraction).roundToInt()
            params.y = (startY + (targetY - startY) * fraction).roundToInt()
            runCatching { activeWindowManager.updateViewLayout(view, params) }
        }
        // 끝난 애니메이터는 참조를 놓아 다음 취소가 엉뚱한 객체를 잡지 않게 합니다.
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (positionAnimator === animation) positionAnimator = null
            }
        })
        positionAnimator = animator
        animator.start()
    }

    /**
     * 사용자가 고른 X(dp)를 창 위치(px)로 환산합니다.
     *
     * - Idle/Compact: 지정한 X 를 그대로 반영합니다. (메인 화면 오른쪽 카메라 홀처럼 화면 끝 가까운 곳까지 이동)
     * - Expanded: 알약이 넓어지므로 가운데 기준으로 펼쳐지도록 15%만 반영하고,
     *   화면 밖으로 넘치지 않도록 창 폭 기준으로만 안전하게 제한합니다.
     */
    private fun targetXFor(view: View, offsetXDp: Int): Int {
        // Idle 알약의 카메라 홀 정렬 보정 — 글자 폭 차이로 홀이 알약 가운데에서 벗어난 만큼 옮깁니다.
        // (펼친 화면은 gapShiftDp 가 0 이라 보정이 없습니다)
        if (!expanded) return dpToPx(offsetXDp) + dpToPx(gapShiftDp)
        val wanted = dpToPx((offsetXDp * EXPANDED_X_FACTOR).roundToInt())
        val screenWidthPx = resources.displayMetrics.widthPixels
        if (screenWidthPx <= 0) return wanted
        // v1.6.0: 펼친 카드가 스프링 오버슈트로 목표 폭을 넘어 커지는 순간에도 창이 화면 밖으로
        // 나가지 않도록, 지난(작을 수도 있는) view.width 가 아니라 **창에 알려 준 목표 폭**과
        // 지금 그린 폭 중 큰 쪽으로 가둡니다. (IslandMotion.expandedWindowXDp 와 같은 규칙)
        val viewWidthPx = maxOf(
            if (view.width > 0) view.width else {
                dpToPx((EXPANDED_MAX_WIDTH_DP * IslandPrefs.profileFor(isMainScreen).scale).roundToInt())
            },
            if (islandWidthDp > 0f) dpToPx(islandWidthDp) else 0,
        )
        val limit = ((screenWidthPx - viewWidthPx) / 2).coerceAtLeast(0)
        return wanted.coerceIn(-limit, limit)
    }

    // --------------------------------------------------------------- 상태

    private fun observeSettings() {
        scope.launch {
            IslandPrefs.flow.collect { settings ->
                val profile = IslandPrefs.profileFor(isMainScreen)
                uiState.update {
                    it.copy(
                        isMainScreen = isMainScreen,
                        screenWidthDp = screenWidthDp,
                        offsetX = profile.offsetX,
                        offsetY = profile.offsetY,
                        scale = profile.scale,
                        widthScale = profile.widthScale,
                        cameraGapOffsetDp = profile.cameraGapOffsetDp,
                        rotationGapOffsetDp = rotationGapOffsetDp(),
                        showHoleGuide = holeGuideVisible(),
                        // v1.6.6 펼침 카드 크기 — 슬라이더를 움직이면 그 자리에서 펼친 카드가 바로 바뀝니다.
                        expandWidthScale = settings.expandWidthScale,
                        expandHeightScale = settings.expandHeightScale,
                        // v1.4.0 무지개 테두리 설정 — 바꾸면 그 자리에서 빛이 꺼지거나 켜집니다.
                        rainbowNotification = settings.rainbowNotification,
                        rainbowMusic = settings.rainbowMusic,
                    )
                }
                applyWindowPosition(animated = false)
                // `가로모드 아일랜드` 토글처럼 회전 판정에 영향을 주는 설정이 바뀌면
                // 옆면 90° 회전 알약 ↔ 가로 알약을 바로 다시 정합니다 (v1.3.5).
                refreshCutout()
                applyWindowPosition(animated = false)
                updateFullscreenSignal()
                refreshVisibility()
                refreshDrawerShortcuts(settings.drawerPackages)
                refreshIsland()
                // v1.5.9: 아일랜드 끄기·`접근성 꺼짐 알림` 토글 변경을 알림에 바로 반영합니다.
                evaluateAccessibilityDrop()
            }
        }
    }

    /** 설정 화면이 앞에 있는지(임시 가이드 원 표시) 바뀌면 바로 다시 그립니다 (v1.5.3). */
    private fun observeGuidePreview() {
        scope.launch {
            IslandPrefs.guidePreview.collect { active ->
                uiState.update {
                    it.copy(showHoleGuide = IslandPrefs.settings.showHoleGuide || active)
                }
            }
        }
    }

    /** 전자 앨범 사진 목록이 바뀌면(추가·삭제) 바로 다시 그립니다. */
    private fun observeAlbum() {
        scope.launch {
            AlbumStore.photos.collect { list ->
                albumPhotos = list
                if (list.isEmpty()) {
                    albumActive = false
                    albumIndex = 0
                    albumPreview = null
                    albumPreviewPath = ""
                    albumThumb = null
                    albumThumbPath = ""
                } else if (albumIndex > list.lastIndex) {
                    albumIndex = list.lastIndex
                }
                syncExpandSound()
                refreshIsland()
            }
        }
    }

    /** 상용구·메모 목록이 바뀌면(설정 앱에서 추가·수정·삭제) 패널을 바로 다시 그립니다. */
    private fun observeSnippets() {
        scope.launch {
            SnippetStore.snippets.collect { list ->
                uiState.update { it.copy(snippets = list) }
            }
        }
        scope.launch {
            SnippetStore.memos.collect { list ->
                uiState.update { it.copy(memos = list) }
            }
        }
    }

    /** 앱 서랍 바로가기를 실제 아이콘·이름으로 풀어 둡니다. */
    private fun refreshDrawerShortcuts(packages: List<String> = IslandPrefs.settings.drawerPackages) {
        scope.launch {
            val list = withContext(Dispatchers.IO) {
                AppDrawer.shortcuts(this@IslandOverlayService, packages)
            }
            drawerShortcuts = list
            uiState.update { it.copy(drawerApps = list) }
        }
    }

    /** 새 알림·내비 진행 알림이 들어오면 그 카드로 바로 넘어가도록 합니다. */
    private fun observeBridge() {
        // 서비스가 켜질 때 이미 떠 있던 알림은 '새 알림'이 아니므로 처음부터 알고 있는 키로 둡니다.
        notificationKeys.reset(IslandBridge.notifications.value.map { it.key })
        liveKeys.reset(IslandBridge.live.value.map { liveKeyOf(it) })

        scope.launch {
            IslandBridge.notifications.collect { list ->
                // 처음 보는 키만 새 알림입니다. 같은 키의 내용 갱신·다른 알림의 삭제는 무시합니다.
                val fresh = notificationKeys.freshKeys(list.map { it.key })
                // 리스너 재연결로 조용히 채운 기존 알림(fromSync)은 앨범을 접거나 화면을 빼앗지 않습니다.
                val freshKey = fresh.firstOrNull { key ->
                    list.firstOrNull { it.key == key }?.fromSync == false
                }
                freshKey?.let { onNewAlert("ntf:" + it) }
                refreshIsland()
            }
        }
        scope.launch {
            IslandBridge.live.collect { list ->
                val fresh = liveKeys.freshKeys(list.map { liveKeyOf(it) })
                if (list.isEmpty()) hiddenLiveKeys.clear()
                fresh.firstOrNull()?.let { onNewAlert(it) }
                refreshIsland()
            }
        }
    }

    /** 내비·배달 LIVE 카드의 키(`IslandData.key` 와 같은 규칙). */
    private fun liveKeyOf(live: LiveActivity): String = "live:" + live.packageName

    /**
     * **정말 새 알림·새 LIVE 가 생겼을 때만** 부릅니다.
     *
     * 전자 앨범·앱 서랍을 닫고 새 카드를 고릅니다. 같은 알림이 갱신되거나 다른 알림이 사라지기만 하는
     * 경우에는 불리지 않으므로, 앨범을 보는 도중 저절로 접히지 않습니다.
     */
    private fun onNewAlert(key: String) {
        // v1.4.0: 새 알림이 도착하면 알약 외곽선에 무지개 빛이 한 바퀴 돕니다.
        // 알림이 연달아 오면 [RainbowBorder.nextPulseAt] 이 시작 시각을 새로 잡아 타이머를 리셋합니다.
        if (key.startsWith("ntf:")) {
            rainbowPulseAt = RainbowBorder.nextPulseAt(rainbowPulseAt, System.currentTimeMillis())
            uiState.update { it.copy(rainbowPulseAt = rainbowPulseAt) }
        }
        // refreshIsland() 안에서 곧바로 새 카드가 선택되도록 먼저 기억합니다.
        pendingSelectKey = key
        closeDrawer()
        if (albumActive) {
            leaveAlbumForAlert()
        } else {
            setExpanded(false)
            refreshIsland()
        }
    }

    private fun setExpanded(value: Boolean) {
        if (expanded == value) return
        expanded = value
        uiState.update { it.copy(expanded = value) }
        applyWindowPosition(animated = true)
        // v1.5.6: 카드를 닫은 직후에는 카드가 열려 있던 동안의 낡은 전체화면 신호를 다시 읽고,
        // 접힌 알약으로 돌아온 창을 화면에 다시 붙입니다(서랍 닫기와 같은 처리).
        if (!value) updateFullscreenSignal()
        refreshVisibility()
        // v1.6.7: 실제로 펼쳐지거나 접혔을 때만 한 번 "삐욕 / 삐곡" 소리를 냅니다.
        syncExpandSound()
    }

    // ------------------------------------------------------ 펼침·접힘 효과음 (v1.6.7, v1.6.8 블루투스 보완)

    /** 지금 통합 '펼친 패널'(확장 카드 · 앱 서랍 · 전자 앨범)이 열려 있는지. */
    private fun isPanelOpen(): Boolean = expanded || drawerOpen || albumActive

    /**
     * 통합 펼침 상태가 **실제로 바뀐 순간에만** 효과음을 한 번 냅니다 (v1.6.7).
     *
     * 같은 상태가 반복되면(리컴포지션·중복 호출) 아무것도 하지 않고, 설정이 꺼져 있거나
     * 기기가 무음·진동 모드이면 [IslandSoundPolicy] 가 조용히 넘어갑니다. 단, v1.6.8 부터는
     * 블루투스 오디오 출력 기기(이어폰·스피커 등)가 연결돼 있으면 무음·진동 모드에서도 이어폰으로
     * 울리고, 그때는 시스템 스트림 음소거에 막히지 않도록 `USAGE_MEDIA` 스트림으로 재생합니다.
     * 그래도 추적 상태는 기록해 다음 전이가 맞는 방향(펼침/접힘)으로 판단되게 합니다.
     *
     * [silent] 가 true 면 소리 없이 추적 상태만 지금 상태로 맞춥니다(자동 숨김용).
     */
    private fun syncExpandSound(silent: Boolean = false) {
        val open = isPanelOpen()
        if (silent) {
            expandSoundTracker.reset(open)
            return
        }
        val player = soundPlayer
        val ringerMode = player?.ringerMode() ?: AudioManager.RINGER_MODE_NORMAL
        val bluetoothConnected = player?.bluetoothAudioConnected() ?: false
        val event = expandSoundTracker.onStateChanged(
            open = open,
            enabled = IslandPrefs.settings.expandSound,
            ringerMode = ringerMode,
            bluetoothConnected = bluetoothConnected,
        )
        if (event != IslandSoundEvent.NONE) {
            player?.play(
                event,
                mediaStream = IslandSoundPolicy.usesMediaStream(ringerMode, bluetoothConnected),
                volumePercent = IslandPrefs.settings.soundVolumePercent,
            )
        }
    }

    // ---------------------------------------------------------- 앱 서랍

    /** 아일랜드를 꾹 누를 때: 앱 서랍을 아래로 펼치거나 닫습니다. */
    private fun toggleDrawer() {
        if (drawerOpen) {
            closeDrawer()
            return
        }
        // v1.6.7: 펼친 카드·앨범에서 서랍으로 넘어갈 때도 통합 '펼침' 상태는 이어지므로,
        // 서랍 표시를 먼저 켜 두어 접힘 소리 → 펼침 소리가 연달아 나지 않고 한 번만 울리게 합니다.
        drawerOpen = true
        if (albumActive) leaveAlbumForAlert()
        setExpanded(false)
        if (drawerShortcuts.isEmpty()) refreshDrawerShortcuts()
        uiState.update {
            it.copy(
                drawerOpen = true,
                drawerApps = drawerShortcuts,
                drawerTab = drawerTab,
                snippets = SnippetStore.snippets.value,
                memos = SnippetStore.memos.value,
            )
        }
        // 가로 회전의 세로 기둥은 서랍이 펼쳐지면 컷아웃을 피해 안쪽으로 들어가야 합니다.
        applyWindowPosition(animated = true)
        refreshVisibility()
        syncExpandSound()
    }

    /** 패널 위쪽의 앱 서랍 ↔ 상용구·메모 탭을 바꿉니다. 마지막 탭은 저장해 둡니다. */
    private fun selectDrawerTab(tab: DrawerTab) {
        if (drawerTab == tab) return
        drawerTab = tab
        if (memoEditing) endMemoEditing()
        uiState.update { it.copy(drawerTab = tab) }
        IslandPrefs.setDrawerTab(tab)
    }

    private fun closeDrawer() {
        if (!drawerOpen) return
        drawerOpen = false
        if (memoEditing) endMemoEditing() else disableKeyboard()
        uiState.update { it.copy(drawerOpen = false) }
        applyWindowPosition(animated = true)
        // 서랍을 열고 닫는 순간의 창 전환을 오탐으로 전체화면 숨김이 깜박이지 않게 잠시 미룹니다.
        visibilityGraceUntil = maxOf(
            visibilityGraceUntil,
            System.currentTimeMillis() + OverlayAutoHide.SYSTEM_GRACE_MS,
        )
        // v1.5.6: 서랍이 열려 있던 동안의 낡은 전체화면 신호를 다시 읽어, 닫는 순간 창이 숨지 않게 합니다.
        updateFullscreenSignal()
        refreshVisibility()
        syncExpandSound()
    }

    // --------------------------------------------------- 상용구 · 빠른 메모

    /** 상용구를 클립보드에 복사하고 서랍을 닫습니다. */
    private fun copySnippet(id: String) {
        val snippet = SnippetStore.snippet(id) ?: return
        copyToClipboard("상용구", snippet.body)
        closeDrawer()
    }

    /** 메모를 클립보드에 복사하고 서랍을 닫습니다. */
    private fun copyMemo(id: String) {
        val memo = SnippetStore.memo(id) ?: return
        copyToClipboard("빠른 메모", memo.text)
        closeDrawer()
    }

    private fun copyToClipboard(label: String, text: String) {
        runCatching {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            Toast.makeText(this, "복사됨!", Toast.LENGTH_SHORT).show()
        }
    }

    /** 메모 입력창을 엽니다. 이때만 오버레이 창이 키보드를 받습니다. */
    private fun beginMemoEditing(id: String?, seed: String) {
        memoEditing = true
        memoEditingId = id
        memoEditingText = seed
        uiState.update {
            it.copy(memoEditing = true, memoEditingId = id, memoEditingText = seed)
        }
        enableKeyboard()
    }

    /** 입력창을 닫고 창을 다시 터치 전용(FLAG_NOT_FOCUSABLE)으로 되돌립니다. */
    private fun endMemoEditing() {
        memoEditing = false
        memoEditingId = null
        memoEditingText = ""
        uiState.update {
            it.copy(memoEditing = false, memoEditingId = null, memoEditingText = "")
        }
        disableKeyboard()
    }

    private fun saveMemo(text: String) {
        val body = SnippetRules.normalizeMemo(text)
        if (body.isEmpty()) {
            endMemoEditing()
            return
        }
        val id = memoEditingId
        if (id == null) SnippetStore.addMemo(body) else SnippetStore.updateMemo(id, body)
        Toast.makeText(this, "메모 저장됨", Toast.LENGTH_SHORT).show()
        endMemoEditing()
    }

    /**
     * 메모 입력 동안만 오버레이 창의 FLAG_NOT_FOCUSABLE 을 풀고 키보드를 올립니다.
     * 그 외에는 창이 포커스를 잡지 않아 다른 앱 터치·키 입력을 막지 않습니다.
     */
    private fun enableKeyboard() {
        val view = composeView ?: return
        val params = layoutParams ?: return
        if (!keyboardFocused) {
            keyboardFocused = true
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            params.softInputMode =
                WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            runCatching { activeWindowManager.updateViewLayout(view, params) }
        }
        mainHandler.postDelayed({
            if (!keyboardFocused) return@postDelayed
            runCatching {
                view.requestFocus()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
            }
        }, 260L)
    }

    private fun disableKeyboard() {
        // 키보드를 내린 뒤 플래그를 되돌리면 순간적으로 포커스가 풀리지 않습니다.
        mainHandler.postDelayed({
            if (memoEditing) return@postDelayed
            keyboardFocused = false
            val view = composeView
            if (view != null) {
                runCatching {
                    val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.hideSoftInputFromWindow(view.windowToken, 0)
                }
            }
            val params = layoutParams ?: return@postDelayed
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
            if (view != null) {
                runCatching { activeWindowManager.updateViewLayout(view, params) }
            }
        }, 90L)
    }

    /**
     * 앱 서랍에서 앱을 눌렀을 때: 바로 실행하고, 알약은 접힌 상태로 돌아갑니다.
     */
    private fun launchApp(packageName: String) {
        if (packageName.isBlank()) return
        closeDrawer()
        setExpanded(false)
        runCatching {
            val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return@runCatching
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            startActivity(launch)
        }
    }

    // -------------------------------------------------------- 전자 앨범

    /** 썸네일을 눌렀을 때: 확장 크기 안에서 사진을 꽉 채워 보여 줍니다. */
    private fun openAlbum() {
        if (albumPhotos.isEmpty()) return
        albumIndex = albumIndex.coerceIn(0, albumPhotos.lastIndex)
        albumActive = true
        albumLastAdvance = System.currentTimeMillis()
        closeDrawer()
        setExpanded(true)
        refreshIsland()
        syncExpandSound()
    }

    /** 앨범에서 수동으로 사진을 넘깁니다(좌우 스와이프·탭). 자동 넘김이 다시 10초를 기다립니다. */
    private fun albumStep(delta: Int) {
        if (albumPhotos.isEmpty()) return
        val size = albumPhotos.size
        albumIndex = ((albumIndex + delta) % size + size) % size
        albumLastAdvance = System.currentTimeMillis()
        refreshIsland()
    }

    /**
     * 새 알림·새 LIVE·새 곡·타이머·충전 연결이 들어오면 전자 앨범을 닫습니다.
     * 이미 알던 알림의 갱신이나 삭제만으로는 부르지 마세요(v1.2.1).
     */
    private fun leaveAlbumForAlert() {
        if (!albumActive) return
        albumActive = false
        setExpanded(false)
        refreshIsland()
        syncExpandSound()
    }

    /** 지금 보여 줄 사진의 썸네일을 확보하고, 확장용 큰 사진은 캐시·백그라운드로 읽습니다. */
    private fun ensureAlbumBitmaps(): Bitmap? {
        val file = albumPhotos.getOrNull(albumIndex) ?: return null
        if (albumThumbPath != file.path) {
            albumThumbPath = file.path
            albumThumb = AlbumStore.loadThumb(file)
        }
        if (albumPreviewPath != file.path) {
            // 다음 사진을 읽는 동안에는 직전 사진을 그대로 두어, 10초마다 '불러오는 중'이 번쩍이지 않게 합니다.
            albumPreviewPath = file.path
            albumPreviewFailed = ""
            loadAlbumPreview(file)
        } else if (albumPreview == null &&
            !albumPreviewLoading &&
            albumPreviewFailed != file.path
        ) {
            loadAlbumPreview(file)
        }
        return albumThumb
    }

    private fun loadAlbumPreview(file: File) {
        if (albumPreviewLoading) return
        albumPreviewLoading = true
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) { AlbumStore.loadPreview(file) }
            albumPreviewLoading = false
            if (albumPreviewPath != file.path) return@launch
            if (bitmap != null) {
                albumPreview = bitmap
            } else {
                albumPreviewFailed = file.path
            }
            refreshIsland()
        }
    }

    private fun albumData(thumb: Bitmap?): IslandData = IslandData(
        mode = IslandMode.ALBUM,
        key = ALBUM_KEY,
        title = "전자 앨범",
        subtitle = "${albumIndex + 1} / ${albumPhotos.size}",
        glyph = "🖼",
        photo = albumPreview,
        photoThumb = thumb,
        photoIndex = albumIndex,
        photoCount = albumPhotos.size,
    )

    private fun swipe(direction: Int) {
        if (direction > 0) IslandRepository.next() else IslandRepository.prev()
        refreshIsland()
    }

    /**
     * 분리형 미니 원(v1.3.8)을 탭했을 때 — 그 2순위 활동을 메인 알약으로 올리고,
     * 바로 확인·조작할 수 있도록 확장 카드를 엽니다.
     *
     * 예: 음악이 메인일 때 미니 원(알림)을 탭하면 알림이 메인으로 올라오고 답장 칩까지 펼쳐집니다.
     */
    private fun promoteSecondary() {
        val items = IslandRepository.items
        val target = MiniBubble.secondaryIndex(
            items = items,
            activeIndex = IslandRepository.index,
            enabled = IslandPrefs.settings.miniBubble,
        ) ?: return
        val key = IslandRepository.keyOf(items[target])
        if (albumActive) leaveAlbumForAlert()
        if (drawerOpen) closeDrawer()
        IslandRepository.select(key)
        pendingSelectKey = null
        refreshIsland()
        setExpanded(true)
        vibrateShort()
    }

    private fun handleAction(action: IslandAction) {
        val current = IslandRepository.current
        when (action) {
            IslandAction.CLOSE -> closeCurrentAndReturn(current)
            IslandAction.MINIMIZE -> setExpanded(false)
            IslandAction.OPEN_NOTIFICATION -> {
                val sbnKey = current?.let { notificationKeyOf(it) }
                val item = sbnKey?.let { key ->
                    IslandBridge.notifications.value.firstOrNull { it.key == key }
                }
                if (item != null) {
                    // 알림의 contentIntent 로 그 화면(채팅·이벤트)을 엽니다.
                    // 성공했을 때만 잠시 뒤 카드·상태바 알림을 정리해, PendingIntent 가 처리되기 전에
                    // 알림이 먼저 지워지는 일이 없게 합니다.
                    val opened = IslandNotificationGateway.openContent(this, item)
                    if (opened) {
                        dismissAfterOpen(item.key)
                    } else {
                        showSimFeedback(current.mode, "알림을 열 수 없습니다")
                    }
                } else {
                    // 시뮬레이션 카드: 화면 피드백만 보여 줍니다.
                    current?.let { showSimFeedback(it.mode, "앱을 여는 중 · 시뮬레이션") }
                }
                setExpanded(false)
                refreshIsland()
            }
            IslandAction.OPEN_LIVE -> {
                val key = current?.key.orEmpty()
                val live = IslandBridge.live.value.firstOrNull { liveKeyOf(it) == key }
                if (live != null) {
                    // 내비·배달은 진행 중(ongoing) 알림이라 상태바에서는 지우지 않고 아일랜드 카드만 내립니다.
                    val opened = IslandNotificationGateway.openContent(this, live)
                    if (opened) {
                        hiddenLiveKeys.add(key)
                    } else {
                        current?.let { showSimFeedback(it.mode, "앱을 열 수 없습니다") }
                    }
                } else {
                    current?.let { showSimFeedback(it.mode, "앱을 여는 중 · 시뮬레이션") }
                }
                setExpanded(false)
                refreshIsland()
            }
            IslandAction.OPEN_PACKAGE -> {
                val packageName = current?.packageName.orEmpty()
                if (packageName.isNotBlank()) openApp(packageName)
                else current?.let { showSimFeedback(it.mode, "앱을 여는 중 · 시뮬레이션") }
                setExpanded(false)
                refreshIsland()
            }
            IslandAction.MEDIA_PLAY_PAUSE -> {
                if (simulatedScenes.contains(IslandSimulation.MUSIC)) {
                    simulatedPlaying = !simulatedPlaying
                    refreshIsland()
                } else {
                    mediaMonitor?.togglePlayPause()
                    mainHandler.postDelayed({ refreshIsland() }, 300L)
                }
            }
            IslandAction.MEDIA_NEXT -> mediaMonitor?.next()
            IslandAction.MEDIA_PREVIOUS -> mediaMonitor?.previous()
            IslandAction.OPEN_MEDIA_APP -> openMediaApp()
            IslandAction.TIMER_ADD_MINUTE -> extendTimer()
            IslandAction.TIMER_STOP -> {
                simulatedScenes.remove(IslandSimulation.TIMER)
                stopTimer()
            }
            IslandAction.TIMER_START -> {
                simulatedScenes.remove(IslandSimulation.TIMER)
                startTimerSeconds(60)
            }
            IslandAction.OPEN_ALBUM -> openAlbum()
        }
    }

    /**
     * CLOSE — 지금 보고 있는 카드를 닫고, 그 카드가 아닌 곳으로 돌아갑니다.
     *
     * 전자 앨범은 큰 사진만 접는 것이 아니라 **앨범 모드 자체를 끝냅니다**(`albumActive = false`).
     * v1.3.0 까지는 `albumActive` 만 내려서, 알림·음악과 함께 앨범 카드가 목록에 남아 있으면
     * ✕·닫기를 눌러도 알약이 계속 `전자 앨범 17 / 20` 카드를 보여 주었습니다(v1.3.1 수정).
     */
    private fun closeCurrentAndReturn(current: IslandData?) {
        if (albumActive || current?.mode == IslandMode.ALBUM) {
            dismissAlbum()
            return
        }
        closeCurrent(current)
        setExpanded(false)
        refreshIsland()
    }

    /**
     * 확장된 전자 앨범의 ✕·하단 `닫기` 칩·사진 가운데 탭: 앨범을 완전히 끕니다.
     *
     * 앨범을 끄면 `refreshIsland()` 가 목록을 다시 만들고(앨범 카드는 스와이프 카드로 한 칸 남습니다),
     * 그다음 보던 앨범 카드 대신 이웃 카드(알림·음악·타이머)로 시선을 옮깁니다. 남는 카드가 없으면
     * 목록이 비어 IDLE(시계·날씨) 알약이 됩니다.
     */
    private fun dismissAlbum() {
        albumActive = false
        albumLastAdvance = 0L
        setExpanded(false)
        refreshIsland()
        syncExpandSound()
        // 목록을 다시 만든 뒤에 옮겨야 앨범 카드의 이웃(알림·음악·타이머)이 있습니다.
        if (IslandRepository.selectAside(ALBUM_KEY)) refreshIsland()
    }

    /** '닫기' — 지금 카드만 내립니다(다른 카드는 그대로 남아 스와이프로 볼 수 있습니다). */
    private fun closeCurrent(current: IslandData?) {
        when (current?.mode) {
            IslandMode.NOTIFICATION -> {
                val sbnKey = notificationKeyOf(current)
                if (sbnKey.isNotBlank() && IslandBridge.notifications.value.any { it.key == sbnKey }) {
                    IslandNotificationGateway.dismiss(sbnKey)
                } else {
                    simulatedScenes.remove(IslandSimulation.NOTIFY)
                    simulatedScenes.remove(IslandSimulation.REPLY)
                }
            }
            IslandMode.LIVE -> {
                if (current.key.startsWith("sim:")) {
                    simulatedScenes.remove(IslandSimulation.NAV)
                    simulatedScenes.remove(IslandSimulation.DELIVERY)
                } else {
                    hiddenLiveKeys.add(current.key)
                }
            }
            IslandMode.BLUETOOTH -> {
                bluetoothPopupUntil = 0L
                simulatedScenes.remove(IslandSimulation.BLUETOOTH)
            }
            IslandMode.MUSIC -> simulatedScenes.remove(IslandSimulation.MUSIC)
            IslandMode.TIMER -> {
                simulatedScenes.remove(IslandSimulation.TIMER)
                stopTimer()
            }
            IslandMode.CHARGING -> Unit
            IslandMode.ALBUM -> {
                albumActive = false
                albumLastAdvance = 0L
            }
            IslandMode.IDLE, null -> Unit
        }
    }

    /**
     * 알림 액션(읽음·확인) 실행. 실제 알림이면 `PendingIntent` 를 보내고 상태바에서도 지웁니다.
     * 시뮬레이션 카드면 화면 피드백만 보여 줍니다.
     */
    private fun handleNotificationAction(index: Int) {
        val current = IslandRepository.current ?: return
        val action = current.actions.getOrNull(index) ?: return
        if (action.isReply) {
            // 답장 액션은 원터치 칩으로만 보냅니다.
            return
        }
        val sbnKey = notificationKeyOf(current)
        val delivered = IslandNotificationGateway.sendAction(action, this)
        if (delivered) {
            IslandNotificationGateway.dismiss(sbnKey)
            vibrateShort()
        } else {
            showSimFeedback(current.mode, "\"${action.title}\" · 시뮬레이션")
        }
        setExpanded(false)
        refreshIsland()
    }

    /**
     * 원터치 빠른 답장.
     *
     * `RemoteInput` 결과를 담아 실제 알림 액션을 보내고, 2.5초 동안 `"응" 전송됨` 을 보여 준 뒤
     * 카드를 내립니다. 오버레이 창이 포커스를 잡지 않아 키보드가 뜨지 않으므로 칩으로 답합니다.
     */
    private fun handleQuickReply(text: String) {
        val current = IslandRepository.current ?: return
        if (current.mode != IslandMode.NOTIFICATION) return
        val replyAction = current.actions.firstOrNull { it.isReply }
        val sbnKey = notificationKeyOf(current)
        val delivered = replyAction != null &&
            IslandNotificationGateway.sendQuickReply(replyAction, text, this)
        if (delivered) {
            replyFeedback[sbnKey] = "\"$text\" 전송됨" to (System.currentTimeMillis() + REPLY_FEEDBACK_MS)
            vibrateShort()
            mainHandler.postDelayed({
                IslandBridge.removeNotification(sbnKey)
                replyFeedback.remove(sbnKey)
                refreshIsland()
            }, REPLY_FEEDBACK_MS)
        } else {
            simFeedback[current.mode] = "\"$text\" 전송됨 · 시뮬레이션" to
                (System.currentTimeMillis() + REPLY_FEEDBACK_MS)
        }
        refreshIsland()
    }

    private fun showSimFeedback(mode: IslandMode, text: String) {
        simFeedback[mode] = text to (System.currentTimeMillis() + REPLY_FEEDBACK_MS)
        refreshIsland()
    }

    private fun notificationKeyOf(data: IslandData): String = data.key.removePrefix("ntf:")

    /**
     * 알림 화면을 연 뒤 짧은 여유를 두고 카드·상태바 알림을 정리합니다.
     * 바로 `dismiss()` 하면 일부 앱에서 `contentIntent` 가 처리되기 전에 알림이 지워질 수 있습니다.
     */
    private fun dismissAfterOpen(key: String) {
        if (key.isBlank()) return
        mainHandler.postDelayed({
            IslandNotificationGateway.dismiss(key)
            refreshIsland()
        }, OPEN_DISMISS_DELAY_MS)
    }

    /**
     * 재생 중인 앱(예: 스포티파이)을 화면 앞으로 엽니다.
     *
     * 1) 세션의 sessionActivity 로 정확한 화면을 열기 시도,
     * 2) 실패하거나 없으면 패키지 런처 인텐트로 실행,
     * 폴드를 접은 커버 화면에서도 앱이 바로 뜨도록 아일랜드는 먼저 접습니다.
     */
    private fun openMediaApp() {
        val packageName = media?.packageName ?: uiState.value.data.mediaPackageName
        setExpanded(false)
        if (packageName.isNullOrBlank()) return

        val opened = mediaMonitor?.launchCurrentApp() ?: false
        if (opened) return
        // 세션이 없거나 실패하면 패키지 런처 인텐트로 실행합니다.
        openApp(packageName)
    }

    /** 현재 화면이 펼친 메인 화면인지, 오버레이가 쓸 화면 폭이 얼마인지 계산합니다. */
    private fun computeScreen(config: Configuration): Triple<Boolean, Int, Int> {
        val shortSide = minOf(config.screenWidthDp, config.screenHeightDp)
        return Triple(
            shortSide >= 600,
            config.screenWidthDp.coerceAtLeast(280),
            config.screenHeightDp.coerceAtLeast(280),
        )
    }

    /**
     * 접힘/펼침 시 ComponentCallbacks 가 늦게 오는 기기에서도 0.5초 안에 폭 변화를 따라잡습니다.
     * (세로/가로 회전에 흔들리지 않도록 짧은 변으로 판단합니다.)
     */
    private fun syncScreenFromMetrics() {
        val metrics = resources.displayMetrics
        if (metrics.density <= 0f) return
        val widthPx = metrics.widthPixels
        val heightPx = metrics.heightPixels
        if (widthPx <= 0 || heightPx <= 0) return
        val shortDp = (minOf(widthPx, heightPx) / metrics.density).roundToInt()
        val widthDp = (widthPx / metrics.density).roundToInt().coerceAtLeast(280)
        val heightDp = (heightPx / metrics.density).roundToInt().coerceAtLeast(280)
        val main = shortDp >= 600
        if (main == isMainScreen &&
            kotlin.math.abs(widthDp - screenWidthDp) < 40 &&
            kotlin.math.abs(heightDp - screenHeightDp) < 40
        ) {
            return
        }
        isMainScreen = main
        screenWidthDp = widthDp
        screenHeightDp = heightDp
        val profile = IslandPrefs.profileFor(main)
        uiState.update {
            it.copy(
                isMainScreen = main,
                screenWidthDp = widthDp,
                screenHeightDp = heightDp,
                offsetX = profile.offsetX,
                offsetY = profile.offsetY,
                scale = profile.scale,
                widthScale = profile.widthScale,
                cameraGapOffsetDp = profile.cameraGapOffsetDp,
                rotationGapOffsetDp = rotationGapOffsetDp(),
                showHoleGuide = holeGuideVisible(),
                expandWidthScale = IslandPrefs.settings.expandWidthScale,
                expandHeightScale = IslandPrefs.settings.expandHeightScale,
            )
        }
        refreshCutout()
        applyWindowPosition(animated = false)
    }

    // ------------------------------------------------- 카메라 컷아웃 추적 (v1.3.4)

    /**
     * 디스플레이 회전을 읽습니다 (v1.5.1).
     *
     * API 30+ 에서 `Context.getDisplay()` 는 서비스 같은 비시각 컨텍스트에서 null 이 될 수 있어,
     * `DisplayManager` 의 기본 디스플레이를 씁니다. 실패하면 `ROTATION_0` 으로 안전하게 폴백합니다.
     */
    private fun readDisplayRotation(): Int {
        val manager = displayManager ?: run {
            val found = runCatching {
                getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            }.getOrNull()
            displayManager = found
            found
        }
        val rotation = runCatching {
            manager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
        }.getOrNull()
        return rotation ?: Surface.ROTATION_0
    }

    /** 회전 감시를 등록합니다. 콜백은 mainHandler 로 받아 UI·창 조정과 같은 스레드에서 돕니다. */
    private fun registerDisplayListener() {
        runCatching {
            val manager = displayManager ?: (
                getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                )?.also { displayManager = it }
            manager?.registerDisplayListener(displayListener, mainHandler)
        }.onFailure { Log.w(TAG, "디스플레이 리스너 등록 실패", it) }
    }

    private fun unregisterDisplayListener() {
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
    }

    /**
     * 실제 카메라 컷아웃 위치를 읽어 어느 변에 있는지 판정하고, 그에 맞춰 창을 다시 놓습니다.
     *
     * API 30+(갤럭시 Z 폴드)에서는 `WindowManager.currentWindowMetrics.windowInsets.displayCutout`
     * 의 `boundingRects` 를 우선 쓰고, 비어 있으면 창 인셋 리스너가 알려 준 값을 씁니다.
     * 회전·접힘/펼침 전환([onConfigurationChanged]·[syncScreenFromMetrics]) 과 2초 주기 tick,
     * 창 인셋 변경 때마다 불립니다.
     */
    private fun refreshCutout() {
        val config = resources.configuration
        val dm = resources.displayMetrics
        val nowLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            (dm.widthPixels > 0 && dm.heightPixels > 0 && dm.widthPixels > dm.heightPixels)
        var bounds = DisplayBounds(dm.widthPixels, dm.heightPixels)
        var rects: List<CutoutRect> = emptyList()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 접근성 오버레이 창을 쓰는 중이면 그 WindowManager 가 실제 창 메트릭을 가장 정확히 줍니다.
            val candidates = listOfNotNull(hostManager, windowManager).distinct()
            for (manager in candidates) {
                val found = runCatching {
                    val metrics = manager.currentWindowMetrics
                    val b = metrics.bounds
                    val cutout = metrics.windowInsets.displayCutout
                    if (b.width() > 0 && b.height() > 0) {
                        bounds = DisplayBounds(b.width(), b.height())
                    }
                    cutout?.boundingRects?.map { CutoutRect(it.left, it.top, it.right, it.bottom) }
                        .orEmpty()
                }.getOrDefault(emptyList())
                if (found.isNotEmpty()) {
                    rects = found
                    break
                }
            }
        }
        if (rects.isEmpty()) rects = insetCutoutRects

        val density = dm.density.takeIf { it > 0f } ?: 1f
        val info = CutoutPlacement.detect(
            rects = rects,
            display = bounds,
            tolerancePx = (CutoutPlacement.EDGE_TOLERANCE_DP * density).roundToInt(),
        )
        // 회전 값도 여기서 함께 읽어 둡니다 — 설정이 `회전 따라 자동` 이면 회전에 따라
        // UDC 카메라가 놓인 옆면(90° → 왼쪽, 270° → 오른쪽)으로 기둥이 따라갑니다 (v1.5.1).
        val previousRotation = displayRotation
        val rotation = readDisplayRotation()
        val fallback = IslandPrefs.settings.mainLandscapeFallback
        val effective = CutoutPlacement.effectiveSide(
            info.side,
            nowLandscape,
            isMainScreen,
            fallback,
            rotation,
        )
        val orientation = CutoutPlacement.orientationFor(
            side = info.side,
            landscape = nowLandscape,
            enabled = IslandPrefs.settings.landscapeIsland,
            isMainScreen = isMainScreen,
            mainFallback = fallback,
            rotation = rotation,
        )
        val depthPx = info.rect?.let { CutoutPlacement.depthPx(info.side, it, bounds) } ?: 0
        val previousOrientation = pillOrientation

        val changed = info.side != cutoutSide ||
            info.rect != cutoutRect ||
            effective != cutoutEffectiveSide ||
            bounds != displayBounds ||
            nowLandscape != landscape ||
            orientation != pillOrientation ||
            rotation != previousRotation

        cutoutSide = info.side
        cutoutEffectiveSide = effective
        cutoutRect = info.rect
        displayBounds = bounds
        landscape = nowLandscape
        cutoutDepthPx = depthPx
        pillOrientation = orientation
        displayRotation = rotation

        // Compose 가 세로 기둥/가로 알약 중 무엇을 그릴지 바로 알도록 상태를 내려 줍니다.
        // cutoutSide 에는 폴백까지 반영한 기준 변을 넣어 오른쪽 세로 기둥일 때 오른쪽 정렬이 되게 합니다.
        uiState.update {
            it.copy(
                pillOrientation = orientation,
                cutoutSide = effective,
                landscape = nowLandscape,
                cutoutInsetDp = depthPx / density,
                // v1.5.2: 90° ↔ 270° 로 넘어가면 그 각도에서 맞춘 홀 자리로 바로 바꿉니다.
                rotationGapOffsetDp = rotationGapOffsetDp(),
                showHoleGuide = holeGuideVisible(),
            )
        }
        if (changed) {
            if (orientation != previousOrientation) {
                // 가로 알약 ↔ 세로 기둥으로 모양이 바뀌면, 예전 크기로 창을 먼저 옮기지 않고
                // 새 모양의 실제 크기가 올 때까지(Compose 메트릭) 기다렸다가 한 번에 맞춥니다.
                islandMetrics = IslandMetrics(0f, 0f, 0f, 0f)
            } else {
                applyWindowPosition(animated = false)
            }
        }
    }

    /** 화면에 살아 있는 카드들을 모아 순서를 정하고, 지금 볼 카드를 그립니다. */
    private fun refreshIsland() {
        val now = System.currentTimeMillis()
        val settings = IslandPrefs.settings
        val remaining = timerRemainingSec()
        val total = if (timerTotalSec > 0) timerTotalSec else 1
        val battery = if (batteryPercent >= 0) batteryPercent else 0
        // 시계·배터리 알약(기본 ON)을 쓰는 동안에는 Idle 뿐 아니라 모든 Compact·Expanded 에서
        // 같은 시각·배터리·날씨를 함께 내려 줍니다.
        // v1.5.8: 배터리 값이 막 바뀌었으면 5초 캐시를 기다리지 않고 상태도 바로 다시 읽습니다.
        val status = if (settings.showStatusBarInIdle) {
            val force = batteryStatusDirty
            batteryStatusDirty = false
            statusMonitor.snapshot(force = force)
        } else {
            null
        }

        val items = mutableListOf<IslandData>()

        // 1) 블루투스 연결 팝업 — 가장 앞(최상단)에 5초만.
        if (now < bluetoothPopupUntil) {
            bluetoothDevice?.let { items += IslandSimulation.bluetooth(it) }
        }

        // 2) 테스트 시뮬레이션 카드
        val simModes = simulatedScenes.map { modeOf(it) }.toSet()
        if (simulatedScenes.isNotEmpty()) {
            IslandSimulation.items(
                scenes = simulatedScenes,
                timerRemainingSec = if (remaining > 0) remaining else 142,
                timerTotalSec = if (total > 1) total else 169,
                batteryPercent = batteryPercent,
                playing = simulatedPlaying,
            ).forEach { scene ->
                val feedback = simFeedback[scene.mode]?.takeIf { now < it.second }?.first
                items += if (feedback != null) scene.copy(replyFeedback = feedback) else scene
            }
        }

        // 3) 내비·배달 실시간 진행 (음악과 별도 칸)
        if (!simModes.contains(IslandMode.LIVE)) {
            IslandBridge.live.value
                .filter { now - it.updatedAt < LIVE_STALE_MS }
                .forEach { live ->
                    val data = IslandBridge.liveData(live)
                    if (data.key !in hiddenLiveKeys) items += data
                }
        }

        // 4) 최근 일반 알림 (최대 5개)
        //    상태바에 남아 있는 동안은 계속 보여 줍니다. v1.2.1 까지의 60초 자동 만료를 없애,
        //    사용자가 아일랜드에서 닫기·열기·답장을 하거나 알림이 상태바에서 사라질 때만 빠집니다.
        if (!simModes.contains(IslandMode.NOTIFICATION)) {
            IslandBridge.notifications.value.forEach { item ->
                val data = IslandBridge.notificationData(item)
                val feedback = replyFeedback[item.key]?.takeIf { now < it.second }?.first
                items += if (feedback != null) {
                    data.copy(replyFeedback = feedback, actions = emptyList())
                } else {
                    data
                }
            }
        }

        // 5) 음악
        val mediaData = media?.toIslandData()
        if (!simModes.contains(IslandMode.MUSIC) &&
            mediaData != null && mediaData.isPlaying
        ) {
            items += mediaData.copy(key = "media:" + mediaData.mediaPackageName)
        }

        // 6) 타이머
        if (!simModes.contains(IslandMode.TIMER) && timerEndAt > 0L) {
            items += IslandSimulation.timer(remaining, total, batteryPercent)
        }

        // 7) 아무 카드도 없을 때만 충전 알약 (시계·배터리 알약을 쓰지 않을 때)
        if (items.isEmpty() && charging && settings.showCharging && status == null) {
            items += IslandSimulation.charging(battery, true)
        }

        // 8) 전자 앨범 — 확장 중이면 사진이 알약을 차지하고, 아니면 스와이프 카드/미니 썸네일.
        var idlePhotoThumb: Bitmap? = null
        if (albumPhotos.isNotEmpty()) {
            val thumb = ensureAlbumBitmaps()
            val album = albumData(thumb)
            if (albumActive) {
                items.clear()
                items += album
            } else if (items.isEmpty()) {
                // 평상시 알약 — 오른쪽 날씨·배터리 앞에 작은 사진이 앉습니다.
                idlePhotoThumb = thumb
            } else {
                items += album
            }
        }

        val wanted = pendingSelectKey
        if (wanted != null) {
            IslandRepository.update(items)
            IslandRepository.select(wanted)
            pendingSelectKey = null
        } else {
            IslandRepository.update(items)
        }

        val current = IslandRepository.current
        val data = if (current != null) {
            if (status != null) current.copy(status = status) else current
        } else {
            IslandData(
                mode = IslandMode.IDLE,
                batteryPercent = batteryPercent,
                charging = charging,
                status = status,
                photoThumb = idlePhotoThumb,
                photoCount = albumPhotos.size,
            )
        }
        val count = IslandRepository.count.coerceAtLeast(1)
        val index = if (IslandRepository.count == 0) 0 else IslandRepository.index
        // v1.3.8: 살아 있는 활동이 2개 이상이고 `분리형 미니 버블` 이 켜져 있으면,
        // 2순위 활동을 알약 옆 작은 원으로 띄웁니다.
        val secondaryIndex = MiniBubble.secondaryIndex(
            items = IslandRepository.items,
            activeIndex = index,
            enabled = settings.miniBubble,
        )
        val secondary = secondaryIndex?.let { IslandRepository.items.getOrNull(it) }
        // v1.5.4: 세로 기둥이 글자를 담을 위·아래 칸 — 실제 카메라 홀 위치를 기준으로 잽니다.
        val (roomAboveDp, roomBelowDp) = verticalRoomsDp()
        uiState.update {
            it.copy(
                data = data,
                itemCount = count,
                activeIndex = index,
                secondary = secondary,
                holeRoomAboveDp = roomAboveDp,
                holeRoomBelowDp = roomBelowDp,
            )
        }
    }

    private fun modeOf(scene: String): IslandMode = when (scene) {
        IslandSimulation.MUSIC -> IslandMode.MUSIC
        IslandSimulation.NOTIFY, IslandSimulation.REPLY -> IslandMode.NOTIFICATION
        IslandSimulation.NAV, IslandSimulation.DELIVERY -> IslandMode.LIVE
        IslandSimulation.BLUETOOTH -> IslandMode.BLUETOOTH
        IslandSimulation.TIMER -> IslandMode.TIMER
        else -> IslandMode.CHARGING
    }

    // -------------------------------------------------------- 날씨 / 블루투스

    private fun startWeather() {
        runCatching { weatherMonitor.start() }
    }

    private fun startBluetooth() {
        val monitor = BluetoothMonitor(this) { event ->
            when (event) {
                is BluetoothMonitor.Event.Connected -> {
                    bluetoothDevice = event.device
                    bluetoothPopupUntil = System.currentTimeMillis() + BLUETOOTH_POPUP_MS
                    leaveAlbumForAlert()
                    closeDrawer()
                    pendingSelectKey = "bt:" + event.device.address
                    setExpanded(false)
                    refreshIsland()
                }
                is BluetoothMonitor.Event.BatteryChanged -> {
                    val shown = bluetoothDevice
                    if (shown != null && shown.address == event.device.address) {
                        bluetoothDevice = shown.copy(batteryPercent = event.device.batteryPercent)
                        refreshIsland()
                    }
                }
            }
        }
        bluetoothMonitor = monitor
        monitor.start()
    }

    // -------------------------------------------------------- 음악 / 배터리

    private fun startMediaMonitor() {
        val monitor = MediaMonitor(this) { snapshot ->
            val previousKey = media?.let { mediaKey(it) }
            val nextKey = snapshot?.let { mediaKey(it) }
            media = snapshot
            // 곡이 실제로 바뀐 경우(이전 곡 → 다른 곡)에만 앨범을 끕니다.
            // 세션이 잠깐 사라지거나(스냅샷 null) 재생/일시정지·앨범아트·재생 위치가 바뀌는 것으로는 접지 않습니다.
            if (albumActive && previousKey != null && nextKey != null && previousKey != nextKey) {
                leaveAlbumForAlert()
            }
            refreshIsland()
        }
        mediaMonitor = monitor
        monitor.start()
    }

    /**
     * '곡이 바뀌었는지' 만 보는 키. 재생/일시정지·재생 위치·앨범아트는 넣지 않습니다.
     * (v1.2.0 은 재생 상태까지 넣어, 음악을 잠깐 멈추는 것만으로도 앨범이 접혔습니다.)
     */
    private fun mediaKey(snapshot: MediaSnapshot): String =
        snapshot.packageName + "|" + snapshot.title + "|" + snapshot.artist

    private fun registerBattery() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(this, batteryReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        // 서비스 시작 시점의 실제 잔량·충전 상태로 맞춰 둡니다 (v1.5.8).
        pollBatteryFromSystem(now = System.currentTimeMillis(), forceRefresh = true)
    }

    /** `PowerManager.isInteractive` — 화면이 켜져 사용자 입력을 받을 수 있는 상태인지. */
    private fun isScreenInteractive(): Boolean {
        val power = runCatching {
            getSystemService(Context.POWER_SERVICE) as? PowerManager
        }.getOrNull() ?: return true
        return runCatching { power.isInteractive }.getOrDefault(true)
    }

    /**
     * 배터리 잔량·충전 상태를 시스템에서 **직접** 다시 읽습니다 (v1.5.8).
     *
     * - `BatteryManager.BATTERY_PROPERTY_CAPACITY` — 배터리 서비스에 바로 묻는 신선한 잔량(%).
     * - sticky `ACTION_BATTERY_CHANGED` — 잔량 보조·충전 상태(`EXTRA_STATUS`·`EXTRA_PLUGGED`).
     * - `BatteryManager.isCharging` — 충전 상태 보조.
     *
     * 둘 다 못 읽으면 직전 값([batteryPercent]·[charging])을 유지합니다.
     */
    private fun readBatteryFromSystem(): BatterySyncPolicy.Reading {
        val manager = runCatching {
            getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        }.getOrNull()
        val capacity = runCatching {
            manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrNull() ?: BatterySyncPolicy.INVALID_CAPACITY
        val sticky = runCatching {
            registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val stickyCharging: Boolean? = if (sticky != null && (status != -1 || plugged != 0)) {
            BatterySyncPolicy.isCharging(status, plugged)
        } else {
            null
        }
        val managerCharging = runCatching { manager?.isCharging }.getOrNull()
        return BatterySyncPolicy.resolveReading(
            capacity = capacity,
            stickyPercent = BatterySyncPolicy.percentOf(level, scale),
            stickyCharging = stickyCharging,
            managerCharging = managerCharging,
            fallback = BatterySyncPolicy.Reading(batteryPercent, charging),
        )
    }

    /**
     * 시스템에서 읽은 배터리 값([readBatteryFromSystem])을 반영합니다 (v1.5.8).
     *
     * 값이 바뀌면 Idle 시계·배터리 상태 캐시를 다시 읽게 표시하고 `refreshIsland()` 를 부릅니다.
     * 화면이 꺼진 AOD 상태에서는 Compose 프레임이 멈춰 있을 수 있으므로 [forceOverlayRedraw] 로
     * 새 숫자가 그려지도록 창에 직접 요청합니다.
     */
    private fun pollBatteryFromSystem(
        now: Long = System.currentTimeMillis(),
        forceRefresh: Boolean = false,
    ) {
        lastChargingBatteryPollAt = now
        val previous = BatterySyncPolicy.Reading(batteryPercent, charging)
        val reading = readBatteryFromSystem()
        val change = BatterySyncPolicy.changeBetween(previous, reading)
        batteryPercent = reading.percent
        charging = reading.charging
        if (change != BatterySyncPolicy.Change.NONE) batteryStatusDirty = true

        val interactive = isScreenInteractive()
        if (change == BatterySyncPolicy.Change.NONE && !forceRefresh) return
        refreshIsland()
        if (BatterySyncPolicy.needsForcedRedraw(change, interactive)) {
            forceOverlayRedraw()
        }
    }

    // ------------------------------------------------ AOD 배터리 강제 리드로 (v1.5.8)

    /**
     * 화면이 꺼진 AOD 상태에서 배터리 %·충전 표시가 바뀌었을 때, Compose 리컴포지션(프레임 갱신)이
     * 멈춰 있어도 새 숫자가 그려지도록 오버레이 창에 강제로 새 프레임을 요청합니다.
     *
     * 1) `requestLayout()` + `invalidate()` + `updateViewLayout()` 로 일반적인 다시 그리기를 요청하고,
     * 2) [BatterySyncPolicy.REDRAW_VERIFY_MS] 안에 실제로 그려지지 않으면(OnDrawListener 로 확인)
     *    같은 창을 잠깐 떼었다 다시 붙여 Compose 첫 프레임을 강제로 그립니다.
     */
    private fun forceOverlayRedraw() {
        val view = composeView ?: return
        val params = layoutParams ?: return
        if (overlayHidden || view.parent == null) return

        val token = ++redrawToken
        var drew = false
        val listener = ViewTreeObserver.OnDrawListener { drew = true }
        runCatching { view.viewTreeObserver.addOnDrawListener(listener) }
        runCatching {
            view.requestLayout()
            view.invalidate()
            activeWindowManager.updateViewLayout(view, params)
        }
        mainHandler.postDelayed({
            runCatching { view.viewTreeObserver.removeOnDrawListener(listener) }
            if (!drew && token == redrawToken) reattachOverlayForRedraw()
        }, BatterySyncPolicy.REDRAW_VERIFY_MS)
    }

    /**
     * AOD 에서 새 프레임이 나오지 않았을 때 같은 오버레이 뷰를 지금 호스트 창에 잠깐 떼었다 다시 붙입니다.
     *
     * `removeView` 의 지연 정리(MSG_DIE)가 끝난 뒤 붙이도록 한 번 양보(`mainHandler.post`)하고,
     * 접근성 창 → 일반 오버레이 순서로 안전하게 시도합니다. 다시 붙이지 못하면 다음 tick 의
     * `refreshVisibility()` 가 `attachOverlayView()` 로 복구하도록 `overlayHidden` 을 되돌립니다.
     */
    private fun reattachOverlayForRedraw() {
        val view = composeView ?: return
        val params = layoutParams ?: return
        if (overlayHidden || view.parent == null || !canShowOverlay()) return
        runCatching { activeWindowManager.removeView(view) }
        mainHandler.post {
            if (composeView !== view || layoutParams !== params || overlayHidden) return@post
            if (view.parent != null) return@post
            val hosts = listOfNotNull(hostWindowManager(), windowManager).distinct()
            var attached = false
            for (host in hosts) {
                val type = when {
                    host === hostWindowManager() && IslandAccessibilityService.isConnected() ->
                        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                    host === windowManager && Settings.canDrawOverlays(this) ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        } else {
                            @Suppress("DEPRECATION")
                            WindowManager.LayoutParams.TYPE_PHONE
                        }
                    else -> continue
                }
                params.type = type
                if (runCatching { host.addView(view, params) }.isSuccess) {
                    hostManager = host
                    attached = true
                    break
                }
            }
            if (!attached) {
                // 다시 붙이지 못했으면 다음 tick 의 refreshVisibility 가 attachOverlayView() 로 복구합니다.
                overlayHidden = true
                return@post
            }
            refreshCutout()
            applyWindowPosition(animated = false)
            settleWindowSize()
            refreshIsland()
        }
    }

    private fun vibrateOnce() {
        vibrate(400L)
    }

    private fun vibrateShort() {
        vibrate(40L)
    }

    private fun vibrate(durationMs: Long) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
            vibrator.vibrate(
                android.os.VibrationEffect.createOneShot(durationMs, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
            )
        }
    }

    // -------------------------------------------------------------- 타이머

    private fun timerRemainingSec(): Int {
        if (timerEndAt <= 0L) return 0
        return ((timerEndAt - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
    }

    private fun startTimerSeconds(seconds: Int) {
        val length = seconds.coerceAtLeast(1)
        leaveAlbumForAlert()
        timerTotalSec = length
        timerEndAt = System.currentTimeMillis() + length * 1000L
        refreshIsland()
    }

    private fun extendTimer() {
        if (timerEndAt > 0L) {
            timerEndAt += 60_000L
            timerTotalSec += 60
        } else {
            startTimerSeconds(60)
        }
        refreshIsland()
    }

    private fun stopTimer() {
        timerEndAt = 0L
        timerTotalSec = 0
        refreshIsland()
    }

    // ------------------------------------------------------------ 포그라운드

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    // ------------------------------------------- 접근성 끊김 원탭 복구 알림 (v1.5.9)

    /**
     * 접근성 끊김 알림을 띄울 채널을 만듭니다.
     *
     * 아일랜드가 꺼진 건 한눈에 알아야 하므로 `IMPORTANCE_HIGH` (헤드업·진동) 채널을 씁니다.
     * 한 번 만들어지면 시스템이 채널 설정을 유지하므로 매번 새로 만들지 않아도 됩니다(멱등).
     */
    private fun ensureAccessibilityAlertChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(ACCESSIBILITY_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            ACCESSIBILITY_CHANNEL_ID,
            getString(R.string.accessibility_alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.accessibility_alert_channel_description)
            setShowBadge(true)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * `IslandPrefs`·접근성 연결 상태를 [AccessibilityAlertPolicy] 에 넘기고 결과대로 행동합니다.
     *
     * - 끊김이 확인되면 알림을 띄우고(`NOTIFY`), 재연결·아일랜드 끄기·토글 끄기면 거둡니다(`CANCEL`).
     * - `armed`·`notified`·끊김 시각은 모두 **저장소에** 기록해 서비스(프로세스)가 죽었다 다시 살아나도
     *   같은 끊김을 이어서 판단합니다(v1.6.3: 끊김 시각도 저장 — 전에는 메모리 변수여서 재시작 때
     *   2초 확인 시간을 처음부터 다시 셌습니다).
     * - **알림을 실제로 띄운 뒤에만** `notified` 가드를 닫습니다(v1.6.3). 권한·알림 꺼짐으로 못 띄웠는데
     *   가드만 닫히면 그 끊김은 영영 알리지 못했습니다 — 이제 다음 tick 에서 다시 시도합니다.
     */
    private fun evaluateAccessibilityDrop(now: Long = System.currentTimeMillis()) {
        val settings = IslandPrefs.settings
        val connected = IslandAccessibilityService.isConnected()
        if (connected) {
            if (accessibilityConnectedSince == 0L) accessibilityConnectedSince = now
        } else {
            accessibilityConnectedSince = 0L
        }
        val storedSince = IslandPrefs.accessibilityDropSinceMs()
        val state = AccessibilityAlertPolicy.State(
            islandEnabled = settings.enabled,
            alertEnabled = settings.remindAccessibilityDrop,
            connected = connected,
            enabledInSettings = connected || IslandAccessibilityService.isEnabled(this),
            armed = IslandPrefs.isAccessibilityAlertArmed(),
            notified = IslandPrefs.isAccessibilityDropNotified(),
            disconnectedSinceMs = storedSince,
            connectedSinceMs = accessibilityConnectedSince,
            nowMs = now,
        )
        val decision = AccessibilityAlertPolicy.decide(state)
        if (decision.disconnectedSinceMs != storedSince) {
            IslandPrefs.setAccessibilityDropSinceMs(decision.disconnectedSinceMs)
        }
        if (decision.armed != state.armed) IslandPrefs.setAccessibilityAlertArmed(decision.armed)
        var finalNotified = decision.notified
        when (decision.action) {
            AccessibilityAlertPolicy.Action.NOTIFY -> {
                finalNotified = postAccessibilityDropNotification()
            }
            AccessibilityAlertPolicy.Action.CANCEL -> cancelAccessibilityAlert(this)
            AccessibilityAlertPolicy.Action.NONE -> Unit
        }
        if (finalNotified != state.notified) IslandPrefs.setAccessibilityDropNotified(finalNotified)
    }

    /**
     * "접근성 오버레이가 꺼졌어요 — 탭해서 바로 다시 켜기" 알림을 띄웁니다.
     *
     * 탭하면 [MainActivity] 가 열리자마자 접근성 설정(`ACTION_ACCESSIBILITY_SETTINGS`)을 열어 주고,
     * 그 화면이 없으면 앱 설정 → 시스템 설정 순서로 폴백합니다. 알림 탭은 자동으로 지워집니다.
     */
    private fun postAccessibilityDropNotification(): Boolean {
        // Android 13+ 는 알림 권한을 사용자가 허용한 경우에만 알림을 띄울 수 있습니다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        ensureAccessibilityAlertChannel()
        val openRecovery = PendingIntent.getActivity(
            this,
            ACCESSIBILITY_ALERT_REQUEST_CODE,
            Intent(this, MainActivity::class.java)
                .setAction(MainActivity.ACTION_ACCESSIBILITY_DROP)
                .putExtra(MainActivity.EXTRA_OPEN_ACCESSIBILITY_SETTINGS, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = getString(R.string.accessibility_alert_title)
        val text = getString(R.string.accessibility_alert_text)
        val notification = NotificationCompat.Builder(this, ACCESSIBILITY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openRecovery)
            .setAutoCancel(true)
            // v1.6.3: setOnlyAlertOnce 를 쓰지 않습니다 — 같은 ID 의 예전 알림이 남아 있으면 새 알림이
            // '업데이트'로 보여 헤드업이 뜨지 않았습니다. 대신 띄우기 전에 같은 ID 를 먼저 지워
            // 끊김마다 한 번은 반드시 새 알림(헤드업·진동)으로 뜨게 합니다.
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        val manager = NotificationManagerCompat.from(this)
        if (!manager.areNotificationsEnabled()) return false
        runCatching { manager.cancel(ACCESSIBILITY_NOTIFICATION_ID) }
        return runCatching { manager.notify(ACCESSIBILITY_NOTIFICATION_ID, notification) }.isSuccess
    }

    private fun startAsForeground() {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_island)
            .setContentTitle(getString(R.string.service_running))
            .setContentText(getString(R.string.service_running_body))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startAsForegroundSafely(notification)
    }

    /**
     * 포그라운드 전환을 크래시 없이 시도합니다 (v1.4.2).
     *
     * 재부팅·앱 업데이트 직후처럼 앱이 백그라운드일 때 `startForeground()` 가
     * `ForegroundServiceStartNotAllowedException`·`SecurityException` 을 던지는 빌드가 있습니다.
     * 그대로 두면 프로세스가 죽으므로, 실패하면 서비스만 조용히 내리고 [IslandAutoStart] 의
     * 재시도(또는 접근성·알림 리스너 재연결)에 맡깁니다.
     */
    private fun startAsForegroundSafely(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "포그라운드 전환 실패: ${e.javaClass.simpleName} ${e.message}")
            running = false
            stopSelf()
        }
    }

    private fun stopEverything() {
        IslandPrefs.setEnabled(false)
        // v1.5.9: 아일랜드를 끄면 접근성 끊김 알림을 거두고 기대 상태·가드를 풉니다.
        cancelAccessibilityAlert(this)
        IslandPrefs.setAccessibilityAlertArmed(false)
        IslandPrefs.setAccessibilityDropNotified(false)
        IslandPrefs.setAccessibilityDropSinceMs(0L)
        accessibilityConnectedSince = 0L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }
}

/**
 * 오버레이 ComposeView 에 붙여 주는 최소 LifecycleOwner.
 *
 * Compose 의 AbstractComposeView 는 ViewTreeLifecycleOwner 와 ViewTreeSavedStateRegistryOwner 를
 * 둘 다 요구하므로, 이 클래스가 두 인터페이스를 함께 구현해 두 트리에 같은 인스턴스를 넣습니다.
 * SavedStateRegistry 는 ON_CREATE 전에 attach/restore 를 마쳐야 합니다.
 */
class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private var created = false
    private var destroyed = false

    override val lifecycle: Lifecycle get() = registry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    /** SavedStateRegistry attach/restore 후 ON_CREATE 까지 진행합니다. (한 번만 수행) */
    fun onCreate() {
        if (created || destroyed) return
        created = true
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun resume() {
        onCreate()
        if (destroyed) return
        if (registry.currentState.isAtLeast(Lifecycle.State.RESUMED)) return
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        if (!created) return
        runCatching {
            if (registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
        }
    }
}
