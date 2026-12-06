package com.example.foldisland.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.foldisland.IslandAction
import com.example.foldisland.IslandData
import com.example.foldisland.IslandMode
import com.example.foldisland.IslandUiState
import com.example.foldisland.SoundMode
import com.example.foldisland.SystemStatus

// 배경은 완전 불투명 리얼 블랙입니다. 뒤에 있는 상태바 시·아이콘·삼성 Now Bar 가
// 비쳐 보이지 않도록 alpha 를 주지 않습니다.
private val IslandBlack = Color(0xFF000000)
private val MutedText = Color(0xFF8B95AB)
private val Accent = Color(0xFF38BDF8)
private val Green = Color(0xFF34D399)
private val Amber = Color(0xFFFBBF24)

/**
 * 시안 그대로의 다이나믹 아일랜드.
 * Idle(최소 알약) / Compact(음악·알림·타이머·충전) / Expanded(스프링으로 확장) 세 상태를 그립니다.
 */
@Composable
fun IslandView(
    ui: IslandUiState,
    modifier: Modifier = Modifier,
    onToggleExpanded: () -> Unit = {},
    onAction: (IslandAction) -> Unit = {},
) {
    val scale = ui.scale.coerceIn(0.7f, 1.35f)
    val idle = ui.data.mode == IslandMode.IDLE
    val status = ui.data.status
    // 시계·배터리 상태 알약(기본 ON). 이제 Idle 뿐 아니라 음악·알림·타이머·충전 Compact 에서도
    // 알약 양쪽 끝에 시계(왼쪽)·배터리(오른쪽)가 그대로 유지됩니다.
    val idleStatus = idle && status != null
    val compactStatus = !idle && status != null
    val idleWidth = if (idleStatus) 160.dp * scale else 96.dp * scale
    val idleHeight = if (idleStatus) 32.dp * scale else 30.dp * scale
    // 컴팩트(음악·알림·타이머·충전): 시계·배터리를 양쪽 끝에 고정하고 가운데 30dp(카메라 홀)를 비웁니다.
    // 화면 폭보다 넓어지지 않도록 minOf 로 잘라 커버/메인 모두에서 잘리지 않습니다.
    val compactMaxWidth = (ui.screenWidthDp - 24).coerceAtLeast(240).dp
    val compactWidth = if (compactStatus) minOf(292.dp * scale, compactMaxWidth) else 220.dp * scale
    val compactHeight = 36.dp * scale
    val maxExpandedWidth = (ui.screenWidthDp - 16).coerceAtLeast(200).dp
    val expandedWidth = minOf(376.dp * scale, maxExpandedWidth)
    val expandedHeight = when {
        idleStatus -> 204.dp * scale
        compactStatus -> 212.dp * scale
        else -> 188.dp * scale
    }

    val targetWidth = when {
        ui.expanded -> expandedWidth
        idle -> idleWidth
        else -> compactWidth
    }
    val targetHeight = when {
        ui.expanded -> expandedHeight
        idle -> idleHeight
        else -> compactHeight
    }
    val targetRadius = when {
        ui.expanded -> 26.dp * scale
        idle -> if (idleStatus) 16.dp * scale else 15.dp * scale
        else -> 18.dp * scale
    }

    val springSpec = spring<Dp>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
    val width by animateDpAsState(targetValue = targetWidth, animationSpec = springSpec, label = "islandWidth")
    val height by animateDpAsState(targetValue = targetHeight, animationSpec = springSpec, label = "islandHeight")
    val radius by animateDpAsState(targetValue = targetRadius, animationSpec = springSpec, label = "islandRadius")
    val shape = RoundedCornerShape(radius)

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(shape)
            .background(IslandBlack)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onToggleExpanded() },
    ) {
        // 유리처럼 살짝 빛나는 상단 하이라이트는 넣지 않습니다.
        // 완전 불투명 리얼 블랙을 유지해야 뒤의 상태바·Now Bar 가 비치지 않습니다.

        AnimatedVisibility(
            visible = !ui.expanded,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(90)),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (idleStatus) {
                val idleStat = ui.data.status
                if (idleStat != null) IdleStatusCompact(idleStat, scale)
            } else if (idle) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                    )
                }
            } else {
                CompactContent(ui.data, scale)
            }
        }

        AnimatedVisibility(
            visible = ui.expanded,
            enter = fadeIn(tween(220, delayMillis = 80)),
            exit = fadeOut(tween(80)),
            modifier = Modifier.fillMaxSize(),
        ) {
            val expandedStatus = ui.data.status
            if (idleStatus && expandedStatus != null) {
                IdleStatusExpanded(expandedStatus, scale, onAction)
            } else {
                ExpandedContent(ui.data, scale, onAction)
            }
        }
    }
}

// ------------------------------------------------------------------ Compact
//
// 커버 화면 가운데의 카메라 홀(약 30dp)을 가운데 여백으로 비워 두고
// 왼쪽 절반과 오른쪽 절반에만 내용을 배치합니다. 글자가 홀에 가려지지 않습니다.
private val CompactCameraGap = 30.dp
private val CompactSidePadding = 11.dp

@Composable
private fun CompactContent(data: IslandData, scale: Float) {
    val status = data.status
    if (status != null) {
        CompactStatusContent(data, status, scale)
    } else {
        CompactContentPlain(data, scale)
    }
}

