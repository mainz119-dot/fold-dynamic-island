package com.example.foldisland

/**
 * 전체화면(게임·영상) 및 제외 앱에서 아일랜드 오버레이를 자동으로 숨기는 **순수 정책** (v1.5.0).
 *
 * 안드로이드 클래스 없이 계산만 하므로 JVM 단위 테스트(`OverlayAutoHideTest`)로 규칙을 고정합니다.
 * 실제 신호 수집은 [IslandAccessibilityService](포그라운드 앱 패키지·창 변경)와
 * [IslandOverlayService](상태바 인셋으로 전체화면 판정)가 맡고, 판단은 여기서 합니다.
 *
 * ## 규칙
 * 1. **스마트뷰·미러링** (v1.5.7) — `스마트뷰·미러링 중 자동 숨김` 이 켜져 있고 화면이 외부로 비치고
 *    있으면([mirroringActive]) **다른 규칙보다 먼저, 지연 없이** 숨깁니다. 폰 화면이 TV·PC 에 그대로
 *    보이는 동안에는 설정 화면이든 앱 서랍이든 아일랜드가 비치면 안 되므로 `ownAppForeground`·
 *    `ownUiBusy`·유예 시간을 보지 않습니다. 미러링이 끊기면 즉시 복원됩니다.
 * 2. **제외 앱** — 포그라운드 앱이 제외 목록에 있으면 바로 숨깁니다. 홈·다른 앱으로 전환하면 즉시 보입니다.
 * 3. **전체화면** — `전체화면에서 자동 숨김` 이 켜져 있고 상태바가 숨겨진 상태가
 *    [FULLSCREEN_HIDE_DELAY_MS] 이상 **이어질 때만** 숨깁니다. 전체화면 해제는 지연 없이 즉시 보입니다.
 * 4. **오탐 방지** — 시스템 팝업·권한 창이 뜬 직후에는 [SYSTEM_GRACE_MS] 동안 전체화면 숨김을 미룹니다.
 *    자체 앱(설정)·앱 서랍·확장 카드가 화면에 있거나 메모를 입력 중일 때도 숨기지 않습니다.
 */
object OverlayAutoHide {

    /** 상태바가 숨겨진 상태가 이만큼 이어져야 전체화면으로 보고 숨깁니다(ms). */
    const val FULLSCREEN_HIDE_DELAY_MS = 400L

    /** 시스템 팝업·권한 창을 본 직후 전체화면 숨김을 미루는 시간(ms). */
    const val SYSTEM_GRACE_MS = 900L

    /**
     * 포그라운드 패키지로 추적하지 않는 시스템 창 패키지.
     *
     * 상태바·알림창·볼륨, 권한 요청 창, 패키지 설치 창, 프레임워크 대화상자(ANR 등)는
     * 앱 전환으로 오인하면 제외 앱 숨김이 깜박이므로 무시합니다.
     */
    val SYSTEM_PACKAGES: Set<String> = setOf(
        "com.android.systemui",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.samsung.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
        "android",
    )

    fun isSystemPackage(packageName: String?): Boolean =
        !packageName.isNullOrBlank() && packageName in SYSTEM_PACKAGES

    /** [packageName] 이 제외 목록에 있는지(공백·빈 값을 막습니다). */
    fun isExcluded(packageName: String?, excluded: Collection<String>): Boolean =
        !packageName.isNullOrBlank() && excluded.any { it == packageName }

    enum class HideReason {
        NONE,
        FULLSCREEN,
        EXCLUDED_APP,

        /** 스마트뷰(무선 미러링)·케이블/DeX 외부 화면으로 폰 화면이 비치고 있음 (v1.5.7). */
        MIRRORING,
    }

