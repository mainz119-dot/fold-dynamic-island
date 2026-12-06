package com.example.foldisland

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/** 한 번 받아 온 날씨. 알약에는 [glyph] + [text], 펼친 화면에는 [label] 까지 씁니다. */
data class WeatherReading(
    /** 섭씨 정수 */
    val temperatureC: Int,
    /** Open-Meteo WMO weather code */
    val code: Int,
    /** '동탄' 처럼 어디 날씨인지. 마지막 위치를 못 읽으면 기본 좌표 이름입니다. */
    val locationLabel: String = WeatherMonitor.DEFAULT_LABEL,
    val fetchedAt: Long = 0L,
    /** 위치 권한이 없어 기본 좌표로 조회했는지. 위치 권한을 나중에 허용하면 다시 받습니다. */
    val usedDefaultLocation: Boolean = true,
) {
    val glyph: String get() = weatherGlyph(code)
    val text: String get() = "${temperatureC}°"
    val label: String get() = weatherLabel(code)
    val isFresh: Boolean get() = System.currentTimeMillis() - fetchedAt < WeatherMonitor.CACHE_MS
}

/** WMO weather code → 이모지. */
fun weatherGlyph(code: Int): String = when (code) {
    0 -> "☀️"
    1, 2 -> "🌤️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    51, 53, 55, 56, 57 -> "🌦️"
    61, 63, 65, 66, 67 -> "🌧️"
    71, 73, 75, 77 -> "🌨️"
    80, 81, 82 -> "🌦️"
    85, 86 -> "❄️"
    95, 96, 99 -> "⛈️"
    else -> "🌡️"
}

/** WMO weather code → 짧은 한글 설명. */
fun weatherLabel(code: Int): String = when (code) {
    0 -> "맑음"
    1, 2 -> "구름 조금"
    3 -> "흐림"
    45, 48 -> "안개"
    51, 53, 55, 56, 57 -> "이슬비"
    61, 63, 65, 66, 67 -> "비"
    71, 73, 75, 77 -> "눈"
    80, 81, 82 -> "소나기"
    85, 86 -> "눈"
    95, 96, 99 -> "천둥번개"
    else -> "날씨"
}

/**
 * 현재 동네의 날씨·기온을 Open-Meteo 무료 API 로 읽습니다. (API 키 없음)
 *
 * - 위치는 `ACCESS_COARSE_LOCATION` 권한이 있을 때 `LocationManager` 의 마지막 위치를 씁니다.
 *   권한이 없거나 위치를 못 읽으면 **동탄(37.1634, 127.1133)** 으로 조회합니다.
 * - 30분 캐시: [start] 로 한 번 켜 두면 30분마다 한 번만 네트워크를 씁니다.
 *   화면은 언제나 [snapshot] 으로 마지막 값을 즉시 읽어 가므로 UI 를 막지 않습니다.
 * - 실패해도 앱은 그대로 동작합니다(직전 값 유지, 없으면 날씨 없이 시계만).
 */
class WeatherMonitor(context: Context) {

    companion object {
        const val DEFAULT_LATITUDE = 37.1634
        const val DEFAULT_LONGITUDE = 127.1133
        const val DEFAULT_LABEL = "동탄"
        const val CACHE_MS = 30 * 60 * 1000L
        private const val CONNECT_TIMEOUT_MS = 8_000
        private const val READ_TIMEOUT_MS = 8_000
        private const val API = "https://api.open-meteo.com/v1/forecast"
    }

    private val appContext: Context = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loop: Job? = null

    @Volatile
    private var reading: WeatherReading? = null

    @Volatile
    var lastError: String? = null
        private set

    @Volatile
    private var lastAttemptAt = 0L

    /** 마지막으로 성공한 날씨. 아직 없으면 null. */
    fun snapshot(): WeatherReading? = reading

    /** 30분 주기 조회를 시작합니다. 이미 돌고 있으면 아무 일도 하지 않습니다. */
    fun start() {
        if (loop != null) return
        loop = scope.launch {
            while (isActive) {
                runCatching { refresh() }
                delay(CACHE_MS)
            }
        }
    }

    fun stop() {
        loop?.cancel()
        loop = null
        scope.cancel()
    }

    /** 캐시가 오래됐거나, 방금 위치 권한을 허용했거나, 아직 값이 없을 때만 다시 받아 옵니다. */
    fun refreshIfStale() {
        val now = System.currentTimeMillis()
        // 네트워크가 막혔을 때 매 tick 재시도하지 않도록 2분 간격을 둡니다.
        if (now - lastAttemptAt < 2 * 60 * 1000L) return
        val current = reading
        val granted = hasLocationPermission()
        val needs = current == null ||
            !current.isFresh ||
            (current.usedDefaultLocation && granted)
        if (!needs) return
        scope.launch { runCatching { refresh() } }
    }

    private suspend fun refresh() {
        lastAttemptAt = System.currentTimeMillis()
        val place = locate()
        val url = URL(
            "$API?latitude=${place.latitude}&longitude=${place.longitude}" +
                "&current=temperature_2m,weather_code&timezone=auto"
        )
        var connection: HttpURLConnection? = null
        try {
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                lastError = "HTTP $status"
                return
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).getJSONObject("current")
            val temperature = current.getDouble("temperature_2m").roundToInt()
            val code = current.getInt("weather_code")
            reading = WeatherReading(
                temperatureC = temperature,
                code = code,
                locationLabel = place.label,
                fetchedAt = System.currentTimeMillis(),
                usedDefaultLocation = place.usedDefault,
            )
            lastError = null
        } catch (e: Exception) {
            lastError = e.message ?: e::class.java.simpleName
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private data class Place(
        val latitude: Double,
        val longitude: Double,
        val label: String,
        val usedDefault: Boolean,
    )

    private fun hasLocationPermission(): Boolean = ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED

    /** 권한이 있고 마지막 위치를 읽을 수 있으면 그 좌표, 아니면 동탄 기본 좌표. */
    @Suppress("MissingPermission")
    private fun locate(): Place {
        if (!hasLocationPermission()) {
            return Place(DEFAULT_LATITUDE, DEFAULT_LONGITUDE, DEFAULT_LABEL, usedDefault = true)
        }

        val location = runCatching {
            val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                ?: return@runCatching null
            val providers = listOf(
                LocationManager.NETWORK_PROVIDER,
                LocationManager.GPS_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            )
            providers.asSequence()
                .mapNotNull { provider ->
                    runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { it.time }
        }.getOrNull()

        if (location == null) {
            return Place(DEFAULT_LATITUDE, DEFAULT_LONGITUDE, DEFAULT_LABEL, usedDefault = true)
        }
        // 마지막 위치가 너무 오래됐으면(하루 이상) 동네가 다를 수 있어 기본 좌표를 씁니다.
        val ageMs = System.currentTimeMillis() - location.time
        if (ageMs > 24 * 60 * 60 * 1000L) {
            return Place(DEFAULT_LATITUDE, DEFAULT_LONGITUDE, DEFAULT_LABEL, usedDefault = true)
        }
        return Place(location.latitude, location.longitude, "", usedDefault = false)
    }
}