/**
 * 음악·알림·타이머·충전이 떠 있는 Compact 상태.
 *
 * `[시각] [모드 왼쪽 요소] — (카메라 홀 30dp) — [모드 오른쪽 요소] [배터리 %]`
 * 처럼 **양쪽 끝에 시계와 배터리를 고정**해, 다른 알림이 와도 상태바 시계·배터리 자리를
 * 아일랜드가 계속 채워 줍니다. 가운데 30dp 는 카메라 홀 자리라 아무것도 그리지 않습니다.
 */
@Composable
private fun CompactStatusContent(data: IslandData, status: SystemStatus, scale: Float) {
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
        // 카메라 홀 자리 — 여기에는 아무것도 그리지 않습니다.
        Spacer(Modifier.width(CompactCameraGap * scale))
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
private fun CompactContentPlain(data: IslandData, scale: Float) {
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
        // 카메라 홀 자리 — 여기에는 아무것도 그리지 않습니다.
        Spacer(Modifier.width(CompactCameraGap * scale))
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
        IslandMode.IDLE -> Unit
    }
}

// ----------------------------------------------------------------- Expanded

@Composable
private fun ExpandedContent(
    data: IslandData,
    scale: Float,
    onAction: (IslandAction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp * scale, vertical = 16.dp * scale),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // 펼친 화면에서도 시각(왼쪽)·배터리(오른쪽)를 헤더에 유지합니다.
        val status = data.status
        if (status != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ClockCluster(status, scale, fontSize = 12f)
                Spacer(Modifier.weight(1f))
                BatteryCluster(status, scale, fontSize = 11f)
            }
        }
        // 음악일 때는 앨범 아트·제목 영역을 눌러도 재생 앱(스포티파이 등)이 열립니다.
        val openable = data.mode == IslandMode.MUSIC
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (openable) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onAction(IslandAction.OPEN_MEDIA_APP) }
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
                if (expandedSubtitle(data).isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = expandedSubtitle(data),
                        color = MutedText,
                        fontSize = (12f * scale).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                openable -> {
                    Spacer(Modifier.width(8.dp * scale))
                    OpenAppChip(scale) { onAction(IslandAction.OPEN_MEDIA_APP) }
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
            else -> Spacer(Modifier.height(4.dp))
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
            IslandMode.NOTIFICATION -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                PillButton("확인", true, scale, Modifier.weight(1f)) { onAction(IslandAction.OPEN_NOTIFICATION) }
                PillButton("닫기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.CLOSE) }
            }
            IslandMode.TIMER -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp * scale)) {
                PillButton("+1분", false, scale, Modifier.weight(1f)) { onAction(IslandAction.TIMER_ADD_MINUTE) }
                PillButton("정지", true, scale, Modifier.weight(1f)) { onAction(IslandAction.TIMER_STOP) }
                PillButton("접기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
            IslandMode.CHARGING -> Row {
                PillButton("최소화", true, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
            IslandMode.IDLE -> Row {
                PillButton("접기", false, scale, Modifier.weight(1f)) { onAction(IslandAction.MINIMIZE) }
            }
        }
    }
}

private fun expandedTitle(data: IslandData): String = when (data.mode) {
    IslandMode.TIMER -> "${formatSeconds(data.timerRemainingSec)} 남음"
    IslandMode.IDLE -> "다이나믹 아일랜드"
    else -> data.title.ifEmpty { "다이나믹 아일랜드" }
}

private fun expandedSubtitle(data: IslandData): String = when (data.mode) {
    IslandMode.IDLE -> "음악·알림·타이머·충전이 여기에 모입니다"
    IslandMode.TIMER -> data.subtitle.ifEmpty { "타이머가 끝나면 알려 드립니다" }
    else -> data.subtitle
}

// -------------------------------------------------- 시계·배터리(Idle·Compact 공용)

/** 컴팩트·확장 헤더의 맨 왼쪽 시각. 24시간제 'H:mm' 을 monospace 로 그려 폭이 흔들리지 않습니다. */
@Composable
private fun ClockCluster(status: SystemStatus, scale: Float, fontSize: Float) {
    Text(
        text = status.clock,
        color = Color.White,
        fontSize = (fontSize * scale).sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.Monospace,
        maxLines = 1,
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

// -------------------------------------------------- Idle 상태(시계·배터리)

/**
 * 기본 대기 알약
 * 왼쪽 = 현재 시각 + 필요할 때만 미니 아이콘(진동/무음, Wi-Fi 꺼짐/비행기 모드)
 * 가운데 = 카메라 홀 여유 공간 · 오른쪽 = 배터리 % (충전 중이면 초록 ⚡)
 */
@Composable
private fun IdleStatusCompact(status: SystemStatus, scale: Float) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = status.clock,
            color = Color.White,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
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
        Spacer(Modifier.weight(1f))
        if (status.charging) {
            StatusGlyph(glyph = MiniGlyph.BOLT, size = 10.dp * scale, color = Green)
            Spacer(Modifier.width(2.dp * scale))
        }
        Text(
            text = if (status.batteryPercent >= 0) "${status.batteryPercent}%" else "--",
            color = if (status.charging) Green else Color.White.copy(alpha = 0.92f),
            fontSize = (12f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
    }
}

/**
 * 기본 대기 알약을 눌러 펼쳤을 때: 시각·날짜·배터리와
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
            .padding(horizontal = 18.dp * scale, vertical = 15.dp * scale),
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
