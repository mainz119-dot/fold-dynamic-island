package com.example.foldisland

/**
 * 재부팅·앱 업데이트 뒤 아일랜드를 다시 켤지 판단하는 규칙 (v1.4.2).
 *
 * 안드로이드 프레임워크를 쓰지 않는 순수 함수만 모아 두어 JVM 단위 테스트로 검증합니다.
 * 실제 시작(권한 확인·포그라운드 서비스 호출·재시도)은 [IslandAutoStart] 가 맡습니다.
 */
object AutoStartPolicy {

    /** 재부팅을 알리는 방송. Android 프레임워크 문자열을 그대로 씁니다. */
    const val ACTION_BOOT_COMPLETED = "android.intent.action.BOOT_COMPLETED"

    /** 삼성 등 일부 제조사가 빠른 부팅에서 보내는 방송. */
    const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"

    /** 앱이 업데이트되어 설치된 뒤 보내는 방송 — 업데이트로 서비스가 죽은 경우를 다시 켭니다. */
    const val ACTION_MY_PACKAGE_REPLACED = "android.intent.action.MY_PACKAGE_REPLACED"

    /** 자동 실행을 시도하는 계기. 로그·테스트에서 구분용입니다. */
    enum class Trigger {
        BOOT,
        PACKAGE_REPLACED,
        LISTENER_CONNECTED,
        ACCESSIBILITY_CONNECTED,
        RETRY,
    }

    /** 이 방송 액션이 자동 실행 대상인지. */
    fun isAutoStartAction(action: String?): Boolean = when (action) {
        ACTION_BOOT_COMPLETED,
        ACTION_QUICKBOOT_POWERON,
        ACTION_MY_PACKAGE_REPLACED,
        -> true
        else -> false
    }

    /**
     * 지금 아일랜드를 자동으로 켜야 하는지.
     *
     * - `enabled`: 사용자가 앱에서 아일랜드를 **켜 둔** 상태(`IslandPrefs.settings.enabled`).
     *   앱에서 직접 끄면 `false` 로 저장되므로 재부팅해도 다시 켜지 않습니다. 처음 설치 직후의
     *   기본값도 `false` 라, 한 번도 켠 적이 없으면 자동 실행되지 않습니다.
     * - `canShowOverlay`: 오버레이를 띄울 수 있는 권한이 있는지. 없으면 서비스를 켜도 화면에 아무것도
     *   나오지 않으므로 시작하지 않습니다.
     * - `serviceRunning`: 이미 떠 있으면 중복 시작하지 않습니다.
     */
    fun shouldStart(
        enabled: Boolean,
        canShowOverlay: Boolean,
        serviceRunning: Boolean,
    ): Boolean = enabled && canShowOverlay && !serviceRunning

    /** 재시도 횟수 상한. 부팅 직후 한 번 실패해도 세 번까지 다시 시도합니다. */
    const val MAX_RETRY_ATTEMPTS = 3

    /** 첫 재시도까지 기다리는 시간(ms). */
    const val FIRST_RETRY_DELAY_MS = 20_000L

    /** 시도 횟수에 따른 재시도 간격(ms) — 20초, 40초, 60초. */
    fun retryDelayMs(attempt: Int): Long {
        val safe = if (attempt < 1) 1 else attempt
        return FIRST_RETRY_DELAY_MS * safe
    }
}
