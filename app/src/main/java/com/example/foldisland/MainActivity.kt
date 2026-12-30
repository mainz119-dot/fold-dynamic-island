package com.example.foldisland

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.foldisland.ui.FoldIslandTheme
import com.example.foldisland.ui.MainScreen
import com.example.foldisland.ui.MiniBubble
import com.example.foldisland.ui.RainbowBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    companion object {
        /** 접근성 끊김 알림을 탭했을 때 넘어오는 액션 (v1.5.9). */
        const val ACTION_ACCESSIBILITY_DROP = "com.example.foldisland.action.ACCESSIBILITY_DROP"

        /** 설정 화면을 열자마자 접근성 설정으로 이동하라는 신호 (v1.5.9). */
        const val EXTRA_OPEN_ACCESSIBILITY_SETTINGS = "open_accessibility_settings"
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val bluetoothPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IslandPrefs.init(this)
        AlbumStore.init(this)
        SnippetStore.init(this)
        AppDrawer.ensureDefaults(this)
        requestNotificationPermissionIfNeeded()
        // v1.5.9: '접근성 꺼짐' 알림에서 들어오면 바로 접근성 설정을 엽니다.
        handleAccessibilityAlertIntent(intent)

        setContent {
            FoldIslandTheme {
                val settings by IslandPrefs.flow.collectAsState()
                // v1.5.3: 설정 화면이 포그라운드에 있는 동안 하얀 카메라 홀 가이드 원을 자동으로 보여 줍니다.
                val guidePreview by IslandPrefs.guidePreview.collectAsState()
                val snippets by SnippetStore.snippets.collectAsState()
                val memos by SnippetStore.memos.collectAsState()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current

                var refreshKey by remember { mutableStateOf(0) }
                var pendingEnable by remember { mutableStateOf(false) }
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> {
                                refreshKey++
                                // v1.5.3: 위치 보정 중에는 설정 화면 위에 떠 있는 알약에 가이드 원을 자동 표시합니다.
                                IslandPrefs.setGuidePreview(true)
                                if (pendingEnable && canShowIsland(context)) {
                                    pendingEnable = false
                                    IslandPrefs.setEnabled(true)
                                    IslandOverlayService.start(context)
                                }
                            }
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                                IslandPrefs.setGuidePreview(false)
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        IslandPrefs.setGuidePreview(false)
                    }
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
                // v1.5.3: 가로 회전을 고려해 **짧은 변**으로 판단합니다(서비스 computeScreen 과 같은 기준).
                // 이전에는 screenWidthDp >= 600 이라 커버 화면을 가로로 돌리면(폭 ~1008dp) 메인 화면으로
                // 잘못 잡혀 `지금:` 표시와 커버 가로 프로필 편집이 엉뚱하게 열렸습니다.
                val currentConfig = resources.configuration
                val currentIsMain = minOf(currentConfig.screenWidthDp, currentConfig.screenHeightDp) >= 600

                var editingMain by remember { mutableStateOf(currentIsMain) }
                // 테스트 장면은 여러 개를 동시에 켤 수 있습니다(좌우 스와이프 확인용).
                var scenes by remember { mutableStateOf<Set<String>>(emptySet()) }
                var previewExpanded by remember { mutableStateOf(false) }
                // v1.6.7: 설정 미리보기에서도 알약을 펼치고 접을 때 실제와 같은 효과음을 들려줍니다.
                val previewSoundPlayer = remember(context) {
                    runCatching { IslandSoundPlayer(context) }.getOrNull()
                }
                DisposableEffect(previewSoundPlayer) {
                    onDispose { previewSoundPlayer?.release() }
                }
                val previewSoundTracker = remember { IslandExpandSoundTracker(initialOpen = false) }
                // v1.6.9: 설정 화면에서 '미리 듣기'로 지금 크기 설정 그대로 펼침 효과음을 한 번 들려줍니다.
                val previewExpandSound: () -> Unit = {
                    val player = previewSoundPlayer
                    if (player != null) {
                        val ringerMode = player.ringerMode()
                        val bluetoothConnected = player.bluetoothAudioConnected()
                        if (IslandSoundPolicy.shouldPlay(
                                IslandPrefs.settings.expandSound,
                                ringerMode,
                                bluetoothConnected,
                            )
                        ) {
                            player.play(
                                IslandSoundEvent.EXPAND,
                                mediaStream = IslandSoundPolicy.usesMediaStream(ringerMode, bluetoothConnected),
                                volumePercent = IslandPrefs.settings.soundVolumePercent,
                            )
                        }
                    }
                }
                LaunchedEffect(previewExpanded) {
                    val player = previewSoundPlayer
                    val ringerMode = player?.ringerMode() ?: AudioManager.RINGER_MODE_NORMAL
                    val bluetoothConnected = player?.bluetoothAudioConnected() ?: false
                    val event = previewSoundTracker.onStateChanged(
                        open = previewExpanded,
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
                var previewIndex by remember { mutableStateOf(0) }
                var previewTimerRemaining by remember { mutableStateOf(142) }
                var previewMusicPlaying by remember { mutableStateOf(true) }
                // v1.4.0: 미리보기에서 알림 장면을 켜면 알약에 무지개 펄스가 한 번 돕니다.
                var previewRainbowPulseAt by remember { mutableStateOf(0L) }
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

                // ------------------------------------------------ 앱 서랍 / 전자 앨범
                val scope = rememberCoroutineScope()

                var drawerShortcuts by remember { mutableStateOf<List<IslandAppShortcut>>(emptyList()) }
                LaunchedEffect(settings.drawerPackages) {
                    val packages = settings.drawerPackages
                    drawerShortcuts = if (packages.isEmpty()) {
                        emptyList()
                    } else {
                        withContext(Dispatchers.IO) { AppDrawer.shortcuts(context, packages) }
                    }
                }

                var installedApps by remember { mutableStateOf<List<IslandAppShortcut>>(emptyList()) }
                var appsLoading by remember { mutableStateOf(false) }
                val loadInstalledApps: () -> Unit = {
                    if (!appsLoading && installedApps.isEmpty()) {
                        appsLoading = true
                        scope.launch {
                            val list = withContext(Dispatchers.IO) { AppDrawer.installedApps(context) }
                            installedApps = list
                            appsLoading = false
                        }
                    }
                }

                val albumFiles by AlbumStore.photos.collectAsState()
                var albumThumbs by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
                LaunchedEffect(albumFiles) {
                    val alive = albumFiles.map { it.absolutePath }.toSet()
                    val missing = albumFiles.filter { albumThumbs[it.absolutePath] == null }
                    val loaded = if (missing.isEmpty()) {
                        emptyMap()
                    } else {
                        withContext(Dispatchers.IO) {
                            missing.mapNotNull { file ->
                                AlbumStore.loadThumb(file, 160)?.let { file.absolutePath to it }
                            }.toMap()
                        }
                    }
                    albumThumbs = (albumThumbs + loaded).filterKeys { it in alive }
                }
                val albumPhotos = albumFiles.map { AlbumPhoto(it, albumThumbs[it.absolutePath]) }
                var albumBusy by remember { mutableStateOf(false) }
                var albumMessage by remember { mutableStateOf<String?>(null) }

                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickMultipleVisualMedia(20)
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        albumBusy = true
                        albumMessage = null
                        scope.launch {
                            val added = withContext(Dispatchers.IO) { AlbumStore.add(context, uris) }
                            albumBusy = false
                            albumMessage = if (added > 0) {
                                "${added}장을 전자 앨범에 추가했습니다"
                            } else {
                                "사진을 추가하지 못했습니다"
                            }
                        }
                    }
                }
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
                // v1.3.8: 설정 미리보기에서도 2순위 활동이 알약 옆 떨어진 원으로 보입니다.
                val previewSecondaryIndex = MiniBubble.secondaryIndex(
                    items = previewItems,
                    activeIndex = activeIndex,
                    enabled = settings.miniBubble,
                )
                val previewSecondary = previewSecondaryIndex?.let { previewItems[it] }
                val previewUi = IslandUiState(
                    data = previewData,
                    expanded = previewExpanded,
                    isMainScreen = editingMain,
                    // 커버 화면 폭(368dp)을 기준으로 재서 292dp 컴팩트 알약이 잘리지 않게 보여 줍니다.
                    screenWidthDp = 368,
                    offsetX = profile.offsetX,
                    offsetY = profile.offsetY,
                    scale = profile.scale,
                    widthScale = profile.widthScale,
                    cameraGapOffsetDp = profile.cameraGapOffsetDp,
                    itemCount = previewItems.size,
                    activeIndex = activeIndex,
                    secondary = previewSecondary,
                    rainbowPulseAt = previewRainbowPulseAt,
                    rainbowNotification = settings.rainbowNotification,
                    rainbowMusic = settings.rainbowMusic,
                    showHoleGuide = settings.showHoleGuide || guidePreview,
                    // v1.6.6: 미리보기 카드도 실제 오버레이와 같은 펼침 가로·세로 크기로 보여 줍니다.
                    expandWidthScale = settings.expandWidthScale,
                    expandHeightScale = settings.expandHeightScale,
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
                            IslandAction.OPEN_LIVE -> previewFeedback =
                                previewData.key to "앱을 여는 중 · 시뮬레이션"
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
                    // v1.3.8: 미리보기의 분리형 미니 원을 누르면 그 활동이 메인으로 올라옵니다.
                    onPreviewMiniTap = {
                        val target = previewSecondaryIndex
                        if (target != null) {
                            previewIndex = target
                            previewExpanded = true
                            previewFeedback = null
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
                    onLandscapeIslandChange = { IslandPrefs.setLandscapeIsland(it) },
                    onMiniBubbleChange = { IslandPrefs.setMiniBubble(it) },
                    onRainbowNotificationChange = { IslandPrefs.setRainbowNotification(it) },
                    onRainbowMusicChange = { IslandPrefs.setRainbowMusic(it) },
                    onAutoHideFullscreenChange = { IslandPrefs.setAutoHideFullscreen(it) },
                    onAutoHideMirroringChange = { IslandPrefs.setAutoHideMirroring(it) },
                    onRemindAccessibilityDropChange = { IslandPrefs.setRemindAccessibilityDrop(it) },
                    onExpandSoundChange = { IslandPrefs.setExpandSound(it) },
                    onSoundVolumeChange = { IslandPrefs.setSoundVolumePercent(it) },
                    onPreviewExpandSound = previewExpandSound,
                    onMainLandscapeFallbackChange = { IslandPrefs.setMainLandscapeFallback(it) },
                    onMainRotationProfileChange = { rotation, updated ->
                        IslandPrefs.setMainRotationProfile(rotation, updated)
                    },
                    onResetMainRotationProfile = { rotation ->
                        IslandPrefs.resetMainRotationProfile(rotation)
                    },
                    onCoverRotationProfileChange = { rotation, updated ->
                        IslandPrefs.setCoverRotationProfile(rotation, updated)
                    },
                    onResetCoverRotationProfile = { rotation ->
                        IslandPrefs.resetCoverRotationProfile(rotation)
                    },
                    onShowHoleGuideChange = { IslandPrefs.setShowHoleGuide(it) },
                    onExpandWidthScaleChange = { IslandPrefs.setExpandWidthScale(it) },
                    onExpandHeightScaleChange = { IslandPrefs.setExpandHeightScale(it) },
                    onResetExpandSize = { IslandPrefs.resetExpandSize() },
                    onExcludedPackagesChange = { IslandPrefs.setExcludedPackages(it) },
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
                            // v1.4.0: 알림 장면을 켜면 미리보기 알약에도 무지개 펄스가 돕니다.
                            if (scene == IslandSimulation.NOTIFY || scene == IslandSimulation.REPLY) {
                                previewRainbowPulseAt = RainbowBorder.nextPulseAt(
                                    previewRainbowPulseAt,
                                    System.currentTimeMillis(),
                                )
                            }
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
                    drawerShortcuts = drawerShortcuts,
                    installedApps = installedApps,
                    appsLoading = appsLoading,
                    onLoadInstalledApps = loadInstalledApps,
                    onAddDrawerApp = { packageName ->
                        val current = settings.drawerPackages
                        if (current.size < AppDrawer.MAX && packageName !in current) {
                            IslandPrefs.setDrawerPackages(current + packageName)
                        }
                    },
                    onRemoveDrawerApp = { packageName ->
                        IslandPrefs.setDrawerPackages(settings.drawerPackages - packageName)
                    },
                    onResetDrawerDefaults = {
                        scope.launch {
                            val defaults = withContext(Dispatchers.IO) {
                                AppDrawer.defaultPackages(context)
                            }
                            IslandPrefs.setDrawerPackages(defaults)
                        }
                    },
                    albumPhotos = albumPhotos,
                    albumBusy = albumBusy,
                    albumMessage = albumMessage,
                    onPickPhotos = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onRemovePhoto = { path ->
                        albumFiles.firstOrNull { it.absolutePath == path }?.let { file ->
                            AlbumStore.remove(context, file)
                        }
                    },
                    snippets = snippets,
                    memos = memos,
                    onAddSnippet = { title, body -> SnippetStore.addSnippet(title, body) },
                    onUpdateSnippet = { id, title, body ->
                        SnippetStore.updateSnippet(id, title, body)
                    },
                    onRemoveSnippet = { id -> SnippetStore.removeSnippet(id) },
                    onAddMemo = { text -> SnippetStore.addMemo(text) },
                    onRemoveMemo = { id -> SnippetStore.removeMemo(id) },
                    onCopyText = { text -> copyToClipboard(text) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAccessibilityAlertIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        if (IslandPrefs.settings.enabled && canShowIsland(this)) {
            IslandOverlayService.start(this)
        }
    }

    /**
     * 알림을 눌러 열렸는지 확인하고, 그렇다면 [openAccessibilitySettings] 로 바로 안내합니다 (v1.5.9).
     *
     * 같은 인텐트가 화면 회전·복귀 때 다시 처리되지 않도록 신호를 지웁니다.
     */
    private fun handleAccessibilityAlertIntent(intent: Intent?) {
        if (intent == null) return
        val fromAlert = intent.getBooleanExtra(EXTRA_OPEN_ACCESSIBILITY_SETTINGS, false) ||
            intent.action == ACTION_ACCESSIBILITY_DROP
        if (!fromAlert) return
        intent.removeExtra(EXTRA_OPEN_ACCESSIBILITY_SETTINGS)
        intent.action = null
        openAccessibilitySettings(this)
    }

    /** 설정 앱에서 상용구·메모를 복사할 때. 오버레이의 복사와 같은 문구를 띄웁니다. */
    private fun copyToClipboard(text: String) {
        runCatching {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("상용구", text))
            Toast.makeText(this, "복사됨!", Toast.LENGTH_SHORT).show()
        }
    }

    /** 접근성 오버레이 또는 '다른 앱 위에 표시' 권한 중 하나만 있어도 아일랜드를 띄울 수 있습니다. */
    private fun canShowIsland(context: Context): Boolean =
        Settings.canDrawOverlays(context) || IslandAccessibilityService.isEnabled(context)

    /**
     * 접근성 설정을 엽니다 (v1.5.9).
     *
     * 우선 시스템의 접근성 설정(`ACTION_ACCESSIBILITY_SETTINGS`)을 바로 열고, 기기에서 그 화면이
     * 열리지 않으면 앱 설정 → 시스템 설정 순서로 폴백합니다. 모두 실패하면 지금 설정 화면의
     * `접근성 오버레이` 권한 카드가 그대로 보이므로 사용자가 거기서 다시 누를 수 있습니다.
     */
    private fun openAccessibilitySettings(context: Context) {
        val direct = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        if (runCatching { context.startActivity(direct) }.isSuccess) return
        val appDetails = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        )
        if (runCatching { context.startActivity(appDetails) }.isSuccess) return
        runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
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
