package com.example.foldisland

/**
 * 시안(index.html)과 같은 모습의 테스트 장면을 만듭니다.
 * 앱 내부 미리보기와, 권한 없이 오버레이에서 눌러 보는 시뮬레이션 양쪽에서 사용합니다.
 */
object IslandSimulation {

    const val MUSIC = "music"
    const val NOTIFY = "notify"
    const val TIMER = "timer"
    const val CHARGE = "charge"
    const val NAV = "nav"
    const val DELIVERY = "delivery"
    const val BLUETOOTH = "bluetooth"
    const val REPLY = "reply"

    /** 테스트 버튼에 보이는 순서. */
    val all = listOf(MUSIC, NOTIFY, NAV, DELIVERY, REPLY, BLUETOOTH, TIMER, CHARGE)

    fun keyFor(scene: String): String = "sim:$scene"

    fun music(
        playing: Boolean = true,
        positionMs: Long = 84_000L,
        durationMs: Long = 169_000L,
        title: String = "APT. (feat. Bruno Mars)",
        subtitle: String = "로제 (ROSÉ) · YouTube Music",
    ): IslandData = IslandData(
        mode = IslandMode.MUSIC,
        key = keyFor(MUSIC),
        title = title,
        subtitle = subtitle,
        glyph = "🎧",
        isPlaying = playing,
        positionMs = positionMs,
        durationMs = durationMs,
    )

    fun notification(
        appLabel: String = "카카오톡",
        title: String = "아내",
        body: String = "저녁에 집에 오실 때 우유 하나 사다 주세요!",
    ): IslandData = IslandData(
        mode = IslandMode.NOTIFICATION,
        key = keyFor(NOTIFY),
        title = title,
        subtitle = body,
        badge = "방금",
        glyph = "💬",
        appLabel = appLabel,
    )

    /**
     * 답장 가능한 알림(예: 카톡·문자). 실제 알림이 없을 때도
     * 읽음/확인 버튼과 원터치 답장 칩이 어떻게 보이는지 확인하는 장면입니다.
     */
    fun replyable(
        appLabel: String = "문자",
        title: String = "김민수",
        body: String = "내일 회의 몇 시였지?",
    ): IslandData = IslandData(
        mode = IslandMode.NOTIFICATION,
        key = keyFor(REPLY),
        title = title,
        subtitle = body,
        badge = "방금",
        glyph = "💬",
        appLabel = appLabel,
        actions = listOf(
            IslandNotificationAction(title = "읽음"),
            IslandNotificationAction(title = "답장", isReply = true, replyKey = "reply_key"),
        ),
    )

    fun navigation(
        appLabel: String = "티맵",
        title: String = "강남역 3번 출구",
        detail: String = "300m 앞에서 우회전하세요",
        etaText: String = "12분",
        destination: String = "강남역 3번 출구",
        progress: Float = 0.42f,
    ): IslandData = liveData(
        key = keyFor(NAV),
        kind = LiveKind.NAVIGATION,
        appLabel = appLabel,
        title = title,
        detail = detail,
        etaText = etaText,
        destination = destination,
        progress = progress,
    )

    fun delivery(
        appLabel: String = "배달의민족",
        title: String = "주문하신 치킨이 곧 도착합니다",
        detail: String = "라이더가 500m 앞에 있습니다",
        etaText: String = "6분",
        destination: String = "우리집 앞",
        progress: Float = 0.68f,
    ): IslandData = liveData(
        key = keyFor(DELIVERY),
        kind = LiveKind.DELIVERY,
        appLabel = appLabel,
        title = title,
        detail = detail,
        etaText = etaText,
        destination = destination,
        progress = progress,
    )

    private fun liveData(
        key: String,
        kind: LiveKind,
        appLabel: String,
        title: String,
        detail: String,
        etaText: String,
        destination: String,
        progress: Float,
    ): IslandData = IslandData(
        mode = IslandMode.LIVE,
        key = key,
        title = title,
        subtitle = detail,
        appLabel = appLabel,
        glyph = when (kind) {
            LiveKind.NAVIGATION -> "🧭"
            LiveKind.DELIVERY -> "🛵"
            LiveKind.RIDE -> "🚕"
            LiveKind.TRANSPORT -> "🚗"
        },
        etaText = etaText,
        destination = destination,
        progressFraction = progress,
        liveKind = kind,
    )

