package com.example.foldisland

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 상태바 맨 위 자리에서도 알약 터치가 바로 먹히도록
 * 접근성 서비스 권한으로 `TYPE_ACCESSIBILITY_OVERLAY` 창을 띄울 수 있게 해 주는 서비스입니다.
 *
 * 실제 상태·알림·음악·타이머 로직은 `IslandOverlayService` 가 그대로 맡고,
 * 이 서비스는 "상태바 위에 붙일 수 있는 WindowManager"만 빌려 줍니다.
 * 접근성 서비스가 꺼져 있으면 `IslandOverlayService` 가 기존 `TYPE_APPLICATION_OVERLAY` 로
 * 자동 폴백하며, 두 방식의 창이 동시에 뜨지는 않습니다.
 *
 * 재부팅·앱 업데이트 뒤에는 시스템이 이 서비스를 자동으로 다시 붙여 주므로, 그 순간
 * [IslandAutoStart] 로 오버레이 서비스도 함께 깨웁니다(v1.4.2).
 *
 * v1.5.0 부터는 `TYPE_WINDOW_STATE_CHANGED` 이벤트의 **패키지 이름만** 읽어
 * (화면 내용은 읽지 않음) 포그라운드 앱을 추적하고, 그 순간의 상태바 인셋으로 전체화면 여부를
 * 함께 알려 줍니다 — 제외 앱·전체화면 자동 숨김용 신호입니다.
 */
class IslandAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        private var active: IslandAccessibilityService? = null

        private val listeners = CopyOnWriteArrayList<() -> Unit>()
        private val foregroundListeners = CopyOnWriteArrayList<(String?, Boolean) -> Unit>()
        private val systemWindowListeners = CopyOnWriteArrayList<() -> Unit>()
        private val fullscreenHintListeners = CopyOnWriteArrayList<(Boolean) -> Unit>()

        /** 지금 시스템에 연결되어 있는지. */
        fun isConnected(): Boolean = active != null

        /** `TYPE_ACCESSIBILITY_OVERLAY` 창을 붙일 수 있는 WindowManager (연결 전에는 null). */
        fun overlayWindowManager(): WindowManager? = active?.windowManagerForOverlay

        /** 지금 추적 중인 포그라운드 앱 패키지(시스템·자체 앱이면 null). */
        fun currentForegroundPackage(): String? = active?.tracker?.foregroundPackage

        /** 자체 설정 앱이 포그라운드인지. */
        fun isOwnAppForeground(): Boolean = active?.tracker?.ownAppForeground ?: false

        /** 접근성 서비스가 켜지거나 꺼질 때 오버레이를 다시 붙이도록 알림을 받습니다. */
        fun addConnectionListener(listener: () -> Unit) {
            listeners.addIfAbsent(listener)
        }

        fun removeConnectionListener(listener: () -> Unit) {
            listeners.remove(listener)
        }

        /** 포그라운드 앱(또는 자체 앱) 전환을 받습니다. 인자: (패키지 또는 null, 자체 앱 여부). */
        fun addForegroundListener(listener: (String?, Boolean) -> Unit) {
            foregroundListeners.addIfAbsent(listener)
        }

        fun removeForegroundListener(listener: (String?, Boolean) -> Unit) {
            foregroundListeners.remove(listener)
        }

        /**
         * 시스템 UI·권한 창·런처 앱이 아닌 창(키보드·대화상자 등)이 떴을 때 받습니다.
         * 전체화면 숨김의 유예 시간을 잡는 데 씁니다.
         */
        fun addSystemWindowListener(listener: () -> Unit) {
            systemWindowListeners.addIfAbsent(listener)
        }

        fun removeSystemWindowListener(listener: () -> Unit) {
            systemWindowListeners.remove(listener)
        }

        /** 창 전환 순간에 읽은 상태바 숨김 여부(전체화면 힌트, API 30+). */
        fun addFullscreenHintListener(listener: (Boolean) -> Unit) {
            fullscreenHintListeners.addIfAbsent(listener)
        }

        fun removeFullscreenHintListener(listener: (Boolean) -> Unit) {
            fullscreenHintListeners.remove(listener)
        }

        /**
         * 설정 화면에서 이 서비스가 켜져 있는지 확인합니다.
         * 서비스가 아직 연결되기 전에도 권한 설정 카드에서 바로 표시할 수 있습니다.
         */
        fun isEnabled(context: Context): Boolean {
            if (isConnected()) return true
            return runCatching {
                val component = ComponentName(context.packageName, IslandAccessibilityService::class.java.name)
                val enabled = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                ) ?: return@runCatching false
                enabled.split(':').any { entry ->
                    val parsed = ComponentName.unflattenFromString(entry)
                    parsed == component ||
                        entry.equals(component.flattenToString(), ignoreCase = true) ||
                        entry.equals(component.flattenToShortString(), ignoreCase = true)
                }
            }.getOrDefault(false)
        }

        private fun setActive(service: IslandAccessibilityService?) {
            if (active === service) return
            active = service
            listeners.forEach { listener -> runCatching { listener() } }
        }
    }

    /** 포그라운드 앱 추적기(v1.5.0). 화면 내용 없이 패키지 이름만 받습니다. */
    private val tracker: OverlayAutoHide.ForegroundAppTracker by lazy {
        OverlayAutoHide.ForegroundAppTracker(packageName)
    }

    /** 같은 패키지의 런처 앱 여부를 매번 묻지 않도록 기억합니다. */
    private val launchableCache = HashMap<String, Boolean>()

    /**
     * 접근성 서비스 컨텍스트의 WindowManager.
     * 이 컨텍스트로 붙인 창은 상태바(SystemUI) 위에 놓여 터치도 직접 받습니다.
     */
    internal val windowManagerForOverlay: WindowManager
        get() = getSystemService(Context.WINDOW_SERVICE) as WindowManager

    override fun onServiceConnected() {
        super.onServiceConnected()
        // v1.6.3: 접근성 서비스 안에서 예외가 밖으로 나가면 프로세스가 죽고, 안드로이드가 이 서비스를
        // '작동 안 함'으로 꺼 버립니다. 연결 처리의 각 단계를 감싸 어떤 경우에도 살아남게 합니다.
        runCatching { tracker.reset() }
        runCatching {
            // v1.5.9: 접근성이 다시 붙으면 떠 있던 '접근성 꺼짐' 알림을 거두고, 다음 끊김을
            // 기대 상태(armed)로 기억합니다. 아일랜드를 꺼 둔 상태라면 무장하지 않습니다.
            IslandPrefs.init(applicationContext)
            IslandPrefs.setAccessibilityDropNotified(false)
            if (IslandPrefs.settings.enabled) IslandPrefs.setAccessibilityAlertArmed(true)
            IslandOverlayService.cancelAccessibilityAlert(this)
        }
        runCatching { setActive(this) }
        // 재부팅·업데이트 뒤 시스템이 접근성 서비스를 다시 붙여 줄 때 아일랜드도 깨웁니다 (v1.4.2).
        // 이미 띄어 있으면 IslandAutoStart 가 중복 시작을 거릅니다.
        runCatching { IslandAutoStart.request(this, AutoStartPolicy.Trigger.ACCESSIBILITY_CONNECTED) }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        runCatching { tracker.reset() }
        runCatching { setActive(null) }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        runCatching { tracker.reset() }
        runCatching { if (active === this) setActive(null) }
        super.onDestroy()
    }

    /**
     * 창 상태가 바뀔 때마다 **패키지 이름만** 보고 포그라운드 앱을 추적합니다(v1.5.0).
     *
     * - 시스템 UI·권한 창·키보드처럼 앱이 아닌 창은 포그라운드 앱을 바꾸지 않고 유예 신호만 보냅니다.
     * - 자체 설정 앱은 `ownAppForeground` 로 알려 오버레이가 숨지 않게 합니다.
     * - 이벤트가 온 김에 상태바가 숨겨졌는지도 읽어 전체화면 힌트로 보냅니다.
     *
     * v1.6.3: 이 콜백에서 **예외가 밖으로 나가지 않게** 감쌌습니다. 접근성 서비스의 이벤트 처리에서
     * 예외가 나면 프로세스가 죽고 안드로이드가 서비스를 꺼 버립니다. 또 앱 이름 캐시 크기를 제한해
     * 오래 쓰는 동안 메모리가 계속 늘지 않게 했습니다.
     */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        try {
            val pkg = event.packageName?.toString()?.trim().orEmpty()
            if (pkg.isEmpty()) return

            if (OverlayAutoHide.isSystemPackage(pkg)) {
                notifySystemWindow()
                notifyFullscreenHint()
                return
            }

            val own = pkg == packageName
            val launchable = own || isLaunchable(pkg)
            val changed = tracker.onWindowStateChanged(pkg, launchable)
            if (changed) {
                notifyForeground()
            } else if (!launchable) {
                // 앱이 아닌 창(키보드·대화상자 전용 패키지 등) — 잠깐의 오탐을 막는 유예 신호.
                notifySystemWindow()
            }
            notifyFullscreenHint()
        } catch (e: Exception) {
            // 이벤트 하나를 놓쳐도 서비스는 계속 살아 있게 합니다.
            runCatching { Log.w("IslandA11y", "onAccessibilityEvent 오류: ${e.javaClass.simpleName}") }
        }
    }

    override fun onInterrupt() = Unit

    private fun isLaunchable(pkg: String): Boolean {
        // 오래 쓰는 동안 캐시가 끝없이 커지지 않게 가끔 비웁니다.
        if (launchableCache.size > 256) launchableCache.clear()
        return launchableCache.getOrPut(pkg) {
            runCatching { packageManager.getLaunchIntentForPackage(pkg) != null }.getOrDefault(false)
        }
    }

    private fun notifyForeground() {
        val pkg = tracker.foregroundPackage
        val own = tracker.ownAppForeground
        foregroundListeners.forEach { listener -> runCatching { listener(pkg, own) } }
    }

    private fun notifySystemWindow() {
        systemWindowListeners.forEach { listener -> runCatching { listener() } }
    }

    private fun notifyFullscreenHint() {
        val hidden = statusBarsHidden() ?: return
        fullscreenHintListeners.forEach { listener -> runCatching { listener(hidden) } }
    }

    /**
     * 지금 창 메트릭의 인셋으로 상태바가 숨겨졌는지 봅니다(API 30+).
     * 상태바가 보이지 않고 위쪽 인셋도 0일 때만 전체화면으로 칩니다.
     */
    private fun statusBarsHidden(): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            val insets = windowManagerForOverlay.currentWindowMetrics.windowInsets
            val bars = WindowInsets.Type.statusBars()
            !insets.isVisible(bars) && insets.getInsets(bars).top <= 0
        }.getOrNull()
    }
}
