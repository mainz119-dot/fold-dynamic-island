package com.example.foldisland.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.foldisland.CAMERA_GAP_OFFSET_LIMIT_DP
import com.example.foldisland.DrawerTab
import com.example.foldisland.CutoutSide
import com.example.foldisland.IslandAction
import com.example.foldisland.IslandAppShortcut
import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import com.example.foldisland.IslandUiState
import com.example.foldisland.LiveKind
import com.example.foldisland.PillOrientation
import com.example.foldisland.QuickMemo
import com.example.foldisland.Snippet
import com.example.foldisland.SoundMode
import com.example.foldisland.SystemStatus
import com.example.foldisland.clampCameraGapOffsetDp
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.delay

// 배경은 완전 불투명 리얼 블랙입니다. 뒤에 있는 상태바 시·아이콘·삼성 Now Bar 가
// 비쳐 보이지 않도록 alpha 를 주지 않습니다.
private val IslandBlack = Color(0xFF000000)
private val MutedText = Color(0xFF8B95AB)
private val Accent = Color(0xFF38BDF8)
private val Green = Color(0xFF34D399)
private val Amber = Color(0xFFFBBF24)
private val Violet = Color(0xFFA78BFA)

/** 원터치 빠른 답장 칩 문구. 오버레이 창은 키보드를 띄울 수 없어 자주 쓰는 네 가지로 답합니다. */
private val QuickReplies = listOf("응", "잠시만요", "확인했어요", "알겠어요")

