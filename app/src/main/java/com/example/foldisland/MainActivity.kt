package com.example.foldisland

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foldisland.ui.FoldIslandTheme
import com.example.foldisland.ui.MainScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val bluetoothPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IslandPrefs.init(this)
        requestNotificationPermissionIfNeeded()

        setContent {
            FoldIslandTheme {
                val settings by IslandPrefs.flow.collectAsState()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                var refreshKey by remember { mutableStateOf(0) }
                var pendingEnable by remember { mutableStateOf(false) }
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            refreshKey++
                            if (pendingEnable && canShowIsland(context)) {
                                pendingEnable = false
                                IslandPrefs.setEnabled(true)
                                IslandOverlayService.start(context)
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val overlayGranted = remember(refreshKey) { Settings.canDrawOverlays(context) }
                val accessibilityGranted = remember(refreshKey) {
                    IslandAccessibilityService.isEnabled(context)
                }
                val listenerGranted = remember(refreshKey) {
                    NotificationManagerCompat.getEnabledListenerPackages(context)
                        .contains(context.packageName)
                }
                val notificationsGranted = remember(refreshKey) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                    } else {
                        true
                    }
                }
                val locationGranted = remember(refreshKey) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED
                }
                val bluetoothGranted = remember(refreshKey) { BluetoothMonitor.hasPermission(context) }
                val currentIsMain = resources.configuration.screenWidthDp >= 600

                var editingMain by remember { mutableStateOf(currentIsMain) }
                // 테스트 장면은 여러 개를 동시에 켤 수 있습니다(좌우 스와이프 확인용).
                var scenes by remember { mutableStateOf<Set<String>>(emptySet()) }
                var previewExpanded by remember { mutableStateOf(false) }
                var previewIndex by remember { mutableStateOf(0) }
                var previewTimerRemaining by remember { mutableStateOf(142) }
                var previewMusicPlaying by remember { mutableStateOf(true) }
                var previewFeedback by remember { mutableStateOf<Pair<String, String>?>(null) }

                // 미리보기 기본 상태에도 실제 기기 시계·배터리·날씨·Wi-Fi·소리·알람 상태를 보여 줍니다.
                val previewWeather = remember { WeatherMonitor(context) }
                DisposableEffect(Unit) {
                    previewWeather.start()
                    onDispose { previewWeather.stop() }
                }
                val statusMonitor = remember {
                    SystemStatusMonitor(context) { previewWeather.snapshot() }
                }
                var previewStatus by remember { mutableStateOf(statusMonitor.snapshot(force = true)) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1_000L)
                        previewStatus = statusMonitor.snapshot()
                    }
                }

                LaunchedEffect(scenes) {
                    if (scenes.contains(IslandSimulation.TIMER)) {
                        if (previewTimerRemaining <= 0) previewTimerRemaining = 142
                        while (previewTimerRemaining > 0 && scenes.contains(IslandSimulation.TIMER)) {
                            delay(1000L)
                            previewTimerRemaining -= 1
                        }
                    }
                }
                LaunchedEffect(previewFeedback) {
                    if (previewFeedback != null) {
                        delay(2_500L)
                        previewFeedback = null
                    }
                }

                val profile = if (editingMain) settings.main else settings.cover
                // 켜 둔 장면들을 카드 목록으로 만듭니다. 2개 이상이면 미리보기에서도 밀어서 넘길 수 있습니다.
                val sceneItems = IslandSimulation.items(
                    scenes = scenes,
                    timerRemainingSec = previewTimerRemaining,
                    timerTotalSec = 169,
                    batteryPercent = previewStatus.batteryPercent,
                    playing = previewMusicPlaying,
                ).map { item ->
                    val withStatus = if (settings.showStatusBarInIdle) item.copy(status = previewStatus) else item
                    val feedback = previewFeedback?.takeIf { it.first == withStatus.key }?.second
                    if (feedback != null) {
                        withStatus.copy(replyFeedback = feedback, actions = emptyList())
                    } else {
                        withStatus
                    }
                }
                val previewItems: List<IslandData> = if (sceneItems.isEmpty()) {
                    listOf(
                        IslandData(
                            mode = IslandMode.IDLE,
                            batteryPercent = previewStatus.batteryPercent,
                            charging = previewStatus.charging,
                            status = if (settings.showStatusBarInIdle) previewStatus else null,
                        )
                    )
                } else {
                    sceneItems
                }
                val activeIndex = previewIndex.coerceIn(0, previewItems.size - 1)
                val previewData = previewItems[activeIndex]
                val previewUi = IslandUiState(
                    data = previewData,
                    expanded = previewExpanded,
                    isMainScreen = editingMain,
                    // 커버 화면 폭(368dp)을 기준으로 재서 292dp 컴팩트 알약이 잘리지 않게 보여 줍니다.
                    screenWidthDp = 368,
                    offsetX = profile.offsetX,
                    offsetY = profile.offsetY,
                    scale = profile.scale,
                    itemCount = previewItems.size,
                    activeIndex = activeIndex,
                )

                MainScreen(
                    settings = settings,
                    overlayGranted = overlayGranted,
                    listenerGranted = listenerGranted,
                    notificationsGranted = notificationsGranted,
                    accessibilityGranted = accessibilityGranted,
                    locationGranted = locationGranted,
                    bluetoothGranted = bluetoothGranted,
                    currentIsMain = currentIsMain,
                    editingMain = editingMain,
                    previewUi = previewUi,
                    activeScenes = scenes,
                    onTogglePreview = { previewExpanded = !previewExpanded },
                    onPreviewAction = { action ->
                        when (action) {
                            IslandAction.MEDIA_PLAY_PAUSE -> previewMusicPlaying = !previewMusicPlaying
                            IslandAction.MINIMIZE, IslandAction.CLOSE -> previewExpanded = false
                            IslandAction.OPEN_PACKAGE -> previewFeedback =
                                previewData.key to "앱을 여는 중 · 시뮬레이션"
                            IslandAction.OPEN_NOTIFICATION -> previewFeedback =
                                previewData.key to "알림 여는 중 · 시뮬레이션"
                            else -> Unit
                        }
                    },
                    onPreviewSwipe = { direction ->
                        if (previewItems.size > 1) {
                            val target = ((activeIndex + direction) % previewItems.size + previewItems.size) %
                                previewItems.size
                            previewIndex = target
                        }
                    },
                    onPreviewReply = { text ->
                        previewFeedback = previewData.key to "\"$text\" 전송됨 · 시뮬레이션"
                    },
                    onPreviewNotificationAction = { index ->
                        val action = previewData.actions.getOrNull(index)
                        if (action != null) {
                            previewFeedback = previewData.key to "\"${action.title}\" · 시뮬레이션"
                        }
                    },
                    onRequestOverlay = { openOverlaySettings(context) },
                    onOpenListenerSettings = { openListenerSettings(context) },
                    onOpenAccessibilitySettings = { openAccessibilitySettings(context) },
                    onRequestNotifications = { requestNotificationPermissionIfNeeded() },
                    onRequestLocation = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onRequestBluetooth = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                        }
                    },
                    onToggleEnabled = { value ->
                        if (value && !canShowIsland(context)) {
                            pendingEnable = true
                            openOverlaySettings(context)
                        } else {
                            IslandPrefs.setEnabled(value)
                            if (value) {
                                IslandOverlayService.start(context)
                                if (scenes.isNotEmpty()) IslandOverlayService.simulate(context, scenes)
                            } else {
                                IslandOverlayService.stop(context)
                            }
                            refreshKey++
                        }
                    },
                    onShowChargingChange = { IslandPrefs.setShowCharging(it) },
                    onShowStatusChange = { IslandPrefs.setShowStatusBarInIdle(it) },
                    onEditProfile = {
                        editingMain = it
                        previewExpanded = false
                    },
                    onProfileChange = { isMain, updated -> IslandPrefs.updateProfile(isMain, updated) },
                    onResetProfile = { IslandPrefs.resetProfile(it) },
                    onToggleScene = { scene ->
                        val wasActive = scenes.contains(scene)
                        val next = if (wasActive) scenes - scene else scenes + scene
                        scenes = next
                        previewExpanded = false
                        previewFeedback = null
                        if (!wasActive) {
                            if (scene == IslandSimulation.TIMER) previewTimerRemaining = 142
                            previewIndex = IslandSimulation.all.filter { next.contains(it) }
                                .indexOf(scene)
                                .coerceAtLeast(0)
                        }
                        if (settings.enabled) {
                            if (next.isEmpty()) {
                                IslandOverlayService.clearSimulation(context)
                            } else {
                                IslandOverlayService.simulate(context, next)
                            }
                        }
                    },
                    onClearScenes = {
                        scenes = emptySet()
                        previewFeedback = null
                        previewExpanded = false
                        previewIndex = 0
                        if (settings.enabled) IslandOverlayService.clearSimulation(context)
                    },
                    onTimerStart = { minutes ->
                        scenes = scenes + IslandSimulation.TIMER
                        previewTimerRemaining = minutes * 60
                        previewExpanded = false
                        previewIndex = IslandSimulation.all.filter { scenes.contains(it) }
                            .indexOf(IslandSimulation.TIMER)
                            .coerceAtLeast(0)
                        if (settings.enabled) IslandOverlayService.startTimer(context, minutes)
                    },
                    onTimerStop = {
                        scenes = scenes - IslandSimulation.TIMER
                        if (settings.enabled) IslandOverlayService.stopTimer(context)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (IslandPrefs.settings.enabled && canShowIsland(this)) {
            IslandOverlayService.start(this)
        }
    }

    /** 접근성 오버레이 또는 '다른 앱 위에 표시' 권한 중 하나만 있어도 아일랜드를 띄울 수 있습니다. */
    private fun canShowIsland(context: Context): Boolean =
        Settings.canDrawOverlays(context) || IslandAccessibilityService.isEnabled(context)

    private fun openAccessibilitySettings(context: Context) {
        runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    }

    private fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )
        runCatching { context.startActivity(intent) }
    }

    private fun openListenerSettings(context: Context) {
        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }
}
