package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.4.2 재부팅 후 자동 실행 규칙 검증.
 *
 * 부팅·업데이트·리스너 재연결에서 "지금 아일랜드를 켜야 하는가"를 판단하는 부분만 떼어 확인합니다.
 * (실제 서비스 시작·권한 확인은 `IslandAutoStart` 가 하고, 여기서는 그 판단 규칙을 고정합니다)
 */
class AutoStartPolicyTest {

    // ---------------------------------------------------------------- 액션 판별

    @Test
    fun `부팅 완료 방송은 자동 실행 대상이다`() {
        assertTrue(AutoStartPolicy.isAutoStartAction("android.intent.action.BOOT_COMPLETED"))
    }

    @Test
    fun `삼성 빠른 부팅 방송도 자동 실행 대상이다`() {
        assertTrue(AutoStartPolicy.isAutoStartAction("android.intent.action.QUICKBOOT_POWERON"))
    }

    @Test
    fun `앱 업데이트 방송도 자동 실행 대상이다`() {
        assertTrue(AutoStartPolicy.isAutoStartAction("android.intent.action.MY_PACKAGE_REPLACED"))
    }

    @Test
    fun `다른 방송과 액션 없음은 무시한다`() {
        assertFalse(AutoStartPolicy.isAutoStartAction(null))
        assertFalse(AutoStartPolicy.isAutoStartAction(""))
        assertFalse(AutoStartPolicy.isAutoStartAction("android.intent.action.SCREEN_ON"))
        assertFalse(AutoStartPolicy.isAutoStartAction("com.example.foldisland.action.START"))
        assertFalse(AutoStartPolicy.isAutoStartAction("com.example.foldisland.action.STOP"))
    }

    // ---------------------------------------------------------------- 시작 판단

    @Test
    fun `켜 둔 상태에서 오버레이 권한이 있고 서비스가 꺼져 있으면 시작한다`() {
        assertTrue(
            AutoStartPolicy.shouldStart(enabled = true, canShowOverlay = true, serviceRunning = false),
        )
    }

    @Test
    fun `사용자가 앱에서 꺼 두었으면 재부팅해도 켜지 않는다`() {
        assertFalse(
            AutoStartPolicy.shouldStart(enabled = false, canShowOverlay = true, serviceRunning = false),
        )
    }

    @Test
    fun `한 번도 켠 적이 없으면(기본값) 자동으로 켜지 않는다`() {
        // IslandSettings.enabled 기본값은 false — 첫 설치 직후 부팅해도 아일랜드가 저절로 뜨지 않습니다.
        val defaults = IslandSettings()
        assertFalse(defaults.enabled)
        assertFalse(
            AutoStartPolicy.shouldStart(
                enabled = defaults.enabled,
                canShowOverlay = true,
                serviceRunning = false,
            ),
        )
    }

    @Test
    fun `오버레이 권한이 없으면 시작하지 않는다`() {
        assertFalse(
            AutoStartPolicy.shouldStart(enabled = true, canShowOverlay = false, serviceRunning = false),
        )
    }

    @Test
    fun `이미 떠 있으면 중복으로 시작하지 않는다`() {
        assertFalse(
            AutoStartPolicy.shouldStart(enabled = true, canShowOverlay = true, serviceRunning = true),
        )
    }

    // ---------------------------------------------------------------- 재시도

    @Test
    fun `재시도 간격은 시도 횟수에 따라 늘어난다`() {
        assertEquals(AutoStartPolicy.FIRST_RETRY_DELAY_MS, AutoStartPolicy.retryDelayMs(1))
        assertEquals(AutoStartPolicy.FIRST_RETRY_DELAY_MS * 2, AutoStartPolicy.retryDelayMs(2))
        assertEquals(AutoStartPolicy.FIRST_RETRY_DELAY_MS * 3, AutoStartPolicy.retryDelayMs(3))
    }

    @Test
    fun `0 이하 시도 값도 첫 간격으로 안전하게 처리한다`() {
        assertEquals(AutoStartPolicy.FIRST_RETRY_DELAY_MS, AutoStartPolicy.retryDelayMs(0))
        assertEquals(AutoStartPolicy.FIRST_RETRY_DELAY_MS, AutoStartPolicy.retryDelayMs(-5))
    }

    @Test
    fun `재시도는 세 번까지로 제한한다`() {
        assertEquals(3, AutoStartPolicy.MAX_RETRY_ATTEMPTS)
        assertTrue(AutoStartPolicy.FIRST_RETRY_DELAY_MS in 5_000L..60_000L)
    }
}
