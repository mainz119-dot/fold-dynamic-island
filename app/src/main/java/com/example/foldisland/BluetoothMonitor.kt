package com.example.foldisland

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.Locale

/** 연결된 블루투스 기기의 종류. 이름으로 추정합니다. */
enum class BluetoothDeviceKind { EARBUDS, WATCH, SPEAKER, CAR, OTHER }

/** 방금 연결된 블루투스 기기 정보. */
data class BluetoothDeviceInfo(
    val address: String,
    val name: String,
    val kind: BluetoothDeviceKind,
    val batteryPercent: Int = -1,
    val connectedAt: Long = 0L,
) {
    val icon: String
        get() = when (kind) {
            BluetoothDeviceKind.EARBUDS -> "🎧"
            BluetoothDeviceKind.WATCH -> "⌚"
            BluetoothDeviceKind.SPEAKER -> "🔊"
            BluetoothDeviceKind.CAR -> "🚗"
            BluetoothDeviceKind.OTHER -> "🔵"
        }

    val kindLabel: String
        get() = when (kind) {
            BluetoothDeviceKind.EARBUDS -> "이어폰"
            BluetoothDeviceKind.WATCH -> "워치"
            BluetoothDeviceKind.SPEAKER -> "스피커"
            BluetoothDeviceKind.CAR -> "차량"
            BluetoothDeviceKind.OTHER -> "기기"
        }

    val batteryGlyph: String
        get() = when {
            batteryPercent < 0 -> ""
            batteryPercent >= 80 -> "🔋"
            batteryPercent >= 30 -> "🔋"
            else -> "🪫"
        }
}

/**
 * 블루투스 이어폰·워치가 붙는 순간을 감지해 아일랜드 팝업으로 넘깁니다.
 *
 * - `BluetoothDevice.ACTION_ACL_CONNECTED` → 기기명·종류를 읽어 [Event.Connected]
 * - `android.bluetooth.device.action.BATTERY_LEVEL_CHANGED` → `EXTRA_BATTERY_LEVEL` 로 배터리 % 갱신
 * - Android 12(API 31)+ 에서는 `BLUETOOTH_CONNECT` 권한이 없으면 기기명을 읽을 수 없습니다.
 *   권한이 없으면 조용히 아무 것도 하지 않고(SecurityException 도 감싸서 처리), 앱은 계속 뜹니다.
 */
class BluetoothMonitor(
    private val context: Context,
    private val onEvent: (Event) -> Unit,
) {

    sealed class Event {
        /** 새 기기가 연결됨 → 5초 팝업을 띄웁니다. */
        data class Connected(val device: BluetoothDeviceInfo) : Event()

        /** 팝업에 떠 있는 기기의 배터리 % 가 갱신됨. */
        data class BatteryChanged(val device: BluetoothDeviceInfo) : Event()
    }

    companion object {
        private const val ACTION_BATTERY_CHANGED = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
        private const val EXTRA_BATTERY_LEVEL = "android.bluetooth.device.extra.BATTERY_LEVEL"

        fun hasPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        }

        /** 이름으로 기기 종류를 추정합니다. */
        fun inferKind(name: String?): BluetoothDeviceKind {
            val lower = name.orEmpty().lowercase(Locale.ROOT)
            return when {
                listOf("buds", "이어폰", "이어버즈", "airpods", "heads", "headphone", "free", "wh-", "wf-", "jabra", "soundcore", "beats", "pixel b")
                    .any { lower.contains(it) } -> BluetoothDeviceKind.EARBUDS
                listOf("watch", "워치", "band", "핏", "fit", "gear", "gtr", "amazfit")
                    .any { lower.contains(it) } -> BluetoothDeviceKind.WATCH
                listOf("speaker", "스피커", "jbl", "bose", "soundbar", "사운드바", "marshal", "sonos")
                    .any { lower.contains(it) } -> BluetoothDeviceKind.SPEAKER
                listOf("car", "차량", "kia", "현대", "hyundai", "bmw", "benz", "audi", "avn", "navi", "mychevy", "tesla")
                    .any { lower.contains(it) } -> BluetoothDeviceKind.CAR
                else -> BluetoothDeviceKind.OTHER
            }
        }
    }

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val device = intent.bluetoothDevice() ?: return
                    val info = describe(device, batteryPercent = -1, connectedAt = System.currentTimeMillis())
                        ?: return
                    if (info.kind == BluetoothDeviceKind.CAR) return
                    onEvent(Event.Connected(info))
                }
                ACTION_BATTERY_CHANGED -> {
                    val device = intent.bluetoothDevice() ?: return
                    // 이 브로드캐스트에는 배터리 % 가 바로 실려 옵니다.
                    val level = intent.getIntExtra(EXTRA_BATTERY_LEVEL, -1).let {
                        when {
                            it > 100 -> it / 2
                            it < 0 -> -1
                            else -> it
                        }
                    }
                    val info = describe(device, batteryPercent = level, connectedAt = System.currentTimeMillis())
                        ?: return
                    onEvent(Event.BatteryChanged(info))
                }
            }
        }
    }

    fun start() {
        if (registered) return
        if (!hasPermission(context)) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(ACTION_BATTERY_CHANGED)
        }
        registered = runCatching {
            // ACL_CONNECTED·BATTERY_LEVEL_CHANGED 는 블루투스 스택(별도 앱)이 보내는 보호된 브로드캐스트라
            // Android 14 의 NOT_EXPORTED 등록으로는 전달되지 않을 수 있습니다. 그래서 EXPORTED 로 받습니다.
            // (받아서 하는 일은 기기명 표시·5초 팝업뿐입니다.)
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        }.isSuccess
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { context.unregisterReceiver(receiver) }
    }

    /** 권한을 새로 허용했을 때 호출하면 그때부터 브로드캐스트를 받습니다. */
    fun restart() {
        stop()
        start()
    }

    @Suppress("DEPRECATION")
    private fun Intent.bluetoothDevice(): BluetoothDevice? {
        val parcelable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        return parcelable
    }

    /** 기기명·주소를 읽습니다. 권한이 없으면 null(조용히 무시). */
    @Suppress("MissingPermission")
    private fun describe(
        device: BluetoothDevice,
        batteryPercent: Int,
        connectedAt: Long,
    ): BluetoothDeviceInfo? {
        if (!hasPermission(context)) return null
        return runCatching {
            val address = device.address.orEmpty()
            val name = device.name?.takeIf { it.isNotBlank() } ?: "블루투스 기기"
            BluetoothDeviceInfo(
                address = address,
                name = name,
                kind = inferKind(name),
                batteryPercent = batteryPercent,
                connectedAt = connectedAt,
            )
        }.getOrNull()
    }
}
