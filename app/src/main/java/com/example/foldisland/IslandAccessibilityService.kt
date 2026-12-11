package com.example.foldisland

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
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
 */
class IslandAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        private var active: IslandAccessibilityService? = null

        private val listeners = CopyOnWriteArrayList<() -> Unit>()

        /** 지금 시스템에 연결되어 있는지. */
        fun isConnected(): Boolean = active != null

        /** `TYPE_ACCESSIBILITY_OVERLAY` 창을 붙일 수 있는 WindowManager (연결 전에는 null). */
        fun overlayWindowManager(): WindowManager? = active?.windowManagerForOverlay

        /** 접근성 서비스가 켜지거나 꺼질 때 오버레이를 다시 붙이도록 알림을 받습니다. */
        fun addConnectionListener(listener: () -> Unit) {
            listeners.addIfAbsent(listener)
        }

        fun removeConnectionListener(listener: () -> Unit) {
            listeners.remove(listener)
        }

        /**
         * 설정 화면에서 이 서비스가 켜져 있는지 확인합니다.
         * 서비스가 아직 연결되기 전에도 권한 설정 카드에서 바로 표시할 수 있습니다.
         */
        fun isEnabled(context: Context): Boolean {
            if (isConnected()) return true
            val component = ComponentName(context.packageName, IslandAccessibilityService::class.java.name)
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            return enabled.split(':').any { entry ->
                val parsed = ComponentName.unflattenFromString(entry)
                parsed == component ||
                    entry.equals(component.flattenToString(), ignoreCase = true) ||
                    entry.equals(component.flattenToShortString(), ignoreCase = true)
            }
        }

        private fun setActive(service: IslandAccessibilityService?) {
            if (active === service) return
            active = service
            listeners.forEach { listener -> runCatching { listener() } }
        }
    }

    /**
     * 접근성 서비스 컨텍스트의 WindowManager.
     * 이 컨텍스트로 붙인 창은 상태바(SystemUI) 위에 놓여 터치도 직접 받습니다.
     */
    internal val windowManagerForOverlay: WindowManager
        get() = getSystemService(Context.WINDOW_SERVICE) as WindowManager

    override fun onServiceConnected() {
        super.onServiceConnected()
        setActive(this)
        // 재부팅·업데이트 뒤 시스템이 접근성 서비스를 다시 붙여 줄 때 아일랜드도 깨웁니다 (v1.4.2).
        // 이미 띄어 있으면 IslandAutoStart 가 중복 시작을 거릅니다.
        IslandAutoStart.request(this, AutoStartPolicy.Trigger.ACCESSIBILITY_CONNECTED)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        setActive(null)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (active === this) setActive(null)
        super.onDestroy()
    }

    /** 이 앱은 창만 띄우면 되므로 접근성 이벤트 내용은 읽지 않습니다. */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit
}