/**
 * 시안 그대로의 다이나믹 아일랜드.
 * Idle(최소 알약) / Compact(음악·알림·타이머·충전·내비·블루투스) / Expanded 세 상태를 그립니다.
 *
 * 카드가 2개 이상이면 좌우로 밀어 다른 카드로 넘길 수 있고, 하단에 작은 점으로 위치를 보여 줍니다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IslandView(
    ui: IslandUiState,
    modifier: Modifier = Modifier,
    onToggleExpanded: () -> Unit = {},
    onAction: (IslandAction) -> Unit = {},
    onSwipe: (Int) -> Unit = {},
    onReply: (String) -> Unit = {},
    onNotificationAction: (Int) -> Unit = {},
    /** 아일랜드를 꾹 누르면 앱 서랍을 엽니다/닫습니다. */
    onLongPress: () -> Unit = {},
    /** 앱 서랍에서 고른 앱을 실행합니다. */
    onLaunchApp: (String) -> Unit = {},
    /** 앱 서랍을 닫습니다. */
    onCloseDrawer: () -> Unit = {},
    /** 미니 썸네일을 눌러 전자 앨범을 엽니다. */
    onOpenAlbum: () -> Unit = {},
    /** 전자 앨범에서 다음(+1)/이전(-1) 사진으로 넘깁니다. */
    onAlbumStep: (Int) -> Unit = {},
    /** 꾹 누른 패널의 위쪽 탭(앱 서랍 / 상용구·메모)을 바꿉니다. */
    onSelectDrawerTab: (DrawerTab) -> Unit = {},
    /** 상용구를 한 번 탭했을 때 — 본문을 클립보드로 복사합니다. */
    onCopySnippet: (String) -> Unit = {},
    /** 메모를 한 번 탭했을 때 — 내용을 클립보드로 복사합니다. */
    onCopyMemo: (String) -> Unit = {},
    /** '＋ 새 메모' — 입력창을 열고 키보드를 띄웁니다. */
    onNewMemo: () -> Unit = {},
    /** 기존 메모의 연필 — 입력창에 그 내용을 채워 엽니다. */
    onEditMemo: (String) -> Unit = {},
    /** 입력창의 '저장' — 새 메모면 추가, 수정이면 덮어씁니다. */
    onSaveMemo: (String) -> Unit = {},
    /** 입력창의 '취소'. */
    onCancelMemo: () -> Unit = {},
    /** 메모 옆 ✕ — 그 메모를 지웁니다. */
    onDeleteMemo: (String) -> Unit = {},
    /**
     * 오버레이 창이 알약과 정확히 겹치도록 **알약 크기(dp)** 와 **카메라 홀 중심 위치(dp)** 를 알려 줍니다.
     * 창 폭 동기화·X 위치 보정·컷아웃 정렬에 씁니다. (v1.3.2 → v1.3.4 에서 [IslandMetrics] 로 확장)
     */
    onIslandMetrics: ((IslandMetrics) -> Unit)? = null,
    /**
     * 분리형 미니 원(v1.3.8)을 탭했습니다 — 그 2순위 활동을 메인으로 올립니다.
     * 서비스는 이 카드를 고르고 확장 카드를 열어 바로 확인·조작할 수 있게 합니다.
     */
    onMiniTap: () -> Unit = {},
) {
    val scale = ui.scale.coerceIn(0.7f, 1.35f)
    // v1.3.7: 가로 길이만 늘이는 배율과 알약 안 카메라 홀 위치 보정(-40~+40dp).
    val widthScale = IslandWidth.clampWidthScale(ui.widthScale)
    // v1.5.2: 회전 각도별 `홀 자리` 보정 — 세로 기둥에서는 기둥 안 홀을 위/아래로 옮기는
    // 값으로, 가로 알약에서는 0° 홀 위치에 더해 좌우로 움직이는 값으로 씁니다.
    val rotationGapDp = ui.rotationGapOffsetDp
    val holeOffsetDp = clampCameraGapOffsetDp(
        ui.cameraGapOffsetDp + if (ui.landscape) rotationGapDp else 0,
    ).toFloat()
    val data = ui.data
    val idle = data.mode == IslandMode.IDLE
    val status = data.status
    // v1.3.5: 가로 회전으로 카메라 홀이 화면 옆면(LEFT/RIGHT)에 가면, 가로 알약을 90° 돌려 세운
    // 32dp 날씬 알약을 그 옆면에 붙입니다. v1.5.0 부터는 **펼친 메인 화면 가로모드**(컷아웃 또는 UDC 폴백)도
    // 서비스가 VERTICAL 로 내려 주므로 여기서 메인 화면을 막지 않습니다.
    val verticalMode = ui.pillOrientation == PillOrientation.VERTICAL
    // v1.4.1: 앱 서랍도 카드와 **같은 확장 경로**를 타야 하므로, 서랍이 열리면 세로 기둥 대신
    // 가로 카드(몸통)로 펼칩니다.
    val verticalPill = verticalMode && !ui.expanded && !ui.drawerOpen
    // v1.6.0: 세로 기둥의 마지막 실측 크기(dp: 폭, 높이) — 기둥을 탭해 펼칠 때 이 크기에서 카드로
    // 스프링으로 부풀어 오릅니다(가로모드 세로 기둥에도 같은 스프링 물리 적용).
    var verticalPillSize by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    // 시계·배터리 상태 알약(기본 ON). Idle 뿐 아니라 음악·알림·타이머·충전·내비 Compact 에서도
    // 알약 양쪽 끝에 시계(왼쪽)·배터리(오른쪽)가 그대로 유지됩니다.
    val idleStatus = idle && status != null
    val compactStatus = !idle && status != null
    val weather = status?.takeIf { it.hasWeather }
    // --- 가로 폭은 내용에 따라 달라집니다 (v1.3.2) ---------------------------------
    // Idle 도 Compact 와 같은 [좌 내용] — [카메라 홀 30dp] — [우 내용] 구조입니다.
    // v1.3.1 까지는 폭을 248~256dp 로 고정해 두어 가운데(카메라 홀 양옆)에 검은 빈 공간이 많이
    // 남았습니다. 이제 평소(Idle) 폭은 **실제로 그릴 글자를 글꼴 그대로 잰 폭** + 홀 30dp + 좌우 여백
    // 으로 계산해 홀 양옆에 딱 붙입니다(예: 날씨 없음 ~117dp, 날씨 ~151dp, 충전 ~164dp,
    // 전자 앨범 썸네일까지 있으면 ~187dp — v1.3.1 의 고정 248/256dp 보다 25% 가량 짧습니다).
    // 글자 폭을 그대로 재므로 `11°`·`100%` 처럼 자리수가 늘어도 잘리거나 `...` 되지 않습니다.
    val albumMode = data.mode == IslandMode.ALBUM
    val idleThumb = if (idle) data.photoThumb else null

    // ---------------------------------------------------- 분리형 미니 원 (v1.3.8 → v1.6.0)
    // 살아 있는 활동이 2개 이상이고, 알약이 접혀 있을 때만 2순위 활동을 옆에 따로 띄웁니다.
    // 확장 카드·앱 서랍·전자 앨범 확장 중에는 메인 알약이 그 자리를 쓰므로 띄우지 않습니다.
    val miniData = ui.secondary?.takeIf { MiniBubble.isEligible(it) }
    // v1.6.0: 미니 원 퇴장 — 2순위 활동이 끝나거나 메인으로 승격돼 데이터가 사라지면, 자리(간격+지름)를
    // 잠깐 지킨 채 스프링으로 작아지며 사라집니다. 자리를 바로 빼면 창(WRAP_CONTENT)이 그 순간 좁아져
    // 작아지는 원이 창 밖에서 잘려 보입니다. 확장 카드·서랍으로 빨려 들어갈 때는 곧바로 치웁니다.
    var heldMini by remember { mutableStateOf<IslandData?>(null) }
    LaunchedEffect(miniData) {
        if (miniData != null) {
            heldMini = miniData
        } else if (heldMini != null) {
            delay(IslandMotion.MINI_BUBBLE_EXIT_MS)
            heldMini = null
        }
    }
    // 확장 카드·서랍·앨범·세로 기둥으로 바뀌면 기다리지 않고 치웁니다(그 자리는 다른 몸통이 씁니다).
    LaunchedEffect(ui.expanded, ui.drawerOpen, albumMode, verticalPill) {
        if (ui.expanded || ui.drawerOpen || albumMode || verticalPill) heldMini = null
    }
    val miniSource = miniData ?: heldMini
    val miniLeaving = miniSource != null && miniData == null
    val miniVisible = miniSource != null && !ui.expanded && !ui.drawerOpen && !albumMode && !verticalPill
    // 알약 폭을 계산할 때 미니 원 자리(간격+지름)를 미리 빼 두어, 둘이 함께 화면에 들어갑니다.
    val miniReserveDp = if (miniVisible) MiniBubble.reserveDp(scale) else 0f

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // ------------------------------------------------- v1.5.5 홀 자리 실측
    // 알약 안 30dp 홀 자리가 **알약 가운데에서** 얼마나 벗어나는지를 그려진 배치에서 직접 잽니다.
    //
    // v1.5.4 까지는 글꼴·아이콘 폭을 따로 재어 그 차이의 절반만큼 창을 옮겼습니다. 추정값이 몇 dp만
    // 어긋나도 idle 알약의 홀이 그 절반만큼 옆으로 밀려 실제 카메라와 어긋났고(제보: "알림 없을 때가
    // 안 맞아"), 가로 길이를 바꾸면 폭만 변해도 홀이 따라 움직이는 것처럼 보였습니다.
    // 측정값은 폭과 무관한 값(내용 폭 차이)이라 가로 길이가 변해도 그대로이고, "가로 위치 X" 가
    // 곧 홀의 화면 자리가 됩니다.
    // v1.6.5: 알약 중심·홀 중심의 **절대 X(px)** 는 레이아웃 콜백에서만 기억하고(상태 아님),
    // 화면 계산에 쓰는 **홀 어긋남(offset)** 이 0.3dp 이상 바뀔 때만 상태를 갱신합니다.
    // 폭 스프링이 도는 동안 두 절대 좌표는 매 프레임 함께 움직이지만 그 차이는 그대로입니다 —
    // v1.6.4 까지는 이 콜백이 매 프레임 상태를 바꾸며 IslandView 를 다시 구성했습니다.
    val holeMeasure = remember { HoleMeasure() }
    var measuredHoleOffsetDp by remember { mutableFloatStateOf(Float.NaN) }
    val publishHoleOffset: (Float) -> Unit = { offsetDp -> measuredHoleOffsetDp = offsetDp }
    val onHoleCenterMeasured: (Float) -> Unit = { centerPx ->
        holeMeasure.setHoleCenter(centerPx, density, publishHoleOffset)
    }
    // ------------------------------------------------- v1.6.6 실제 내용 폭 실측 (잘림 방지)
    // [idleContentWidths] 는 글꼴 추정값이라 실제로 그린 내용(이모지 날씨·미니 아이콘·글자 자간 등)보다
    // 몇~수십 dp 작게 나올 수 있습니다. 그러면 `widthScale` 이 1 이하여도 알약이 실제 내용보다 좁아져
    // 커버 화면에서 `17:47 + 무음 + 와이파이 꺼짐` 의 오른쪽 아이콘이 카메라 홀 자리에 걸리거나
    // 오른쪽 배터리 % 가 잘렸습니다(실기기 제보). [IdleStatusCompact] 가 **실제로 배치한** 왼쪽·오른쪽
    // 내용 폭(dp)을 레이아웃 단계에서 알려 주면, 알약 폭과 홀 자리 계산은 이 실측값을 씁니다.
    // 추정값은 첫 프레임(실측 오기 전)에만 쓰입니다.
    var idleNaturalWidths by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    val reportIdleContentWidths: (Float, Float) -> Unit = { leftDp, rightDp ->
        val prev = idleNaturalWidths
        if (prev == null || abs(prev.first - leftDp) > 0.5f || abs(prev.second - rightDp) > 0.5f) {
            idleNaturalWidths = leftDp to rightDp
        }
    }
    val idleContentWidths = remember(
        idle,
        status?.clock,
        status?.weatherText,
        status?.batteryPercent,
        status?.charging,
        status?.needsSoundIcon,
        status?.needsConnectionIcon,
        idleThumb != null,
        scale,
        density,
    ) {
        val snapshot = status
        if (snapshot == null || !idle) 0f to 0f
        else measureIdleContentWidths(textMeasurer, density, snapshot, scale, idleThumb != null)
    }
    // 실측한 내용 폭이 있으면 그 값을 씁니다 — 글꼴 추정 오차로 알약이 내용보다 좁아지지 않게.
    val measuredIdleWidths = idleNaturalWidths?.takeIf { idleStatus }
    val idleLeftDp = measuredIdleWidths?.first ?: idleContentWidths.first
    val idleRightDp = measuredIdleWidths?.second ?: idleContentWidths.second
    // ------------------------------------------------- v1.5.5 가로 길이가 홀을 건드리지 않게
    // 홀 중심이 알약 가운데에서 벗어난 거리(dp) — 내용 폭 차이 + 사용자가 고른 `가로 위치 X`.
    // 폭과 무관한 값이라, 가로 길이를 바꿔도 홀은 화면에서 제자리에 남습니다.
    val estimatedHoleOffsetDp = when {
        idleStatus -> IslandWidth.gapOffsetDp(
            idleLeftDp,
            idleRightDp,
            scale,
            holeOffsetDp,
        )
        compactStatus -> IslandWidth.gapOffsetDp(0f, 0f, scale, holeOffsetDp)
        else -> 0f
    }
    // 실측값이 있으면 그 값을 씁니다 — 글꼴 측정 오차로 생기던 1~5dp 어긋남이 사라집니다.
    // 다만 화면이 idle→알림으로 바뀌는 첫 프레임에는 지난 배치의 값이 남아 있을 수 있으므로,
    // 추정값에서 크게 벗어난 값(예: 다른 모드의 배치)은 버리고 추정값을 씁니다.
    val measuredHoleUsable = abs(measuredHoleOffsetDp - estimatedHoleOffsetDp) <= HOLE_MEASURE_TOLERANCE_DP
    val pillHoleOffsetDp = if (measuredHoleUsable) measuredHoleOffsetDp else estimatedHoleOffsetDp
    // 알약이 화면 밖으로 나가면 시스템이 창을 밀어 넣으며 **홀까지 밀립니다** (v1.5.4 제보:
    // "가로 길이랑 가로 위치가 같이 조절돼"). 그래서 창 이동을 줄이는 대신 **폭을 여기서 멈춥니다**.
    // 창의 x = X 보정 − 홀 어긋남 입니다.
    val windowFitXDp = ui.offsetX - pillHoleOffsetDp
    val fitMaxWidthDp = IslandWidth.maxPillWidthForHoleDp(
        screenWidthDp = ui.screenWidthDp,
        windowXDp = windowFitXDp,
    ).dp
    val idleWidth = if (!idleStatus) {
        // 시계·배터리 알약을 끈 경우: 점(또는 전자 앨범 썸네일)만 있는 아주 작은 알약.
        minOf(
            (if (idleThumb != null) 56.dp else 96.dp) * scale,
            (ui.screenWidthDp - 16).coerceAtLeast(96).dp,
        )
    } else {
        minOf(
            IslandWidth.idleWidthDp(
                leftContentDp = idleLeftDp,
                rightContentDp = idleRightDp,
                scale = scale,
                screenWidthDp = ui.screenWidthDp,
                widthScale = widthScale,
                manualGapDp = holeOffsetDp,
                reserveDp = miniReserveDp,
            ).dp,
            fitMaxWidthDp,
        )
    }
    val idleHeight = if (idleStatus) 32.dp * scale else 30.dp * scale
    // 컴팩트(음악·알림·타이머·충전·내비·블루투스): 시계·배터리를 양쪽 끝에 고정하고 가운데 30dp(카메라 홀)를 비웁니다.
    // 폭은 내용(제목·보낸 사람·안내 문구) 글자 수에 따라 240→296dp 로 늘어납니다.
    val compactMaxWidth = (ui.screenWidthDp - 24).coerceAtLeast(240).dp
    val compactWidth = if (compactStatus) {
        minOf(
            IslandWidth.compactWidthDp(
                contentChars = IslandWidth.compactContentChars(data),
                scale = scale,
                screenWidthDp = ui.screenWidthDp,
                widthScale = widthScale,
                manualGapDp = holeOffsetDp,
                reserveDp = miniReserveDp,
            ).dp,
            fitMaxWidthDp,
        )
    } else {
        minOf(220.dp * scale * widthScale, compactMaxWidth, fitMaxWidthDp)
    }
    val compactHeight = 36.dp * scale
    // ------------------------------------------------- v1.6.6 펼침 카드 크기 조절
    // 펼친 카드의 가로·세로 크기입니다. v1.6.5 까지는 `min(376dp × scale, 화면폭 − 16dp)` 가로와
    // 카드 종류별 기본 높이(208~242dp + 답장 칩 34dp) × scale 세로로 고정이었습니다. v1.6.6 부터는
    // 설정의 `펼침 가로 크기`·`펼침 세로 크기` 배율(0.75×~1.35×, 기본 1.00×)을 각각 곱하고,
    // 화면 밖으로 나가지 않도록 `화면폭·화면높이 − 16dp` 로 자릅니다([ExpandedSize.box]).
    // 기본 1.00× 는 v1.6.5 와 정확히 같은 크기입니다.
    val expandedBaseHeightDp = when {
        // 전자 앨범은 사진이 알약을 꽉 채우도록 조금 더 넓은 확장 크기를 씁니다.
        albumMode -> 242f
        idleStatus -> if (weather != null) 236f else 212f
        compactStatus -> 240f
        else -> 208f
    }
    // 답장 칩 줄이 하나 더 붙는 알림은 그만큼 높입니다.
    val replyExtraDp = if (data.mode == IslandMode.NOTIFICATION && data.actions.any { it.isReply }) 34f else 0f
    val expandedBox = ExpandedSize.box(
        baseWidthDp = ExpandedSize.BASE_WIDTH_DP,
        baseHeightDp = expandedBaseHeightDp + replyExtraDp,
        scale = scale,
        widthFactor = ui.expandWidthScale,
        heightFactor = ui.expandHeightScale,
        screenWidthDp = ui.screenWidthDp,
        screenHeightDp = ui.screenHeightDp,
    )
    val expandedWidth = expandedBox.widthDp.dp
    val expandedHeight = expandedBox.heightDp.dp
    // v1.6.6: 펼친 내용(글자·아이콘·여백)의 배율 — 사용자가 **줄인 비율만큼만** 비례해 줄입니다.
    // 기본 1.00× 이면 v1.6.5 와 같은 `scale` 그대로이고, 키울 때는 내용은 그대로 두고 카드 여백이
    // 넓어집니다. 줄여도 내용이 함께 작아져 글자가 겹치거나 잘리지 않습니다.
    val expandedContentScale = expandedBox.contentScale

    // Idle 알약은 좌우 내용 폭이 달라서 카메라 홀 자리가 알약 가운데가 아닙니다.
    // 이만큼 옮겨 주면 30dp 홀이 실제 카메라 홀에 정확히 앉습니다(펼친 화면은 0).
    // v1.3.7: 사용자가 고른 `카메라 홀 위치`(holeOffsetDp)도 함께 반영해, 홀을 알약 안에서 옮기면
    // 창이 그만큼 반대로 움직여 홀이 계속 실제 카메라 홀 위에 앉습니다(알약 몸통만 좌우로 이동).
    // 세로 기둥(v1.3.6)은 홀이 기둥 가로 가운데에 있으므로 보정이 필요 없습니다.
    val gapShift = when {
        // 펼친 카드·세로 기둥·(가로 회전에서 열린)서랍은 홀 보정이 필요 없습니다.
        ui.expanded || verticalPill || (verticalMode && ui.drawerOpen) -> 0f
        // v1.5.5: 창 이동을 **자르지 않습니다**. 자르면 홀이 실제 카메라에서 함께 밀려
        // "가로 길이를 바꾸면 가로 위치(홀)도 같이 움직이는" 증상이 났습니다. 창이 화면을 넘지 않게는
        // 위에서 알약 폭([fitMaxWidthDp])을 줄여 막습니다.
        idleStatus || compactStatus -> -pillHoleOffsetDp
        // 점(또는 미니 사진)만 있는 알약은 홀 자리를 비우지 않으므로 보정하지 않습니다.
        else -> 0f
    }
    // v1.3.9: 앱 서랍이 열려도 창은 **알약의 홀 자리에 그대로** 둡니다. 서랍은 알약과 같은 중심을
    // 쓰므로 창이 넓어지는 만큼 좌우로 함께 자라고, 알약은 한 픽셀도 움직이지 않습니다.
    // (v1.3.8 까지는 열리는 순간 이 값을 gapShift→0 으로 바꿔 창을 260ms 동안 미끄러뜨려,
    //  알약이 좌우로 흔들렸습니다 — [IslandMotion] 주석 참고)
    val windowGapShift = gapShift

    // ------------------------------------------- 몸통 크기: 알약 · 카드 · 서랍 공통 (v1.4.1)
    // v1.4.1 의 핵심: 앱 서랍을 **알약 아래 별도 패널**로 붙이지 않고, 알림 카드처럼 **이 알약 몸통
    // 하나**가 서랍 크기까지 자라게 했습니다. 그래서 창(서피스) 크기가 바뀌는 경로가 카드와
    // 완전히 같고, 서랍만을 위한 두 번째 높이 애니메이션(예전 `expandVertically`)이 없습니다.
    // 접힌 알약의 폭·높이 — 몸통이 자라기 시작하는 크기입니다.
    val pillWidthDpNow: Dp = when {
        verticalPill -> VerticalPill.widthDp(data, scale, ui.screenWidthDp).dp
        idle -> idleWidth
        else -> compactWidth
    }
    val pillHeightDpNow: Dp = if (idle) idleHeight else compactHeight
    // 서랍 **내용**의 실제 높이(dp). 열 때 내용을 재서(`onGloballyPositioned`) 알려 주고, 몸통 높이는
    // 그 값까지 카드와 같은 스프링으로 자랍니다. 닫혀 있을 때는 마지막 값을 기억해 두어 다음에 열 때
    // 첫 프레임부터 정확한 높이로 출발합니다(재는 프레임만큼 늦게 자라 튀지 않습니다).
    var drawerContentHeight by remember { mutableStateOf(0.dp) }
    // 서랍이 닫히면 잰 값을 버립니다 — 배율·탭·목록이 바뀐 뒤에 옛 높이로 한 번 자랐다 돌아오는 일이
    // 없게. (다음에 열 때 그 프레임에 다시 재므로 보이지 않습니다.)
    LaunchedEffect(ui.drawerOpen) {
        if (!ui.drawerOpen) drawerContentHeight = 0.dp
    }
    // 다 열린 서랍의 폭 — 알약 중심을 그대로 써서 알약 아래 가운데에서 좌우로 함께 자랍니다.
    val drawerFullWidth = IslandMotion.drawerFullWidthDp(
        scale = scale,
        screenWidthDp = ui.screenWidthDp,
        // 홀이 앉는 화면 X = 화면 가운데 + 사용자가 고른 X 보정이고, 알약 중심은 그보다 gapShift 만큼
        // 오른쪽입니다. 옆면 세로 기둥과 가로 회전에서 열린 서랍은 화면 가운데를 기준으로 둡니다
        // (안쪽으로만 자라 화면 밖으로 나가지 않음).
        pillCenterXOnScreenDp = if (verticalMode) {
            ui.screenWidthDp / 2f
        } else {
            ui.screenWidthDp / 2f + ui.offsetX + windowGapShift
        },
    ).dp
    // 서랍이 열렸을 때의 몸통 높이 — 내용 높이(위쪽 홀 자리 여백 포함) 그대로, 아직 잰 적이 없으면
    // 알약 높이에 머뭅니다. 다음 프레임에 내용이 재지면 그 값으로 스프링이 **이어서** 자랍니다.
    val drawerBodyHeight: Dp = IslandMotion.drawerBodyHeightDp(
        pillHeightDp = pillHeightDpNow.value,
        contentHeightDp = drawerContentHeight.value,
    ).dp
    val targetWidth = when {
        ui.drawerOpen -> drawerFullWidth
        ui.expanded -> expandedWidth
        idle -> idleWidth
        else -> compactWidth
    }
    val targetHeight = when {
        ui.drawerOpen -> drawerBodyHeight
        ui.expanded -> expandedHeight
        idle -> idleHeight
        else -> compactHeight
    }
    // v1.3.8: 미니 원은 알약 옆에 붙어 창 내용을 넓힙니다. 알약의 30dp 홀은 그대로 두고
    // 원만 오른쪽(자리가 없으면 왼쪽)으로 나가도록 창 보정값을 다시 계산합니다.
    val miniLayout = if (miniVisible) {
        val pillWidthNow = if (idle) idleWidth.value else compactWidth.value
        MiniBubble.horizontalLayout(
            pillWidthDp = pillWidthNow,
            holeCenterInPillDp = pillWidthNow / 2f - gapShift,
            scale = scale,
            screenWidthDp = ui.screenWidthDp,
            offsetXDp = ui.offsetX.toFloat(),
        )
    } else {
        null
    }
    val targetRadius = when {
        // 서랍은 카드와 같은 경로로 자라고 곡률만 22dp 로 맞춥니다.
        ui.drawerOpen -> IslandMotion.DRAWER_CORNER_RADIUS_DP.dp * scale
        ui.expanded -> 26.dp * scale
        idle -> if (idleStatus) 16.dp * scale else 15.dp * scale
        else -> 18.dp * scale
    }

    // ------------------------------------- v1.6.1 몸통 스프링 (펼침·접힘 분리, iOS식 바운스)
    // 목표 크기는 그대로 [targetWidth]·[targetHeight]·[targetRadius] 이지만,
    // **커지는 방향**이면 펼침 스프링(0.55/250 — 한 번 12.6% 넘었다 앉음), **작아지는 방향**이면
    // 접힘 스프링(0.60/300 — 9.5% 스냅-바운스)을 씁니다. `animateDpAsState` 대신 [Animatable] 을
    // 쓰는 이유는 전환 방향을 직접 골라야 하고, 오버슈트로 창이 화면 밖에 잘리지 않도록
    // **표시 크기만** 안전 한계로 잘라야 하기 때문입니다([IslandMotion.displaySizeDp]).
    // 창에 알려 주는 값은 지금처럼 **목표값**이라 애니메이션 중 서비스가 창을 다시 잡지 않습니다.
    val widthAnim = remember { Animatable(targetWidth, Dp.VectorConverter) }
    val heightAnim = remember { Animatable(targetHeight, Dp.VectorConverter) }
    val radiusAnim = remember { Animatable(targetRadius, Dp.VectorConverter) }
    // 지금 스프링이 접히는 중(작아지는 중)인지 — 이펙트가 시작되기 전 프레임까지 맞게 봅니다.
    var widthCollapsing by remember { mutableStateOf(false) }
    var heightCollapsing by remember { mutableStateOf(false) }
    // v1.6.1: 접힘이 시작된 크기(dp) — 스케일 탄성 계산에 씁니다([IslandMotion.collapseBounceScale]).
    var widthCollapseFrom by remember { mutableFloatStateOf(Float.NaN) }
    var heightCollapseFrom by remember { mutableFloatStateOf(Float.NaN) }
    LaunchedEffect(targetWidth, verticalPill) {
        if (verticalPill || targetWidth.value <= 0f) return@LaunchedEffect
        val from = widthAnim.value.value
        val expanding = targetWidth >= widthAnim.targetValue
        widthCollapsing = !expanding
        if (!expanding) widthCollapseFrom = from
        val spec = IslandMotion.specFor(expanding)
        widthAnim.animateTo(targetWidth, spring(dampingRatio = spec.dampingRatio, stiffness = spec.stiffness))
    }
    LaunchedEffect(targetHeight, verticalPill) {
        if (verticalPill || targetHeight.value <= 0f) return@LaunchedEffect
        val from = heightAnim.value.value
        val expanding = targetHeight >= heightAnim.targetValue
        heightCollapsing = !expanding
        if (!expanding) heightCollapseFrom = from
        val spec = IslandMotion.specFor(expanding)
        heightAnim.animateTo(targetHeight, spring(dampingRatio = spec.dampingRatio, stiffness = spec.stiffness))
    }
    LaunchedEffect(targetRadius, verticalPill) {
        if (verticalPill) return@LaunchedEffect
        val spec = IslandMotion.specFor(expanding = targetRadius >= radiusAnim.targetValue)
        radiusAnim.animateTo(targetRadius, spring(dampingRatio = spec.dampingRatio, stiffness = spec.stiffness))
    }
    // v1.6.0: 세로 기둥이 떠 있는 동안에는 가로 몸통 스프링 값을 기둥의 실제 크기(폭 × 높이)로 맞춰
    // 둡니다. 그래서 기둥을 탭해 펼치면 그 크기에서 알림 카드로 **스프링으로 부풀어** 오릅니다.
    LaunchedEffect(verticalPill, verticalPillSize) {
        if (!verticalPill) return@LaunchedEffect
        val (pillWidth, pillHeight) = verticalPillSize ?: return@LaunchedEffect
        if (pillWidth <= 0f || pillHeight <= 0f) return@LaunchedEffect
        widthAnim.snapTo(pillWidth.dp)
        heightAnim.snapTo(pillHeight.dp)
        radiusAnim.snapTo((pillWidth / 2f).dp)
    }
    // 표시 크기 — 스프링 값에 클램프를 씌워 화면 밖 잘림(펼침 오버슈트)과 알약보다 작아짐(접힘
    // 언더슈트)을 막습니다. 목표값 자체는 언제나 보존합니다.
    val widthIsCollapsing = if (targetWidth != widthAnim.targetValue) {
        targetWidth < widthAnim.targetValue
    } else {
        widthCollapsing
    }
    val heightIsCollapsing = if (targetHeight != heightAnim.targetValue) {
        targetHeight < heightAnim.targetValue
    } else {
        heightCollapsing
    }
    // 펼침 오버슈트가 화면 밖으로 나가지 않을 최대 폭 — 서비스가 놓는 창 위치와 같은 규칙으로 봅니다.
    val widthCeilDp: Float = if (verticalMode) {
        // 옆면 세로 기둥 모드: 창이 화면 변에서 cutoutInset 만큼 안쪽에 붙어 그쪽으로는 자라지 않습니다.
        (ui.screenWidthDp - ui.cutoutInsetDp - 2f * IslandMotion.OVERSHOOT_EDGE_DP)
            .coerceAtLeast(targetWidth.value)
    } else {
        val windowXDp = if (ui.expanded) {
            IslandMotion.expandedWindowXDp(ui.screenWidthDp, ui.offsetX, targetWidth.value)
        } else {
            // 알약·서랍: 창 중심이 홀 자리(가로 위치 X + 홀 보정)에 그대로 있습니다.
            ui.offsetX + windowGapShift
        }
        IslandMotion.overshootMaxWidthDp(ui.screenWidthDp, windowXDp).coerceAtLeast(targetWidth.value)
    }
    val heightCeilDp: Float = (ui.screenHeightDp - 2f * IslandMotion.OVERSHOOT_EDGE_DP)
        .coerceAtLeast(targetHeight.value)
    // --------------------------------------------------- v1.6.5 지연 읽기(재구성 제거)
    // [핵심] 스프링 값(widthAnim·heightAnim·radiusAnim)은 **여기(컴포지션)에서 읽지 않습니다**.
    // v1.6.4 까지 `widthAnim.value` 를 컴포지션에서 읽어 화면 크기를 만들었기 때문에 스프링이 도는
    // 매 프레임 IslandView 전체(접힌 알약·카드·서랍·무지개 테두리·측정 콜백까지)가 재구성되었습니다.
    // v1.6.5 부터 스프링 값은 아래 세 곳에서만 읽습니다 — v1.6.3 의 안전한 부분만 옮기고
    // 창 크기·위치 계산은 v1.6.4 그대로입니다:
    //   1) 몸통 크기 — `Modifier.layout` 의 측정 람다([islandBodySize], 재구성 없음)
    //   2) 접힘 스케일 탄성·모서리 클립 — `graphicsLayer` 블록([islandBodyLayer], 레이어만 갱신)
    //   3) 배경·테두리 — 그리기 람다([islandBodyChrome], 그림만 다시)
    // v1.6.1: 접힘 끝자락의 스케일 탄성 — 표시 크기의 스쿼시 하한(가로 3dp·세로 2dp)에 막혀
    // 보이지 않던 접힘 바운스(9.5%)를 몸통 전체 스케일 1 → 0.95 → 1 로 옮겨 통통 튀게 합니다.
    // 내용·테두리도 같은 비율로 줄었다 돌아와 잘리지 않습니다. 폭·높이 중 더 접힌 축을 따릅니다.
    val collapseSpec = IslandMotion.specFor(expanding = false)

    // 창(오버레이)이 알약·카드·서랍을 함께 정확히 감싸도록 크기·홀 중심을 알려 줍니다.
    //
    // 창에 알려 주는 값은 **목표 크기**(스프링 중간값이 아님)입니다. 알림 카드와 똑같이 목표값만
    // 알려 주어, 자라는 동안 서비스가 창을 다시 잡지 않습니다(v1.4.0 부터, v1.4.1 에서 서랍도 같은 경로).
    LaunchedEffect(targetWidth, targetHeight, windowGapShift, verticalPill, miniLayout) {
        if (!verticalPill && targetWidth.value > 0f) {
            if (miniLayout != null) {
                // 미니 원이 붙으면 창은 알약 + 간격 + 원 만큼 넓어집니다. 홀 중심은 그 안에서
                // 알약 쪽에 있고, 넓어진 만큼 창을 옮겨 홀은 화면 제자리에 남깁니다.
                onIslandMetrics?.invoke(
                    IslandMetrics(
                        widthDp = miniLayout.contentWidthDp,
                        heightDp = targetHeight.value,
                        gapCenterXDp = miniLayout.holeCenterXDp,
                        gapCenterYDp = targetHeight.value / 2f,
                        windowShiftDp = miniLayout.windowShiftDp,
                    )
                )
            } else {
                // 창 내용은 지금 그리는 몸통(알약·카드·서랍)의 목표 폭이고, 30dp 홀은 그 안의
                // 알약 가운데 자리입니다. 창 보정값(windowShift)은 서랍이 열려도 **닫혀 있을 때와
                // 같은 값**이라 창이 따로 움직이지 않습니다 — 알약이 제자리에 남는 이유입니다.
                val box = IslandMotion.drawerBox(
                    pillWidthDp = targetWidth.value,
                    drawerWidthDp = targetWidth.value,
                    gapShiftDp = windowGapShift,
                )
                onIslandMetrics?.invoke(
                    IslandMetrics(
                        widthDp = box.contentWidthDp,
                        heightDp = targetHeight.value,
                        gapCenterXDp = box.holeCenterXDp,
                        gapCenterYDp = targetHeight.value / 2f,
                        windowShiftDp = box.windowShiftDp,
                    )
                )
            }
        }
    }

    val swipeThreshold = with(LocalDensity.current) { 26.dp.toPx() }

    Column(
        modifier = modifier,
        // 세로 기둥은 화면 옆면에 붙고(LEFT=왼쪽, RIGHT=오른쪽), 확장 카드·서랍은 화면 안쪽으로 펼쳐집니다.
        horizontalAlignment = when {
            !verticalMode -> Alignment.CenterHorizontally
            ui.cutoutSide == CutoutSide.RIGHT -> Alignment.End
            else -> Alignment.Start
        },
    ) {
    if (verticalPill) {
        // v1.3.6: 옆면에는 글자를 세워 한 글자씩 내려쓰는 정방향 세로 기둥(34/36dp)을 씁니다.
        // 회전(90°)은 쓰지 않습니다 — 글자가 누우면 읽기 어렵다는 피드백을 반영했습니다.
        VerticalIslandPill(
            ui = ui,
            data = data,
            scale = scale,
            swipeThreshold = swipeThreshold,
            onToggleExpanded = onToggleExpanded,
            onLongPress = onLongPress,
            onSwipe = onSwipe,
            onAlbumStep = onAlbumStep,
            onOpenAlbum = onOpenAlbum,
            onMetrics = onIslandMetrics,
            // v1.6.0: 실측한 기둥 크기(dp)를 알려 줍니다 — 기둥에서 카드로 펼칠 때 출발 크기.
            onPillSize = { pillW, pillH ->
                val prev = verticalPillSize
                if (prev == null || abs(prev.first - pillW) > 0.5f || abs(prev.second - pillH) > 0.5f) {
                    verticalPillSize = pillW to pillH
                }
            },
            // v1.5.2: 세로(0°) 홀 값과 따로 저장된 `회전 각도별 홀 자리` — 기둥 안에서 홀을 옮깁니다.
            holeShiftDp = rotationGapDp.toFloat(),
            // 옆면 기둥에서는 미니 원이 기둥 **아래**에 붙습니다(v1.3.8).
            mini = miniData?.takeIf { !albumMode },
            onMiniTap = onMiniTap,
        )
    } else {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (miniLayout != null && miniLayout.side == MiniBubbleSide.LEFT) {
            MiniBubbleSlot(
                data = miniSource ?: data,
                layout = miniLayout,
                scale = scale,
                leaving = miniLeaving,
                onTap = onMiniTap,
            )
        }
    Box(
        modifier = Modifier
            // v1.6.5: 몸통 크기·모서리 곡률·접힘 스케일 탄성은 **그리는 순간** 읽습니다 —
            // 스프링이 매 프레임 바뀌어도 IslandView 전체가 재구성되지 않습니다.
            //   [islandBodySize]   측정(레이아웃) 단계에서 표시 크기 결정
            //   [islandBodyLayer]  레이어 단계에서 모서리 클립·접힘 스케일 탄성(1 → 0.95 → 1)
            //   [islandBodyChrome] 그리기 단계에서 배경(검정)·테두리(흰색 10%)
            // v1.3.9: 알약은 언제나 창의 가운데에 그립니다. 앱 서랍이 열려도 창 보정값이
            // 그대로라 알약이 좌우로 움직이지 않습니다(v1.3.8 까지는 여기서 알약만 홀 쪽으로
            // offset 을 주어 열리는 순간 튀었습니다).
            .islandBodySize(
                widthAnim = widthAnim,
                heightAnim = heightAnim,
                targetWidthDp = targetWidth.value,
                targetHeightDp = targetHeight.value,
                widthCollapsing = widthIsCollapsing,
                heightCollapsing = heightIsCollapsing,
                maxWidthDp = widthCeilDp,
                maxHeightDp = heightCeilDp,
                squashWidthDp = IslandMotion.COLLAPSE_SQUASH_WIDTH_DP * scale,
                squashHeightDp = IslandMotion.COLLAPSE_SQUASH_HEIGHT_DP * scale,
            )
            .islandBodyLayer(
                widthAnim = widthAnim,
                heightAnim = heightAnim,
                radiusAnim = radiusAnim,
                targetWidthDp = targetWidth.value,
                targetHeightDp = targetHeight.value,
                widthCollapsing = widthIsCollapsing,
                heightCollapsing = heightIsCollapsing,
                widthCollapseFrom = widthCollapseFrom,
                heightCollapseFrom = heightCollapseFrom,
                collapseOvershoot = collapseSpec.overshootFraction,
            )
            .islandBodyChrome(radiusAnim = radiusAnim)
            // 좌우 스와이프: 왼쪽으로 밀면 다음 카드(앨범은 다음 사진), 오른쪽으로 밀면 이전.
            // 카드가 하나뿐인 일반 카드는 제스처를 달지 않아 탭(확장)만 남습니다.
            // 앱 서랍이 열려 있을 때는 알약을 밀어 카드를 넘기지 않습니다(서랍 조작만).
            .pointerInput(ui.itemCount, data.mode, ui.drawerOpen) {
                if (ui.drawerOpen) return@pointerInput
                val stepAlbum = data.mode == IslandMode.ALBUM
                if (!stepAlbum && ui.itemCount < 2) return@pointerInput
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onHorizontalDrag = { _, dragAmount -> total += dragAmount },
                    onDragEnd = {
                        when {
                            total <= -swipeThreshold -> if (stepAlbum) onAlbumStep(1) else onSwipe(1)
                            total >= swipeThreshold -> if (stepAlbum) onAlbumStep(-1) else onSwipe(-1)
                        }
                    },
                    onDragCancel = { total = 0f },
                )
            }
            // 짧게 누르면 확장, 길게 누르면 앱 서랍 리스트가 아래로 펼쳐집니다.
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    when {
                        // 서랍이 열려 있을 때 빈 곳을 탭해도 닫히지 않습니다 — 닫기는 ✕·탭 칩·
                        // 항목 선택으로만 합니다(서랍 안을 만지다 실수로 닫히던 일을 막습니다).
                        ui.drawerOpen -> Unit
                        albumMode && !ui.expanded -> onOpenAlbum()
                        albumMode -> Unit
                        else -> onToggleExpanded()
                    }
                },
                onLongClick = { onLongPress() },
            ),
    ) {
        // 유리처럼 살짝 빛나는 상단 하이라이트는 넣지 않습니다.
        // 완전 불투명 리얼 블랙을 유지해야 뒤의 상태바·Now Bar 가 비치지 않습니다.

        // 접힌 알약 내용. v1.4.1: 몸통이 카드·서랍으로 커지는 동안에도 이 내용은 **알약 높이**만큼만
        // 위쪽 가운데에 남습니다(몸통을 따라 세로로 늘어나면 시계·배터리가 흘러내려 보입니다).
        // 폭은 몸통 폭을 그대로 따라가되(idle↔compact·카드 접힘), 서랍이 열려 있을 때만 알약 폭에
        // 머뭍니다 — 사라지는 동안 시계·배터리가 양 끝으로 늘어나지 않습니다.
        // v1.6.5: 폭은 측정 람다([islandCollapsedPillBox])에서 스프링 값을 읽어 정합니다.
        androidx.compose.animation.AnimatedVisibility(
            visible = !ui.expanded && !ui.drawerOpen,
            enter = fadeIn(tween(IslandMotion.COLLAPSED_FADE_IN_MS)),
            exit = fadeOut(tween(IslandMotion.COLLAPSED_FADE_OUT_MS)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Box(
                Modifier
                    .islandCollapsedPillBox(
                        widthAnim = widthAnim,
                        lockedWidthDp = if (ui.drawerOpen) pillWidthDpNow.value else null,
                        targetWidthDp = targetWidth.value,
                        widthCollapsing = widthIsCollapsing,
                        maxWidthDp = widthCeilDp,
                        squashWidthDp = IslandMotion.COLLAPSE_SQUASH_WIDTH_DP * scale,
                        heightDp = pillHeightDpNow.value,
                    )
                    // v1.5.5: 홀 실측의 기준점 — 알약 가운데(창 안 알약 중심)를 기억해 둡니다.
                    // v1.6.5: 절대 X 는 상태가 아니라 [HoleMeasure] 에만 기억합니다(매 프레임 재구성 방지).
                    .onGloballyPositioned { coords ->
                        val center = coords.positionInRoot().x + coords.size.width / 2f
                        holeMeasure.setPillCenter(center, density, publishHoleOffset)
                    }
            ) {
                CollapsedPillContent(
                    ui = ui,
                    data = data,
                    scale = scale,
                    idle = idle,
                    idleStatus = idleStatus,
                    holeOffsetDp = holeOffsetDp,
                    onHoleCenterMeasured = onHoleCenterMeasured,
                    onIdleContentWidthsMeasured = reportIdleContentWidths,
                    onOpenAlbum = onOpenAlbum,
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = ui.expanded,
            enter = fadeIn(
                tween(
                    IslandMotion.CONTENT_FADE_IN_MS,
                    delayMillis = IslandMotion.CONTENT_FADE_IN_DELAY_MS,
                )
            ),
            exit = fadeOut(tween(IslandMotion.CONTENT_FADE_OUT_MS)),
            modifier = Modifier.fillMaxSize(),
        ) {
            // v1.6.5: 내용은 **펼친 최종 크기**로 한 번만 배치하고 몸통 밖은 클립해 보여 줍니다.
            // 몸통이 스프링으로 자라는 동안 매 프레임 폭·높이가 바뀌며 글자 줄바꿈이 다시 계산되던
            // 리플로우(끊김의 큰 원인)가 사라집니다 — 앱 서랍과 같은 방식입니다.
            Box(Modifier.islandFixedContentBox(expandedWidth.value, expandedHeight.value)) {
                Box(Modifier.fillMaxSize()) {
                    val expandedStatus = data.status
                    if (albumMode) {
                        // 전자 앨범: 사진이 알약을 꽉 채우고, 10초마다 다음 사진으로 넘어갑니다.
                        AlbumExpanded(
                            data = data,
                            scale = expandedContentScale,
                            onStep = onAlbumStep,
                            onClose = { onAction(IslandAction.CLOSE) },
                        )
                    } else if (idleStatus && expandedStatus != null) {
                        IdleStatusExpanded(expandedStatus, expandedContentScale, onAction)
                    } else {
                        ExpandedContent(data, expandedContentScale, onAction, onReply, onNotificationAction)
                    }
                    if (!albumMode && ui.itemCount >= 2) {
                        PageDots(
                            count = ui.itemCount,
                            index = ui.activeIndex,
                            scale = expandedContentScale,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 7.dp * expandedContentScale),
                        )
                    }
                }
            }
        }

        // v1.4.1: 꾹 눌러 연 앱 서랍도 **알림 카드와 같은 경로**로 이 몸통 안에서 열립니다.
        // 예전(v1.3.9~v1.4.0)처럼 알약 아래에 `AnimatedVisibility(expandVertically)` 패널을 따로
        // 붙이지 않습니다. 몸통 하나만 `targetWidth`·`targetHeight`·`targetRadius` 로 자라고,
        // 내용(탭·아이콘·상용구·메모)만 카드처럼 80ms 늦게 220ms 동안 나타나 80ms 만에 빠집니다.
        // → 창(서피스)이 서랍 때문에 따로 리사이즈되거나 두 애니메이션이 겹칠 일이 없습니다.
        androidx.compose.animation.AnimatedVisibility(
            visible = ui.drawerOpen,
            enter = fadeIn(
                tween(
                    IslandMotion.CONTENT_FADE_IN_MS,
                    delayMillis = IslandMotion.CONTENT_FADE_IN_DELAY_MS,
                )
            ),
            exit = fadeOut(tween(IslandMotion.CONTENT_FADE_OUT_MS)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 내용은 **다 열린 폭·높이 그대로 한 번만** 배치하고(unbounded 측정), 몸통이
                    // 자라는 동안에는 몸통 밖을 잘라 보여 줍니다 — 자라는 중에 탭·아이콘이 줄바꿈되거나
                    // 가운데로 모였다 퍼지며 흔들리는(잔상처럼 보이던) 일이 없습니다.
                    .wrapContentSize(Alignment.TopCenter, unbounded = true),
            ) {
                DrawerContent(
                    apps = ui.drawerApps,
                    tab = ui.drawerTab,
                    snippets = ui.snippets,
                    memos = ui.memos,
                    memoEditing = ui.memoEditing,
                    memoEditingId = ui.memoEditingId,
                    memoEditingText = ui.memoEditingText,
                    scale = scale,
                    contentWidth = drawerFullWidth,
                    // 알약이 있던 자리(카메라 홀)를 비워 내용이 펀치홀과 겹치지 않게 합니다.
                    topInset = pillHeightDpNow + IslandMotion.DRAWER_PILL_GAP_DP.dp * scale,
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        // 다 열린 서랍 내용의 실제 높이 — 몸통이 이 높이까지 자랍니다.
                        val measured = with(density) { coordinates.size.height.toDp() }
                        if (measured > 0.dp && abs(measured.value - drawerContentHeight.value) > 0.5f) {
                            drawerContentHeight = measured
                        }
                    },
                    onSelectTab = onSelectDrawerTab,
                    onLaunchApp = onLaunchApp,
                    onCopySnippet = onCopySnippet,
                    onCopyMemo = onCopyMemo,
                    onNewMemo = onNewMemo,
                    onEditMemo = onEditMemo,
                    onSaveMemo = onSaveMemo,
                    onCancelMemo = onCancelMemo,
                    onDeleteMemo = onDeleteMemo,
                    onClose = onCloseDrawer,
                )
            }
        }

        // v1.4.0: 알약 외곽선을 따라 도는 무지개 빛(엣지 라이팅). 콘텐츠 위에 얇게 얹기만 해서
        // 글자·아이콘·카메라 홀을 가리지 않습니다. 펼친 카드·앱 서랍에서는 스스로 숨습니다.
        RainbowPillRim(
            modifier = Modifier.matchParentSize(),
            // v1.6.5: 곡률 스프링 값은 무지개 빛이 그릴 때만 읽습니다(재구성 방지).
            cornerRadiusDp = { radiusAnim.value.value },
            pulseAt = ui.rainbowPulseAt,
            pulseEnabled = ui.rainbowNotification,
            musicEnabled = ui.rainbowMusic,
            mode = data.mode,
            playing = data.isPlaying,
            allowed = RainbowBorder.collapsed(ui.expanded, ui.drawerOpen),
        )

        // v1.5.3: 카메라 홀 가이드 원 — 접힌 가로 알약 안 30dp 홀 자리 테두리에 하얀 원.
        // 알약 몸통의 왼쪽 위 기준으로, 측정·정렬에 쓰는 것과 같은 홀 중심(폭/2 − gapShift)에 그립니다.
        if (ui.showHoleGuide && !ui.expanded && !ui.drawerOpen) {
            Canvas(Modifier.matchParentSize()) {
                val strokePx = 2.dp.toPx()
                // v1.6.5: 그리는 순간의 몸통 폭(스프링 값)으로 홀 자리를 계산합니다.
                val shownWidthDp = IslandMotion.displaySizeDp(
                    rawDp = widthAnim.value.value,
                    targetDp = targetWidth.value,
                    collapsing = widthIsCollapsing,
                    maxDp = widthCeilDp,
                    squashDp = IslandMotion.COLLAPSE_SQUASH_WIDTH_DP * scale,
                )
                val cx = (shownWidthDp / 2f - gapShift) * this.density
                val cy = size.height / 2f
                val radiusPx = (IslandWidth.CAMERA_GAP_DP * scale / 2f).dp.toPx() - strokePx / 2f
                drawCircle(
                    color = Color.White,
                    radius = radiusPx.coerceAtLeast(0f),
                    center = Offset(cx, cy),
                    style = Stroke(width = strokePx),
                )
            }
        }
    }
        // v1.3.8: 2순위 활동은 알약 오른쪽에 6~8dp 떨어져 따로 떠 있습니다.
        if (miniLayout != null && miniLayout.side == MiniBubbleSide.RIGHT) {
            MiniBubbleSlot(
                data = miniSource ?: data,
                layout = miniLayout,
                scale = scale,
                leaving = miniLeaving,
                onTap = onMiniTap,
            )
        }
    }
    }
    }
}

