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
                val currentIsMain = resources.configuration.screenWidthDp >= 600

                var editingMain by remember { mutableStateOf(currentIsMain) }
                var scene by remember { mutableStateOf<String?>(null) }
                var previewExpanded by remember { mutableStateOf(false) }
                var previewTimerRemaining by remember { mutableStateOf(142) }
                var previewMusicPlaying by remember { mutableStateOf(true) }

                // 미리보기 기본 상태에도 실제 기기 시계·배터리·Wi-Fi·소리·알람 상태를 보여 줍니다.
                val statusMonitor = remember { SystemStatusMonitor(context) }
                var previewStatus by remember { mutableStateOf(statusMonitor.snapshot(force = true)) }
                LaunchedEffect(Unit) {
                    while (true) {
                        delay(1_000L)
                        previewStatus = statusMonitor.snapshot()
                    }
                }

                LaunchedEffect(scene) {
                    if (scene == IslandSimulation.TIMER) {
                        if (previewTimerRemaining <= 0) previewTimerRemaining = 142
                        while (previewTimerRemaining > 0) {
                            delay(1000L)
                            previewTimerRemaining -= 1
                        }
                    }
                }

                val profile = if (editingMain) settings.main else settings.cover
                val sceneData: IslandData = when (scene) {
                    IslandSimulation.MUSIC -> IslandSimulation.music(playing = previewMusicPlaying)
                    IslandSimulation.NOTIFY -> IslandSimulation.notification()
                    IslandSimulation.TIMER -> IslandSimulation.timer(previewTimerRemaining, 169)
                    IslandSimulation.CHARGE -> IslandSimulation.charging(86)
                    else -> IslandData()
                }
                // 미리보기의 음악·알림·타이머·충전 장면에도 실제 시각·배터리를 붙여,
                // 기기에서 보일 Compact 양쪽 끝 모습을 그대로 확인할 수 있게 합니다.
                val previewData: IslandData = when {
                    scene == null && settings.showStatusBarInIdle -> IslandData(
                        mode = IslandMode.IDLE,
                        batteryPercent = previewStatus.batteryPercent,
                        charging = previewStatus.charging,
                        status = previewStatus,
                    )
                    scene != null && settings.showStatusBarInIdle -> sceneData.copy(status = previewStatus)
                    else -> sceneData
                }
                val previewUi = IslandUiState(
                    data = previewData,
                    expanded = previewExpanded,
                    isMainScreen = editingMain,
                    // 커버 화면 폭(368dp)을 기준으로 재서 292dp 컴팩트 알약이 잘리지 않게 보여 줍니다.
                    screenWidthDp = 368,
                    offsetX = profile.offsetX,
                    offsetY = profile.offsetY,
                    scale = profile.scale,
                )

                MainScreen(
                    settings = settings,
                    overlayGranted = overlayGranted,
                    listenerGranted = listenerGranted,
                    notificationsGranted = notificationsGranted,
                    accessibilityGranted = accessibilityGranted,
                    currentIsMain = currentIsMain,
                    editingMain = editingMain,
                    previewUi = previewUi,
                    activeScene = scene,
                    onTogglePreview = { previewExpanded = !previewExpanded },
                    onPreviewAction = { action ->
                        when (action) {
                            IslandAction.MEDIA_PLAY_PAUSE -> previewMusicPlaying = !previewMusicPlaying
                            IslandAction.MINIMIZE, IslandAction.CLOSE -> previewExpanded = false
                            else -> Unit
                        }
                    },
                    onRequestOverlay = { openOverlaySettings(context) },
                    onOpenListenerSettings = { openListenerSettings(context) },
                    onOpenAccessibilitySettings = { openAccessibilitySettings(context) },
                    onRequestNotifications = { requestNotificationPermissionIfNeeded() },
                    onToggleEnabled = { value ->
                        if (value && !canShowIsland(context)) {
                            pendingEnable = true
                            openOverlaySettings(context)
                        } else {
                            IslandPrefs.setEnabled(value)
                            if (value) {
                                IslandOverlayService.start(context)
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
                    onSimulate = { newScene ->
                        scene = newScene
                        previewExpanded = false
                        if (newScene != null) previewTimerRemaining = 142
                        if (settings.enabled) {
                            if (newScene == null) {
                                IslandOverlayService.clearSimulation(context)
                            } else {
                                IslandOverlayService.simulate(context, newScene)
                            }
                        }
                    },
                    onTimerStart = { minutes ->
                        scene = IslandSimulation.TIMER
                        previewTimerRemaining = minutes * 60
                        previewExpanded = false
                        if (settings.enabled) IslandOverlayService.startTimer(context, minutes)
                    },
                    onTimerStop = {
                        scene = null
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
