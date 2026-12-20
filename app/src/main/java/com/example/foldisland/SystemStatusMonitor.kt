package com.example.foldisland

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.provider.Settings
import java.util.Calendar

/** 소리 모드. 아이콘과 배지를 고를 때 씁니다. */
enum class SoundMode { RING, VIBRATE, SILENT }

/**
 * 기본(Idle) 알약에 그릴 기기 상태 묶음.
 *
 * 위험 권한(런타임 팝업) 없이 Android 공식 API 로만 읽습니다.
 * - 시각: [Calendar] (권한 없음)
 * - 배터리 %·충전: `ACTION_BATTERY_CHANGED` 스티키 브로드캐스트 (권한 없음)
 * - Wi-Fi: `ConnectivityManager` + `ACCESS_NETWORK_STATE` (일반 권한, 팝업 없음)
 * - 소리 모드: `AudioManager.ringerMode` (권한 없음)
 * - 다음 알람: `AlarmManager.nextAlarmClock`, 실패 시 `Settings.System.NEXT_ALARM_FORMATTED`
 * - 비행기 모드: `Settings.Global.AIRPLANE_MODE_ON` (읽기)
 */
data class SystemStatus(
    /** 0~23 */
    val hour: Int = 0,
    /** 0~59 */
    val minute: Int = 0,
    /** 24시간제 'H:mm' (예: 6:05, 18:04) */
    val clock: String = "",
    /** 확장 화면용 날짜 (예: 12월 6일 (일)) */
    val dateText: String = "",
    val batteryPercent: Int = -1,
    val charging: Boolean = false,
    val wifiConnected: Boolean = false,
    val soundMode: SoundMode = SoundMode.RING,
    val alarmSet: Boolean = false,
    /** 다음 알람 시각 'H:mm'. 알람이 없으면 빈 문자열입니다. */
    val nextAlarmText: String = "",
    val airplaneMode: Boolean = false,
    /** 현재 기온(℃). 날씨를 아직 못 받아 왔으면 null. */
    val temperatureC: Int? = null,
    /** Open-Meteo WMO weather code. 날씨를 아직 못 받아 왔으면 null. */
    val weatherCode: Int? = null,
    /** 날씨 이모지(예: 🌧️). temperatureC 가 null 이면 빈 문자열. */
    val weatherGlyph: String = "",
    /** 날씨 한글 설명(예: 비). */
    val weatherLabel: String = "",
    /** 어디 날씨인지(예: 동탄). 위치를 못 읽었으면 빈 문자열. */
    val weatherPlace: String = "",
) {
    /** 알약에 날씨를 붙일 수 있는지. */
    val hasWeather: Boolean get() = temperatureC != null

    /** 알약에 그릴 날씨 문구(예: `🌧️7°`). */
    val weatherText: String
        get() = if (temperatureC == null) "" else "$weatherGlyph${temperatureC}°"

    /** 알약 왼쪽에 미니 아이콘을 붙일 필요가 있는지 (평소에는 시계만). */
    val needsSoundIcon: Boolean get() = soundMode != SoundMode.RING

    val needsConnectionIcon: Boolean get() = airplaneMode || !wifiConnected
}

/**
 * 기기 상태를 읽어 [SystemStatus] 로 돌려줍니다.
 *
 * 시각은 매 호출마다 갱신하고, 나머지 값은 [POLL_INTERVAL_MS] 마다(또는 [force]) 다시 읽습니다.
 * 0.5초 티커에서 불러도 ConnectivityManager/배터리 조회가 매번 일어나지 않습니다.
 */
