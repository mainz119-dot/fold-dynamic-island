package com.example.foldisland

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * 재부팅·앱 업데이트 뒤 다이나믹 아일랜드를 자동으로 다시 켭니다 (v1.4.2).
 *
 * 계기
 * - `BOOT_COMPLETED`(+ 삼성 `QUICKBOOT_POWERON`): 폰을 다시 켰을 때
 * - `MY_PACKAGE_REPLACED`: 새 버전을 설치했을 때
 * - [IslandAutoStart.ACTION_RETRY]: 시작이 막혔을 때 [AlarmManager] 로 다시 시도
 *
 * 실제 판단은 [AutoStartPolicy.shouldStart] 가 합니다 — 사용자가 앱에서 아일랜드를 꺼 두었거나
 * (`enabled == false`) 오버레이 권한이 없으면 아무것도 하지 않습니다.
 */
class IslandBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        if (action == IslandAutoStart.ACTION_RETRY) {
            val attempt = intent.getIntExtra(IslandAutoStart.EXTRA_ATTEMPT, 1)
            IslandAutoStart.request(context, AutoStartPolicy.Trigger.RETRY, attempt)
            return
        }
        if (!AutoStartPolicy.isAutoStartAction(action)) return

        val trigger = when (action) {
            AutoStartPolicy.ACTION_MY_PACKAGE_REPLACED -> AutoStartPolicy.Trigger.PACKAGE_REPLACED
            else -> AutoStartPolicy.Trigger.BOOT
        }
        IslandAutoStart.request(context, trigger)
    }
}

/**
 * 아일랜드 자동 실행 실행기 (v1.4.2).
 *
 * 판단([AutoStartPolicy])과 실제 시작을 나눠 둡니다. 부팅·서비스 연결·알림 리스너 연결 어디서 불러도
 * 같은 규칙을 쓰고, 이미 떠 있으면 다시 켜지 않습니다.
 */
object IslandAutoStart {

    private const val TAG = "IslandAutoStart"

    /** 재시도를 요청하는 내부 방송. [IslandBootReceiver] 가 받습니다. */
    const val ACTION_RETRY = "com.example.foldisland.action.AUTO_START_RETRY"

    /** 몇 번째 재시도인지 담는 여분 값. */
    const val EXTRA_ATTEMPT = "auto_start_attempt"

    private const val RETRY_REQUEST_CODE = 9121

    /**
     * 오버레이를 띄울 수 있는지.
     *
     * `다른 앱 위에 표시`(SYSTEM_ALERT_WINDOW) 권한이 있으면 충분하고, 없어도 접근성 서비스가 켜져
     * 있으면 그 `TYPE_ACCESSIBILITY_OVERLAY` 창으로 아일랜드가 뜨므로 함께 봅니다.
     * (`MainActivity.canShowIsland()` 와 같은 기준)
     */
    fun canShowOverlay(context: Context): Boolean =
        Settings.canDrawOverlays(context) || IslandAccessibilityService.isEnabled(context)

    /**
     * 규칙에 맞으면 아일랜드 서비스를 (다시) 켭니다.
     *
     * @return 실제로 시작을 요청했으면 true. 사용자가 꺼 두었거나 이미 떠 있으면 false.
     */
    fun request(
        context: Context,
        trigger: AutoStartPolicy.Trigger,
        attempt: Int = 0,
    ): Boolean {
        IslandPrefs.init(context)
        val enabled = IslandPrefs.settings.enabled
        val canOverlay = canShowOverlay(context)
        val running = IslandOverlayService.isRunning()

        if (!AutoStartPolicy.shouldStart(enabled, canOverlay, running)) {
            Log.i(
                TAG,
                "자동 실행 생략 trigger=$trigger enabled=$enabled overlay=$canOverlay running=$running",
            )
            return false
        }

        val started = startService(context, trigger)
        if (!started) scheduleRetry(context, attempt + 1)
        return started
    }

    /**
     * `startForegroundService` 로 오버레이 서비스를 띄웁니다.
     *
     * Android 14·15 는 `BOOT_COMPLETED` 리시버에서 일부 포그라운드 서비스 타입의 시작을 막고
     * `ForegroundServiceStartNotAllowedException` 을 던집니다(`specialUse` 는 허용 목록에 있습니다).
     * 제조사 빌드에서도 같은 예외가 날 수 있으므로 **크래시 없이** 잡고 재시도로 넘깁니다.
     */
    private fun startService(context: Context, trigger: AutoStartPolicy.Trigger): Boolean {
        val intent = Intent(context, IslandOverlayService::class.java)
            .setAction(IslandOverlayService.ACTION_START)
        return try {
            ContextCompat.startForegroundService(context, intent)
            Log.i(TAG, "자동 실행 요청 trigger=$trigger")
            true
        } catch (e: Exception) {
            Log.w(TAG, "자동 실행 실패 trigger=$trigger (${e.javaClass.simpleName}: ${e.message})")
            false
        }
    }

    /** 시작이 막혔을 때 조금 뒤에 한 번 더 시도합니다(최대 [AutoStartPolicy.MAX_RETRY_ATTEMPTS] 회). */
    private fun scheduleRetry(context: Context, attempt: Int) {
        if (attempt > AutoStartPolicy.MAX_RETRY_ATTEMPTS) {
            Log.i(TAG, "자동 실행 재시도 종료 attempt=$attempt")
            return
        }
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, IslandBootReceiver::class.java)
            .setAction(ACTION_RETRY)
            .putExtra(EXTRA_ATTEMPT, attempt)
        val pending = PendingIntent.getBroadcast(
            context,
            RETRY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val at = System.currentTimeMillis() + AutoStartPolicy.retryDelayMs(attempt)
        runCatching { manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending) }
            .onFailure { Log.w(TAG, "자동 실행 재시도 예약 실패: ${it.message}") }
    }
}