    fun bluetooth(
        name: String = "Galaxy Buds3 Pro",
        kind: BluetoothDeviceKind = BluetoothDeviceKind.EARBUDS,
        batteryPercent: Int = 82,
    ): IslandData = IslandData(
        mode = IslandMode.BLUETOOTH,
        key = keyFor(BLUETOOTH),
        title = name,
        subtitle = "${kindLabel(kind)} 연결됨",
        badge = "방금 연결",
        glyph = when (kind) {
            BluetoothDeviceKind.EARBUDS -> "🎧"
            BluetoothDeviceKind.WATCH -> "⌚"
            BluetoothDeviceKind.SPEAKER -> "🔊"
            BluetoothDeviceKind.CAR -> "🚗"
            BluetoothDeviceKind.OTHER -> "🔵"
        },
        batteryPercent = batteryPercent,
    )

    private fun kindLabel(kind: BluetoothDeviceKind): String = when (kind) {
        BluetoothDeviceKind.EARBUDS -> "이어폰"
        BluetoothDeviceKind.WATCH -> "워치"
        BluetoothDeviceKind.SPEAKER -> "스피커"
        BluetoothDeviceKind.CAR -> "차량"
        BluetoothDeviceKind.OTHER -> "기기"
    }

    /** 실제 블루투스 기기 정보로 팝업 카드를 만듭니다. */
    fun bluetooth(device: BluetoothDeviceInfo): IslandData = IslandData(
        mode = IslandMode.BLUETOOTH,
        key = "bt:" + device.address,
        title = device.name,
        subtitle = "${device.kindLabel} 연결됨",
        badge = "방금 연결",
        glyph = device.icon,
        batteryPercent = device.batteryPercent,
    )

    fun timer(remainingSec: Int, totalSec: Int, batteryPercent: Int = 86): IslandData = IslandData(
        mode = IslandMode.TIMER,
        key = "timer",
        title = "타이머",
        subtitle = "동탄 장지동 · 타이머가 끝나면 알려 드립니다",
        badge = if (batteryPercent >= 0) "🔋 $batteryPercent%" else "",
        glyph = "⏱",
        timerRemainingSec = remainingSec.coerceAtLeast(0),
        timerTotalSec = totalSec.coerceAtLeast(1),
        batteryPercent = batteryPercent,
    )

    fun charging(percent: Int, charging: Boolean = true): IslandData = IslandData(
        mode = IslandMode.CHARGING,
        key = "charge",
        title = if (charging) "충전 중 · $percent%" else "배터리 $percent%",
        subtitle = "완충까지 잠시 남았습니다 · 전원에 연결됨",
        badge = if (charging) "충전" else "",
        glyph = "⚡",
        batteryPercent = percent,
        charging = charging,
    )

    fun of(
        scene: String?,
        timerRemainingSec: Int = 142,
        timerTotalSec: Int = 169,
        batteryPercent: Int = 86,
        playing: Boolean = true,
    ): IslandData = when (scene) {
        MUSIC -> music(playing = playing)
        NOTIFY -> notification()
        REPLY -> replyable()
        NAV -> navigation()
        DELIVERY -> delivery()
        BLUETOOTH -> bluetooth()
        TIMER -> timer(timerRemainingSec, timerTotalSec, batteryPercent)
        CHARGE -> charging(if (batteryPercent >= 0) batteryPercent else 86)
        else -> IslandData()
    }

    /** 여러 장면을 동시에 켰을 때(스와이프 테스트) 카드 목록으로 만듭니다. */
    fun items(
        scenes: Collection<String>,
        timerRemainingSec: Int = 142,
        timerTotalSec: Int = 169,
        batteryPercent: Int = 86,
        playing: Boolean = true,
    ): List<IslandData> = all.filter { scenes.contains(it) }.map { scene ->
        of(scene, timerRemainingSec, timerTotalSec, batteryPercent, playing)
    }
}
