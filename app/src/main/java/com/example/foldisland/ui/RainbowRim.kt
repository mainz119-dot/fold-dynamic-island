package com.example.foldisland.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.foldisland.IslandMode
import kotlinx.coroutines.delay
import kotlin.math.min

/**
 * 알약 외곽선을 따라 도는 **무지개 테두리 빛** (v1.4.0).
 *
 * 알약을 그리는 Box 안에 `Modifier.matchParentSize()` 로 겹쳐 그립니다. 알약 모양(둥근 사각형)의
 * 안쪽에만 그리므로 콘텐츠나 카메라 홀을 가리지 않고, 창 밖으로도 나가지 않습니다.
 *
 * - [pulseAt]: 새 알림이 도착한 시각(ms). 0 이면 펄스 없음. 값이 바뀌면 3.8초 타이머가 **리셋**됩니다.
 * - [musicEnabled]/[pulseEnabled]: 설정의 `음악 무지개 테두리` / `알림 무지개 테두리` 스위치.
 * - [allowed]: 접힌 알약일 때만 true (펼친 카드·앱 서랍에서는 숨김).
 *
 * 시간·조건·색 계산은 모두 [RainbowBorder] 의 순수 함수가 맡고, 여기서는 프레임마다 밝기·회전
 * 위치만 갱신해 그립니다. 빛이 없을 때는 프레임 루프도 돌지 않습니다.
 */
@Composable
fun RainbowPillRim(
    cornerRadiusDp: () -> Float,
    pulseAt: Long,
    pulseEnabled: Boolean,
    musicEnabled: Boolean,
    mode: IslandMode,
    playing: Boolean,
    allowed: Boolean,
    modifier: Modifier = Modifier,
) {
    // ---------------------------------------------------------------- 음악 빛
    // 재생 중이면 0.6초 동안 밝아지고, 일시정지·종료되면 0.8초 동안 흐려집니다.
    val musicTarget = if (
        RainbowBorder.rimVisible(
            enabled = musicEnabled,
            collapsed = allowed,
            active = RainbowBorder.musicActive(mode, playing),
        )
    ) 1f else 0f
    val musicLevelRaw by animateFloatAsState(
        targetValue = musicTarget,
        animationSpec = tween(
            durationMillis = if (musicTarget > 0f) {
                RainbowBorder.MUSIC_FADE_IN_MS
            } else {
                RainbowBorder.MUSIC_STOP_MS
            },
        ),
        label = "rainbowMusicLevel",
    )
    // 카드를 펼치거나 앱 서랍을 여는 순간에는 알약 모양이 아니므로 **바로** 숨깁니다
    // (흐려지는 동안 커다란 카드 외곽선에 빛이 남아 어색해지는 것을 막습니다).
    val musicLevel = if (allowed) musicLevelRaw else 0f

    // ------------------------------------------------------------ 알림 펄스 빛
    var pulseLevel by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(pulseAt, pulseEnabled, allowed) {
        // 새 알림이 연달아 오면 이 효과가 다시 시작되어 밝기가 1로 돌아가고 타이머가 리셋됩니다.
        if (pulseAt <= 0L || !pulseEnabled || !allowed) {
            pulseLevel = 0f
            return@LaunchedEffect
        }
        pulseLevel = 1f
        delay(RainbowBorder.PULSE_HOLD_MS)
        val fadeStart = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val elapsed = (frame - fadeStart) / 1_000_000f
            pulseLevel = RainbowBorder.pulseAlpha(RainbowBorder.PULSE_HOLD_MS + elapsed.toLong())
            if (elapsed >= RainbowBorder.PULSE_FADE_MS) break
        }
        pulseLevel = 0f
    }

    // ---------------------------------------------------------------- 회전 위치
    var musicPhase by remember { mutableFloatStateOf(0f) }
    val musicRunning = musicLevel > 0.004f
    LaunchedEffect(musicRunning) {
        if (!musicRunning) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val dtMs = (frame - last) / 1_000_000f
            last = frame
            // 사라지는 동안에는 회전도 함께 느려집니다.
            val speed = RainbowBorder.musicTurnSpeed(musicLevelRaw)
            musicPhase = RainbowBorder.normalize01(
                musicPhase + dtMs * speed / RainbowBorder.MUSIC_TURN_MS,
            )
        }
    }

    var pulsePhase by remember { mutableFloatStateOf(0f) }
    val pulseRunning = pulseLevel > 0.004f
    LaunchedEffect(pulseRunning) {
        if (!pulseRunning) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            val dtMs = (frame - last) / 1_000_000f
            last = frame
            pulsePhase = RainbowBorder.normalize01(
                pulsePhase + dtMs / RainbowBorder.PULSE_TURN_MS,
            )
        }
    }

    if (musicLevel <= 0.004f && pulseLevel <= 0.004f) return

    // v1.6.5: 곡률은 **그리는 순간** 읽습니다 — 몸통 모서리 곡률 스프링이 매 프레임 바뀌어도
    // 이 컴포저블이 재구성되지 않고, 빛이 도는 동안에만 그림만 다시 그립니다.
    Canvas(modifier) {
        val radiusDp = cornerRadiusDp()
        if (musicLevel > 0.004f) {
            drawRainbowRing(
                cornerRadiusDp = radiusDp,
                phase = musicPhase,
                level = musicLevel,
                comet = false,
                rimAlpha = 1f,
            )
        }
        if (pulseLevel > 0.004f) {
            // 둘레 전체를 옅게 깐 뒤, 밝은 혜성 하나가 그 위를 돕니다.
            drawRainbowRing(
                cornerRadiusDp = radiusDp,
                phase = pulsePhase,
                level = pulseLevel,
                comet = false,
                rimAlpha = RainbowBorder.PULSE_RIM_ALPHA,
            )
            drawRainbowRing(
                cornerRadiusDp = radiusDp,
                phase = pulsePhase,
                level = pulseLevel,
                comet = true,
                rimAlpha = 1f,
            )
        }
    }
}

