package com.example.foldisland.ui

import android.content.Context
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foldisland.AlbumPhoto
import com.example.foldisland.AppDrawer
import com.example.foldisland.CAMERA_GAP_OFFSET_LIMIT_DP
import com.example.foldisland.IslandAction
import com.example.foldisland.IslandAppShortcut
import com.example.foldisland.IslandMode
import com.example.foldisland.IslandSimulation
import com.example.foldisland.IslandSettings
import com.example.foldisland.IslandSoundPolicy
import com.example.foldisland.IslandUiState
import com.example.foldisland.MAIN_LANDSCAPE_Y_LIMIT_DP
import com.example.foldisland.MAIN_ROTATION_EDGE_LIMIT_DP
import com.example.foldisland.MainLandscapeFallback
import com.example.foldisland.QuickMemo
import com.example.foldisland.RotationProfile
import com.example.foldisland.ScreenProfile
import com.example.foldisland.Snippet
import com.example.foldisland.WIDTH_SCALE_MAX
import com.example.foldisland.WIDTH_SCALE_MIN
import kotlin.math.roundToInt

private val Bg = Color(0xFF0C0F17)
private val PanelBg = Color(0xFF151A26)
private val PanelBg2 = Color(0xFF1D2434)
private val Line = Color.White.copy(alpha = 0.08f)
private val TextMain = Color(0xFFF3F6FC)
private val TextMuted = Color(0xFF8B95AB)
private val Accent = Color(0xFF38BDF8)
private val Green = Color(0xFF34D399)
private val Amber = Color(0xFFFBBF24)