/** 카드가 몇 개 중 몇 번째인지 알려 주는 아주 작은 점. */
@Composable
private fun PageDots(count: Int, index: Int, scale: Float, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count.coerceAtMost(6)) { dot ->
            Box(
                Modifier
                    .size(3.dp * scale)
                    .clip(CircleShape)
                    .background(
                        if (dot == index) Color.White.copy(alpha = 0.90f)
                        else Color.White.copy(alpha = 0.30f)
                    )
            )
        }
    }
}

// ------------------------------------------------------ 분리형 미니 원 (v1.3.8)

/**
 * 메인 알약 옆에 따로 떠 있는 **2순위 활동** 원.
 *
 * 알약과 6~8dp([MiniBubble.GAP_DP]) 떨어져 놓이고, 탭하면 그 활동이 메인으로 올라와 확장
 * 카드가 열립니다. 좌우 자리·지름은 좁은 화면에서도 화면 밖으로 나가지 않도록 [MiniBubble] 이
 * 미리 계산해 둔 값을 그대로 씁니다.
 */
@Composable
private fun MiniBubbleSlot(
    data: IslandData,
    layout: MiniBubbleLayout,
    scale: Float,
    /** v1.6.0: 2순위 활동이 끝나거나 승격돼 자리를 비우는 중 — 스프링으로 작아지며 사라집니다. */
    leaving: Boolean = false,
    onTap: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (layout.side == MiniBubbleSide.LEFT) {
            MiniBubbleCircle(data, layout.diameterDp.dp, scale, onTap, leaving)
            Spacer(Modifier.width(layout.gapDp.dp))
        } else {
            Spacer(Modifier.width(layout.gapDp.dp))
            MiniBubbleCircle(data, layout.diameterDp.dp, scale, onTap, leaving)
        }
    }
}

/**
 * 떨어진 미니 원 하나 — 알약과 같은 리얼 블랙·같은 테두리로 '형제'처럼 보입니다.
 *
 * 나타날 때 펼침 스프링(0.55/145, v1.6.2)으로 톡 튀어나오고, 2순위 활동이 바뀌면 그 카드의
 * 아이콘으로 새로 튑니다. 사라질 때([leaving])는 같은 스프링으로 1 → 0.45 로 쫀득하게 작아지며
 * 260ms 페이드로 빠집니다.
 */
@Composable
private fun MiniBubbleCircle(
    data: IslandData,
    diameterDp: Dp,
    scale: Float,
    onTap: () -> Unit,
    /** v1.6.0: 자리를 비우는 중 — 목표 스케일을 0.45 로 낮춰 접히게 합니다. */
    leaving: Boolean = false,
) {
    var born by remember(data.key, data.mode) { mutableStateOf(false) }
    LaunchedEffect(data.key, data.mode) { born = true }
    val popSpec = IslandMotion.specFor(expanding = true)
    val pop by animateFloatAsState(
        targetValue = when {
            leaving -> 0.45f
            born -> 1f
            else -> 0.35f
        },
        animationSpec = spring(dampingRatio = popSpec.dampingRatio, stiffness = popSpec.stiffness),
        label = "miniBubblePop",
    )
    val fade by animateFloatAsState(
        targetValue = if (leaving) 0f else if (born) 1f else 0f,
        animationSpec = tween(if (leaving) IslandMotion.MINI_BUBBLE_EXIT_FADE_MS else 145),
        label = "miniBubbleFade",
    )
    Box(
        modifier = Modifier
            .size(diameterDp)
            .graphicsLayer {
                scaleX = pop
                scaleY = pop
                alpha = fade
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        // 원 몸통 — 알약과 같은 리얼 블랙 + 얇은 테두리.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(IslandBlack)
                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            MiniBubbleIcon(data, diameterDp)
        }
        if (data.mode == IslandMode.NOTIFICATION) {
            // 새 알림 점 — 원 테두리에 걸려 보이도록 잘리지 않는 바깥 상자에 그립니다.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 1.dp, y = (-1).dp)
                    .size(6.dp * scale)
                    .clip(CircleShape)
                    .background(Amber)
                    .border(1.5.dp, IslandBlack, CircleShape)
            )
        }
    }
}

/** 미니 원 안의 아이콘 — 한눈에 어떤 활동인지 알아보게 모드별로 다릅니다. */
@Composable
private fun MiniBubbleIcon(data: IslandData, diameterDp: Dp) {
    val inner = diameterDp * 0.62f
    when (data.mode) {
        // 재생 중인 음악 — 알약과 같은 초록 이퀄라이저.
        IslandMode.MUSIC -> Equalizer(
            playing = data.isPlaying,
            color = Green,
            height = diameterDp * 0.34f,
        )
        // 타이머 — 남은 비율 고리 + 시계.
        IslandMode.TIMER -> Box(contentAlignment = Alignment.Center) {
            MiniRing(
                progress = if (data.timerTotalSec > 0) {
                    data.timerRemainingSec.toFloat() / data.timerTotalSec.toFloat()
                } else {
                    0f
                },
                color = Amber,
                diameterDp = diameterDp,
            )
            Text("⏱", fontSize = (diameterDp.value * 0.32f).sp)
        }
        // 충전 — 초록 번개.
        IslandMode.CHARGING -> StatusGlyph(MiniGlyph.BOLT, inner, Green)
        // 내비·배달·호출 — 진행률 고리 + 종류 아이콘.
        IslandMode.LIVE -> Box(contentAlignment = Alignment.Center) {
            MiniRing(
                progress = data.progressFraction,
                color = liveAccent(data.liveKind),
                diameterDp = diameterDp,
            )
            Text(data.glyph.ifEmpty { "🧭" }, fontSize = (diameterDp.value * 0.32f).sp)
        }
        // 알림 — 앱 아이콘(있으면) 아니면 알림 글자. 새 알림 점은 [MiniBubbleCircle] 이 그립니다.
        IslandMode.NOTIFICATION -> {
            val icon = data.icon
            if (icon != null) {
                Image(
                    bitmap = icon.asImageBitmap(),
                    contentDescription = data.appLabel,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(inner)
                        .clip(RoundedCornerShape(inner * 0.28f)),
                )
            } else {
                Text(
                    text = data.glyph.ifEmpty { "💬" },
                    fontSize = (diameterDp.value * 0.42f).sp,
                )
            }
        }
        // 블루투스 — 이어폰·워치 등 기기 아이콘.
        IslandMode.BLUETOOTH -> Text(
            text = data.glyph.ifEmpty { "🔵" },
            fontSize = (diameterDp.value * 0.42f).sp,
        )
        else -> Text(
            text = "•",
            color = MutedText,
            fontSize = (diameterDp.value * 0.40f).sp,
        )
    }
}