/**
 * 둥근 사각형(캡슐) 둘레를 따라 무지개 빛을 그립니다.
 *
 * 안쪽에 심(1.3dp)·글로우(3.4dp)·번짐(7dp) 세 겹을 겹쳐 "얇고 선명하지만 은은한" 빛을 냅니다.
 * [comet] 이면 둘레 한 곳만 밝은 꼬리([RainbowBorder.cometEnvelope])로 남기고 나머지는 투명합니다.
 */
private fun DrawScope.drawRainbowRing(
    cornerRadiusDp: Float,
    phase: Float,
    level: Float,
    comet: Boolean,
    rimAlpha: Float,
) {
    val halo = RainbowBorder.HALO_DP.dp.toPx()
    val glow = RainbowBorder.GLOW_DP.dp.toPx()
    val core = RainbowBorder.CORE_DP.dp.toPx()
    val inset = halo / 2f
    val width = size.width - halo
    val height = size.height - halo
    if (width <= 0f || height <= 0f) return

    val radius = (cornerRadiusDp.dp.toPx() - inset)
        .coerceIn(0f, min(width, height) / 2f)
    val topLeft = Offset(inset, inset)
    val rectSize = Size(width, height)
    val corner = CornerRadius(radius)
    val center = Offset(size.width / 2f, size.height / 2f)
    val brush = rainbowBrush(phase = phase, center = center, comet = comet)

    // 가장 바깥 번짐 → 글로우 → 심 순서로 겹칩니다(같은 무지개색을 세 두께로).
    drawRoundRect(
        brush = brush,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = halo, cap = StrokeCap.Round, join = StrokeJoin.Round),
        alpha = (RainbowBorder.HALO_ALPHA * level * rimAlpha).coerceIn(0f, 1f),
    )
    drawRoundRect(
        brush = brush,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = glow, cap = StrokeCap.Round, join = StrokeJoin.Round),
        alpha = (RainbowBorder.GLOW_ALPHA * level * rimAlpha).coerceIn(0f, 1f),
    )
    drawRoundRect(
        brush = brush,
        topLeft = topLeft,
        size = rectSize,
        cornerRadius = corner,
        style = Stroke(width = core, cap = StrokeCap.Round, join = StrokeJoin.Round),
        alpha = (RainbowBorder.CORE_ALPHA * level * rimAlpha).coerceIn(0f, 1f),
    )
}

/**
 * 둘레 위치마다 색상환을 돌린 무지개 그라데이션.
 *
 * [comet] 이면 머리에서 꼬리로 갈수록 투명해지는 한 줄기 빛이 됩니다. 위치 목록은
 * [RainbowBorder.sweepOffsets] 가 정렬해 주므로 그라데이션이 끊기지 않습니다.
 */
private fun rainbowBrush(phase: Float, center: Offset, comet: Boolean): Brush {
    val offsets = RainbowBorder.sweepOffsets(phase)
    val stops = ArrayList<Pair<Float, Color>>(offsets.size)
    for (offset in offsets) {
        val rgb = RainbowBorder.rgbFromHue(RainbowBorder.hueAt(offset, phase))
        val distance = RainbowBorder.normalize01(phase - offset)
        val alpha = if (comet) RainbowBorder.cometEnvelope(distance) else 1f
        // 혜성 머리만 살짝 하얗게 달궈 "회전하는 빛의 머리"가 보이게 합니다.
        val white = if (comet) RainbowBorder.cometWhiteness(distance) else 0f
        stops += offset to Color(
            rgb[0] * (1f - white) + white,
            rgb[1] * (1f - white) + white,
            rgb[2] * (1f - white) + white,
            alpha,
        )
    }
    return Brush.sweepGradient(colorStops = stops.toTypedArray(), center = center)
}
