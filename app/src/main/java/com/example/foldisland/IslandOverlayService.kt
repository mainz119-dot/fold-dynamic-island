package com.example.foldisland

import android.animation.ValueAnimator
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.foldisland.ui.FoldIslandTheme
import com.example.foldisland.ui.IslandView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 화면 맨 위에 다이나믹 아일랜드를 띄우는 상시 실행 서비스.
 *
 * - 접근성 서비스(IslandAccessibilityService)가 켜져 있으면 그 WindowManager 의
 *   TYPE_ACCESSIBILITY_OVERLAY 창으로 상태바 맨 위에서도 터치를 직접 받습니다.
 *   꺼져 있으면 기존 TYPE_APPLICATION_OVERLAY 창으로 자동 폴백합니다. (두 창이 동시에 뜨지 않음)
 * - 접힘(커버)/펼침(메인) 화면을 screenWidthDp 로 자동 감지해 각각 저장된 보정값을 적용합니다.
 * - 음악·알림·타이머·충전을 하나의 알약에 통합해 보여 줍니다.
 */
class IslandOverlayService : Service() {

    companion object {
        const val ACTION_START = "com.example.foldisland.action.START"
        const val ACTION_STOP = "com.example.foldisland.action.STOP"
        const val ACTION_SIMULATE = "com.example.foldisland.action.SIMULATE"
        const val ACTION_CLEAR_SIMULATION = "com.example.foldisland.action.CLEAR_SIMULATION"
        const val ACTION_TIMER_START = "com.example.foldisland.action.TIMER_START"
        const val ACTION_TIMER_STOP = "com.example.foldisland.action.TIMER_STOP"
        const val EXTRA_SCENE = "scene"
        const val EXTRA_MINUTES = "minutes"

        private const val CHANNEL_ID = "island_overlay"
        private const val NOTIFICATION_ID = 9101

        /** 확장 상태에서 가로 오프셋을 반영하는 비율(가운데 기준으로 자연스럽게 펼쳐지도록). */
        private const val EXPANDED_X_FACTOR = 0.15f

        /** 확장 시 알약 최대 폭(dp). 창 폭을 아직 재지 못했을 때의 화면 밖 넘침 방지 기준입니다. */
        private const val EXPANDED_MAX_WIDTH_DP = 376f

        fun start(context: Context) = send(context, ACTION_START, null)

        fun stop(context: Context) = send(context, ACTION_STOP, null)

        fun simulate(context: Context, scene: String) = send(context, ACTION_SIMULATE, scene)

        fun clearSimulation(context: Context) = send(context, ACTION_CLEAR_SIMULATION, null)

        fun startTimer(context: Context, minutes: Int) {
            val intent = Intent(context, IslandOverlayService::class.java)
                .setAction(ACTION_TIMER_START)
                .putExtra(EXTRA_MINUTES, minutes)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stopTimer(context: Context) = send(context, ACTION_TIMER_STOP, null)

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
        mainHandler.post { rebindOverlay() }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val uiState = MutableStateFlow(IslandUiState())

    private var expanded = false
    private var simulatedScene: String? = null
    private var simulatedPlaying = true
    private var timerEndAt = 0L
    private var timerTotalSec = 0
    private var notificationSince = 0L
    private var notificationDismissed = true
    private var batteryPercent = -1
    private var charging = false
    private var isMainScreen = false
    private var screenWidthDp = 360
    private var media: MediaSnapshot? = null
    private var mediaMonitor: MediaMonitor? = null
    private val statusMonitor by lazy { SystemStatusMonitor(this) }

    private val ticker = object : Runnable {
        override fun run() {
            syncScreenFromMetrics()
            if (timerEndAt > 0L && System.currentTimeMillis() >= timerEndAt) {
                timerEndAt = 0L
                timerTotalSec = 0
                if (simulatedScene == IslandSimulation.TIMER) simulatedScene = null
                vibrateOnce()
            }
            refreshIsland()
            mainHandler.postDelayed(this, 500L)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    readBattery(intent)
                    refreshIsland()
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    charging = true
                    refreshIsland()
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    charging = false
                    refreshIsland()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        IslandPrefs.init(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        IslandAccessibilityService.addConnectionListener(accessibilityListener)

        val config = resources.configuration
        val (main, widthDp) = computeScreen(config)
        isMainScreen = main
        screenWidthDp = widthDp

        val profile = IslandPrefs.profileFor(isMainScreen)
        uiState.value = IslandUiState(
            isMainScreen = isMainScreen,
            screenWidthDp = screenWidthDp,
            offsetX = profile.offsetX,
            offsetY = profile.offsetY,
            scale = profile.scale,
        )

        registerComponentCallbacks(this)
        createChannel()
        startAsForeground()
        showOverlay()
        observeSettings()
        observeNotifications()
        registerBattery()
        startMediaMonitor()
        mainHandler.post(ticker)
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
            }
            ACTION_SIMULATE -> {
                simulatedScene = intent.getStringExtra(EXTRA_SCENE)
                simulatedPlaying = true
                if (simulatedScene == IslandSimulation.TIMER && timerEndAt == 0L) {
                    startTimerSeconds(142)
                }
                setExpanded(false)
                refreshIsland()
            }
            ACTION_CLEAR_SIMULATION -> {
                simulatedScene = null
                refreshIsland()
            }
            ACTION_TIMER_START -> {
                simulatedScene = null
                startTimerSeconds(intent.getIntExtra(EXTRA_MINUTES, 1) * 60)
            }
            ACTION_TIMER_STOP -> {
                if (simulatedScene == IslandSimulation.TIMER) simulatedScene = null
                stopTimer()
            }
            else -> Unit
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val (main, widthDp) = computeScreen(newConfig)
        isMainScreen = main
        screenWidthDp = widthDp
        val profile = IslandPrefs.profileFor(main)
        uiState.update {
            it.copy(
                isMainScreen = main,
                screenWidthDp = screenWidthDp,
                offsetX = profile.offsetX,
                offsetY = profile.offsetY,
                scale = profile.scale,
            )
        }
        applyWindowPosition(animated = false)
        refreshIsland()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { unregisterComponentCallbacks(this) }
        runCatching { unregisterReceiver(batteryReceiver) }
        mediaMonitor?.stop()
        IslandAccessibilityService.removeConnectionListener(accessibilityListener)
        composeView?.let { view -> runCatching { if (view.parent != null) activeWindowManager.removeView(view) } }
        composeView = null
        hostManager = null
        if (::overlayOwner.isInitialized) overlayOwner.destroy()
        scope.cancel()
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
                    onToggleExpanded = { setExpanded(!expanded) },
                    onAction = { handleAction(it) },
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
        composeView = null
        layoutParams = null
        hostManager = null
        params.type = desiredType

        val added = runCatching { desiredHost.addView(view, params) }.isSuccess
        if (added) {
            composeView = view
            layoutParams = params
            hostManager = desiredHost
        } else if (::overlayOwner.isInitialized) {
            // 옛 방식의 권한까지 모두 빠졌다면 창을 버리고, 권한이 있으면 새로 만듭니다.
            overlayOwner.destroy()
            if (canShowOverlay()) showOverlay()
        }
        refreshIsland()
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

    private fun applyWindowPosition(animated: Boolean) {
        val view = composeView ?: return
        val params = layoutParams ?: return
        val profile = IslandPrefs.profileFor(isMainScreen)
        val targetX = targetXFor(view, profile.offsetX)
        val targetY = dpToPx(profile.offsetY)

        if (!animated) {
            params.x = targetX
            params.y = targetY
            runCatching { activeWindowManager.updateViewLayout(view, params) }
            return
        }

        val startX = params.x
        val startY = params.y
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = 260L
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener { animation ->
            val fraction = animation.animatedValue as Float
            params.x = (startX + (targetX - startX) * fraction).roundToInt()
            params.y = (startY + (targetY - startY) * fraction).roundToInt()
            runCatching { activeWindowManager.updateViewLayout(view, params) }
        }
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
        if (!expanded) return dpToPx(offsetXDp)
        val wanted = dpToPx((offsetXDp * EXPANDED_X_FACTOR).roundToInt())
        val screenWidthPx = resources.displayMetrics.widthPixels
        if (screenWidthPx <= 0) return wanted
        val viewWidthPx = if (view.width > 0) {
            view.width
        } else {
            dpToPx((EXPANDED_MAX_WIDTH_DP * IslandPrefs.profileFor(isMainScreen).scale).roundToInt())
        }
        val limit = ((screenWidthPx - viewWidthPx) / 2).coerceAtLeast(0)
        return wanted.coerceIn(-limit, limit)
    }

    // --------------------------------------------------------------- 상태

    private fun observeSettings() {
        scope.launch {
            IslandPrefs.flow.collect {
                val profile = IslandPrefs.profileFor(isMainScreen)
                uiState.update {
                    it.copy(
                        isMainScreen = isMainScreen,
                        screenWidthDp = screenWidthDp,
                        offsetX = profile.offsetX,
                        offsetY = profile.offsetY,
                        scale = profile.scale,
                    )
                }
                applyWindowPosition(animated = false)
                refreshIsland()
            }
        }
    }

    private fun observeNotifications() {
        scope.launch {
            IslandBridge.notification.collect { item ->
                if (item == null) return@collect
                notificationSince = System.currentTimeMillis()
                notificationDismissed = false
                simulatedScene = null
                setExpanded(false)
                refreshIsland()
            }
        }
    }

    private fun setExpanded(value: Boolean) {
        if (expanded == value) return
        expanded = value
        uiState.update { it.copy(expanded = value) }
        applyWindowPosition(animated = true)
        if (value) notificationSince = System.currentTimeMillis()
    }

    private fun handleAction(action: IslandAction) {
        when (action) {
            IslandAction.CLOSE -> {
                notificationDismissed = true
                setExpanded(false)
                refreshIsland()
            }
            IslandAction.MINIMIZE -> setExpanded(false)
            IslandAction.OPEN_NOTIFICATION -> {
                val intent = IslandBridge.notification.value?.contentIntent
                if (intent != null) runCatching { intent.send() }
                notificationDismissed = true
                setExpanded(false)
                refreshIsland()
            }
            IslandAction.MEDIA_PLAY_PAUSE -> {
                if (simulatedScene == IslandSimulation.MUSIC) {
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
                if (simulatedScene == IslandSimulation.TIMER) simulatedScene = null
                stopTimer()
            }
            IslandAction.TIMER_START -> {
                simulatedScene = null
                startTimerSeconds(60)
            }
        }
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

    private fun notificationActive(): Boolean {
        if (notificationDismissed) return false
        if (IslandBridge.notification.value == null) return false
        val age = System.currentTimeMillis() - notificationSince
        if (expanded && uiState.value.data.mode == IslandMode.NOTIFICATION) return true
        val limit = if (media?.isPlaying == true) 10_000L else 30_000L
        return age < limit
    }

    /** 현재 화면이 펼친 메인 화면인지, 오버레이가 쓸 화면 폭이 얼마인지 계산합니다. */
    private fun computeScreen(config: Configuration): Pair<Boolean, Int> {
        val shortSide = minOf(config.screenWidthDp, config.screenHeightDp)
        return (shortSide >= 600) to config.screenWidthDp.coerceAtLeast(280)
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
        val main = shortDp >= 600
        if (main == isMainScreen && kotlin.math.abs(widthDp - screenWidthDp) < 40) return
        isMainScreen = main
        screenWidthDp = widthDp
        val profile = IslandPrefs.profileFor(main)
        uiState.update {
            it.copy(
                isMainScreen = main,
                screenWidthDp = widthDp,
                offsetX = profile.offsetX,
                offsetY = profile.offsetY,
                scale = profile.scale,
            )
        }
        applyWindowPosition(animated = false)
    }

    private fun refreshIsland() {
        val settings = IslandPrefs.settings
        val remaining = timerRemainingSec()
        val total = if (timerTotalSec > 0) timerTotalSec else 1
        val battery = if (batteryPercent >= 0) batteryPercent else 0
        val mediaData = media?.toIslandData()
        val notificationData = IslandBridge.notification.value?.let { IslandBridge.toIslandData(it) }
        // 시계·배터리 알약(기본 ON)을 쓰는 동안에는 Idle 뿐 아니라
        // 음악·알림·타이머·충전 Compact 에서도 같은 시각·배터리를 함께 내려 줍니다.
        val status = if (settings.showStatusBarInIdle) statusMonitor.snapshot() else null

        val data: IslandData = when {
            simulatedScene != null -> when (simulatedScene) {
                IslandSimulation.TIMER ->
                    if (timerEndAt > 0L) IslandSimulation.timer(remaining, total, batteryPercent)
                    else IslandSimulation.timer(142, 169, batteryPercent)
                IslandSimulation.MUSIC ->
                    IslandSimulation.music(
                        playing = simulatedPlaying,
                        positionMs = if (simulatedPlaying) 84_000L else 120_000L,
                    )
                IslandSimulation.NOTIFY -> notificationData ?: IslandSimulation.notification()
                else -> IslandSimulation.charging(battery, charging)
            }
            notificationActive() && notificationData != null -> notificationData
            mediaData != null && mediaData.isPlaying -> mediaData
            timerEndAt > 0L -> IslandSimulation.timer(remaining, total, batteryPercent)
            // 시계·배터리 알약을 쓰는 동안에는 알약을 충전 화면이 차지하지 않고,
            // 시계 옆에 초록 ⚡ 와 배터리 % 로 충전 상태를 함께 보여 줍니다.
            charging && settings.showCharging && status == null -> IslandSimulation.charging(battery, true)
            expanded && mediaData != null -> mediaData
            else -> IslandData(
                mode = IslandMode.IDLE,
                batteryPercent = batteryPercent,
                charging = charging,
                status = status,
            )
        }
        // status 가 있으면 어떤 모드든 함께 담아, Compact 양쪽 끝의 시계·배터리가 사라지지 않게 합니다.
        val shown = if (status != null) data.copy(status = status) else data
        uiState.update { it.copy(data = shown) }
    }

    // -------------------------------------------------------- 음악 / 배터리

    private fun startMediaMonitor() {
        val monitor = MediaMonitor(this) { snapshot ->
            media = snapshot
            refreshIsland()
        }
        mediaMonitor = monitor
        monitor.start()
    }

    private fun registerBattery() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(this, batteryReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        val sticky = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (sticky != null) readBattery(sticky)
    }

    private fun readBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) {
            batteryPercent = (level * 100f / scale).roundToInt().coerceIn(0, 100)
        }
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
    }

    private fun vibrateOnce() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as android.os.VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
            }
            vibrator.vibrate(android.os.VibrationEffect.createOneShot(400L, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    // -------------------------------------------------------------- 타이머

    private fun timerRemainingSec(): Int {
        if (timerEndAt <= 0L) return 0
        return ((timerEndAt - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
    }

    private fun startTimerSeconds(seconds: Int) {
        val length = seconds.coerceAtLeast(1)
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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopEverything() {
        IslandPrefs.setEnabled(false)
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