/** 원 가장자리를 따라 도는 가는 진행 고리 — 타이머 남은 양·내비 진행률. */
@Composable
private fun MiniRing(progress: Float, color: Color, diameterDp: Dp) {
    val fraction = if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f)
    Canvas(Modifier.size(diameterDp)) {
        val stroke = size.minDimension * 0.075f
        val inset = stroke / 2f + size.minDimension * 0.05f
        val ringSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        drawArc(
            color = color.copy(alpha = 0.26f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = ringSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        if (fraction > 0f) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * fraction,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = ringSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}

// ------------------------------------------------------------------ Compact
//
// 커버 화면 가운데의 카메라 홀(약 30dp)을 가운데 여백으로 비워 두고
// 왼쪽 절반과 오른쪽 절반에만 내용을 배치합니다. 글자가 홀에 가려지지 않습니다.

/**
 * 접힌 알약의 내용 — 가로 알약이 씁니다. 옆면 세로쓰기 기둥(v1.3.6)은 글자를 세워 쌓는 자체
 * 배치([VerticalPillTop]·[VerticalPillBottom])를 따로 씁니다.
 *
 * - 시계·배터리 알약(기본 ON): [IdleStatusCompact]
 * - 그 밖의 평소: 가운데 점(또는 전자 앨범 썸네일)
 * - 음악·알림·타이머·충전·내비·블루투스: [CompactContent]
 */
@Composable
private fun CollapsedPillContent(
    ui: IslandUiState,
    data: IslandData,
    scale: Float,
    idle: Boolean,
    idleStatus: Boolean,
    holeOffsetDp: Float = 0f,
    /**
     * 알약 안 30dp 홀 자리의 **화면(창 루트) X** 를 알려 줍니다 (v1.5.5).
     *
     * 글꼴·아이콘 폭 추정으로는 몇 dp 어긋났기 때문에, 그려진 배치에서 직접 재어 그 값을 씁니다.
     */
    onHoleCenterMeasured: ((Float) -> Unit)? = null,
    /** v1.6.6: Idle 상태에서 실제로 배치한 왼쪽·오른쪽 내용의 자연 폭(dp)을 알려 줍니다. */
    onIdleContentWidthsMeasured: ((Float, Float) -> Unit)? = null,
    onOpenAlbum: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        if (idleStatus) {
            val idleStat = data.status
            if (idleStat != null) {
                IdleStatusCompact(
                    status = idleStat,
                    scale = scale,
                    thumb = data.photoThumb,
                    holeOffsetDp = holeOffsetDp,
                    onHoleCenterMeasured = onHoleCenterMeasured,
                    onContentWidthsMeasured = onIdleContentWidthsMeasured,
                    onOpenAlbum = onOpenAlbum,
                )
            }
        } else if (idle) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val thumb = data.photoThumb
                if (thumb != null) {
                    // 사진이 등록돼 있으면 작은 점 대신 미니 사진이 앉습니다.
                    AlbumThumb(thumb, size = 22.dp * scale, onClick = onOpenAlbum)
                } else {
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                    )
                }
            }
        } else {
            CompactContent(data, scale, holeOffsetDp, onHoleCenterMeasured)
        }
        // 카메라 홀(가운데)에는 점이 가려지므로, 컴팩트의 점은 알약 왼쪽 아래에 작게 그립니다.
        if (ui.itemCount >= 2) {
            PageDots(
                count = ui.itemCount,
                index = ui.activeIndex,
                scale = scale,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp * scale, bottom = 2.5.dp * scale),
            )
        }
    }
}
private val CompactSidePadding = 11.dp

/**
 * 실측한 홀 자리를 받아들이는 허용 차이(dp, v1.5.5).
 *
 * 글꼴·아이콘 폭 추정 오차는 보통 몇 dp 입니다. 이보다 크게 벗어난 값은 (모드가 막 바뀌어 지난
 * 배치의 값이 남은 경우이므로) 버리고 추정값을 씹니다.
 */
private const val HOLE_MEASURE_TOLERANCE_DP = 12f

/**
 * 카메라 홀을 알약 안에서 좌우로 옮기는 빈 자리 (v1.3.7).
 *
 * 홀 **앞(왼쪽)** 에 `2d` 를 넣으면 홀 중심이 알약 안에서 오른쪽으로 `d` 만큼, **뒤(오른쪽)** 에 넣으면
 * 왼쪽으로 `d` 만큼 움직입니다. 알약 폭도 같은 `2|d|` 만큼 늘어나므로([IslandWidth.gapHoleSpacerDp])
 * 반대쪽 시계·배터리는 제자리에 남고 글이 잘리지 않습니다.
 */
@Composable
private fun HoleOffsetSpacer(holeOffsetDp: Float, beforeHole: Boolean) {
    val amount = if (beforeHole) holeOffsetDp else -holeOffsetDp
    // v1.6.6: 0 일 때도 항상 자리(0dp)를 내어 [IdleStatusCompact] 의 커스텀 Layout 자식 순서를 일정하게.
    Spacer(Modifier.width((2f * maxOf(amount, 0f)).dp))
}

/**
 * 카메라 홀 자리(30dp) — 아무것도 그리지 않고, 필요하면 **그 자리의 화면 X 를 재어 알려 줍니다** (v1.5.5).
 *
 * 실기기에서 "알림 없을 때가 안 맞는다"는 제보의 가로 성분은, 글꼴·아이콘 폭을 따로 재어 홀 자리를
 * 계산한 탓이었습니다. 이제 실제로 그려진 홀 자리를 재어 그 값을 그대로 쓰므로 idle·알림·음악 모두
 * 30dp 홀이 **실제 카메라와 같은 자리**에 앉습니다.
 */
@Composable
private fun CameraGapSpacer(
    scale: Float,
    holeOffsetDp: Float = 0f,
    onHoleCenterMeasured: ((Float) -> Unit)? = null,
) {
    HoleOffsetSpacer(holeOffsetDp, beforeHole = true)
    Box(
        modifier = Modifier
            .width((IslandWidth.CAMERA_GAP_DP * scale).dp)
            .fillMaxHeight()
            .onGloballyPositioned { coords ->
                onHoleCenterMeasured?.invoke(coords.positionInRoot().x + coords.size.width / 2f)
            },
    )
    HoleOffsetSpacer(holeOffsetDp, beforeHole = false)
}

@Composable
private fun CompactContent(
    data: IslandData,
    scale: Float,
    holeOffsetDp: Float = 0f,
    onHoleCenterMeasured: ((Float) -> Unit)? = null,
) {
    val status = data.status
    if (status != null) {
        CompactStatusContent(data, status, scale, holeOffsetDp, onHoleCenterMeasured)
    } else {
        CompactContentPlain(data, scale, holeOffsetDp, onHoleCenterMeasured)
    }
}

/**
 * 음악·알림·타이머·충전·내비·블루투스가 떠 있는 Compact 상태.
 *
 * `[시각] [모드 왼쪽 요소] — (카메라 홀 30dp) — [모드 오른쪽 요소] [배터리 %]`
 * 처럼 **양쪽 끝에 시계와 배터리를 고정**해, 다른 알림이 와도 상태바 시계·배터리 자리를
 * 아일랜드가 계속 채워 줍니다. 가운데 30dp 는 카메라 홀 자리라 아무것도 그리지 않습니다.
 */
@Composable
private fun CompactStatusContent(
    data: IslandData,
    status: SystemStatus,
    scale: Float,
    holeOffsetDp: Float = 0f,
    onHoleCenterMeasured: ((Float) -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = CompactSidePadding * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 왼쪽: 맨 끝 시각 + 모드 왼쪽 요소(앨범아트·앱 아이콘·타이머 남은시간)
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClockCluster(status, scale, fontSize = 12f)
            Spacer(Modifier.width(5.dp * scale))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                CompactLeading(data, scale)
            }
        }
        // 카메라 홀 자리 — 여기에는 아무것도 그리지 않습니다. (v1.3.7: 사용자가 고른 만큼 홀을 옮김)
        CameraGapSpacer(scale, holeOffsetDp, onHoleCenterMeasured)
        // 오른쪽: 모드 오른쪽 요소(곡 제목·보낸 사람·'타이머') + 맨 끝 배터리 %
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (data.mode != IslandMode.CHARGING) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    CompactRight(data, scale)
                }
                Spacer(Modifier.width(4.dp * scale))
            } else {
                Spacer(Modifier.weight(1f))
            }
            BatteryCluster(status, scale, fontSize = 11f)
        }
    }
}

@Composable
private fun CompactContentPlain(
    data: IslandData,
    scale: Float,
    holeOffsetDp: Float = 0f,
    onHoleCenterMeasured: ((Float) -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 왼쪽 절반: 종류 아이콘 + 짧은 상태
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = CompactSidePadding * scale, end = 2.dp * scale),
            contentAlignment = Alignment.CenterStart,
        ) {
            CompactLeading(data, scale)
        }
        // 카메라 홀 자리 — 여기에는 아무것도 그리지 않습니다. (v1.3.7: 사용자가 고른 만큼 홀을 옮김)
        CameraGapSpacer(scale, holeOffsetDp, onHoleCenterMeasured)
        // 오른쪽 절반: 곡 제목·알림 제목·상태
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(start = 2.dp * scale, end = CompactSidePadding * scale),
            contentAlignment = Alignment.CenterStart,
        ) {
            CompactRight(data, scale)
        }
    }
}