class SystemStatusMonitor(
    context: Context,
    /** 날씨 공급자. 오버레이 서비스가 WeatherMonitor 를 물려 줍니다. 없으면 날씨 없이 동작합니다. */
    private val weatherProvider: (() -> WeatherReading?)? = null,
) {

    companion object {
        private const val POLL_INTERVAL_MS = 5_000L
        private val WEEK_LABELS = arrayOf("일", "월", "화", "수", "목", "금", "토")
    }

    private val appContext: Context = context.applicationContext
    private var cached = SystemStatus()
    private var lastPollAt = 0L

    fun snapshot(now: Long = System.currentTimeMillis(), force: Boolean = false): SystemStatus {
        val calendar = Calendar.getInstance().apply { timeInMillis = now }
        val shouldPoll = force || cached.clock.isEmpty() || now - lastPollAt >= POLL_INTERVAL_MS
        val device = if (shouldPoll) {
            lastPollAt = now
            readDevice()
        } else {
            cached
        }
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val status = device.copy(
            hour = hour,
            minute = minute,
            clock = "%d:%02d".format(hour, minute),
            dateText = "%d월 %d일 (%s)".format(
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH),
                WEEK_LABELS[calendar.get(Calendar.DAY_OF_WEEK) - 1],
            ),
        )
        cached = status
        return status
    }

    private fun readDevice(): SystemStatus {
        val battery = readBattery()
        val alarm = nextAlarmText()
        val weather = runCatching { weatherProvider?.invoke() }.getOrNull()
        return SystemStatus(
            batteryPercent = battery.first,
            charging = battery.second,
            wifiConnected = isWifiConnected(),
            soundMode = readSoundMode(),
            alarmSet = alarm.isNotEmpty(),
            nextAlarmText = alarm,
            airplaneMode = isAirplaneMode(),
            temperatureC = weather?.temperatureC,
            weatherCode = weather?.code,
            weatherGlyph = weather?.glyph.orEmpty(),
            weatherLabel = weather?.label.orEmpty(),
            weatherPlace = weather?.locationLabel.orEmpty(),
        )
    }

    /**
     * (배터리 %, 충전 중).
     *
     * v1.5.8: AOD 처럼 `ACTION_BATTERY_CHANGED` 전달이 밀릴 수 있는 상태에서도 최신 잔량을 얻도록
     * `BatteryManager.BATTERY_PROPERTY_CAPACITY` 를 우선 읽고, sticky 브로드캐스트·`isCharging` 으로 보완합니다.
     * 규칙은 [BatterySyncPolicy.resolveReading] 순수 함수에 있습니다.
     */
    private fun readBattery(): Pair<Int, Boolean> {
        val manager = runCatching {
            appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        }.getOrNull()
        val capacity = runCatching {
            manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrNull() ?: BatterySyncPolicy.INVALID_CAPACITY
        val intent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val stickyCharging: Boolean? = if (intent != null && (status != -1 || plugged != 0)) {
            BatterySyncPolicy.isCharging(status, plugged)
        } else {
            null
        }
        val managerCharging = runCatching { manager?.isCharging }.getOrNull()
        val reading = BatterySyncPolicy.resolveReading(
            capacity = capacity,
            stickyPercent = BatterySyncPolicy.percentOf(level, scale),
            stickyCharging = stickyCharging,
            managerCharging = managerCharging,
        )
        return reading.percent to reading.charging
    }

    private fun isWifiConnected(): Boolean {
        return runCatching {
            val manager = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = manager?.activeNetwork
            val capabilities = network?.let { manager.getNetworkCapabilities(it) }
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }.getOrDefault(false)
    }

    private fun readSoundMode(): SoundMode {
        val manager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return SoundMode.RING
        return when (manager.ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> SoundMode.SILENT
            AudioManager.RINGER_MODE_VIBRATE -> SoundMode.VIBRATE
            else -> SoundMode.RING
        }
    }

    /** 다음 알람 시각 'H:mm'. 알람이 없으면 빈 문자열입니다. */
    @Suppress("DEPRECATION")
    private fun nextAlarmText(): String {
        val triggerAt = runCatching {
            val manager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            manager?.nextAlarmClock?.triggerTime ?: 0L
        }.getOrDefault(0L)
        if (triggerAt > 0L) {
            val calendar = Calendar.getInstance().apply { timeInMillis = triggerAt }
            return "%d:%02d".format(
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
            )
        }
        // 일부 기기/삼성 시계 앱은 nextAlarmClock 을 노출하지 않습니다. 시스템 문자열로 보완합니다.
        return runCatching {
            Settings.System.getString(appContext.contentResolver, Settings.System.NEXT_ALARM_FORMATTED)
        }.getOrNull()?.trim().orEmpty()
    }

    private fun isAirplaneMode(): Boolean = runCatching {
        Settings.Global.getInt(
            appContext.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0,
        ) != 0
    }.getOrDefault(false)
}