    /** 판단에 필요한 지금 상태. 시각은 모두 밀리초입니다. */
    data class State(
        /** 지금 포그라운드 앱 패키지(시스템·자체 앱 전환은 추적기가 걸러 냅니다). */
        val foregroundPackage: String? = null,
        /** 자체 설정 앱이 포그라운드인지 — 이때는 숨기지 않습니다. */
        val ownAppForeground: Boolean = false,
        val excludedPackages: Set<String> = emptySet(),
        /** `스마트뷰·미러링 중 자동 숨김` 토글 (v1.5.7, 기본 ON). */
        val autoHideMirroring: Boolean = true,
        /** 지금 화면 미러링(스마트뷰)·외부 디스플레이 출력이 켜져 있는지 (v1.5.7). */
        val mirroringActive: Boolean = false,
        val autoHideFullscreen: Boolean = true,
        /** 상태바가 숨겨진 전체화면 신호(원신호). */
        val fullscreenSignal: Boolean = false,
        /** 그 신호가 참으로 이어진 시작 시각. 참이 아니면 0. */
        val fullscreenSinceMs: Long = 0L,
        val nowMs: Long = 0L,
        /** 시스템 팝업을 본 뒤 이 시각까지는 전체화면 숨김을 미룹니다. */
        val graceUntilMs: Long = 0L,
        /** 자체 앱 서랍·확장 카드·메모 입력이 열려 있는지. */
        val ownUiBusy: Boolean = false,
    )

    data class Decision(val hide: Boolean, val reason: HideReason)

    val VISIBLE = Decision(false, HideReason.NONE)

    fun decide(state: State): Decision {
        // 스마트뷰·미러링이 가장 먼저입니다 — 폰 화면이 상대 기기에 비치는 동안에는 설정 화면이든
        // 앱 서랍이든 아일랜드가 보이면 안 되므로 ownAppForeground·ownUiBusy·유예를 보지 않습니다 (v1.5.7).
        if (state.autoHideMirroring && state.mirroringActive) {
            return Decision(true, HideReason.MIRRORING)
        }
        if (!state.ownAppForeground &&
            isExcluded(state.foregroundPackage, state.excludedPackages)
        ) {
            return Decision(true, HideReason.EXCLUDED_APP)
        }
        val fullscreenStable = state.fullscreenSignal &&
            state.fullscreenSinceMs > 0L &&
            state.nowMs - state.fullscreenSinceMs >= FULLSCREEN_HIDE_DELAY_MS
        if (state.autoHideFullscreen &&
            fullscreenStable &&
            !state.ownAppForeground &&
            !state.ownUiBusy &&
            state.nowMs >= state.graceUntilMs
        ) {
            return Decision(true, HideReason.FULLSCREEN)
        }
        return VISIBLE
    }

    /**
     * `TYPE_WINDOW_STATE_CHANGED` 의 패키지로 **포그라운드 앱**을 추적합니다.
     *
     * - 자체 앱: `ownAppForeground = true`, 숨김 대상 없음(설정을 보는 동안 아일랜드를 보여 줍니다).
     * - 시스템 UI·권한 창: 무시하고 직전 앱 상태를 유지합니다(호출 쪽이 유예 시간을 잽니다).
     * - 런처 앱이 아닌 패키지(IME·오버레이·대화상자 전용 등): 무시합니다.
     */
    class ForegroundAppTracker(
        private val ownPackage: String,
        private val systemPackages: Set<String> = SYSTEM_PACKAGES,
    ) {
        var foregroundPackage: String? = null
            private set
        var ownAppForeground: Boolean = false
            private set

        /** 창 상태 이벤트 처리. 눈에 보이는 상태가 바뀌었으면 true. */
        fun onWindowStateChanged(packageName: String?, launchableApp: Boolean): Boolean {
            val pkg = packageName?.trim().orEmpty()
            if (pkg.isEmpty()) return false
            if (pkg == ownPackage) {
                val changed = !ownAppForeground || foregroundPackage != null
                foregroundPackage = null
                ownAppForeground = true
                return changed
            }
            if (pkg in systemPackages) return false
            if (!launchableApp) return false
            val changed = ownAppForeground || foregroundPackage != pkg
            foregroundPackage = pkg
            ownAppForeground = false
            return changed
        }

        /** 접근성 서비스가 끊기면 추적하던 앱을 잊습니다(숨김을 풀기 위함). */
        fun reset() {
            foregroundPackage = null
            ownAppForeground = false
        }
    }
}