/** 알약 왼쪽 절반(카메라 홀 왼쪽). */
@Composable
private fun CompactLeading(data: IslandData, scale: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        when (data.mode) {
            IslandMode.MUSIC -> {
                LeadingArt(data, size = 20.dp * scale)
                Spacer(Modifier.width(6.dp * scale))
                Equalizer(playing = data.isPlaying, color = Green, height = 10.dp * scale)
            }
            IslandMode.NOTIFICATION -> {
                LeadingArt(data, size = 18.dp * scale)
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = data.appLabel.ifEmpty { "알림" },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IslandMode.LIVE -> {
                LeadingArt(data, size = 18.dp * scale)
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = data.appLabel.ifEmpty { liveKindLabel(data.liveKind) },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IslandMode.BLUETOOTH -> {
                LeadingArt(data, size = 18.dp * scale)
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = data.title.ifEmpty { "블루투스" },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IslandMode.TIMER -> {
                LeadingArt(data, size = 18.dp * scale)
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = formatSeconds(data.timerRemainingSec),
                    color = Amber,
                    fontSize = (12f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
            }
            IslandMode.CHARGING -> {
                LeadingArt(data, size = 18.dp * scale)
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = if (data.charging) "충전 중" else "배터리",
                    color = Green,
                    fontSize = (11f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
            IslandMode.ALBUM -> {
                val thumb = data.photoThumb
                if (thumb != null) {
                    AlbumThumb(thumb, size = 20.dp * scale, onClick = {})
                } else {
                    LeadingArt(data, size = 18.dp * scale)
                }
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = "전자 앨범",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IslandMode.IDLE -> Unit
        }
    }
}

/** 알약 오른쪽 절반(카메라 홀 오른쪽) — 글자가 한 번도 홀에 잘리지 않습니다. */
@Composable
private fun CompactRight(data: IslandData, scale: Float) {
    when (data.mode) {
        IslandMode.MUSIC -> Text(
            text = data.title.substringBefore(" (").ifEmpty { "재생 중" },
            color = Color.White,
            fontSize = (11.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IslandMode.NOTIFICATION -> Text(
            text = data.title.ifEmpty { "새 알림" },
            color = Color.White,
            fontSize = (11.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IslandMode.LIVE -> Row(verticalAlignment = Alignment.CenterVertically) {
            // 남은 시간(강조) · 목적지/안내 요약
            if (data.etaText.isNotEmpty()) {
                Text(
                    text = data.etaText,
                    color = liveAccent(data.liveKind),
                    fontSize = (11f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
                if (data.destination.isNotEmpty()) Spacer(Modifier.width(4.dp * scale))
            }
            Text(
                text = data.destination.ifEmpty { data.title },
                color = Color.White,
                fontSize = (11f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IslandMode.BLUETOOTH -> Row(verticalAlignment = Alignment.CenterVertically) {
            if (data.batteryPercent >= 0) {
                Text(
                    text = "${data.batteryPercent}%",
                    color = if (data.batteryPercent >= 30) Green else Amber,
                    fontSize = (11.5f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
            } else {
                Text(
                    text = data.subtitle.ifEmpty { "연결됨" },
                    color = MutedText,
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IslandMode.TIMER -> Text(
            text = "타이머",
            color = MutedText,
            fontSize = (10.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        IslandMode.CHARGING -> Text(
            text = if (data.batteryPercent >= 0) "${data.batteryPercent}%" else "",
            color = Green,
            fontSize = (12f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
        IslandMode.ALBUM -> Text(
            text = if (data.photoCount > 0) "${data.photoIndex + 1} / ${data.photoCount}" else "비어 있음",
            color = MutedText,
            fontSize = (10.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        IslandMode.IDLE -> Unit
    }
}

private fun liveKindLabel(kind: LiveKind?): String = when (kind) {
    LiveKind.NAVIGATION -> "내비"
    LiveKind.DELIVERY -> "배달"
    LiveKind.RIDE -> "호출"
    LiveKind.TRANSPORT -> "운행"
    null -> "진행 중"
}

private fun liveAccent(kind: LiveKind?): Color = when (kind) {
    LiveKind.DELIVERY -> Amber
    LiveKind.RIDE -> Violet
    else -> Accent
}

// ----------------------------------------------------------------- Expanded

@Composable
private fun ExpandedContent(
    data: IslandData,
    scale: Float,
    onAction: (IslandAction) -> Unit,
    onReply: (String) -> Unit,
    onNotificationAction: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 18.dp * scale,
                end = 18.dp * scale,
                top = 14.dp * scale,
                // 하단 점 표시 자리를 비워 둡니다.
                bottom = 20.dp * scale,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 펼친 화면에서도 시각(왼쪽)·배터리(오른쪽)를 헤더에 유지하고, 날씨 배지를 함께 보여 줍니다.
        val status = data.status
        if (status != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClockCluster(status, scale, fontSize = 12f)
                if (status.hasWeather) {
                    Spacer(Modifier.width(6.dp * scale))
                    WeatherBadge(status, scale, compact = true)
                }
                Spacer(Modifier.weight(1f))
                BatteryCluster(status, scale, fontSize = 11f)
            }
        }
        // 음악은 재생 앱, LIVE·알림은 그 알림의 contentIntent 화면으로 열립니다.
        // (알림 카드에서 '앱 열기'가 앱 첫 화면만 열던 v1.2.1 문제 → 알림 화면으로 직행)
        val openable = data.mode == IslandMode.MUSIC ||
            data.mode == IslandMode.LIVE ||
            data.mode == IslandMode.NOTIFICATION
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (openable) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            onAction(openActionFor(data.mode))
                        }
                    } else {
                        Modifier
                    }
                ),
        ) {
            LeadingArt(data, size = 46.dp * scale)
            Spacer(Modifier.width(12.dp * scale))
            Column(Modifier.weight(1f)) {
                Text(
                    text = expandedTitle(data),
                    color = Color.White,
                    fontSize = (15f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = expandedSubtitle(data)
                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = if (data.replyFeedback.isNotEmpty()) Green else MutedText,
                        fontSize = (12f * scale).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                data.mode == IslandMode.MUSIC -> {
                    Spacer(Modifier.width(8.dp * scale))
                    OpenAppChip(scale) { onAction(IslandAction.OPEN_MEDIA_APP) }
                }
                data.mode == IslandMode.LIVE -> {
                    Spacer(Modifier.width(8.dp * scale))
                    OpenAppChip(scale) { onAction(IslandAction.OPEN_LIVE) }
                }
                data.mode == IslandMode.NOTIFICATION -> {
                    Spacer(Modifier.width(8.dp * scale))
                    OpenAppChip(scale) { onAction(IslandAction.OPEN_NOTIFICATION) }
                }
                data.badge.isNotEmpty() -> {
                    Spacer(Modifier.width(8.dp * scale))
                    Badge(data.badge, scale)
                }
            }
        }

        when (data.mode) {
            IslandMode.MUSIC -> MusicProgress(data, scale)
            IslandMode.TIMER -> TimerProgress(data, scale)
            IslandMode.LIVE -> LiveProgress(data, scale)
            IslandMode.BLUETOOTH -> BluetoothBattery(data, scale)
            else -> Spacer(Modifier.height(4.dp))
        }

        // 답장 가능한 알림이면 액션 버튼 위에 원터치 답장 칩 줄을 하나 더 둡니다.
        if (data.mode == IslandMode.NOTIFICATION && data.actions.any { it.isReply }) {
            QuickReplyRow(data, scale, onReply)
        }

        when (data.mode) {
            IslandMode.MUSIC -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                PillButton("⏮ 이전", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MEDIA_PREVIOUS) }
                PillButton(
                    if (data.isPlaying) "⏸ 일시정지" else "▶ 재생",
                    true,
                    scale,
                    Modifier.weight(1f),
                ) { onAction(IslandAction.MEDIA_PLAY_PAUSE) }
                PillButton("다음 ⏭", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MEDIA_NEXT) }
            }
            IslandMode.NOTIFICATION -> {
                val plainActions = data.actions.withIndex().filter { !it.value.isReply }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                    if (plainActions.isEmpty()) {
                        PillButton("확인", true, scale, Modifier.weight(1f)) { onAction(IslandAction.OPEN_NOTIFICATION) }
                        PillButton("닫기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.CLOSE) }
                    } else {
                        plainActions.take(2).forEachIndexed { position, entry ->
                            PillButton(
                                text = entry.value.title,
                                primary = position == 0,
                                scale = scale,
                                modifier = Modifier.weight(1f),
                            ) { onNotificationAction(entry.index) }
                        }
                        PillButton("닫기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.CLOSE) }
                    }
                }
            }
            IslandMode.LIVE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                PillButton("앱 열기 ↗", true, scale, Modifier.weight(1f)) { onAction(IslandAction.OPEN_LIVE) }
                PillButton("닫기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.CLOSE) }
            }
            IslandMode.BLUETOOTH -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                PillButton("접기", true, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
            IslandMode.TIMER -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                PillButton("+1분", false, scale, Modifier.weight(1f)) { onAction(IslandAction.TIMER_ADD_MINUTE) }
                PillButton("정지", true, scale, Modifier.weight(1f)) { onAction(IslandAction.TIMER_STOP) }
                PillButton("접기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
            IslandMode.CHARGING -> Row {
                PillButton("최소화", true, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
            IslandMode.ALBUM -> Unit
            IslandMode.IDLE -> Row {
                PillButton("접기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
        }
    }
}

/**
 * 카드 본문·'앱 열기 ↗' 가 부를 액션.
 *
 * 예전에는 LIVE·알림 카드도 `OPEN_PACKAGE`(런처 인텐트)를 불러 **앱 첫 화면**만 열렸습니다.
 * 이제는 그 알림의 `contentIntent` 를 타는 액션을 불러 해당 알림·이벤트 화면으로 직행합니다.
 */
private fun openActionFor(mode: IslandMode): IslandAction = when (mode) {
    IslandMode.MUSIC -> IslandAction.OPEN_MEDIA_APP
    IslandMode.LIVE -> IslandAction.OPEN_LIVE
    else -> IslandAction.OPEN_NOTIFICATION
}

private fun expandedTitle(data: IslandData): String = when (data.mode) {
    IslandMode.TIMER -> "${formatSeconds(data.timerRemainingSec)} 남음"
    IslandMode.IDLE -> "다이나믹 아일랜드"
    IslandMode.LIVE -> data.title.ifEmpty { liveKindLabel(data.liveKind) }
    IslandMode.BLUETOOTH -> data.title.ifEmpty { "블루투스 기기" }
    else -> data.title.ifEmpty { "다이나믹 아일랜드" }
}

private fun expandedSubtitle(data: IslandData): String = when (data.mode) {
    IslandMode.IDLE -> "음악·알림·타이머·충전이 여기에 모입니다"
    IslandMode.TIMER -> data.subtitle.ifEmpty { "타이머가 끝나면 알려 드립니다" }
    IslandMode.LIVE -> {
        val parts = mutableListOf<String>()
        if (data.etaText.isNotEmpty()) parts += "남은 ${data.etaText}"
        if (data.destination.isNotEmpty()) parts += data.destination
        val head = parts.joinToString(" · ")
        listOf(head, data.subtitle)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    IslandMode.BLUETOOTH -> data.subtitle.ifEmpty { "연결됨" }
    else -> if (data.replyFeedback.isNotEmpty()) data.replyFeedback else data.subtitle
}

/** 원터치 답장 칩 — 누르면 바로 전송됩니다. 이미 보냈으면 결과만 보여 줍니다. */
@Composable
private fun QuickReplyRow(data: IslandData, scale: Float, onReply: (String) -> Unit) {
    if (data.replyFeedback.isNotEmpty()) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Green.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp * scale, vertical = 5.dp * scale),
        ) {
            Text(
                text = "✓ ${data.replyFeedback}",
                color = Green,
                fontSize = (11f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp * scale)) {
        QuickReplies.forEach { reply ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp * scale)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onReply(reply) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = reply,
                    color = Color.White,
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

// -------------------------------------------------- 시계·배터리(Idle·Compact 공용)

/**
 * 컴팩트·확장 헤더의 맨 왼쪽 시각. 24시간제 'H:mm' 을 monospace 로 그려 폭이 흔들리지 않습니다.
 *
 * `softWrap = false` — 어떤 경우에도 시각이 줄바꿈·재배치되지 않게 합니다.
 * (`measureIdleContentWidths` 가 재는 글꼴·크기·굵기와 같아야 폭 계산이 맞습니다.)
 */
@Composable
private fun ClockCluster(status: SystemStatus, scale: Float, fontSize: Float) {
    Text(
        text = status.clock,
        color = Color.White,
        fontSize = (fontSize * scale).sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}

/** 맨 오른쪽 배터리 %. 충전 중이면 초록 ⚡ + 초록 % 로 보여 줍니다. */
@Composable
private fun BatteryCluster(status: SystemStatus, scale: Float, fontSize: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (status.charging) {
            StatusGlyph(
                glyph = MiniGlyph.BOLT,
                size = (fontSize * 0.9f).dp * scale,
                color = Green,
            )
            Spacer(Modifier.width(2.dp * scale))
        }
        Text(
            text = if (status.batteryPercent >= 0) "${status.batteryPercent}%" else "--",
            color = if (status.charging) Green else Color.White.copy(alpha = 0.92f),
            fontSize = (fontSize * scale).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
    }
}

/** 날씨 배지: 🌧️ 7° (펼친 화면에서는 '비 · 동탄'까지). */
@Composable
private fun WeatherBadge(status: SystemStatus, scale: Float, compact: Boolean) {
    if (!status.hasWeather) return
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 7.dp * scale, vertical = 2.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${status.weatherGlyph} ${status.temperatureC}°",
            color = Color.White.copy(alpha = 0.92f),
            fontSize = (10.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        if (!compact) {
            val tail = listOf(status.weatherLabel, status.weatherPlace)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (tail.isNotEmpty()) {
                Spacer(Modifier.width(5.dp * scale))
                Text(
                    text = tail,
                    color = MutedText,
                    fontSize = (10f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// -------------------------------------------------- Idle 상태(시계·배터리·날씨)

/**
 * Idle 알약 왼쪽(시각 + 미니 아이콘)과 오른쪽(썸네일 + 날씨 + 배터리) 묶음의 폭(dp)을
 * **실제 글꼴로 재어** 돌려줍니다 (v1.3.2).
 *
 * 화면 없이 계산할 수 없는 부분(글꼴 폭·이모지 폭)만 여기서 재고, 홀·여백을 더하는 계산은
 * [IslandWidth] 의 순수 함수가 맡습니다. 재는 글꼴·크기·굵기는 아래 IdleStatusCompact 가
 * 실제로 그리는 것과 같습니다.
 */
private fun measureIdleContentWidths(
    measurer: TextMeasurer,
    density: Density,
    status: SystemStatus,
    scale: Float,
    hasThumb: Boolean,
): Pair<Float, Float> {
    // sp → px 는 **글꼴 배율(fontScale)** 을 곱해서 계산됩니다. 화면 밀도만 넘기면 글꼴 배율이
    // 1.0 으로 잡혀 실제 그려지는 글자보다 좁게 재고, 그 차이만큼 시계 끝자리가 잘렸습니다(v1.3.2).
    // LocalDensity 를 그대로 넘기도록 명시적으로 다시 만들어 "측정 = 배치" 를 맞춥니다.
    val layoutDensity = Density(density = density.density, fontScale = density.fontScale)

    fun widthDp(text: String, fontSizeSp: Float, weight: FontWeight, mono: Boolean): Float {
        if (text.isEmpty()) return 0f
        val style = TextStyle(
            fontSize = (fontSizeSp * scale).sp,
            fontWeight = weight,
            fontFamily = if (mono) FontFamily.Monospace else null,
            // v1.6.6: 실제 `Text` 는 MaterialTheme 의 bodyLarge 에서 자간 0.5sp 를 물려받습니다.
            // 추정에 빠뜨리면 5글자 시계에서 2.5dp, 날씨·배터리까지 5dp 이상 작게 잽니다.
            letterSpacing = 0.5.sp,
        )
        val layout = measurer.measure(
            text = AnnotatedString(text),
            style = style,
            maxLines = 1,
            softWrap = false,
            density = layoutDensity,
        )
        return with(layoutDensity) { layout.size.width.toDp().value }
    }

    // 왼쪽: 시각(13sp monospace SemiBold) + 필요할 때 11dp 미니 아이콘(앞 4dp 간격)
    //   ClockCluster 와 글꼴·크기·굵기·자간이 **완전히 같아야** 합니다(자간은 양쪽 기본값 0).
    var left = widthDp(status.clock, 13f, FontWeight.SemiBold, mono = true)
    if (status.needsSoundIcon) left += (4f + 11f) * scale
    if (status.needsConnectionIcon) left += (4f + 11f) * scale

    // 오른쪽: 전자 앨범 썸네일(18dp + 5dp) · 날씨(12sp) · 배터리(⚡ 10.8dp + 2dp, 12sp monospace)
    var right = 0f
    if (hasThumb) right += (18f + 5f) * scale
    if (status.hasWeather) {
        right += widthDp(status.weatherText, 12f, FontWeight.SemiBold, mono = false) + 6f * scale
    }
    if (status.charging) right += (12f * 0.9f + 2f) * scale
    right += widthDp(
        text = if (status.batteryPercent >= 0) "${status.batteryPercent}%" else "--",
        fontSizeSp = 12f,
        weight = FontWeight.SemiBold,
        mono = true,
    )
    return left to right
}

/**
 * 기본 대기 알약 — `CompactStatusContent` 와 **완전히 같은 골격**입니다.
 *
 * `[여유] — [시각 · 소리/비행기/Wi-Fi] — (카메라 홀 30dp) — [날씨 · 배터리 %] — [여유]`
 * 양 끝 `Spacer(weight(1f))` 가 남는 폭을 반씩 나눠 가지므로, 좌우 내용은 **측정한 자연 폭
 * 그대로** 배치됩니다. 정중앙 `CameraGapSpacer`(30dp) 덕분에 음악·문자·앱 알림·내비·타이머
 * 어느 Compact 상태로 넘어가도 카메라 홀(정중앙 30dp) 위치가 100% 일치합니다.
 *
 * v1.3.2 까지는 왼쪽 시계 칸이 `weight(1f)` 였습니다. 오른쪽 묶음(날씨·배터리·썸네일)의 실제
 * 폭이 측정값보다 조금이라도 크면 그 차이만큼 시계 칸만 줄어 `6:39` → `6:3` 처럼 마지막 숫자가
 * 잘렸습니다. v1.3.3 부터는 어느 칸도 다른 칸의 폭을 빼앗지 않습니다.
 */
@Composable
private fun IdleStatusCompact(
    status: SystemStatus,
    scale: Float,
    thumb: Bitmap? = null,
    holeOffsetDp: Float = 0f,
    onHoleCenterMeasured: ((Float) -> Unit)? = null,
    /** v1.6.6: 실제로 배치한 왼쪽·오른쪽 내용의 자연 폭(dp) — 알약 폭·홀 자리를 이 값으로 맞춥니다. */
    onContentWidthsMeasured: ((Float, Float) -> Unit)? = null,
    onOpenAlbum: () -> Unit = {},
) {
    // v1.6.6: 고정된 알약 폭 안에서 Row 로 배치하면 내용이 폭보다 넓을 때 뒤쪽(오른쪽) 내용이
    // 잘리고, 홀 자리도 밀렸습니다(실기기 제보: 커버 화면에서 `17:47 + 무음 + 와이파이 꺼짐` 잘림).
    // 이제 **자식 셋을 제한 없이 먼저 재어** 실제 자연 폭(왼쪽·오른쪽)을 알려 주고, 남는 폭은
    // 양쪽 에게 똑같이 나눠줘 예전과 같은 가운데 정렬 배치를 만듭니다.
    val sidePaddingPx = with(LocalDensity.current) {
        (IslandWidth.IDLE_SIDE_PADDING_DP * scale).dp.roundToPx()
    }
    Layout(
        content = {
            // 왼쪽: 시각 + 필요할 때만 미니 아이콘(진동/무음, Wi-Fi 꺼짐/비행기 모드)
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClockCluster(status, scale, fontSize = 13f)
                if (status.needsSoundIcon) {
                    Spacer(Modifier.width(4.dp * scale))
                    StatusGlyph(
                        glyph = if (status.soundMode == SoundMode.VIBRATE) MiniGlyph.VIBRATE else MiniGlyph.SILENT,
                        size = 11.dp * scale,
                        color = if (status.soundMode == SoundMode.VIBRATE) Amber else Color.White.copy(alpha = 0.78f),
                    )
                }
                if (status.needsConnectionIcon) {
                    Spacer(Modifier.width(4.dp * scale))
                    StatusGlyph(
                        glyph = if (status.airplaneMode) MiniGlyph.AIRPLANE else MiniGlyph.WIFI_OFF,
                        size = 11.dp * scale,
                        color = if (status.airplaneMode) Amber else Color.White.copy(alpha = 0.78f),
                    )
                }
            }
            // 카메라 홀 자리 — Compact 와 같은 30dp 를 비우고, v1.3.7 부터는 사용자가 고른 만큼 옮깁니다.
            // v1.5.5: 그려진 자리를 재어 알려 주어 실제 홀과 어긋나지 않습니다.
            // Box 로 감싸 자식 수를 하나로 고정합니다(HoleOffsetSpacer 유무룰 몸외로).
            Box { CameraGapSpacer(scale, holeOffsetDp, onHoleCenterMeasured) }
            // 오른쪽: 전자 앨범 썸네일 · 날씨 · 배터리 % (충전 중이면 초록 ⚡)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                if (thumb != null) {
                    // 전자 앨범 미니 썸네일 — 카메라 홀(가운데 30dp)을 피해 오른쪽 날씨·배터리 앞에 놓습니다.
                    AlbumThumb(thumb, size = 18.dp * scale, onClick = onOpenAlbum)
                    Spacer(Modifier.width(5.dp * scale))
                }
                if (status.hasWeather) {
                    // 날씨 글자는 제 너비만큼 먼저 그리고, 잘리지 않도록 절대 말줄임(...)을 쓰지 않습니다.
                    // (v1.1.1 까지는 weight(1f) 상자 안에서 Ellipsis 라 충전 번개가 들어오면 '1...' 로 잘렸습니다.)
                    Text(
                        text = status.weatherText,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = (12f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                    Spacer(Modifier.width(6.dp * scale))
                }
                BatteryCluster(status, scale, fontSize = 12f)
            }
        },
    ) { measurables, constraints ->
        // ① 자식 셋을 **제한 없이** 재어 자연 폭을 얻습니다 — 알약 폭이 좁아도 잘리지 않습니다.
        val left = measurables[0].measure(Constraints())
        val gap = measurables[1].measure(Constraints())
        val right = measurables[2].measure(Constraints())
        // ② 실제 내용 폭을 알려 줍니다(추정값 대신 이 값으로 알약 폭·홀 자리를 계산).
        onContentWidthsMeasured?.invoke(left.width / density, right.width / density)

        val naturalWidthPx = sidePaddingPx * 2 + left.width + gap.width + right.width
        val widthPx = if (constraints.hasBoundedWidth) constraints.maxWidth else naturalWidthPx
        val heightPx = if (constraints.hasBoundedHeight) {
            constraints.maxHeight
        } else {
            maxOf(left.height, gap.height, right.height)
        }
        // ③ 남는 폭은 예전 양끝 Spacer(weight 1f) 와 같이 양쪽에 반씩 나눠줍니다 — 내용은 가운데 정렬.
        val slack = (widthPx - naturalWidthPx).coerceAtLeast(0)
        val startX = sidePaddingPx + slack / 2
        val gapX = startX + left.width
        val rightX = gapX + gap.width
        layout(widthPx, heightPx) {
            left.placeRelative(startX, ((heightPx - left.height) / 2).coerceAtLeast(0))
            gap.placeRelative(gapX, ((heightPx - gap.height) / 2).coerceAtLeast(0))
            right.placeRelative(rightX, ((heightPx - right.height) / 2).coerceAtLeast(0))
        }
    }
}

/**
 * 기본 대기 알약을 눌러 펼쳤을 때: 시각·날짜·날씨·배터리와
 * Wi-Fi / 소리 / 알람 / 비행기 모드 상태를 배지로 한눈에 보여 줍니다.
 */
@Composable
private fun IdleStatusExpanded(
    status: SystemStatus,
    scale: Float,
    onAction: (IslandAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 18.dp * scale,
                end = 18.dp * scale,
                top = 15.dp * scale,
                bottom = 20.dp * scale,
            ),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = status.clock,
                    color = Color.White,
                    fontSize = (30f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                )
                Text(
                    text = status.dateText,
                    color = MutedText,
                    fontSize = (11.5f * scale).sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
                if (status.hasWeather) {
                    Spacer(Modifier.height(4.dp * scale))
                    WeatherBadge(status, scale, compact = false)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (status.charging) {
                        StatusGlyph(glyph = MiniGlyph.BOLT, size = 14.dp * scale, color = Green)
                        Spacer(Modifier.width(3.dp * scale))
                    }
                    Text(
                        text = if (status.batteryPercent >= 0) "${status.batteryPercent}%" else "--",
                        color = if (status.charging) Green else Color.White,
                        fontSize = (20f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                    )
                }
                Text(
                    text = if (status.charging) "충전 중" else "배터리",
                    color = MutedText,
                    fontSize = (10f * scale).sp,
                    maxLines = 1,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
            StatusChip(
                modifier = Modifier.weight(1f),
                glyph = if (status.wifiConnected) MiniGlyph.WIFI else MiniGlyph.WIFI_OFF,
                label = "Wi-Fi",
                value = if (status.wifiConnected) "연결됨" else "꺼짐",
                valueColor = if (status.wifiConnected) Green else MutedText,
                scale = scale,
            )
            StatusChip(
                modifier = Modifier.weight(1f),
                glyph = when (status.soundMode) {
                    SoundMode.SILENT -> MiniGlyph.SILENT
                    SoundMode.VIBRATE -> MiniGlyph.VIBRATE
                    SoundMode.RING -> MiniGlyph.SPEAKER
                },
                label = "소리",
                value = when (status.soundMode) {
                    SoundMode.SILENT -> "무음"
                    SoundMode.VIBRATE -> "진동"
                    SoundMode.RING -> "벨"
                },
                valueColor = when (status.soundMode) {
                    SoundMode.SILENT -> Color(0xFFF87171)
                    SoundMode.VIBRATE -> Amber
                    SoundMode.RING -> Green
                },
                scale = scale,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
            StatusChip(
                modifier = Modifier.weight(1f),
                glyph = MiniGlyph.ALARM,
                label = "알람",
                value = status.nextAlarmText.ifEmpty { "없음" },
                valueColor = if (status.alarmSet) Accent else MutedText,
                scale = scale,
            )
            StatusChip(
                modifier = Modifier.weight(1f),
                glyph = MiniGlyph.AIRPLANE,
                label = "비행기 모드",
                value = if (status.airplaneMode) "켜짐" else "꺼짐",
                valueColor = if (status.airplaneMode) Amber else MutedText,
                scale = scale,
            )
        }

        Row {
            PillButton("접기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
        }
    }
}

@Composable
private fun StatusChip(
    modifier: Modifier = Modifier,
    glyph: MiniGlyph,
    label: String,
    value: String,
    valueColor: Color,
    scale: Float = 1f,
) {
    Row(
        modifier = modifier
            .height(30.dp * scale)
            .clip(RoundedCornerShape(10.dp * scale))
            .background(Color.White.copy(alpha = 0.07f))
            .padding(horizontal = 9.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusGlyph(glyph = glyph, size = 11.dp * scale, color = Color.White.copy(alpha = 0.72f))
        Spacer(Modifier.width(5.dp * scale))
        Text(
            text = label,
            color = MutedText,
            fontSize = (10f * scale).sp,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = value,
            color = valueColor,
            fontSize = (11f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ------------------------------------------ 옆면 정방향 세로쓰기 기둥 (v1.3.6)
//
// 커버 화면을 가로로 돌려 카메라 홀이 화면 옆면(LEFT/RIGHT)으로 가면, 그 옆면에 붙는 좁은 세로
// 기둥을 그립니다. v1.3.5 는 가로 알약을 통째로 90° 돌려 글자까지 누워 있었는데(읽기 어렵다는
// 피드백), v1.3.6 은 **글자를 세우고 한 글자씩 위에서 아래로** 내려씁니다. 조선시대 상소문처럼
// 고개를 기울이지 않고 읽히면서, 폭은 v1.3.5 만큼 날씬합니다(Idle 34dp / Compact 36dp).
//
//   ┌────┐
//   │ 11 │  ← 시각은 `11` 위 / `08` 아래 두 줄 (정방향, 회전 없음)
//   │ 08 │
//   │ 🔇 │  ← 진동·무음·비행기·Wi-Fi 미니 아이콘
//   ├────┤
//   │ 홀 │  ← 가운데 30dp 카메라 홀 자리 — 비워 두고 컷아웃 중심에 맞춥니다
//   ├────┤
//   │ 7° │  ← 날씨 (11sp 한 줄)
//   │ ⚡ │  ← 충전 중이면 초록 ⚡
//   │61% │  ← 배터리 (10.5sp 한 줄)
//   └────┘
//
// Compact 는 홀 위가 `앱 아이콘 + 앱 이름 세로쓰기`, 아래가 `제목 세로쓰기 + 보낸 사람 + 배터리` 입니다.
// 글자 수 제한은 `VerticalPill.toVerticalLines`(6글자, Compact 8글자, 넘치면 `⋮`)가 맡고, 높이는
// 내용에 맞춰 자동으로 늘되 화면 높이를 넘지 않게 줄 수를 줄입니다.
//
// 확장 카드·앱 서랍·상용구·메모·전자 앨범은 지금처럼 **정방향 가로 글씨**로 화면 안쪽에 펼칩니다
// (`verticalPill` 이 false 가 되어 가로 확장 카드가 그대로 나옵니다).

/**
 * 옆면에 붙는 **정방향 세로쓰기 기둥**.
 *
 * 폭은 [VerticalPill] 의 순수 계산을 따르고, 높이는 내용이 정합니다. 실제로 그린 크기와 30dp 홀
 * 중심을 재어 `onMetrics` 로 돌려주면, 서비스가 그 값을 컷아웃 중심에 맞춰 창을 놓습니다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalIslandPill(
    ui: IslandUiState,
    data: IslandData,
    scale: Float,
    swipeThreshold: Float,
    onToggleExpanded: () -> Unit,
    onLongPress: () -> Unit,
    onSwipe: (Int) -> Unit,
    onAlbumStep: (Int) -> Unit,
    onOpenAlbum: () -> Unit,
    onMetrics: ((IslandMetrics) -> Unit)?,
    /**
     * **홀 자리** 보정(dp, v1.5.2). 양수면 홀이 기둥 안에서 아래로 내려갑니다 — 홀은 기준 높이에
     * 남아 있고 기둥 몸통이 그만큼 위로 길어집니다(음수는 반대). 기본 0 은 v1.5.1 과 똑같습니다.
     */
    holeShiftDp: Float = 0f,
    /** 옆면 기둥 **아래**에 붙는 미니 원(2순위 활동, v1.3.8). null 이면 기둥만 그립니다. */
    mini: IslandData? = null,
    onMiniTap: () -> Unit = {},
    /**
     * v1.6.0: 그려진 기둥(미니 원 제외)의 크기(dp: 폭, 높이)를 알려 줍니다. 기둥을 탭해 펼칠 때
     * 가로 몸통 스프링이 **이 크기에서 카드로 부풀어 오릅니다**.
     */
    onPillSize: ((Float, Float) -> Unit)? = null,
) {
    val density = LocalDensity.current
    val status = data.status
    val idle = data.mode == IslandMode.IDLE
    val widthDp = VerticalPill.widthDp(data, scale, ui.screenWidthDp)
    // 폭의 절반을 반지름으로 두어 옆면에 붙은 캡슐 모양을 유지합니다.
    val shape = RoundedCornerShape((widthDp / 2f).dp)
    val metricsCallback by rememberUpdatedState(onMetrics)
    val pillSizeCallback by rememberUpdatedState(onPillSize)

    val gapDp = VerticalPill.gapHeightDp(scale)
    // v1.5.2: 회전 각도별 `홀 자리` 보정 — 홀 위(양수) 또는 아래(음수)에 빈 자리를 더해
    // 홀이 기준 높이에 그대로 있는 채로 기둥 몸통만 그만큼 길어집니다.
    val holeShift = holeShiftDp.coerceIn(
        -CAMERA_GAP_OFFSET_LIMIT_DP.toFloat(),
        CAMERA_GAP_OFFSET_LIMIT_DP.toFloat(),
    ).dp
    // 낮은 화면(멀티윈도우)에서도 기둥이 화면을 넘지 않게 세로 글자 줄 수를 줄입니다.
    // v1.3.8: 기둥 아래 미니 원까지 함께 화면에 들어가도록 그 높이도 빼 둡니다.
    //
    // v1.5.4: 화면 높이를 반으로 나누는 대신 **실제 카메라 홀 위·아래 칸**을 씁니다. 홀은 화면에서
    // 움직이지 않고, 칸에 맞춰 위·아래 글자만 줄어듭니다 — 알림이 와도 홀 자리가 밀리지 않습니다.
    val chromeAboveDp = VerticalPill.TOP_CHROME_DP * scale +
        if (holeShiftDp > 0f) kotlin.math.abs(holeShiftDp) else 0f
    val chromeBelowDp = VerticalPill.BOTTOM_CHROME_DP * scale +
        // 충전 중이면 ⚡ 한 줄이 배터리 위에 더 붙습니다.
        if (status?.charging == true || (status == null && data.charging)) {
            (VerticalPill.BATTERY_BOLT_DP + VerticalPill.BATTERY_BOLT_GAP_DP) * scale
        } else {
            0f
        } +
        if (data.photoThumb != null) (VerticalPill.THUMB_DP + 3f) * scale else 0f +
        if (ui.itemCount >= 2) VerticalPill.PAGE_DOTS_DP * scale else 0f +
        if (holeShiftDp < 0f) kotlin.math.abs(holeShiftDp) else 0f +
        // 미니 원은 기둥 **아래**에 따로 붙으므로 아래 칸에서 그 높이를 떼어 둡니다.
        if (mini != null) MiniBubble.verticalExtraHeightDp(scale) else 0f
    val roomAboveDp = if (ui.holeRoomAboveDp > 0f) {
        ui.holeRoomAboveDp
    } else {
        VerticalPill.symmetricRoomDp(ui.screenHeightDp, gapDp)
    }
    val roomBelowDp = if (ui.holeRoomBelowDp > 0f) {
        ui.holeRoomBelowDp
    } else {
        VerticalPill.symmetricRoomDp(ui.screenHeightDp, gapDp)
    }
    val fit = remember(
        roomAboveDp, roomBelowDp, chromeAboveDp, chromeBelowDp, idle, scale, holeShiftDp,
    ) {
        VerticalPill.verticalFit(
            roomAboveDp = roomAboveDp,
            roomBelowDp = roomBelowDp,
            fixedAboveDp = chromeAboveDp,
            fixedBelowDp = chromeBelowDp,
            lineHeightDp = VerticalPill.TEXT_LINE_DP * scale,
            subLineHeightDp = VerticalPill.SUB_LINE_DP * scale,
            topLimit = VerticalPill.APP_LABEL_MAX_CHARS,
            primaryLimit = if (idle) VerticalPill.IDLE_MAX_CHARS else VerticalPill.COMPACT_MAX_CHARS,
            secondaryLimit = VerticalPill.SUBTEXT_MAX_CHARS,
        )
    }
    // 예전 이름 — 시계·날씨처럼 글자 수와 무관한 곳은 그대로 6/8 글자 한도를 씁니다.
    val maxTextChars = if (idle) VerticalPill.IDLE_MAX_CHARS else VerticalPill.COMPACT_MAX_CHARS

    // 그려진 기둥의 크기와 30dp 홀 중심(창 왼쪽 위 기준 px).
    var pillSize by remember { mutableStateOf(Size.Zero) }
    var bundleSize by remember { mutableStateOf(Size.Zero) }
    var gapCenter by remember { mutableStateOf(Offset.Zero) }
    // v1.6.0: 기둥 크기를 IslandView 에 알려 줍니다(펼칠 때 스프링 출발 크기).
    LaunchedEffect(pillSize) {
        val callback = pillSizeCallback ?: return@LaunchedEffect
        if (pillSize.width <= 0f || pillSize.height <= 0f) return@LaunchedEffect
        with(density) {
            callback(pillSize.width.toDp().value, pillSize.height.toDp().value)
        }
    }
    // v1.6.1: 기둥이 새로 나타날 때(카드에서 접힐 때 · 가로로 돌릴 때) 접힘 스프링(0.60/300) 곡선으로
    // 살짝 자라며 페이드 인합니다. 창이 기둥 크기에 딱 맞으므로 스케일은 1 을 넘지 않게 잘라
    // 창 밖 잘림을 막습니다.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val enterSpec = IslandMotion.specFor(expanding = false)
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.86f,
        animationSpec = spring(dampingRatio = enterSpec.dampingRatio, stiffness = enterSpec.stiffness),
        label = "verticalPillEnterScale",
    )
    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(IslandMotion.COLLAPSED_FADE_IN_MS),
        label = "verticalPillEnterAlpha",
    )
    LaunchedEffect(pillSize, gapCenter, bundleSize) {
        val callback = metricsCallback ?: return@LaunchedEffect
        if (pillSize.width <= 0f || pillSize.height <= 0f) return@LaunchedEffect
        val totalHeight = if (bundleSize.height > 0f) bundleSize.height else pillSize.height
        val totalWidth = if (bundleSize.width > 0f) bundleSize.width else pillSize.width
        with(density) {
            callback(
                IslandMetrics(
                    widthDp = totalWidth.toDp().value,
                    // 미니 원까지 포함한 높이 — 창을 화면 아래로 넘치지 않게 가두는 데 씁니다(v1.3.8).
                    heightDp = totalHeight.toDp().value,
                    gapCenterXDp = gapCenter.x.toDp().value,
                    gapCenterYDp = gapCenter.y.toDp().value,
                )
            )
        }
    }

    Column(
        modifier = Modifier.onGloballyPositioned { coords ->
            bundleSize = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
    // v1.4.0: 옆면 세로 기둥도 같은 무지개 테두리 빛이 돕니다 — 폭의 절반을 반지름으로 쓴 캡슐.
    Box(
        modifier = Modifier.graphicsLayer {
            val shownScale = min(enterScale, 1f)
            scaleX = shownScale
            scaleY = shownScale
            alpha = enterAlpha
        },
    ) {
    Column(
        modifier = Modifier
            .width(widthDp.dp)
            .clip(shape)
            .background(IslandBlack)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .onGloballyPositioned { coords ->
                pillSize = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
            }
            // 좌우 스와이프로 카드(또는 앨범 사진)를 넘깁니다 — 가로 알약과 같습니다.
            .pointerInput(ui.itemCount, data.mode) {
                val stepAlbum = data.mode == IslandMode.ALBUM
                if (!stepAlbum && ui.itemCount < 2) return@pointerInput
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onHorizontalDrag = { _, dragAmount -> total += dragAmount },
                    onDragEnd = {
                        when {
                            total <= -swipeThreshold -> if (stepAlbum) onAlbumStep(1) else onSwipe(1)
                            total >= swipeThreshold -> if (stepAlbum) onAlbumStep(-1) else onSwipe(-1)
                        }
                    },
                    onDragCancel = { total = 0f },
                )
            }
            // 짧게 누르면 확장(화면 안쪽으로 펼쳐짐), 길게 누르면 앱 서랍.
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    when {
                        data.mode == IslandMode.ALBUM -> onOpenAlbum()
                        else -> onToggleExpanded()
                    }
                },
                onLongClick = { onLongPress() },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VerticalPillTop(
            data = data,
            status = status,
            scale = scale,
            // v1.5.4: 위칸에 들어가는 만큼만 앱 이름을 쌓습니다(0 이면 이름을 건너뜁니다).
            maxTextChars = if (idle) maxTextChars else fit.topChars,
            // 마지막 안전장치 — 글자 높이가 계산과 조금 달라도 위칸을 넘어가지 않게 막습니다.
            maxHeightDp = roomAboveDp,
        )
        // v1.5.2: 홀 자리 보정 — 양수면 홀 위를 그만큼 비워 홀이 아래로 내려갑니다.
        if (holeShift > 0.dp) Spacer(Modifier.height(holeShift))
        // 카메라 홀 자리 — 중심을 컷아웃 중심에 맞춥니다. v1.5.3 부터 가이드 원을 켜면
        // 이 30dp 홀 자리 테두리에 하얀 원을 그립니다.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gapDp.dp)
                .onGloballyPositioned { coords ->
                    val origin = coords.positionInWindow()
                    gapCenter = Offset(
                        origin.x + coords.size.width / 2f,
                        origin.y + coords.size.height / 2f,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            if (ui.showHoleGuide) {
                Canvas(Modifier.size(gapDp.dp)) {
                    val strokePx = 2.dp.toPx()
                    drawCircle(
                        color = Color.White,
                        radius = (size.minDimension / 2f - strokePx / 2f).coerceAtLeast(0f),
                        style = Stroke(width = strokePx),
                    )
                }
            }
        }
        // 음수 보정은 홀 아래를 비워 홀이 위로 올라간 것처럼 보입니다(몸통은 아래로 길어짐).
        if (holeShift < 0.dp) Spacer(Modifier.height(-holeShift))
        VerticalPillBottom(
            data = data,
            status = status,
            itemCount = ui.itemCount,
            activeIndex = ui.activeIndex,
            scale = scale,
            // v1.5.4: 아래칸에 맞춘 제목·보조 줄 글자 수 — 자리가 없으면 보조 줄을 그리지 않습니다.
            maxTextChars = if (idle) maxTextChars else fit.primaryChars,
            maxSecondaryChars = if (idle) 0 else fit.secondaryChars,
            maxHeightDp = roomBelowDp,
            onOpenAlbum = onOpenAlbum,
        )
    }
        // v1.4.0: 같은 무지개 테두리 빛 — 세로 기둥의 곡률(폭의 절반)을 그대로 따릅니다.
        RainbowPillRim(
            modifier = Modifier.matchParentSize(),
            cornerRadiusDp = { widthDp / 2f },
            pulseAt = ui.rainbowPulseAt,
            pulseEnabled = ui.rainbowNotification,
            musicEnabled = ui.rainbowMusic,
            mode = data.mode,
            playing = data.isPlaying,
            allowed = RainbowBorder.collapsed(ui.expanded, ui.drawerOpen),
        )
    }
        // v1.3.8: 옆면 기둥에서는 2순위 활동이 기둥 아래에 조용히 떨어져 있습니다.
        if (mini != null) {
            Spacer(Modifier.height(MiniBubble.verticalGapDp(scale).dp))
            MiniBubbleCircle(
                data = mini,
                diameterDp = MiniBubble.verticalDiameterDp(scale).dp,
                scale = scale,
                onTap = onMiniTap,
            )
        }
    }
}

/**
 * 한 글자를 한 줄로 쌓아 **정방향**으로 내려쓰는 글자 (v1.3.6).
 *
 * 회전(`rotationZ`)을 쓰지 않으므로 글자가 똑바로 서서 위에서 아래로 읽힙니다. 줄 높이는 글자
 * 크기에 붙여 잡아 기둥이 촘촘해지고, 각 줄은 기둥 가운데에 놓입니다.
 */
@Composable
private fun VerticalLines(
    lines: List<String>,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    color: Color,
    fontWeight: FontWeight = FontWeight.SemiBold,
    monospace: Boolean = false,
) {
    if (lines.isEmpty()) return
    Text(
        text = lines.joinToString("\n"),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = if (monospace) FontFamily.Monospace else null,
        lineHeight = lineHeight,
        textAlign = TextAlign.Center,
        maxLines = lines.size,
        softWrap = false,
        overflow = TextOverflow.Clip,
    )
}

/** 세로 기둥 위쪽 — 시계(+미니 아이콘), 카드가 있으면 앱 아이콘 + 앱 이름 세로쓰기. */
@Composable
private fun VerticalPillTop(
    data: IslandData,
    status: SystemStatus?,
    scale: Float,
    maxTextChars: Int,
    /**
     * 위쪽에 담을 수 있는 글자 높이(dp, v1.5.4). 이 값을 넘으면 잘라서라도 홀을 지킵니다 —
     * 글자 수 계산(_[VerticalPill.verticalFit])이 이미 맞춰 두므로 보통은 그대로 들어갑니다.
     */
    maxHeightDp: Float = Float.MAX_VALUE,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.coerceAtLeast(1f).dp)
            .clipToBounds()
            .padding(
                top = VerticalPill.EDGE_PADDING_DP.dp * scale,
                bottom = 5.dp * scale,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (data.mode == IslandMode.IDLE) {
            if (status != null) {
                // 시각은 `11` 위 / `08` 아래 두 줄 — 34dp 폭 안에 정방향으로 들어갑니다.
                val clockLines = VerticalPill.clockLines(status.clock)
                if (clockLines.isNotEmpty()) {
                    VerticalLines(
                        lines = clockLines,
                        fontSize = (VerticalPill.CLOCK_FONT_SP * scale).sp,
                        lineHeight = (VerticalPill.CLOCK_LINE_DP * scale).sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        monospace = true,
                    )
                }
                if (status.needsSoundIcon || status.needsConnectionIcon) {
                    Spacer(Modifier.height(3.dp * scale))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (status.needsSoundIcon) {
                            StatusGlyph(
                                glyph = if (status.soundMode == SoundMode.VIBRATE) {
                                    MiniGlyph.VIBRATE
                                } else {
                                    MiniGlyph.SILENT
                                },
                                size = 9.dp * scale,
                                color = if (status.soundMode == SoundMode.VIBRATE) {
                                    Amber
                                } else {
                                    Color.White.copy(alpha = 0.78f)
                                },
                            )
                        }
                        if (status.needsConnectionIcon) {
                            StatusGlyph(
                                glyph = if (status.airplaneMode) MiniGlyph.AIRPLANE else MiniGlyph.WIFI_OFF,
                                size = 9.dp * scale,
                                color = if (status.airplaneMode) Amber else Color.White.copy(alpha = 0.78f),
                            )
                        }
                    }
                }
            } else {
                // 시계·배터리 알약을 끈 경우에도 기둥 모양은 유지합니다.
                Box(
                    Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                )
            }
        } else {
            // Compact 위쪽: 앱 아이콘 + 앱 이름 세로쓰기(최대 5글자, 넘치면 ⋮).
            LeadingArt(data, size = 16.dp * scale)
            Spacer(Modifier.height(3.dp * scale))
            val label = verticalModeLabel(data)
            // v1.5.4: 위칸에 한 줄도 못 넣으면 이름을 건너뜁니다(글자가 홀을 침범하지 않게).
            if (label.isNotEmpty() && maxTextChars > 0) {
                VerticalLines(
                    lines = VerticalPill.toVerticalLines(
                        text = label,
                        maxChars = minOf(maxTextChars, VerticalPill.APP_LABEL_MAX_CHARS),
                    ),
                    fontSize = (9f * scale).sp,
                    lineHeight = (VerticalPill.SUB_LINE_DP * scale).sp,
                    color = Color.White.copy(alpha = 0.88f),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/** 세로 기둥 아래쪽 — 날씨·배터리·썸네일(평소) / 제목·보낸 사람·배터리(카드). */
@Composable
private fun VerticalPillBottom(
    data: IslandData,
    status: SystemStatus?,
    itemCount: Int,
    activeIndex: Int,
    scale: Float,
    maxTextChars: Int,
    /**
     * 보조 줄(보낸 사람·가수) 글자 수 — 0 이면 그리지 않습니다 (v1.5.4).
     * 아래칸이 좁은 가로모드에서 제목을 지키고 홀을 고정하는 핵심입니다.
     */
    maxSecondaryChars: Int = VerticalPill.SUBTEXT_MAX_CHARS,
    /**
     * 아래쪽에 담을 수 있는 글자 높이(dp, v1.5.4). 이 값을 넘치면 잘라서라도 홀이 밀리지 않게 합니다.
     */
    maxHeightDp: Float = Float.MAX_VALUE,
    onOpenAlbum: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeightDp.coerceAtLeast(1f).dp)
            .clipToBounds()
            .padding(
                top = 5.dp * scale,
                bottom = VerticalPill.EDGE_PADDING_DP.dp * scale,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val thumb = data.photoThumb
        if (thumb != null) {
            AlbumThumb(thumb, size = VerticalPill.THUMB_DP.dp * scale, onClick = onOpenAlbum)
            Spacer(Modifier.height(3.dp * scale))
        }
        if (data.mode == IslandMode.IDLE) {
            if (status?.hasWeather == true) {
                Text(
                    text = status.weatherText,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = (VerticalPill.WEATHER_FONT_SP * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                )
                Spacer(Modifier.height(3.dp * scale))
            }
            if (status != null) {
                VerticalBattery(status.batteryPercent, status.charging, scale)
            } else if (data.batteryPercent >= 0) {
                VerticalBattery(data.batteryPercent, data.charging, scale)
            }
        } else {
            // 제목·남은 시간은 한 글자씩 내려씁니다. 콜론이 있는 시간(`04:32`)은 위/아래 두 줄로 나눕니다.
            // 충전은 바로 아래 배터리 % 와 같은 값이라 제목을 겹쳐 쓰지 않습니다.
            val title = if (data.mode == IslandMode.CHARGING && status != null) {
                ""
            } else {
                verticalPrimaryText(data)
            }
            if (title.isNotEmpty() && maxTextChars > 0) {
                val titleLines = if (title.contains(':')) {
                    VerticalPill.clockLines(title)
                } else {
                    VerticalPill.toVerticalLines(title, maxTextChars)
                }
                VerticalLines(
                    lines = titleLines,
                    fontSize = (VerticalPill.TEXT_FONT_SP * scale).sp,
                    lineHeight = (VerticalPill.TEXT_LINE_DP * scale).sp,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
            }
            val secondary = verticalSecondaryText(data)
            // v1.5.4: 아래칸이 모자라면 보조 줄을 먼저 포기합니다 — 제목·배터리·홀이 먼저입니다.
            if (secondary.isNotEmpty() && maxSecondaryChars > 0) {
                Spacer(Modifier.height(2.dp * scale))
                VerticalLines(
                    lines = VerticalPill.toVerticalLines(
                        text = secondary,
                        maxChars = minOf(maxSecondaryChars, VerticalPill.SUBTEXT_MAX_CHARS),
                    ),
                    fontSize = (VerticalPill.SUB_FONT_SP * scale).sp,
                    lineHeight = (VerticalPill.SUB_LINE_DP * scale).sp,
                    color = MutedText,
                    fontWeight = FontWeight.Medium,
                )
            }
            Spacer(Modifier.height(3.dp * scale))
            if (status != null) {
                VerticalBattery(status.batteryPercent, status.charging, scale)
            } else if (data.batteryPercent >= 0) {
                VerticalBattery(data.batteryPercent, data.charging, scale)
            }
        }
        if (itemCount >= 2) {
            Spacer(Modifier.height(4.dp * scale))
            // 34dp 폭에 맞게 점을 조금 작게 그립니다.
            PageDots(count = itemCount, index = activeIndex, scale = scale * 0.7f)
        }
    }
}

/** 세로 기둥의 배터리 — 충전 중이면 위에 작은 초록 ⚡, 아래에 `61%`. */
@Composable
private fun VerticalBattery(percent: Int, charging: Boolean, scale: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (charging) {
            StatusGlyph(
                glyph = MiniGlyph.BOLT,
                size = VerticalPill.BATTERY_BOLT_DP.dp * scale,
                color = Green,
            )
            Spacer(Modifier.height(VerticalPill.BATTERY_BOLT_GAP_DP.dp * scale))
        }
        Text(
            text = if (percent >= 0) "$percent%" else "--",
            color = if (charging) Green else Color.White.copy(alpha = 0.92f),
            fontSize = (VerticalPill.BATTERY_FONT_SP * scale).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}
/** 세로 기둥 위쪽에 붙는 짧은 모드 이름. */
private fun verticalModeLabel(data: IslandData): String = when (data.mode) {
    IslandMode.MUSIC -> data.appLabel.ifEmpty { "음악" }
    IslandMode.NOTIFICATION -> data.appLabel.ifEmpty { "알림" }
    IslandMode.LIVE -> data.appLabel.ifEmpty { liveKindLabel(data.liveKind) }
    IslandMode.BLUETOOTH -> data.appLabel.ifEmpty { "블루투스" }
    IslandMode.TIMER -> "타이머"
    IslandMode.CHARGING -> "충전"
    IslandMode.ALBUM -> "앨범"
    IslandMode.IDLE -> ""
}

/** 세로 기둥에서 가장 중요한 한 줄(제목·남은 시간·배터리). */
private fun verticalPrimaryText(data: IslandData): String = when (data.mode) {
    IslandMode.MUSIC -> data.title.substringBefore(" (").ifEmpty { "재생 중" }
    IslandMode.NOTIFICATION -> data.title.ifEmpty { "새 알림" }
    IslandMode.LIVE -> data.etaText.ifEmpty {
        data.destination.ifEmpty { liveKindLabel(data.liveKind) }
    }
    IslandMode.BLUETOOTH -> if (data.batteryPercent >= 0) "${data.batteryPercent}%" else "연결됨"
    IslandMode.TIMER -> formatSeconds(data.timerRemainingSec)
    IslandMode.CHARGING -> if (data.batteryPercent >= 0) "${data.batteryPercent}%" else "충전"
    IslandMode.ALBUM -> if (data.photoCount > 0) {
        "${data.photoIndex + 1} / ${data.photoCount}"
    } else {
        "비어 있음"
    }
    IslandMode.IDLE -> ""
}

/** 세로 기둥의 보조 한 줄(보낸 사람·가수·목적지). */
private fun verticalSecondaryText(data: IslandData): String = when (data.mode) {
    IslandMode.MUSIC, IslandMode.NOTIFICATION -> data.subtitle
    IslandMode.LIVE -> data.destination.ifEmpty { data.subtitle }
    IslandMode.BLUETOOTH -> data.subtitle.ifEmpty { "연결됨" }
    IslandMode.TIMER, IslandMode.CHARGING, IslandMode.ALBUM, IslandMode.IDLE -> ""
}

// --------------------------------------------------------------- 미니 아이콘

/** 기본 알약에 쓰는 작은 선 아이콘. 이모지 대신 직접 그려 색·굵기를 통일합니다. */
private enum class MiniGlyph { SPEAKER, SILENT, VIBRATE, WIFI, WIFI_OFF, ALARM, AIRPLANE, BOLT }

@Composable
private fun StatusGlyph(glyph: MiniGlyph, size: Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeWidth = minOf(w, h) * 0.12f
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            MiniGlyph.SPEAKER -> {
                val path = Path().apply {
                    moveTo(w * 0.12f, h * 0.40f)
                    lineTo(w * 0.28f, h * 0.40f)
                    lineTo(w * 0.50f, h * 0.20f)
                    lineTo(w * 0.50f, h * 0.80f)
                    lineTo(w * 0.28f, h * 0.60f)
                    lineTo(w * 0.12f, h * 0.60f)
                    close()
                }
                drawPath(path, color)
                listOf(0.17f, 0.32f).forEach { factor ->
                    val radius = w * factor
                    drawArc(
                        color = color,
                        startAngle = -52f,
                        sweepAngle = 104f,
                        useCenter = false,
                        topLeft = Offset(w * 0.5f - radius, h * 0.5f - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }
            MiniGlyph.SILENT -> {
                val path = Path().apply {
                    moveTo(w * 0.06f, h * 0.42f)
                    lineTo(w * 0.18f, h * 0.42f)
                    lineTo(w * 0.36f, h * 0.24f)
                    lineTo(w * 0.36f, h * 0.76f)
                    lineTo(w * 0.18f, h * 0.58f)
                    lineTo(w * 0.06f, h * 0.58f)
                    close()
                }
                drawPath(path, color)
                drawLine(
                    color = color,
                    start = Offset(w * 0.56f, h * 0.26f),
                    end = Offset(w * 0.92f, h * 0.74f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.92f, h * 0.26f),
                    end = Offset(w * 0.56f, h * 0.74f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
            MiniGlyph.VIBRATE -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(w * 0.38f, h * 0.12f),
                    size = Size(w * 0.24f, h * 0.76f),
                    cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
                    style = stroke,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.22f, h * 0.34f),
                    end = Offset(w * 0.22f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.78f, h * 0.34f),
                    end = Offset(w * 0.78f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
            MiniGlyph.WIFI, MiniGlyph.WIFI_OFF -> {
                val wifiColor = if (glyph == MiniGlyph.WIFI_OFF) color.copy(alpha = 0.5f) else color
                val center = Offset(w * 0.5f, h * 0.84f)
                listOf(0.20f, 0.38f, 0.56f).forEach { radiusFactor ->
                    val radius = minOf(w, h) * radiusFactor
                    drawArc(
                        color = wifiColor,
                        startAngle = 215f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = stroke,
                    )
                }
                drawCircle(color = wifiColor, radius = minOf(w, h) * 0.08f, center = center)
                if (glyph == MiniGlyph.WIFI_OFF) {
                    drawLine(
                        color = color,
                        start = Offset(w * 0.12f, h * 0.16f),
                        end = Offset(w * 0.88f, h * 0.84f),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                }
            }
            MiniGlyph.ALARM -> {
                drawCircle(
                    color = color,
                    radius = minOf(w, h) * 0.34f,
                    center = Offset(w * 0.5f, h * 0.54f),
                    style = stroke,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.5f, h * 0.54f),
                    end = Offset(w * 0.5f, h * 0.34f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = color,
                    start = Offset(w * 0.5f, h * 0.54f),
                    end = Offset(w * 0.64f, h * 0.60f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
            MiniGlyph.AIRPLANE -> {
                // 위를 향한 비행기 실루엣(기수·주날개·꼬리날개).
                val path = Path().apply {
                    moveTo(w * 0.50f, h * 0.03f)
                    lineTo(w * 0.58f, h * 0.30f)
                    lineTo(w * 0.96f, h * 0.52f)
                    lineTo(w * 0.96f, h * 0.62f)
                    lineTo(w * 0.58f, h * 0.56f)
                    lineTo(w * 0.56f, h * 0.78f)
                    lineTo(w * 0.74f, h * 0.90f)
                    lineTo(w * 0.74f, h * 0.96f)
                    lineTo(w * 0.50f, h * 0.89f)
                    lineTo(w * 0.26f, h * 0.96f)
                    lineTo(w * 0.26f, h * 0.90f)
                    lineTo(w * 0.44f, h * 0.78f)
                    lineTo(w * 0.42f, h * 0.56f)
                    lineTo(w * 0.04f, h * 0.62f)
                    lineTo(w * 0.04f, h * 0.52f)
                    lineTo(w * 0.42f, h * 0.30f)
                    close()
                }
                drawPath(path, color)
            }
            MiniGlyph.BOLT -> {
                val path = Path().apply {
                    moveTo(w * 0.60f, h * 0.04f)
                    lineTo(w * 0.24f, h * 0.56f)
                    lineTo(w * 0.46f, h * 0.56f)
                    lineTo(w * 0.38f, h * 0.96f)
                    lineTo(w * 0.78f, h * 0.42f)
                    lineTo(w * 0.52f, h * 0.42f)
                    close()
                }
                drawPath(path, color)
            }
        }
    }
}

@Composable
private fun MusicProgress(data: IslandData, scale: Float) {
    val fraction = if (data.durationMs > 0L) {
        (data.positionMs.toFloat() / data.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
    ) {
        Text(
            text = formatMillis(data.positionMs),
            color = MutedText,
            fontSize = (10f * scale).sp,
            fontFamily = FontFamily.Monospace,
        )
        ProgressTrack(fraction, scale, Modifier.weight(1f))
        Text(
            text = formatMillis(data.durationMs),
            color = MutedText,
            fontSize = (10f * scale).sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun TimerProgress(data: IslandData, scale: Float) {
    val total = data.timerTotalSec.coerceAtLeast(1)
    val fraction = (data.timerRemainingSec.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
    ) {
        Text(
            text = "00:00",
            color = MutedText,
            fontSize = (10f * scale).sp,
            fontFamily = FontFamily.Monospace,
        )
        ProgressTrack(fraction, scale, Modifier.weight(1f), from = Amber, to = Color(0xFFEF4444))
        Text(
            text = formatSeconds(total),
            color = MutedText,
            fontSize = (10f * scale).sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

/** 내비·배달 진행률. 진행률이 없는 알림은 남은 시간·목적지만 한 줄로 보여 줍니다. */
@Composable
private fun LiveProgress(data: IslandData, scale: Float) {
    val accent = liveAccent(data.liveKind)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
    ) {
        Text(
            text = data.etaText.ifEmpty { "이동 중" },
            color = accent,
            fontSize = (11f * scale).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
        if (data.progressFraction >= 0f) {
            ProgressTrack(data.progressFraction, scale, Modifier.weight(1f), from = accent, to = Green)
        } else {
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp * scale)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            )
        }
        Text(
            text = data.destination.ifEmpty { liveKindLabel(data.liveKind) },
            color = MutedText,
            fontSize = (10f * scale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 블루투스 기기 배터리 — 큰 % 와 막대. 배터리를 못 읽는 기기는 '연결됨'만 보여 줍니다. */
@Composable
private fun BluetoothBattery(data: IslandData, scale: Float) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
    ) {
        if (data.batteryPercent < 0) {
            Text(
                text = "배터리 정보를 읽을 수 없는 기기입니다",
                color = MutedText,
                fontSize = (10.5f * scale).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            return@Row
        }
        Text(
            text = "${data.batteryPercent}%",
            color = if (data.batteryPercent >= 30) Green else Amber,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
        ProgressTrack(
            fraction = data.batteryPercent / 100f,
            scale = scale,
            modifier = Modifier.weight(1f),
            from = if (data.batteryPercent >= 30) Green else Amber,
            to = if (data.batteryPercent >= 30) Accent else Color(0xFFEF4444),
        )
        Text(
            text = "배터리",
            color = MutedText,
            fontSize = (10f * scale).sp,
        )
    }
}

@Composable
private fun ProgressTrack(
    fraction: Float,
    scale: Float,
    modifier: Modifier = Modifier,
    from: Color = Accent,
    to: Color = Green,
) {
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .height(5.dp * scale)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.14f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(shape)
                .background(Brush.horizontalGradient(listOf(from, to)))
        )
    }
}

@Composable
private fun OpenAppChip(scale: Float, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.15f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 10.dp * scale, vertical = 5.dp * scale),
    ) {
        Text(
            text = "앱 열기 ↗",
            color = Color.White,
            fontSize = (11f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun Badge(text: String, scale: Float) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 9.dp * scale, vertical = 4.dp * scale),
    ) {
        Text(
            text = text,
            color = Color(0xFFF3F6FC),
            fontSize = (11f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun PillButton(
    text: String,
    primary: Boolean,
    scale: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(38.dp * scale)
            .clip(RoundedCornerShape(12.dp * scale))
            .background(if (primary) Color.White else Color.White.copy(alpha = 0.10f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (primary) Color(0xFF0B0E14) else Color.White,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

// ------------------------------------------------------------------- 부품

@Composable
private fun LeadingArt(data: IslandData, size: Dp) {
    val background = when (data.mode) {
        IslandMode.MUSIC -> Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF818CF8)))
        IslandMode.NOTIFICATION -> Brush.linearGradient(listOf(Color(0xFFFEE500), Color(0xFFF7D000)))
        IslandMode.TIMER -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFEF4444)))
        IslandMode.CHARGING -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))
        IslandMode.LIVE -> when (data.liveKind) {
            LiveKind.DELIVERY -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFEA580C)))
            LiveKind.RIDE -> Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)))
            else -> Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF22D3EE)))
        }
        IslandMode.BLUETOOTH -> Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF6366F1)))
        IslandMode.ALBUM -> Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF8B5CF6)))
        IslandMode.IDLE -> Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = data.art ?: data.icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = data.glyph.ifEmpty { "•" },
                fontSize = (size.value * 0.46f).sp,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun Equalizer(playing: Boolean, color: Color, height: Dp) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    Row(
        modifier = Modifier.height(height),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(4) { index ->
            val animated by transition.animateFloat(
                initialValue = 3f,
                targetValue = height.value,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 360 + index * 90, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "bar$index",
            )
            Box(
                Modifier
                    .width(2.5.dp)
                    .height(if (playing) animated.dp else 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

private fun formatSeconds(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val minutes = safe / 60
    val seconds = safe % 60
    return "%02d:%02d".format(minutes, seconds)
}

private fun formatMillis(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

// ------------------------------------------------------- 앱 서랍 / 전자 앨범

/**
 * 꾹 누르면 열리는 앱 서랍·상용구·메모의 **내용**. 위쪽 탭으로 앱 서랍 ↔ 상용구·메모를 오갑니다.
 *
 * v1.4.1 — 이제 패널이 아니라 **알약 몸통 안의 내용**입니다. 검은 몸통·테두리·곡률·클립은 부모
 * (`IslandView` 의 알약 Box)가 알림 카드와 똑같이 맡고, 여기서는 내용만 그립니다.
 *
 * - 폭은 [contentWidth](다 열린 폭)로 **한 번만** 배치합니다. 몸통이 자라는 동안 부모가 몸통 밖을
 *   잘라 보여 주므로, 자라는 중에 탭·아이콘이 줄바꿈되거나 가운데로 모이지 않습니다.
 * - [topInset] 은 알약이 있던 자리(카메라 홀)를 비우는 여백입니다 — 알림 카드처럼 내용이 펀치홀과
 *   겹치지 않습니다.
 */
@Composable
private fun DrawerContent(
    apps: List<IslandAppShortcut>,
    tab: DrawerTab,
    snippets: List<Snippet>,
    memos: List<QuickMemo>,
    memoEditing: Boolean,
    memoEditingId: String?,
    memoEditingText: String,
    scale: Float,
    /** 다 열렸을 때의 폭 — 내용(아이콘·탭·✕)은 이 폭 기준으로 배치합니다. */
    contentWidth: Dp,
    /** 위쪽 알약(카메라 홀) 자리를 비우는 여백. */
    topInset: Dp,
    modifier: Modifier = Modifier,
    onSelectTab: (DrawerTab) -> Unit,
    onLaunchApp: (String) -> Unit,
    onCopySnippet: (String) -> Unit,
    onCopyMemo: (String) -> Unit,
    onNewMemo: () -> Unit,
    onEditMemo: (String) -> Unit,
    onSaveMemo: (String) -> Unit,
    onCancelMemo: () -> Unit,
    onDeleteMemo: (String) -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = modifier
            .requiredWidth(contentWidth)
            .padding(
                start = 10.dp * scale,
                end = 10.dp * scale,
                top = 8.dp * scale + topInset,
                bottom = 8.dp * scale,
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DrawerTabChip("앱 서랍", tab == DrawerTab.APPS, scale) { onSelectTab(DrawerTab.APPS) }
            Spacer(Modifier.width(4.dp * scale))
            DrawerTabChip("상용구·메모", tab == DrawerTab.SNIPPETS, scale) {
                onSelectTab(DrawerTab.SNIPPETS)
            }
            Spacer(Modifier.weight(1f))
            // 닫기 ✕ 도 터치 영역 30dp 로 넉넉하게 잡습니다(보이는 원은 20dp).
            Box(
                modifier = Modifier
                    .size(30.dp * scale)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp * scale)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", color = Color.White.copy(alpha = 0.8f), fontSize = (10f * scale).sp)
                }
            }
        }
        Spacer(Modifier.height(6.dp * scale))
        when (tab) {
            DrawerTab.APPS -> DrawerApps(apps, scale, onLaunchApp)
            DrawerTab.SNIPPETS -> if (memoEditing) {
                MemoEditor(
                    editingId = memoEditingId,
                    initialText = memoEditingText,
                    scale = scale,
                    onSave = onSaveMemo,
                    onCancel = onCancelMemo,
                )
            } else {
                SnippetMemoList(
                    snippets = snippets,
                    memos = memos,
                    scale = scale,
                    onCopySnippet = onCopySnippet,
                    onCopyMemo = onCopyMemo,
                    onNewMemo = onNewMemo,
                    onEditMemo = onEditMemo,
                    onDeleteMemo = onDeleteMemo,
                )
            }
        }
    }
}

/** 앱 서랍 탭 — 실제 앱 아이콘 + 이름 5칸. */
@Composable
private fun DrawerApps(
    apps: List<IslandAppShortcut>,
    scale: Float,
    onLaunchApp: (String) -> Unit,
) {
    if (apps.isEmpty()) {
        Text(
            text = "등록된 앱이 없습니다. 앱 설정에서 앱 추가를 눌러 주세요.",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = (10.5f * scale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp * scale)) {
        val shown = apps.take(5)
        shown.forEach { app ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp * scale))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onLaunchApp(app.packageName) }
                    .padding(vertical = 5.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppIcon(app, size = 38.dp * scale)
                Spacer(Modifier.height(4.dp * scale))
                Text(
                    text = app.label,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = (9.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // 5개보다 적으면 빈칸으로 두어 아이콘 크기가 흔들리지 않게 합니다.
        repeat((5 - shown.size).coerceAtLeast(0)) {
            Spacer(Modifier.weight(1f))
        }
    }
}

/** 패널 위쪽의 탭 칩. 고른 탭만 밝게 보입니다. */
@Composable
private fun DrawerTabChip(
    label: String,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 9.dp * scale, vertical = 6.dp * scale),
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else MutedText,
            fontSize = (10f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 패널 안의 작은 동작 칩(＋ 새 메모, 저장, 취소). */
@Composable
private fun DrawerChip(
    label: String,
    primary: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (primary) Accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() }
            .padding(horizontal = 9.dp * scale, vertical = 6.dp * scale),
    ) {
        Text(
            text = label,
            color = if (primary) Accent else Color.White.copy(alpha = 0.85f),
            fontSize = (9.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 메모 옆 연필·✕ 같은 작은 아이콘 버튼. */
@Composable
private fun MiniIconButton(
    glyph: String,
    scale: Float,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(26.dp * scale)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = color, fontSize = (9.5f * scale).sp)
    }
}

/** 상용구·메모 탭 — 상용구는 한 번 탭하면 복사, 메모는 복사·수정·삭제. */
@Composable
private fun SnippetMemoList(
    snippets: List<Snippet>,
    memos: List<QuickMemo>,
    scale: Float,
    onCopySnippet: (String) -> Unit,
    onCopyMemo: (String) -> Unit,
    onNewMemo: () -> Unit,
    onEditMemo: (String) -> Unit,
    onDeleteMemo: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp * scale)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DrawerChip("＋ 새 메모", true, scale) { onNewMemo() }
            Spacer(Modifier.weight(1f))
            Text(
                text = "상용구 ${snippets.size} · 메모 ${memos.size}",
                color = MutedText,
                fontSize = (8.5f * scale).sp,
                maxLines = 1,
            )
        }
        if (snippets.isEmpty() && memos.isEmpty()) {
            Text(
                text = "설정 앱에서 상용구를 추가하거나\n＋ 새 메모로 바로 적어 두세요.",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = (9.5f * scale).sp,
                lineHeight = (13f * scale).sp,
            )
        }
        snippets.take(3).forEach { snippet ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp * scale))
                    .background(Color.White.copy(alpha = 0.05f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onCopySnippet(snippet.id) }
                    .padding(horizontal = 8.dp * scale, vertical = 6.dp * scale),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = snippet.title,
                        color = Color.White,
                        fontSize = (10.5f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "복사",
                        color = Accent,
                        fontSize = (8.5f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = snippet.body.replace("\n", " "),
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = (9.5f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        memos.take(3).forEach { memo ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp * scale))
                    .background(Color.White.copy(alpha = 0.05f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onCopyMemo(memo.id) }
                    .padding(start = 8.dp * scale, end = 2.dp * scale, top = 4.dp * scale, bottom = 4.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = memo.text.replace("\n", " "),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = (9.5f * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                MiniIconButton("✎", scale, Color.White.copy(alpha = 0.72f)) {
                    onEditMemo(memo.id)
                }
                MiniIconButton("✕", scale, Color.White.copy(alpha = 0.6f)) {
                    onDeleteMemo(memo.id)
                }
            }
        }
        if (snippets.size > 3 || memos.size > 3) {
            Text(
                text = "나머지는 앱 설정에서 볼 수 있어요",
                color = MutedText,
                fontSize = (8.5f * scale).sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * 빠른 메모 입력창.
 *
 * 오버레이 창은 평소 `FLAG_NOT_FOCUSABLE` 이라 키보드를 받지 못합니다. 서비스가 이 입력창을 열 때만
 * 플래그를 잠시 풀고(`SOFT_INPUT_STATE_ALWAYS_VISIBLE`) 키보드를 올리며, 저장·취소·서랍 닫힘에서
 * 곧바로 되돌립니다. 여기서는 뜨자마자 입력창에 포커스를 준비만 합니다.
 */
@Composable
private fun MemoEditor(
    editingId: String?,
    initialText: String,
    scale: Float,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var text by remember(editingId) { mutableStateOf(initialText) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(editingId) {
        // 창이 포커스를 받을 시간을 조금 준 뒤 입력창으로 커서를 옮깁니다.
        // 첫 시도가 창 포커스보다 빨랐을 수 있어 한 번 더 시도합니다(이미 포커스면 무해).
        delay(300L)
        runCatching { focusRequester.requestFocus() }
        delay(450L)
        runCatching { focusRequester.requestFocus() }
    }
    val shape = RoundedCornerShape(12.dp * scale)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Accent.copy(alpha = 0.45f), shape)
            .padding(horizontal = 8.dp * scale, vertical = 6.dp * scale),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 30.dp * scale),
        ) {
            if (text.isEmpty()) {
                Text(
                    text = "메모를 입력하세요",
                    color = MutedText,
                    fontSize = (10f * scale).sp,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { value -> if (value.length <= 500) text = value },
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = (10.5f * scale).sp,
                ),
                cursorBrush = SolidColor(Accent),
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 30.dp * scale)
                    .focusRequester(focusRequester),
            )
        }
        Spacer(Modifier.height(4.dp * scale))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${text.length} / 500",
                color = MutedText,
                fontSize = (8.5f * scale).sp,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            DrawerChip("저장", true, scale) { onSave(text) }
            Spacer(Modifier.width(4.dp * scale))
            DrawerChip("취소", false, scale) { onCancel() }
        }
    }
}

/** 앱 서랍·설정 화면 공용 앱 아이콘. 아이콘을 못 읽으면 이름 첫 글자로 대신합니다. */
@Composable
private fun AppIcon(app: IslandAppShortcut, size: Dp) {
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
                color = Color.White,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/** 알약·카드에 놓는 작은 사진 썸네일. 누르면 전자 앨범이 열립니다. */
@Composable
private fun AlbumThumb(bitmap: Bitmap, size: Dp, onClick: () -> Unit) {
    val shape = RoundedCornerShape(size * 0.3f)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "전자 앨범 사진",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * 확장된 전자 앨범 — 사진이 알약을 꽉 채웁니다.
 * 10초 자동 남김은 서비스가 담당하고, 여기서는 좌우 탭·스와이프와 닫기 버튼을 맡습니다.
 */
@Composable
private fun AlbumExpanded(
    data: IslandData,
    scale: Float,
    onStep: (Int) -> Unit,
    onClose: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        val photo = data.photo
        if (photo != null) {
            Image(
                bitmap = photo.asImageBitmap(),
                contentDescription = "전자 앨범 사진 ${data.photoIndex + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF1F2937), Color(0xFF0B0E14)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "사진을 불러오는 중",
                    color = MutedText,
                    fontSize = (12f * scale).sp,
                )
            }
        }

        // 사진 위 탭 영역 — 왼쪽은 이전, 가운데는 닫기, 오른쪽은 다음 사진.
        // v1.3.0: ✕ 를 찾지 않아도 사진 가운데를 한 번 짧게 탭하면 앨범이 닫힙니다.
        Row(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onStep(-1) },
            )
            Box(
                modifier = Modifier
                    .width(84.dp * scale)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onClose() },
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onStep(1) },
            )
        }

        // 위쪽 가독성 스크림 (밝은 사진에서도 숫자가 보이게).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp * scale)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                // 상단 바 여백을 눌러도 사진이 넘어가지 않도록 이 줄이 탭을 직접 받습니다.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {}
                .padding(start = 12.dp * scale, end = 10.dp * scale, top = 10.dp * scale)
                .zIndex(2f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${data.photoIndex + 1} / ${data.photoCount}",
                color = Color.White,
                fontSize = (11f * scale).sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
            Spacer(Modifier.width(6.dp * scale))
            Text(
                text = "10초 자동",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = (10f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            // v1.3.0: 터치 영역 40dp(보이는 원 30dp). 모서리에서 살짝 빗나가도 닫기가 눌립니다.
            Box(
                modifier = Modifier
                    .size(40.dp * scale)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp * scale)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✕",
                        color = Color.White,
                        fontSize = (13f * scale).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // 상단 ✕ 까지 손이 안 가도 되도록 아래쪽에도 작은 '닫기' 칩을 둡니다.
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp * scale, bottom = 10.dp * scale)
                .zIndex(2f)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.5f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onClose() }
                .padding(horizontal = 10.dp * scale, vertical = 5.dp * scale),
        ) {
            Text(
                text = "닫기",
                color = Color.White,
                fontSize = (9.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        if (data.photoCount > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 7.dp * scale),
                horizontalArrangement = Arrangement.spacedBy(3.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val active = data.photoIndex.coerceIn(0, data.photoCount - 1)
                repeat(data.photoCount.coerceAtMost(12)) { dot ->
                    Box(
                        Modifier
                            .size(3.dp * scale)
                            .clip(CircleShape)
                            .background(
                                if (dot == active) Color.White.copy(alpha = 0.95f)
                                else Color.White.copy(alpha = 0.35f)
                            )
                    )
                }
            }
        }
    }
}

// ------------------------------------------------ v1.6.5 모션 끊김 개선용 모디파이어·측정기
// (v1.6.3 의 지연 읽기·내용 리플로우 제거만 옮긴 것입니다. 고정 스테이지·지연 축소는 넣지 않았습니다.)

/**
 * 알약 중심·카메라 홀 중심의 **절대 X(px)** 를 레이아웃 콜백에서만 기억하는 작은 측정기 (v1.6.5).
 *
 * 둘 다 `onGloballyPositioned` 에서 들어오고, 화면 계산에 실제로 쓰는 값은 그 **차이(홀 어긋남, dp)**
 * 하나입니다. v1.6.4 까지는 절대 좌표를 상태로 두어 폭 스프링이 도는 동안(둘 다 매 프레임 함께
 * 움직임) 콜백이 매 프레임 상태를 바꾸며 `IslandView` 를 다시 구성했습니다. 이제 절대 좌표는
 * 여기에만 두고, 차이가 0.3dp 이상 바뀔 때(모드가 바뀔 때 등)만 상태를 갱신합니다.
 */
private class HoleMeasure {
    private var pillCenterPx: Float = Float.NaN
    private var holeCenterPx: Float = Float.NaN
    private var lastOffsetDp: Float = Float.NaN

    fun setPillCenter(px: Float, density: Density, publish: (Float) -> Unit) {
        if (px.isNaN()) return
        pillCenterPx = px
        publishOffset(density, publish)
    }

    fun setHoleCenter(px: Float, density: Density, publish: (Float) -> Unit) {
        if (px.isNaN()) return
        holeCenterPx = px
        publishOffset(density, publish)
    }

    private fun publishOffset(density: Density, publish: (Float) -> Unit) {
        if (pillCenterPx.isNaN() || holeCenterPx.isNaN()) return
        val offsetDp = with(density) { (holeCenterPx - pillCenterPx).toDp().value }
        if (lastOffsetDp.isNaN() || abs(offsetDp - lastOffsetDp) >= 0.3f) {
            lastOffsetDp = offsetDp
            publish(offsetDp)
        }
    }
}

/**
 * v1.6.5 — 몸통 `Box` 의 크기를 **측정(레이아웃) 단계**에서 스프링 값으로 정합니다.
 *
 * 스프링 값(`Animatable.value`)을 이 람다 안에서만 읽으므로 스냅샷 읽기가 레이아웃 단계에만
 * 등록됩니다 — 스프링이 매 프레임 바뀌어도 컴포지션(재구성)은 일어나지 않고 몸통의 측정·배치만
 * 갱신됩니다. 표시 크기 클램프는 v1.6.0 그대로 [IslandMotion.displaySizeDp] 가 맡습니다.
 */
private fun Modifier.islandBodySize(
    widthAnim: Animatable<Dp, AnimationVector1D>,
    heightAnim: Animatable<Dp, AnimationVector1D>,
    targetWidthDp: Float,
    targetHeightDp: Float,
    widthCollapsing: Boolean,
    heightCollapsing: Boolean,
    maxWidthDp: Float,
    maxHeightDp: Float,
    squashWidthDp: Float,
    squashHeightDp: Float,
): Modifier = this.layout { measurable, _ ->
    val wDp = IslandMotion.displaySizeDp(
        rawDp = widthAnim.value.value,
        targetDp = targetWidthDp,
        collapsing = widthCollapsing,
        maxDp = maxWidthDp,
        squashDp = squashWidthDp,
    )
    val hDp = IslandMotion.displaySizeDp(
        rawDp = heightAnim.value.value,
        targetDp = targetHeightDp,
        collapsing = heightCollapsing,
        maxDp = maxHeightDp,
        squashDp = squashHeightDp,
    )
    val wPx = wDp.dp.roundToPx().coerceAtLeast(0)
    val hPx = hDp.dp.roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
    layout(wPx, hPx) { placeable.place(0, 0) }
}

/**
 * v1.6.5 — 몸통 레이어: 모서리 곡률 클립과 접힘 스케일 탄성을 **레이어 단계**에서 스프링 값으로
 * 갱신합니다(`graphicsLayer` 블록 안의 읽기는 재구성·재측정 없이 레이어만 갱신).
 *
 * v1.6.4 의 `Modifier.clip(RoundedCornerShape(radiusAnim.value))`·`graphicsLayer { scaleX = … }` 는
 * 둘 다 컴포지션에서 스프링 값을 읽어 매 프레임 새 모디파이어를 만들었습니다. 품질(클립·스케일)은
 * 그대로입니다 — 클립은 같은 RenderNode 레이어 클립이고, 스케일은 몸통 중심 기준입니다.
 */
private fun Modifier.islandBodyLayer(
    widthAnim: Animatable<Dp, AnimationVector1D>,
    heightAnim: Animatable<Dp, AnimationVector1D>,
    radiusAnim: Animatable<Dp, AnimationVector1D>,
    targetWidthDp: Float,
    targetHeightDp: Float,
    widthCollapsing: Boolean,
    heightCollapsing: Boolean,
    widthCollapseFrom: Float,
    heightCollapseFrom: Float,
    collapseOvershoot: Float,
): Modifier = this.graphicsLayer {
    val wBounce = if (widthCollapsing) {
        IslandMotion.collapseBounceScale(
            rawDp = widthAnim.value.value,
            targetDp = targetWidthDp,
            startDp = widthCollapseFrom,
            overshootFraction = collapseOvershoot,
        )
    } else {
        1f
    }
    val hBounce = if (heightCollapsing) {
        IslandMotion.collapseBounceScale(
            rawDp = heightAnim.value.value,
            targetDp = targetHeightDp,
            startDp = heightCollapseFrom,
            overshootFraction = collapseOvershoot,
        )
    } else {
        1f
    }
    val bounce = minOf(wBounce, hBounce)
    scaleX = bounce
    scaleY = bounce
    shape = RoundedCornerShape(radiusAnim.value.value.dp)
    clip = true
}

/**
 * v1.6.5 — 몸통 배경(리얼 블랙)과 얇은 테두리(흰색 10%)를 **그리기 단계**에서 모서리 곡률 스프링
 * 값으로 그립니다. 매 프레임 새 `Shape` 을 넘겨 체인을 다시 만드는 대신 그림만 다시 그립니다.
 */
private fun Modifier.islandBodyChrome(
    radiusAnim: Animatable<Dp, AnimationVector1D>,
): Modifier = this
    .drawBehind {
        val radiusPx = radiusAnim.value.value * density
        drawRoundRect(color = IslandBlack, cornerRadius = CornerRadius(radiusPx))
    }
    .drawWithContent {
        drawContent()
        val radiusPx = radiusAnim.value.value * density
        drawRoundRect(
            color = Color.White.copy(alpha = 0.10f),
            cornerRadius = CornerRadius(radiusPx),
            style = Stroke(width = 1.dp.toPx()),
        )
    }

/**
 * v1.6.5 — 접힌 알약 내용 상자의 폭을 측정 단계에서 스프링 값으로 정합니다(높이는 알약 높이 그대로).
 * 서랍이 열려 있으면 [lockedWidthDp](알약 폭)에 멈춰서 사라지는 동안 시계·배터리가 양 끝으로
 * 늘어나지 않습니다(v1.4.1 규칙 그대로).
 */
private fun Modifier.islandCollapsedPillBox(
    widthAnim: Animatable<Dp, AnimationVector1D>,
    lockedWidthDp: Float?,
    targetWidthDp: Float,
    widthCollapsing: Boolean,
    maxWidthDp: Float,
    squashWidthDp: Float,
    heightDp: Float,
): Modifier = this.layout { measurable, _ ->
    val wDp = lockedWidthDp ?: IslandMotion.displaySizeDp(
        rawDp = widthAnim.value.value,
        targetDp = targetWidthDp,
        collapsing = widthCollapsing,
        maxDp = maxWidthDp,
        squashDp = squashWidthDp,
    )
    val wPx = wDp.dp.roundToPx().coerceAtLeast(0)
    val hPx = heightDp.dp.roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
    layout(wPx, hPx) { placeable.place(0, 0) }
}

/**
 * v1.6.5 — 펼친 카드·앨범 내용을 **펼친 최종 크기**(width × height)로 한 번만 측정·배치하고
 * 부모(몸통)의 가로 가운데·위쪽에 놓습니다. 몸통이 스프링으로 자라는 동안에도 내용이 매 프레임
 * 다시 줄바꿈되던 리플로우를 없앱니다 — 몸통 밖은 몸통 레이어 클립이 잘라 보여 줍니다.
 *
 * 보고하는 레이아웃 크기는 부모가 준 크기(몸통) 그대로이고, 내용만 최종 크기로 놓입니다.
 */
private fun Modifier.islandFixedContentBox(
    widthDp: Float,
    heightDp: Float,
): Modifier = this.layout { measurable, constraints ->
    val wPx = widthDp.dp.roundToPx().coerceAtLeast(0)
    val hPx = heightDp.dp.roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
    val outW = if (constraints.maxWidth == Constraints.Infinity) wPx else constraints.maxWidth
    val outH = if (constraints.maxHeight == Constraints.Infinity) hPx else constraints.maxHeight
    layout(outW, outH) {
        placeable.place((outW - wPx) / 2, 0)
    }
}