@Composable
fun MainScreen(
    settings: IslandSettings,
    overlayGranted: Boolean,
    listenerGranted: Boolean,
    notificationsGranted: Boolean,
    accessibilityGranted: Boolean,
    locationGranted: Boolean,
    bluetoothGranted: Boolean,
    currentIsMain: Boolean,
    editingMain: Boolean,
    previewUi: IslandUiState,
    activeScenes: Set<String>,
    onTogglePreview: () -> Unit,
    onPreviewAction: (IslandAction) -> Unit,
    onPreviewSwipe: (Int) -> Unit,
    onPreviewReply: (String) -> Unit,
    onPreviewNotificationAction: (Int) -> Unit,
    onPreviewMiniTap: () -> Unit,
    onRequestOverlay: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestNotifications: () -> Unit,
    onRequestLocation: () -> Unit,
    onRequestBluetooth: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onShowChargingChange: (Boolean) -> Unit,
    onShowStatusChange: (Boolean) -> Unit,
    onLandscapeIslandChange: (Boolean) -> Unit,
    onMiniBubbleChange: (Boolean) -> Unit,
    onRainbowNotificationChange: (Boolean) -> Unit,
    onRainbowMusicChange: (Boolean) -> Unit,
    onAutoHideFullscreenChange: (Boolean) -> Unit,
    /** 스마트뷰·미러링 중 자동 숨김 토글을 저장합니다 (v1.5.7). */
    onAutoHideMirroringChange: (Boolean) -> Unit,
    /** 접근성 오버레이가 끊기면 다시 켜도록 알릴지 저장합니다 (v1.5.9). */
    onRemindAccessibilityDropChange: (Boolean) -> Unit,
    /** 펴고 접을 때 효과음("삐욕 / 삐곡") 토글을 저장합니다 (v1.6.7). */
    onExpandSoundChange: (Boolean) -> Unit,
    /** 효과음 크기(10~100%)를 저장합니다 (v1.6.9). */
    onSoundVolumeChange: (Int) -> Unit,
    /** 지금 크기 설정 그대로 펼침 효과음을 한 번 미리 들려줍니다 (v1.6.9). */
    onPreviewExpandSound: () -> Unit,
    onMainLandscapeFallbackChange: (MainLandscapeFallback) -> Unit,
    /** 메인 화면 회전 각도(90°/270°)별 위치 보정값을 저장합니다 (v1.5.2). */
    onMainRotationProfileChange: (Int, RotationProfile) -> Unit,
    /** 그 각도의 보정값만 기본으로 되돌립니다 (v1.5.2). */
    onResetMainRotationProfile: (Int) -> Unit,
    /** 커버 화면 회전 각도(90°/270°)별 위치 보정값을 저장합니다 (v1.5.3). */
    onCoverRotationProfileChange: (Int, RotationProfile) -> Unit,
    /** 커버 화면 그 각도의 보정값만 기본으로 되돌립니다 (v1.5.3). */
    onResetCoverRotationProfile: (Int) -> Unit,
    /** `카메라 홀 가이드 원 표시` 토글을 저장합니다 (v1.5.3). */
    onShowHoleGuideChange: (Boolean) -> Unit,
    /** 펼친 카드 가로 크기 배율(0.75~1.35×, 기본 1.00×)을 저장합니다 (v1.6.6). */
    onExpandWidthScaleChange: (Float) -> Unit,
    /** 펼친 카드 세로 크기 배율(0.75~1.35×, 기본 1.00×)을 저장합니다 (v1.6.6). */
    onExpandHeightScaleChange: (Float) -> Unit,
    /** 펼침 가로·세로 크기를 기본 1.00× 로 되돌립니다 (v1.6.6). */
    onResetExpandSize: () -> Unit,
    onExcludedPackagesChange: (List<String>) -> Unit,
    onEditProfile: (Boolean) -> Unit,
    onProfileChange: (Boolean, ScreenProfile) -> Unit,
    onResetProfile: (Boolean) -> Unit,
    onToggleScene: (String) -> Unit,
    onClearScenes: () -> Unit,
    onTimerStart: (Int) -> Unit,
    onTimerStop: () -> Unit,
    // 앱 서랍
    drawerShortcuts: List<IslandAppShortcut>,
    installedApps: List<IslandAppShortcut>,
    appsLoading: Boolean,
    onLoadInstalledApps: () -> Unit,
    onAddDrawerApp: (String) -> Unit,
    onRemoveDrawerApp: (String) -> Unit,
    onResetDrawerDefaults: () -> Unit,
    // 전자 앨범
    albumPhotos: List<AlbumPhoto>,
    albumBusy: Boolean,
    albumMessage: String?,
    onPickPhotos: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    // 상용구 · 빠른 메모
    snippets: List<Snippet>,
    memos: List<QuickMemo>,
    onAddSnippet: (String, String) -> Unit,
    onUpdateSnippet: (String, String, String) -> Unit,
    onRemoveSnippet: (String) -> Unit,
    onAddMemo: (String) -> Unit,
    onRemoveMemo: (String) -> Unit,
    onCopyText: (String) -> Unit,
) {
    val profile = if (editingMain) settings.main else settings.cover
    // 지금 폰이 돌아가 있는 각도 — 각도 칩과 `지금:` 표시에 씁니다 (v1.5.2).
    val currentRotation = rememberDisplayRotationDegrees()
    // 처음 열 때는 지금 돌아가 있는 각도를 골라 둡니다(세로·뒤집힘이면 0°).
    var editingAngle by remember {
        mutableStateOf(if (currentRotation == 90 || currentRotation == 270) currentRotation else 0)
    }
    var pickerOpen by remember { mutableStateOf(false) }
    var excludedDialogOpen by remember { mutableStateOf(false) }
    var snippetDraft by remember { mutableStateOf<SnippetDraft?>(null) }
    var memoDraft by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .systemBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "폴드 다이나믹 아일랜드",
                    color = TextMain,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "갤럭시 Z 폴드 커버·메인 화면 전용",
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (settings.enabled) Green.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (settings.enabled) "ON" else "OFF",
                    color = if (settings.enabled) Green else TextMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        PreviewPanel(
            previewUi = previewUi,
            offsetX = profile.offsetX,
            onTogglePreview = onTogglePreview,
            onPreviewAction = onPreviewAction,
            onPreviewSwipe = onPreviewSwipe,
            onPreviewReply = onPreviewReply,
            onPreviewNotificationAction = onPreviewNotificationAction,
            onPreviewMiniTap = onPreviewMiniTap,
        )

        Panel {
            PanelTitle("권한 설정")
            PermissionRow(
                title = "다른 앱 위에 표시",
                description = if (overlayGranted) "허용됨 · 오버레이를 띄울 수 있습니다" else "아일랜드를 띄우려면 필요합니다",
                granted = overlayGranted,
                actionLabel = if (overlayGranted) "설정" else "허용",
                onClick = onRequestOverlay,
            )
            PermissionRow(
                title = "알림 접근",
                description = if (listenerGranted) "허용됨 · 음악·알림을 읽습니다" else "음악·알림 표시에 필요합니다",
                granted = listenerGranted,
                actionLabel = "설정",
                onClick = onOpenListenerSettings,
            )
            PermissionRow(
                title = "접근성 오버레이 (상태바 터치용)",
                description = if (accessibilityGranted)
                    "허용됨 · 상태바 맨 위에서도 터치가 바로 됩니다"
                else
                    "허용하면 상태바 맨 위 자리에서도 알약이 직접 터치를 받습니다 (선택)",
                granted = accessibilityGranted,
                actionLabel = "설정",
                onClick = onOpenAccessibilitySettings,
            )
            // ------------------------------------------------ v1.5.9 접근성 꺼짐 알림
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "접근성 꺼짐 알림",
                        color = TextMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "갤럭시에서 접근성 오버레이 연결이 끊긴 채 이어지면 한 번만 알려 주고, " +
                            "알림을 탭하면 바로 접근성 설정을 엽니다. 다시 연결되면 알림이 저절로 사라집니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.remindAccessibilityDrop,
                    onCheckedChange = onRemindAccessibilityDropChange,
                )
            }
            PermissionRow(
                title = "알림 표시",
                description = if (notificationsGranted) "허용됨 · 실행 알림이 보입니다" else "실행 알림 표시에 필요합니다",
                granted = notificationsGranted,
                actionLabel = if (notificationsGranted) "설정" else "허용",
                onClick = onRequestNotifications,
            )
            PermissionRow(
                title = "위치 (현재 동네 날씨용)",
                description = if (locationGranted)
                    "허용됨 · 지금 있는 동네 날씨를 읽습니다"
                else
                    "허용하면 현재 위치 날씨, 허용 안 해도 동탄 기본 날씨로 동작합니다 (선택)",
                granted = locationGranted,
                actionLabel = if (locationGranted) "설정" else "허용",
                onClick = onRequestLocation,
            )
            PermissionRow(
                title = "블루투스 기기",
                description = if (bluetoothGranted)
                    "허용됨 · 이어폰·워치 연결 팝업과 배터리 %를 보여 줍니다"
                else
                    "허용하면 이어폰·워치가 붙을 때 기기명·배터리를 띄웁니다 (선택)",
                granted = bluetoothGranted,
                actionLabel = if (bluetoothGranted) "설정" else "허용",
                onClick = onRequestBluetooth,
            )
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("아일랜드 표시", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (settings.enabled) "상단에 항상 떠 있습니다" else "꺼져 있으면 홈 화면에 나타나지 않습니다",
                        color = TextMuted,
                        fontSize = 12.sp,
                    )
                }
                Switch(checked = settings.enabled, onCheckedChange = onToggleEnabled)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("시계·배터리 상시 표시", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "음악·알림·타이머가 떠 있어도 알약 양쪽 끝에 시계·배터리를 계속 보여 줍니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(checked = settings.showStatusBarInIdle, onCheckedChange = onShowStatusChange)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("충전 중에도 표시", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (settings.showStatusBarInIdle)
                            "기본 알약은 충전 중에도 시계 옆에 초록 ⚡와 %를 보여 줍니다"
                        else
                            "충전할 때 배터리 %를 알약에 보여 줍니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(checked = settings.showCharging, onCheckedChange = onShowChargingChange)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("가로모드 아일랜드", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "가로로 돌렸을 때 카메라 홀(또는 메인 화면의 선택한 옆면)에 정방향 세로 기둥을 붙입니다. " +
                            "v1.5.0 부터 커버·펼친 메인 화면 모두 적용되고, 끄면 가로로 돌려도 기존 가로 알약 그대로입니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.landscapeIsland,
                    onCheckedChange = onLandscapeIslandChange,
                )
            }
            // ------------------------------------------------ v1.5.0 메인 화면 가로모드(UDC) 폴백
            Column {
                Text(
                    "메인 화면 가로모드 위치 (UDC)",
                    color = TextMain,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "펼친 메인 화면은 내부 카메라가 UDC라 컷아웃 좌표가 없을 수 있습니다. " +
                        "컷아웃이 잡히면 그 변을 따르고, 없을 때만 아래 위치에 세로 기둥(또는 위쪽 가로 알약)을 놓습니다. " +
                        "회전 따라 자동이면 폰을 90° 돌릴 때 왼쪽, 180° 뒤집어 돌릴 때 오른쪽으로 카메라를 찾아갑니다",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileTab(
                        "🔄 회전 따라 자동(기본)",
                        settings.mainLandscapeFallback == MainLandscapeFallback.FOLLOW_ROTATION,
                        Modifier.weight(1f),
                    ) { onMainLandscapeFallbackChange(MainLandscapeFallback.FOLLOW_ROTATION) }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProfileTab(
                        "⬅ 왼쪽 세로",
                        settings.mainLandscapeFallback == MainLandscapeFallback.LEFT,
                        Modifier.weight(1f),
                    ) { onMainLandscapeFallbackChange(MainLandscapeFallback.LEFT) }
                    ProfileTab(
                        "➡ 오른쪽 세로",
                        settings.mainLandscapeFallback == MainLandscapeFallback.RIGHT,
                        Modifier.weight(1f),
                    ) { onMainLandscapeFallbackChange(MainLandscapeFallback.RIGHT) }
                    ProfileTab(
                        "⬆ 위쪽 가로",
                        settings.mainLandscapeFallback == MainLandscapeFallback.TOP,
                        Modifier.weight(1f),
                    ) { onMainLandscapeFallbackChange(MainLandscapeFallback.TOP) }
                }
                // v1.5.2 — 상하·가장자리·홀 자리 보정은 `화면별 위치 보정` 패널에서 0°/90°/270° 칩으로 고릅니다.
                Text(
                    "세로 모드에서 카메라에 맞춰 둔 가로 위치(X)가 가로 90°에서는 위로, 270°에서는 " +
                        "아래로 자동 변환되고, 그 위에 아래 `화면별 위치 보정` 의 **각도별 슬라이더**가 더해집니다 — " +
                        "90°·270° 를 따로 맞출 수 있습니다(−200~+200dp)",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            }
            // ------------------------------------------------ v1.5.0 전체화면 자동 숨김
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("전체화면에서 자동 숨김", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "게임·영상 전체화면처럼 상태바가 숨겨지면 알약과 미니 버블을 자동으로 내립니다. " +
                            "전체화면을 벗어나면 즉시 다시 보입니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.autoHideFullscreen,
                    onCheckedChange = onAutoHideFullscreenChange,
                )
            }
            // ------------------------------------------------ v1.5.7 스마트뷰·미러링 자동 숨김
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "스마트뷰·미러링 중 자동 숨김",
                        color = TextMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "스마트뷰나 케이블로 화면을 다른 기기에 비출 때 아일랜드를 자동으로 숨깁니다. " +
                            "연결을 끊으면 즉시 다시 보입니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.autoHideMirroring,
                    onCheckedChange = onAutoHideMirroringChange,
                )
            }
            // ------------------------------------------------ v1.5.0 제외 앱 (실행 중 자동 숨김)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "제외 앱 (실행 중 자동 숨김)",
                        color = TextMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (settings.excludedPackages.isEmpty())
                            "고른 앱이 화면에 있을 때 아일랜드를 숨깁니다. 홈·다른 앱으로 가면 즉시 다시 보입니다"
                        else
                            "${settings.excludedPackages.size}개 앱에서 자동으로 숨깁니다 · 홈·다른 앱으로 가면 즉시 다시 보입니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                MiniButton(
                    label = if (settings.excludedPackages.isEmpty()) "고르기" else "편집",
                    primary = true,
                ) {
                    excludedDialogOpen = true
                    onLoadInstalledApps()
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("분리형 미니 버블", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "활동이 2개 이상일 때(음악 + 알림 등) 2순위 활동이 알약 옆 작은 원으로 떨어져 뜹니다. " +
                            "그 원을 누르면 바로 확장되어 확인·조작할 수 있습니다. " +
                            "끄면 예전처럼 알약 하나만 뜨고 좌우로 밀어 넘깁니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.miniBubble,
                    onCheckedChange = onMiniBubbleChange,
                )
            }
            // ------------------------------------------------ v1.6.7 펼침·접힘 효과음
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🔊 펴고 접을 때 효과음", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "알약을 눌러 펼치면 '삐욕~', 접으면 '삐곡~' 짧은 소리가 납니다. " +
                            "앱 서랍·전자 앨범을 열고 닫을 때도 한 번 울리고, 음악·영상은 멈추지 않습니다. " +
                            "무음·진동 모드에서는 조용히 넘어가며, 블루투스 이어폰(오디오 기기)이 연결돼 있으면 이어폰으로 들립니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.expandSound,
                    onCheckedChange = onExpandSoundChange,
                )
            }
            // ------------------------------------------------ v1.6.9 효과음 크기 슬라이더
            // 스위치 바로 아래에 두어 켜져 있을 때만 보입니다. 기기 볼륨과 별도로 '삐욕·삐곡' 자체의
            // 크기를 10~100%(기본 60%)로 조절하고, 슬라이더를 놓으면 그 크기로 바로 들려줍니다.
            if (settings.expandSound) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SliderRow(
                        label = "효과음 크기",
                        value = settings.soundVolumePercent.toFloat(),
                        range = IslandSoundPolicy.SOUND_VOLUME_MIN_PERCENT.toFloat()..
                            IslandSoundPolicy.SOUND_VOLUME_MAX_PERCENT.toFloat(),
                        valueText = "${settings.soundVolumePercent}%",
                        chipSteps = SOUND_VOLUME_CHIP_STEPS,
                        quantize = 1f,
                        unitLabel = "1% 단위",
                        onCommit = onPreviewExpandSound,
                    ) { value -> onSoundVolumeChange(value.roundToInt()) }
                    Text(
                        text = "기기 볼륨과 별도로 효과음 자체의 크기를 정합니다(10~100%, 기본 60%). " +
                            "기기 볼륨이 낮을수록 더 완만하게 줄어들어 밤에도 튀지 않고, 기준 스트림 볼륨이 0이면 " +
                            "소리가 나지 않습니다. 슬라이더를 놓거나 버튼을 누르면 지금 크기로 바로 한 번 들려줍니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MiniButton("▶ 미리 듣기 (펼침)", false) { onPreviewExpandSound() }
                        MiniButton("기본값 (60%)", false) {
                            onSoundVolumeChange(IslandSoundPolicy.DEFAULT_SOUND_VOLUME_PERCENT)
                            onPreviewExpandSound()
                        }
                    }
                }
            }
            // ------------------------------------------------ v1.4.0 무지개 테두리 빛
            // 알약(pill)이 접혀 있을 때만 둘레에 빛이 돕니다. 펼친 카드·앱 서랍에서는 숨습니다.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🌈 알림 무지개 테두리", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "새 알림이 도착하면 알약 외곽선을 따라 무지개 빛이 약 3.8초 돌고 부드럽게 사라집니다. " +
                            "알림이 연달아 오면 처음부터 다시 돕니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.rainbowNotification,
                    onCheckedChange = onRainbowNotificationChange,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("🎵 음악 무지개 테두리", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "음악이 재생되는 동안 알약 주위의 무지개 빛이 계속 돕니다. " +
                            "일시정지·종료하면 빛이 느려지면서 자연스럽게 사라집니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(
                    checked = settings.rainbowMusic,
                    onCheckedChange = onRainbowMusicChange,
                )
            }
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("화면별 위치 보정", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "지금: ${if (currentIsMain) "메인 화면" else "커버 화면"} · ${currentRotation}°",
                    color = Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileTab("📱 커버 (접힘)", !editingMain, Modifier.weight(1f)) { onEditProfile(false) }
                ProfileTab("📖 메인 (펼침)", editingMain, Modifier.weight(1f)) { onEditProfile(true) }
            }
            // ------------------------------------------------ v1.5.3 카메라 홀 가이드 원 토글
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "카메라 홀 가이드 원 표시",
                        color = TextMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "알약 안 30dp 카메라 홀 자리 테두리에 하얀 원을 그려 위치를 맞추기 쉽게 합니다. " +
                            "설정 화면이 열려 있는 동안에는 이 값과 상관없이 자동으로 보입니다",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
                Switch(checked = settings.showHoleGuide, onCheckedChange = onShowHoleGuideChange)
            }
            // ------------------------------------------------ v1.5.2~1.5.3 회전 각도(0° / 90° / 270°) 선택
            // 폰을 그 각도로 돌린 채 칩을 고르고 슬라이더를 움직이면, 오버레이가 observeSettings() 로
            // 그 자리에서 바로 움직입니다 — 저장 후 다시 돌려 볼 필요가 없습니다.
            // v1.5.3: 커버 화면에도 같은 0°/90°/270° 칩과 슬라이더를 제공합니다.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProfileTab("0° 세로", editingAngle == 0, Modifier.weight(1f)) { editingAngle = 0 }
                ProfileTab("90° 왼쪽", editingAngle == 90, Modifier.weight(1f)) { editingAngle = 90 }
                ProfileTab("270° 오른쪽", editingAngle == 270, Modifier.weight(1f)) { editingAngle = 270 }
            }
            Text(
                text = "각도마다 위치를 따로 저장합니다. 지금 폰은 ${currentRotation}° 이고, " +
                    "위치를 맞출 때는 폰을 그 방향으로 돌린 채 슬라이더를 움직이면 바로 눈으로 보면서 맞출 수 있습니다",
                color = TextMuted,
                fontSize = 11.sp,
            )
            val rotationProfile = when {
                editingMain && editingAngle == 90 -> settings.mainRotation90
                editingMain && editingAngle == 270 -> settings.mainRotation270
                !editingMain && editingAngle == 90 -> settings.coverRotation90
                !editingMain && editingAngle == 270 -> settings.coverRotation270
                else -> null
            }
            when {
                rotationProfile != null -> {
                    val screenLabel = if (editingMain) "메인" else "커버"
                    val directionLabel = if (editingAngle == 90) "90° 왼쪽 가로" else "270° 오른쪽 가로"
                    val sideLabel = if (editingAngle == 90) "왼쪽 옆면 세로 기둥" else "오른쪽 옆면 세로 기둥"
                    RotationProfileEditor(
                        label = "$screenLabel $directionLabel 프로필 · $sideLabel",
                        profile = rotationProfile,
                        onChange = { updated ->
                            if (editingMain) {
                                onMainRotationProfileChange(editingAngle, updated)
                            } else {
                                onCoverRotationProfileChange(editingAngle, updated)
                            }
                        },
                        onReset = {
                            if (editingMain) {
                                onResetMainRotationProfile(editingAngle)
                            } else {
                                onResetCoverRotationProfile(editingAngle)
                            }
                        },
                    )
                    if (!editingMain) {
                        Text(
                            text = "커버 화면 가로모드는 실제 컷아웃 중심에 이 보정값을 더합니다 — 살짝 안 맞는 " +
                                "카메라 홀을 하얀 가이드 원을 보며 맞추세요",
                            color = TextMuted,
                            fontSize = 11.sp,
                        )
                    }
                    // 다른 각도를 골라 둔 채 움직이면 오버레이는 지금 각도 그대로라 화면에서 안 보입니다.
                    if (editingAngle != currentRotation) {
                        Text(
                            text = "지금 폰은 ${currentRotation}° 입니다 — 이 각도의 값은 폰을 ${editingAngle}° 로 " +
                                "돌렸을 때 화면에 보입니다(값은 지금 저장됩니다)",
                            color = Amber,
                            fontSize = 11.sp,
                        )
                    }
                }
                else -> {
                    Text(
                        text = if (editingMain)
                            "0° 세로 프로필 · 오른쪽 카메라 홀 기준으로 기본 X +74dp (X는 ±360dp까지 이동) · 가로 길이 1.25×"
                        else
                            "커버 화면 프로필 · 중앙 카메라 홀 기준으로 기본 X 0dp (X는 ±360dp까지 이동) · 가로 길이 1.00×",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = "컴팩트 알약은 292dp로 넓혀서 왼쪽 끝 시각 · 가운데 30dp(카메라 홀 자리) · " +
                            "오른쪽 끝 배터리 % 를 고정하고, 그 사이에 음악·알림 내용을 넣습니다. " +
                            "X가 0dp일 때 카메라 홀이 알약 가운데와 겹칩니다.",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    SliderRow(
                        label = "가로 위치 (X)",
                        value = profile.offsetX.toFloat(),
                        range = -360f..360f,
                        valueText = "${profile.offsetX} dp",
                    ) { value -> onProfileChange(editingMain, profile.copy(offsetX = value.roundToInt())) }
                    SliderRow(
                        label = "세로 위치 (Y)",
                        value = profile.offsetY.toFloat(),
                        range = -60f..200f,
                        valueText = "${profile.offsetY} dp",
                    ) { value -> onProfileChange(editingMain, profile.copy(offsetY = value.roundToInt())) }
                    SliderRow(
                        label = "알약 크기 (Scale)",
                        value = profile.scale,
                        range = 0.75f..1.25f,
                        valueText = "%.2f×".format(profile.scale),
                        chipSteps = StepAdjust.FINE_STEPS,
                        quantize = 0.01f,
                    ) { value -> onProfileChange(editingMain, profile.copy(scale = value)) }
                    SliderRow(
                        label = "가로 길이 (Width)",
                        value = profile.widthScale,
                        range = WIDTH_SCALE_MIN..WIDTH_SCALE_MAX,
                        valueText = "%.2f×".format(profile.widthScale),
                        chipSteps = StepAdjust.FINE_STEPS,
                        quantize = 0.01f,
                    ) { value -> onProfileChange(editingMain, profile.copy(widthScale = value)) }
                    SliderRow(
                        label = "카메라 홀 위치",
                        value = profile.cameraGapOffsetDp.toFloat(),
                        range = -CAMERA_GAP_OFFSET_LIMIT_DP.toFloat()..CAMERA_GAP_OFFSET_LIMIT_DP.toFloat(),
                        valueText = when {
                            profile.cameraGapOffsetDp == 0 -> "가운데"
                            profile.cameraGapOffsetDp > 0 -> "오른쪽 +${profile.cameraGapOffsetDp} dp"
                            else -> "왼쪽 ${profile.cameraGapOffsetDp} dp"
                        },
                    ) { value ->
                        onProfileChange(
                            editingMain,
                            profile.copy(cameraGapOffsetDp = value.roundToInt()),
                        )
                    }
                    Text(
                        text = "크기는 알약 전체(높이·글자)를, 가로 길이는 가로 폭만 늘이는 배율입니다" +
                            " (0.70×~1.80×). 카메라 홀 위치는 알약 안 30dp 빈 자리를 좌우로 옮기는 값으로," +
                            " 홀은 실제 카메라 위에 그대로 두고 알약 몸통이 그만큼 움직입니다(±40dp).",
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniButton("기본값으로 되돌리기", false) { onResetProfile(editingMain) }
                    }
                }
            }
        }

        // ------------------------------------------------ v1.6.6 펼침(확장) 카드 크기 조절
        // 접힌 알약 크기(`알약 크기`·`가로 길이`)와 달리, 알약을 눌러 **펼친 카드**의 크기는
        // 커버·메인 화면 공통으로 가로·세로를 따로 조절합니다. 슬라이더를 움직이면 저장과 동시에
        // `IslandPrefs.flow` 로 오버레이 서비스에 전달되어, 펼친 카드가 그 자리에서 바뀝니다.
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("펼침 카드 크기", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "가로 %.2f× · 세로 %.2f×".format(
                        settings.expandWidthScale,
                        settings.expandHeightScale,
                    ),
                    color = Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "알약을 눌러 크게 펼쳤을 때 카드(시간·날씨·음악·알림·전자 앨범)의 가로·세로 크기입니다. " +
                    "1.00×가 지금 크기(가로 376dp · 세로 208~242dp 기준)이고 0.75×~1.35×로 조절합니다. " +
                    "줄이면 안쪽 글자·아이콘도 같은 비율로 작아져 잘리지 않고, 키우면 여백이 넓어집니다. " +
                    "커버·메인 화면 모두에 적용되고 화면 크기를 넘지 않게 자동으로 맞춰집니다.",
                color = TextMuted,
                fontSize = 11.sp,
            )
            SliderRow(
                label = "펼침 가로 크기 (Width)",
                value = settings.expandWidthScale,
                range = ExpandedSize.WIDTH_FACTOR_MIN..ExpandedSize.WIDTH_FACTOR_MAX,
                valueText = "%.2f×".format(settings.expandWidthScale),
                chipSteps = StepAdjust.FINE_STEPS,
                quantize = 0.01f,
            ) { value -> onExpandWidthScaleChange(value) }
            SliderRow(
                label = "펼침 세로 크기 (Height)",
                value = settings.expandHeightScale,
                range = ExpandedSize.HEIGHT_FACTOR_MIN..ExpandedSize.HEIGHT_FACTOR_MAX,
                valueText = "%.2f×".format(settings.expandHeightScale),
                chipSteps = StepAdjust.FINE_STEPS,
                quantize = 0.01f,
            ) { value -> onExpandHeightScaleChange(value) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniButton("펼침 크기 기본값 (1.00×)", false) { onResetExpandSize() }
            }
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("앱 서랍 바로가기", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${drawerShortcuts.size} / ${AppDrawer.MAX}",
                    color = Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "아일랜드를 꾹 누르면 아래로 앱 서랍이 펼쳐집니다. 등록한 앱의 실제 아이콘을 누르면 바로 실행됩니다.",
                color = TextMuted,
                fontSize = 11.sp,
            )
            if (drawerShortcuts.isEmpty()) {
                Text(
                    text = "아직 고른 앱이 없습니다. '앱 추가'로 설치된 앱에서 최대 5개까지 고르세요.",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    drawerShortcuts.forEach { app ->
                        DrawerShortcutCell(
                            app = app,
                            modifier = Modifier.weight(1f),
                            onRemove = { onRemoveDrawerApp(app.packageName) },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniButton("앱 추가", true) {
                    pickerOpen = true
                    onLoadInstalledApps()
                }
                if (drawerShortcuts.isNotEmpty()) {
                    MiniButton("기본 앱", false) { onResetDrawerDefaults() }
                }
            }
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("전자 앨범", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${albumPhotos.size}장",
                    color = Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "등록한 사진은 평상시 알약의 작은 썸네일로 보이고, 그 썸네일을 누르면 확장 화면에서 사진이 꽉 차게 열립니다. " +
                    "확장 상태에서는 10초마다 사진이 바뀌고, 다른 알림이 오면 자동으로 꺼집니다.",
                color = TextMuted,
                fontSize = 11.sp,
            )
            if (albumPhotos.isEmpty()) {
                Text(
                    text = "사진을 추가하면 긴 변 1080px 이하 JPEG로 줄여 앱 안에 저장합니다. (갤러리 권한이 만료돼도 유지됩니다)",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    albumPhotos.forEach { photo ->
                        AlbumCell(photo = photo) { onRemovePhoto(photo.file.absolutePath) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniButton(if (albumBusy) "저장 중…" else "사진 추가", true) {
                    if (!albumBusy) onPickPhotos()
                }
            }
            if (albumMessage != null) {
                Text(albumMessage, color = Green, fontSize = 11.sp)
            }
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("상용구 · 빠른 메모", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(
                    text = "상용구 ${snippets.size} · 메모 ${memos.size}",
                    color = Accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "아일랜드를 꾹 누른 뒤 위쪽 '상용구·메모' 탭을 누르면 바로 열립니다. " +
                    "상용구를 한 번 탭하면 본문이 클립보드에 복사되고 '복사됨!'이 뜨며 서랍이 닫힙니다.",
                color = TextMuted,
                fontSize = 11.sp,
            )
            if (snippets.isEmpty()) {
                Text(
                    text = "아직 상용구가 없습니다. '상용구 추가'로 자주 쓰는 문장을 등록해 두세요.",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            } else {
                snippets.forEach { snippet ->
                    SnippetManageRow(
                        snippet = snippet,
                        onEdit = {
                            snippetDraft = SnippetDraft(snippet.id, snippet.title, snippet.body)
                        },
                        onRemove = { onRemoveSnippet(snippet.id) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniButton("상용구 추가", true) { snippetDraft = SnippetDraft(null, "", "") }
                MiniButton("메모 추가", false) { memoDraft = "" }
            }
            if (memos.isEmpty()) {
                Text(
                    text = "저장된 메모가 없습니다. 아일랜드의 '＋ 새 메모'로 적으면 여기에 쌓이고, " +
                        "여기서 복사하거나 지울 수 있습니다.",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            } else {
                Text(
                    text = "빠른 메모 ${memos.size}개 · 최근에 손댄 것이 위",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
                memos.forEach { memo ->
                    MemoManageRow(
                        memo = memo,
                        onCopy = { onCopyText(memo.text) },
                        onRemove = { onRemoveMemo(memo.id) },
                    )
                }
            }
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("상태 테스트", color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                if (activeScenes.isNotEmpty()) {
                    MiniButton("모두 끄기", false) { onClearScenes() }
                }
            }
            Text(
                text = "권한 없이도 위 미리보기에서 바로 확인할 수 있습니다. 여러 개를 켜면 알약을 좌우로 밀어 카드를 넘겨 볼 수 있습니다.",
                color = TextMuted,
                fontSize = 11.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneButton("🎵 음악 재생", activeScenes.contains(IslandSimulation.MUSIC), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.MUSIC)
                }
                SceneButton("💬 카톡 알림", activeScenes.contains(IslandSimulation.NOTIFY), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.NOTIFY)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneButton("🧭 내비", activeScenes.contains(IslandSimulation.NAV), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.NAV)
                }
                SceneButton("🛵 배달", activeScenes.contains(IslandSimulation.DELIVERY), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.DELIVERY)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneButton("↩ 답장 알림", activeScenes.contains(IslandSimulation.REPLY), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.REPLY)
                }
                SceneButton("🎧 블루투스", activeScenes.contains(IslandSimulation.BLUETOOTH), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.BLUETOOTH)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneButton("⏱ 타이머", activeScenes.contains(IslandSimulation.TIMER), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.TIMER)
                }
                SceneButton("⚡ 충전", activeScenes.contains(IslandSimulation.CHARGE), Modifier.weight(1f)) {
                    onToggleScene(IslandSimulation.CHARGE)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("퀵 타이머", color = TextMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                MiniButton("1분", false) { onTimerStart(1) }
                MiniButton("5분", false) { onTimerStart(5) }
                MiniButton("정지", false) { onTimerStop() }
            }
        }

        Text(
            text = "설치 후 순서: ① 다른 앱 위에 표시 허용 → ② 알림 접근 허용 → ③ (선택) 접근성 오버레이 허용 → ④ 아일랜드 표시 ON\n" +
                "폴드를 접거나 펴면 screenWidthDp 로 화면을 감지해 커버/메인 보정값이 자동으로 적용됩니다.\n" +
                "음악·알림은 알림 접근 권한을 허용해야 실제 내용이 표시됩니다. 날씨는 위치 권한이 없으면 동탄 기준입니다.\n" +
                "APK로 직접 설치한 앱은 접근성 항목이 '제한된 설정'으로 막혀 있을 수 있습니다. " +
                "접근성 설정 → 앱 목록에서 이 앱의 ⋮ → '제한된 설정 허용'을 누른 뒤 켜면 됩니다.",
            color = Color.White.copy(alpha = 0.45f),
            fontSize = 11.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }

    if (excludedDialogOpen) {
        ExcludedAppsDialog(
            apps = installedApps,
            loading = appsLoading,
            initialSelected = settings.excludedPackages.toSet(),
            onDismiss = { excludedDialogOpen = false },
            onSave = { picked ->
                onExcludedPackagesChange(picked.toList())
                excludedDialogOpen = false
            },
        )
    }

    if (pickerOpen) {
        AppPickerDialog(
            apps = installedApps,
            loading = appsLoading,
            selected = drawerShortcuts.map { it.packageName }.toSet(),
            canAddMore = drawerShortcuts.size < AppDrawer.MAX,
            onDismiss = { pickerOpen = false },
            onAdd = onAddDrawerApp,
        )
    }

    val editing = snippetDraft
    if (editing != null) {
        SnippetEditDialog(
            draft = editing,
            onDismiss = { snippetDraft = null },
            onSave = { title, body ->
                if (editing.id == null) {
                    onAddSnippet(title, body)
                } else {
                    onUpdateSnippet(editing.id, title, body)
                }
                snippetDraft = null
            },
        )
    }

    val memoEditing = memoDraft
    if (memoEditing != null) {
        MemoEditDialog(
            initial = memoEditing,
            onDismiss = { memoDraft = null },
            onSave = { text ->
                onAddMemo(text)
                memoDraft = null
            },
        )
    }
}

// ---------------------------------------------------------------- 미리보기

@Composable
private fun PreviewPanel(
    previewUi: IslandUiState,
    offsetX: Int,
    onTogglePreview: () -> Unit,
    onPreviewAction: (IslandAction) -> Unit,
    onPreviewSwipe: (Int) -> Unit,
    onPreviewReply: (String) -> Unit,
    onPreviewNotificationAction: (Int) -> Unit,
    onPreviewMiniTap: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF171E2E), Color(0xFF0D121D))))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // 실제 화면 폭 대비 고른 X 의 비율만큼만 미리보기 폭 안에서 움직입니다.
            // (±360dp 까지 확장된 범위가 미리보기에서도 끝까지 반영됩니다.)
            val screenHalfDp = (previewUi.screenWidthDp.coerceAtLeast(320) / 2).toFloat()
            val compactStatus = previewUi.data.status != null && previewUi.data.mode != IslandMode.IDLE
            val idleStatus = previewUi.data.status != null && previewUi.data.mode == IslandMode.IDLE
            val pillHalfDp = when {
                previewUi.expanded -> 152.dp
                compactStatus -> 150.dp   // v1.3.2: 최대 296dp
                // v1.3.2: Idle 알약은 글자 폭을 재어 120~200dp 로 줄어듭니다.
                idleStatus -> 100.dp
                else -> 48.dp
            }
            val travel = (maxWidth / 2 - pillHalfDp).coerceAtLeast(0.dp)
            val fraction = (offsetX / screenHalfDp).coerceIn(-1f, 1f)
            // v1.3.2: Idle 알약은 좌우 내용 폭이 달라 30dp 홀이 알약 가운데가 아닙니다.
            // 오버레이 서비스와 똑같이 그만큼 알약을 옮겨, 미리보기의 카메라 홀 자리와 맞춥니다.
            var islandShiftDp by remember { mutableFloatStateOf(0f) }

            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // 실제 QuickStar 로 상태바 아이콘을 끄면 시계·배터리는 아일랜드가 대신 보여 줍니다.
                    Text(previewUi.data.status?.clock ?: "16:25", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    Text(
                        text = "5G   " + (previewUi.data.status?.batteryPercent?.takeIf { it >= 0 }?.let { "$it%" } ?: "86%"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                    )
                }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    IslandView(
                        ui = previewUi,
                        onToggleExpanded = onTogglePreview,
                        onAction = onPreviewAction,
                        onSwipe = onPreviewSwipe,
                        onReply = onPreviewReply,
                        onNotificationAction = onPreviewNotificationAction,
                        onMiniTap = onPreviewMiniTap,
                        onIslandMetrics = { metrics -> islandShiftDp = metrics.windowShiftDp },
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .offset {
                                IntOffset((travel * fraction + islandShiftDp.dp).roundToPx(), 0)
                            },
                    )
                    // 실제 카메라 홀 자리(가운데 검은 원)를 알약 위에 그려,
                    // 글자가 홀에 가리는지 미리보기에서 바로 확인할 수 있게 합니다.
                    val previewScale = previewUi.scale.coerceIn(0.7f, 1.35f)
                    val holeDiameter = 26.dp * previewScale
                    val holeCenterFromTop = 4.dp + 18.dp * previewScale
                    Box(
                        Modifier
                            .padding(top = holeCenterFromTop - holeDiameter / 2)
                            .size(holeDiameter)
                            .clip(CircleShape)
                            .background(Color(0xFF05070C))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
                    )
                }
            }
        }
        Text(
            text = if (previewUi.expanded) "아일랜드를 다시 누르면 원래 크기로 줄어듭니다 · 좌우로 밀면 카드 전환"
            else "검은 알약을 눌러 확장 · 좌우로 밀면 다음 카드 · 가운데 검은 원은 카메라 홀 자리입니다",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        )
    }
}

// ------------------------------------------------------------------- 부품

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(PanelBg)
            .border(1.dp, Line, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun PanelTitle(title: String) {
    Text(title, color = TextMain, fontSize = 15.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .padding(end = 10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (granted) Green.copy(alpha = 0.16f) else Amber.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (granted) "✓" else "!",
                color = if (granted) Green else Amber,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = TextMuted, fontSize = 11.sp)
        }
        MiniButton(actionLabel, !granted, onClick = onClick)
    }
}

/**
 * 지금 디스플레이가 몇 도로 돌아가 있는지 (0/90/180/270).
 *
 * 설정 화면은 세로로 고정돼 있어도 `Display` 의 회전값은 실제로 돌아간 각도를 알려 주므로,
 * "지금 폰은 270°" 처럼 보여 주고 각도 칩을 고르는 데 도움을 줍니다 (v1.5.2).
 * 회전하면 구성(configuration)이 바뀌므로 그때마다 다시 읽습니다.
 */
@Composable
private fun rememberDisplayRotationDegrees(): Int {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(
        configuration.orientation,
        configuration.screenWidthDp,
        configuration.screenHeightDp,
    ) { currentDisplayRotationDegrees(context) }
}

@Suppress("DEPRECATION")
private fun currentDisplayRotationDegrees(context: Context): Int {
    val rotation = runCatching {
        (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
    }.getOrNull() ?: Surface.ROTATION_0
    return when (rotation) {
        Surface.ROTATION_90 -> 90
        Surface.ROTATION_270 -> 270
        Surface.ROTATION_180 -> 180
        else -> 0
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    /**
     * 슬라이더 아래 `-5 / -1 / +1 / +5` 미세 조절 칩의 크기 (v1.5.4).
     *
     * 슬라이더가 손가락을 못 받거나 1dp 단위로 맞추기 어려운 자리에서도 버튼으로 확실하게
     * 조절할 수 있게 합니다.
     */
    chipSteps: List<Float> = DEFAULT_CHIP_STEPS,
    /** 저장 단위 — 정수 값은 1f, 배율은 0.01f. 칩과 드래그 모두 이 단위로 반올림합니다. */
    quantize: Float = 1f,
    /** 슬라이더 아래 단위 안내 글자. null 이면 quantize 로 `1dp 단위`/`0.01 단위` 를 고릅니다. */
    unitLabel: String? = null,
    /** 드래그를 놓거나 칩을 누른 뒤 한 번 불립니다(미리듣기 등, v1.6.9). */
    onCommit: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit,
) {
    // v1.5.3: 손가락을 따라가는 **소수 그대로의 초안(draft)** 을 따로 둡니다.
    //
    // 이전에는 Slider 에 정수로 반올림된 값(예: profile.yOffsetDp.toFloat())을 바로 넣고
    // onValueChange 에서 roundToInt() 로 저장했습니다. Material3 Slider 는 매 재구성마다 value 를
    // 자기 상태로 되돌리므로, 0.3f → roundToInt()==0 처럼 정수가 그대로면 상태가 바뀌지 않아
    // 드래그해도 막대가 꿈쩍하지 않았습니다. v1.5.4 부터는 **직접 그린 트랙**([DragSlider])이
    // 소수 그대로를 들고 있고, 저장은 칩·드래그 모두 [quantize] 단위로만 합니다.
    var dragging by remember { mutableStateOf(false) }
    var draft by remember { mutableFloatStateOf(value) }
    // 끌고 있지 않을 때 바깥 값(각도 칩 전환·기본값 복원 등)이 바뀌면 표시를 그 값으로 맞춥니다.
    LaunchedEffect(dragging, value) {
        if (!dragging) draft = value
    }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = TextMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(valueText, color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        DragSlider(
            value = draft,
            range = range,
            onDragStart = { dragging = true },
            onDragEnd = {
                dragging = false
                onCommit?.invoke()
            },
            onValueChange = { raw ->
                draft = raw
                // 같은 정수로 저장되는 미세한 움직임은 설정 저장(SharedPreferences 재기록 + 오버레이
                // 재배치)을 일으키지 않습니다 — 드래그 중 버벅임을 줄입니다.
                val next = quantized(raw, range, quantize)
                if (next != quantized(value, range, quantize)) onValueChange(next)
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            chipSteps.forEach { step ->
                StepChip(
                    label = stepLabel(step),
                    onClick = {
                        val next = quantized(value + step, range, quantize)
                        draft = next
                        onValueChange(next)
                        onCommit?.invoke()
                    },
                )
            }
            Spacer(Modifier.width(2.dp))
            Text(
                text = unitLabel ?: if (quantize >= 1f) "1dp 단위" else "0.01 단위",
                color = TextMuted,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
        }
    }
}

/** `-5 / -1 / +1 / +5` — 위치·크기 보정의 기본 미세 조절 폭. */
private val DEFAULT_CHIP_STEPS = StepAdjust.DEFAULT_STEPS

/** 효과음 크기(%) 미세 조절 폭 — `-10 / -5 / +5 / +10` (v1.6.9). */
private val SOUND_VOLUME_CHIP_STEPS = listOf(-10f, -5f, 5f, 10f)

/** 미세 조절 칩의 표시 글자 — 소수 배율이면 `-0.05` 처럼 두 자리로 보여 줍니다. */
private fun stepLabel(step: Float): String = StepAdjust.label(step)

/** [range] 안으로 가두고 [quantize] 단위로 반올림합니다 (v1.5.4). */
private fun quantized(value: Float, range: ClosedFloatingPointRange<Float>, quantize: Float): Float =
    StepAdjust.quantize(value, range, quantize)

/**
 * 설정 화면의 **자체 구현 슬라이더 트랙** (v1.5.4).
 *
 * Material3 `Slider` 가 실기기에서 세로 스크롤에 터치를 빼앗겨 엄지가 꿈쩍하지 않던 문제를 피하려고
 * 직접 그립니다. `pointerInput` 으로 **누르는 즉시** 그 자리 값을 잡고 모든 이동 이벤트를 소비하므로,
 * 바깥 `verticalScroll` 이 먼저 가로챌 틈이 없습니다(손을 떼지 않고 밀면 바로 따라옵니다).
 * 누르기만 해도 그 위치로 값이 옮겨 가, 트랙을 정확히 잡지 않아도 맞출 수 있습니다.
 */
@Composable
private fun DragSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    onValueChange: (Float) -> Unit,
) {
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            // 키를 소수 두 개로 고정합니다 — 드래그 중 설정이 바뀌어 다시 그려도 제스처가 끊기지 않습니다.
            .pointerInput(range.start, range.endInclusive, span) {
                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                val valueAt: (Float) -> Float = { x ->
                    range.start + (x / widthPx).coerceIn(0f, 1f) * span
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // 누르는 즉시 값이 넘어가야 바깥 스크롤이 먼저 가로채지 않습니다.
                    down.consume()
                    onDragStart()
                    onValueChange(valueAt(down.position.x))
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        if (change.positionChanged()) {
                            onValueChange(valueAt(change.position.x))
                            change.consume()
                        }
                    }
                    onDragEnd()
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val track = 8.dp.toPx()
            val radius = CornerRadius(track / 2f, track / 2f)
            // 바탕 트랙
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(0f, cy - track / 2f),
                size = androidx.compose.ui.geometry.Size(size.width, track),
                cornerRadius = radius,
            )
            // 지금 값까지 채워진 부분
            drawRoundRect(
                color = Accent.copy(alpha = 0.85f),
                topLeft = Offset(0f, cy - track / 2f),
                size = androidx.compose.ui.geometry.Size((size.width * fraction).coerceAtLeast(track), track),
                cornerRadius = radius,
            )
            // 엄지 — 터치 영역은 40dp, 보이는 원은 18dp 로 그립니다.
            val thumbR = 9.dp.toPx()
            val thumbX = (size.width * fraction).coerceIn(thumbR, (size.width - thumbR).coerceAtLeast(thumbR))
            drawCircle(color = Color.White, radius = thumbR, center = Offset(thumbX, cy))
            drawCircle(
                color = Accent,
                radius = thumbR / 2.4f,
                center = Offset(thumbX, cy),
            )
        }
    }
}

/** 슬라이더 옆 `-5 / -1 / +1 / +5` 미세 조절 칩 — 작고 깔끔하게 (v1.5.4). */
@Composable
private fun StepChip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = TextMain,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * 메인 화면의 한 회전 각도(90° / 270°) 위치 보정 슬라이더 세 개 (v1.5.2).
 *
 * 사용자 피드백("왼쪽으로 회전시 카메라홀 위치가 잘 맞는데 오른쪽으로 회전시 카메라 홀이랑 알약이랑
 * 위치가 잘 안 맞네")에 맞춰, 세로 기둥을 **세로 위치**·**가장자리 여백**·**홀 자리**로 따로 맞춥니다.
 * 슬라이더를 움직이면 `IslandPrefs` 가 바로 알려 주어(`observeSettings()`) 오버레이가 그 자리에서
 * 움직입니다 — 폰을 그 각도로 돌린 채 보면서 맞출 수 있습니다.
 */
@Composable
private fun RotationProfileEditor(
    label: String,
    profile: RotationProfile,
    onChange: (RotationProfile) -> Unit,
    onReset: () -> Unit,
) {
    Text(label, color = TextMuted, fontSize = 11.sp)
    SliderRow(
        label = "세로 위치 (Y)",
        value = profile.yOffsetDp.toFloat(),
        range = -MAIN_LANDSCAPE_Y_LIMIT_DP.toFloat()..MAIN_LANDSCAPE_Y_LIMIT_DP.toFloat(),
        valueText = when {
            profile.yOffsetDp == 0 -> "자동 맞춤 (0 dp)"
            profile.yOffsetDp > 0 -> "아래 +${profile.yOffsetDp} dp"
            else -> "위 ${profile.yOffsetDp} dp"
        },
    ) { value -> onChange(profile.copy(yOffsetDp = value.roundToInt())) }
    SliderRow(
        label = "가장자리 여백 (좌우)",
        value = profile.edgeOffsetDp.toFloat(),
        range = -MAIN_ROTATION_EDGE_LIMIT_DP.toFloat()..MAIN_ROTATION_EDGE_LIMIT_DP.toFloat(),
        valueText = when {
            profile.edgeOffsetDp == 0 -> "화면 끝에 붙임"
            profile.edgeOffsetDp > 0 -> "안쪽 ${profile.edgeOffsetDp} dp"
            else -> "바깥쪽 ${profile.edgeOffsetDp} dp"
        },
    ) { value -> onChange(profile.copy(edgeOffsetDp = value.roundToInt())) }
    SliderRow(
        label = "카메라 홀 자리",
        value = profile.gapOffsetDp.toFloat(),
        range = -CAMERA_GAP_OFFSET_LIMIT_DP.toFloat()..CAMERA_GAP_OFFSET_LIMIT_DP.toFloat(),
        valueText = when {
            profile.gapOffsetDp == 0 -> "기둥 가운데"
            profile.gapOffsetDp > 0 -> "아래 +${profile.gapOffsetDp} dp"
            else -> "위 ${profile.gapOffsetDp} dp"
        },
    ) { value -> onChange(profile.copy(gapOffsetDp = value.roundToInt())) }
    Text(
        text = "세로 위치는 기둥 전체를 위/아래로, 가장자리 여백은 기둥을 화면 변에서 안쪽(+)·바깥쪽(−)으로",
        color = TextMuted,
        fontSize = 11.sp,
    )
    Text(
        text = "옮깁니다. 카메라 홀 자리는 홀을 기둥 안에서 위/아래로 옮기는 값이라, 홀이 그 자리에 남고 " +
            "기둥 몸통이 그만큼 움직입니다 — 홀이 카메라에 조금 못 미칠 때 이 슬라이더로 맞추세요(±40dp).",
        color = TextMuted,
        fontSize = 11.sp,
    )
    Text(
        text = "슬라이더를 끌거나 트랙을 눌러도 되고, 더 정확하게 맞출 때는 아래 −1/+1 버튼으로 1dp씩 옮기세요",
        color = TextMuted,
        fontSize = 11.sp,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MiniButton("이 각도 기본값으로", false, onClick = onReset)
    }
}

@Composable
private fun MiniButton(
    label: String,
    primary: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val base = modifier
        .clip(shape)
        .background(if (primary) Color.White else Color.White.copy(alpha = 0.08f))
    val styled = if (primary) base else base.border(1.dp, Color.White.copy(alpha = 0.10f), shape)
    Box(
        modifier = styled
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (primary) Color(0xFF0B0E14) else TextMain,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileTab(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) Accent.copy(alpha = 0.16f) else PanelBg2)
            .border(1.dp, if (active) Accent else Color.White.copy(alpha = 0.08f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) Color.White else TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SceneButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (active) Accent.copy(alpha = 0.18f) else PanelBg2)
            .border(1.dp, if (active) Accent else Color.White.copy(alpha = 0.08f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 10.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) Color.White else TextMain,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

// --------------------------------------------------------- 앱 서랍 / 전자 앨범

/** 설정 화면의 앱 서랍 칸 하나 — 아이콘·이름·삭제. */
@Composable
private fun DrawerShortcutCell(
    app: IslandAppShortcut,
    modifier: Modifier = Modifier,
    onRemove: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(PanelBg2)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShortcutIcon(app, size = 28.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            text = app.label,
            color = TextMain,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "삭제",
            color = Amber,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .padding(top = 2.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onRemove() },
        )
    }
}

/** 앨범 사진 한 장의 썸네일과 삭제 버튼. */
@Composable
private fun AlbumCell(photo: AlbumPhoto, onRemove: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(shape)
            .background(PanelBg2)
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape),
    ) {
        val thumb = photo.thumb
        if (thumb != null) {
            Image(
                bitmap = thumb.asImageBitmap(),
                contentDescription = "앨범 사진",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = "사진",
                color = TextMuted,
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(3.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onRemove() },
            contentAlignment = Alignment.Center,
        ) {
            Text("✕", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** 설치된 앱에서 앱 서랍 바로가기를 고르는 다이얼로그. 이름으로 검색할 수 있습니다. */
@Composable
private fun AppPickerDialog(
    apps: List<IslandAppShortcut>,
    loading: Boolean,
    selected: Set<String>,
    canAddMore: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelBg,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("닫기", color = Accent) }
        },
        title = {
            Text("앱 추가", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                if (!canAddMore) {
                    Text(
                        text = "앱 서랍은 ${AppDrawer.MAX}개까지입니다. 하나를 빼고 다시 골라 주세요.",
                        color = Amber,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("앱 이름 검색", fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                when {
                    loading -> Text("설치된 앱을 불러오는 중…", color = TextMuted, fontSize = 12.sp)
                    filtered.isEmpty() -> Text("찾는 앱이 없습니다.", color = TextMuted, fontSize = 12.sp)
                    else -> LazyColumn(Modifier.heightIn(max = 340.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val already = app.packageName in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !already && canAddMore) { onAdd(app.packageName) }
                                    .padding(vertical = 7.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShortcutIcon(app, size = 30.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = app.label,
                                    color = if (already) TextMuted else TextMain,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (already) "추가됨" else "+",
                                    color = if (already) TextMuted else Accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

/**
 * 제외 앱(실행 중 자동 숨김)을 여러 개 고르는 다이얼로그 (v1.5.0).
 *
 * 설치된 런처 앱 목록을 이름·패키지명으로 검색하고 체크박스로 선택한 뒤 `저장`을 누릅니다.
 */
@Composable
private fun ExcludedAppsDialog(
    apps: List<IslandAppShortcut>,
    loading: Boolean,
    initialSelected: Set<String>,
    onDismiss: () -> Unit,
    onSave: (Set<String>) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf(initialSelected) }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelBg,
        confirmButton = {
            TextButton(onClick = { onSave(picked) }) {
                Text("저장 (${picked.size})", color = Accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소", color = TextMuted) }
        },
        title = {
            Text("제외 앱 (실행 중 자동 숨김)", color = TextMain, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text(
                    "고른 앱이 화면에 있을 때 아일랜드를 숨깁니다. 여러 개를 고를 수 있고, 홈·다른 앱으로 가면 즉시 다시 보입니다",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("앱 이름·패키지명 검색", fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                when {
                    loading -> Text("설치된 앱을 불러오는 중…", color = TextMuted, fontSize = 12.sp)
                    filtered.isEmpty() -> Text("찾는 앱이 없습니다.", color = TextMuted, fontSize = 12.sp)
                    else -> LazyColumn(Modifier.heightIn(max = 340.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = app.packageName in picked
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        picked = if (checked) {
                                            picked - app.packageName
                                        } else {
                                            picked + app.packageName
                                        }
                                    }
                                    .padding(vertical = 3.dp, horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { now ->
                                        picked = if (now) {
                                            picked + app.packageName
                                        } else {
                                            picked - app.packageName
                                        }
                                    },
                                )
                                ShortcutIcon(app, size = 28.dp)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        color = TextMain,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = app.packageName,
                                        color = TextMuted,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

/** 앱 아이콘 하나. 아이콘을 못 읽으면 이름 첫 글자로 대신합니다. */
@Composable
private fun ShortcutIcon(app: IslandAppShortcut, size: Dp) {
    val shape = RoundedCornerShape(size * 0.28f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        val icon = app.icon
        if (icon != null) {
            Image(
                bitmap = icon.asImageBitmap(),
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = app.label.take(1),
                color = TextMain,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ------------------------------------------------------------ 상용구 · 메모

/** 상용구 편집 다이얼로그에 넘길 초안. [id] 가 null 이면 새로 추가하는 것입니다. */
private data class SnippetDraft(
    val id: String?,
    val title: String,
    val body: String,
)

/** 설정 앱에서 빠른 메모를 직접 추가할 때 쓰는 다이얼로그. */
@Composable
private fun MemoEditDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "빠른 메모 추가",
                color = TextMain,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("메모") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text) },
                enabled = text.isNotBlank(),
            ) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}

/** 설정 앱의 상용구 한 줄 — 제목·본문 미리보기 + 수정/삭제. */
@Composable
private fun SnippetManageRow(
    snippet: Snippet,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelBg2)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = snippet.title,
                color = TextMain,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            MiniButton("수정", false) { onEdit() }
            Spacer(Modifier.width(6.dp))
            MiniButton("삭제", false) { onRemove() }
        }
        Text(
            text = snippet.body,
            color = TextMuted,
            fontSize = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 설정 앱의 저장된 메모 한 줄 — 복사·삭제. */
@Composable
private fun MemoManageRow(
    memo: QuickMemo,
    onCopy: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(PanelBg2)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = memo.text,
            color = TextMain,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(6.dp))
        MiniButton("복사", false) { onCopy() }
        Spacer(Modifier.width(6.dp))
        MiniButton("삭제", false) { onRemove() }
    }
}

/** 상용구 추가·수정 다이얼로그. 본문이 비어 있으면 저장할 수 없습니다. */
@Composable
private fun SnippetEditDialog(
    draft: SnippetDraft,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by remember(draft) { mutableStateOf(draft.title) }
    var body by remember(draft) { mutableStateOf(draft.body) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (draft.id == null) "상용구 추가" else "상용구 수정",
                color = TextMain,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("제목") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("본문") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "제목을 비우면 본문 첫 줄이 제목이 됩니다.",
                    color = TextMuted,
                    fontSize = 11.sp,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title, body) },
                enabled = body.isNotBlank(),
            ) {
                Text("저장")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        },
    )
}
