package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.0 — 전체화면(게임·영상) 자동 숨김과 제외 앱 자동 숨김 정책 검증.
 *
 * - 포그라운드 앱 추적기: 시스템 UI·권한 창·키보드·자체 앱 전환을 오탐 없이 거르는지
 * - 숨김 판단: 제외 앱은 즉시, 전체화면은 지연·유예를 지켜 숨기고 해제 시 즉시 보이는지
 */
class OverlayAutoHideTest {

    private val own = "com.example.foldisland"
    private val game = "com.mojang.minecraftpe"
    private val camera = "com.sec.android.app.camera"
    private val tracker = OverlayAutoHide.ForegroundAppTracker(own)

    // ------------------------------------------------------------ 포그라운드 앱 추적

    @Test
    fun `런처 앱으로 전환하면 포그라운드 패키지가 바뀐다`() {
        assertTrue(tracker.onWindowStateChanged(game, launchableApp = true))
        assertEquals(game, tracker.foregroundPackage)
        assertFalse(tracker.ownAppForeground)

        // 같은 앱의 창이 다시 바뀌어도 변화 없음
        assertFalse(tracker.onWindowStateChanged(game, launchableApp = true))

        assertTrue(tracker.onWindowStateChanged(camera, launchableApp = true))
        assertEquals(camera, tracker.foregroundPackage)
    }

    @Test
    fun `시스템 UI 와 권한 창은 포그라운드 앱을 바꾸지 않는다`() {
        tracker.onWindowStateChanged(game, launchableApp = true)

        listOf(
            "com.android.systemui",
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.android.packageinstaller",
            "android",
        ).forEach { pkg ->
            assertTrue(OverlayAutoHide.isSystemPackage(pkg))
            assertFalse(
                "시스템 창 $pkg 이 추적기를 바꿈",
                tracker.onWindowStateChanged(pkg, launchableApp = false),
            )
            assertEquals(game, tracker.foregroundPackage)
            assertFalse(tracker.ownAppForeground)
        }
    }

    @Test
    fun `키보드처럼 런처가 아닌 창은 무시한다`() {
        tracker.onWindowStateChanged(game, launchableApp = true)
        assertFalse(tracker.onWindowStateChanged("com.samsung.android.honeyboard", launchableApp = false))
        assertEquals(game, tracker.foregroundPackage)
    }

    @Test
    fun `자체 설정 앱은 ownAppForeground 로 표시되고 다른 앱으로 가면 풀린다`() {
        tracker.onWindowStateChanged(game, launchableApp = true)

        assertTrue(tracker.onWindowStateChanged(own, launchableApp = true))
        assertTrue(tracker.ownAppForeground)
        assertNull(tracker.foregroundPackage)

        // 다시 게임으로 돌아가면 자체 앱 표시가 풀립니다.
        assertTrue(tracker.onWindowStateChanged(game, launchableApp = true))
        assertFalse(tracker.ownAppForeground)
        assertEquals(game, tracker.foregroundPackage)
    }

    @Test
    fun `reset 은 추적 상태를 지운다`() {
        tracker.onWindowStateChanged(game, launchableApp = true)
        tracker.reset()
        assertNull(tracker.foregroundPackage)
        assertFalse(tracker.ownAppForeground)
    }

    // ------------------------------------------------------------ 제외 앱

    @Test
    fun `제외 목록에 있는 앱은 즉시 숨긴다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                excludedPackages = setOf(game),
                nowMs = 1_000L,
            )
        )
        assertTrue(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.EXCLUDED_APP, decision.reason)
    }

    @Test
    fun `제외 앱에서 홈이나 다른 앱으로 가면 즉시 다시 보인다`() {
        val excluded = setOf(game)
        val hidden = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                excludedPackages = excluded,
                nowMs = 1_000L,
            )
        )
        assertTrue(hidden.hide)

        val home = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = "com.sec.android.app.launcher",
                excludedPackages = excluded,
                nowMs = 1_001L,
            )
        )
        assertFalse(home.hide)
        assertEquals(OverlayAutoHide.HideReason.NONE, home.reason)
    }

    @Test
    fun `자체 앱이나 빈 패키지는 제외 목록과 비교하지 않는다`() {
        assertFalse(OverlayAutoHide.isExcluded(null, setOf(game)))
        assertFalse(OverlayAutoHide.isExcluded("", setOf(game)))
        assertFalse(OverlayAutoHide.isExcluded(game, emptyList()))
        assertTrue(OverlayAutoHide.isExcluded(game, setOf(camera, game)))

        val ownDecision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = null,
                ownAppForeground = true,
                excludedPackages = setOf(game),
                nowMs = 1_000L,
            )
        )
        assertFalse(ownDecision.hide)
    }

    // ------------------------------------------------------------ 전체화면

    @Test
    fun `전체화면 신호는 지연 시간이 지나야 숨긴다`() {
        val base = OverlayAutoHide.State(
            foregroundPackage = game,
            autoHideFullscreen = true,
            fullscreenSignal = true,
            fullscreenSinceMs = 10_000L,
        )
        // 399ms 차이 — 아직 숨기지 않습니다.
        val early = OverlayAutoHide.decide(
            base.copy(nowMs = 10_000L + OverlayAutoHide.FULLSCREEN_HIDE_DELAY_MS - 1)
        )
        assertFalse(early.hide)

        // 정확히 지연 시간이 지나면 숨깁니다.
        val hidden = OverlayAutoHide.decide(
            base.copy(nowMs = 10_000L + OverlayAutoHide.FULLSCREEN_HIDE_DELAY_MS)
        )
        assertTrue(hidden.hide)
        assertEquals(OverlayAutoHide.HideReason.FULLSCREEN, hidden.reason)
    }

    @Test
    fun `전체화면을 벗어나면(신호 해제) 지연 없이 즉시 보인다`() {
        val visible = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                fullscreenSignal = false,
                fullscreenSinceMs = 0L,
                nowMs = 10_500L,
            )
        )
        assertFalse(visible.hide)
    }

    @Test
    fun `전체화면 자동 숨김 토글을 끄면 전체화면에서도 숨기지 않는다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                autoHideFullscreen = false,
                fullscreenSignal = true,
                fullscreenSinceMs = 10_000L,
                nowMs = 20_000L,
            )
        )
        assertFalse(decision.hide)
    }

    @Test
    fun `시스템 팝업·권한 창 직후 유예 시간 동안은 전체화면 숨김을 미룬다`() {
        val base = OverlayAutoHide.State(
            foregroundPackage = game,
            fullscreenSignal = true,
            fullscreenSinceMs = 10_000L,
            graceUntilMs = 10_500L,
        )
        val during = OverlayAutoHide.decide(base.copy(nowMs = 10_499L))
        assertFalse(during.hide)

        val after = OverlayAutoHide.decide(base.copy(nowMs = 10_500L))
        assertTrue(after.hide)
        assertEquals(OverlayAutoHide.HideReason.FULLSCREEN, after.reason)
    }

    @Test
    fun `자체 앱 서랍이나 확장 카드가 열려 있으면 전체화면이어도 숨기지 않는다`() {
        val busy = OverlayAutoHide.State(
            foregroundPackage = game,
            fullscreenSignal = true,
            fullscreenSinceMs = 10_000L,
            nowMs = 20_000L,
            ownUiBusy = true,
        )
        assertFalse(OverlayAutoHide.decide(busy).hide)

        // 다시 접으면 전체화면 상태는 유지되고 있어 숨깁니다.
        assertTrue(OverlayAutoHide.decide(busy.copy(ownUiBusy = false)).hide)
    }

    @Test
    fun `자체 설정 앱이 포그라운드면 전체화면 신호가 있어도 보인다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                ownAppForeground = true,
                fullscreenSignal = true,
                fullscreenSinceMs = 10_000L,
                nowMs = 20_000L,
            )
        )
        assertFalse(decision.hide)
    }

    @Test
    fun `전체화면이라도 제외 앱 판정이 우선하지 않고 일반 앱은 자동 숨김 대상이 아니다`() {
        // 제외 목록에 없는 일반 앱 + 전체화면 신호 아님 → 보임
        val normal = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = camera,
                excludedPackages = setOf(game),
                fullscreenSignal = false,
                nowMs = 5_000L,
            )
        )
        assertFalse(normal.hide)

        // 같은 앱이 제외 목록에 있으면 전체화면 자동 숨김을 꺼도 숨김
        val excluded = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = camera,
                excludedPackages = setOf(game, camera),
                autoHideFullscreen = false,
                nowMs = 5_000L,
            )
        )
        assertTrue(excluded.hide)
        assertEquals(OverlayAutoHide.HideReason.EXCLUDED_APP, excluded.reason)
    }

    // ------------------------------------------------------------ 스마트뷰·미러링 (v1.5.7)

    @Test
    fun `미러링이 켜져 있으면 지연 없이 바로 숨긴다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = "com.sec.android.app.launcher",
                autoHideMirroring = true,
                mirroringActive = true,
                nowMs = 1_000L,
            )
        )
        assertTrue(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.MIRRORING, decision.reason)
    }

    @Test
    fun `미러링이 끊기면 즉시 다시 보인다`() {
        val mirrored = OverlayAutoHide.State(mirroringActive = true, nowMs = 1_000L)
        assertTrue(OverlayAutoHide.decide(mirrored).hide)

        val unplugged = mirrored.copy(mirroringActive = false, nowMs = 1_001L)
        val decision = OverlayAutoHide.decide(unplugged)
        assertFalse(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.NONE, decision.reason)
    }

    @Test
    fun `미러링 자동 숨김 토글을 끄면 미러링 중에도 보인다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                autoHideMirroring = false,
                mirroringActive = true,
                nowMs = 1_000L,
            )
        )
        assertFalse(decision.hide)

        // 기본값은 켜짐입니다.
        assertTrue(OverlayAutoHide.State().autoHideMirroring)
        assertFalse(OverlayAutoHide.State().mirroringActive)
    }

    @Test
    fun `자체 설정 화면이 앞에 있어도 미러링 중이면 숨긴다`() {
        // 폰 화면이 TV 에 그대로 비치는 동안에는 설정 화면도 함께 보입니다 — 알약이 비치면 안 됩니다.
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = null,
                ownAppForeground = true,
                mirroringActive = true,
                nowMs = 1_000L,
            )
        )
        assertTrue(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.MIRRORING, decision.reason)
    }

    @Test
    fun `앱 서랍이나 확장 카드가 열려 있어도 미러링 중이면 숨긴다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                ownUiBusy = true,
                mirroringActive = true,
                nowMs = 1_000L,
            )
        )
        assertTrue(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.MIRRORING, decision.reason)
    }

    @Test
    fun `미러링은 제외 앱과 전체화면 판정보다 먼저다`() {
        // 셋 다 해당해도 이유는 미러링 하나로 끝나, 연결을 끊었을 때 나머지 규칙대로 다시 판단합니다.
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                excludedPackages = setOf(game),
                fullscreenSignal = true,
                fullscreenSinceMs = 10_000L,
                mirroringActive = true,
                nowMs = 20_000L,
            )
        )
        assertTrue(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.MIRRORING, decision.reason)

        // 미러링을 끊으면 남아 있던 제외 앱 규칙이 이어서 숨김을 유지합니다.
        val stillExcluded = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                excludedPackages = setOf(game),
                mirroringActive = false,
                nowMs = 20_001L,
            )
        )
        assertTrue(stillExcluded.hide)
        assertEquals(OverlayAutoHide.HideReason.EXCLUDED_APP, stillExcluded.reason)
    }

    @Test
    fun `시스템 팝업 유예 시간 중에도 미러링은 미루지 않는다`() {
        val decision = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                fullscreenSignal = true,
                fullscreenSinceMs = 10_000L,
                graceUntilMs = 10_500L,
                mirroringActive = true,
                nowMs = 10_100L,
            )
        )
        assertTrue(decision.hide)
        assertEquals(OverlayAutoHide.HideReason.MIRRORING, decision.reason)
    }

    @Test
    fun `미러링이 아니면 기존 전체화면·제외 앱 규칙은 그대로 돈다`() {
        // 일반 앱 + 전체화면 아님 → 보임
        val normal = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = camera,
                mirroringActive = false,
                fullscreenSignal = false,
                nowMs = 5_000L,
            )
        )
        assertFalse(normal.hide)

        // 상태바가 숨은 전체화면 → 지연 뒤 숨김(이유는 FULLSCREEN)
        val fullscreen = OverlayAutoHide.decide(
            OverlayAutoHide.State(
                foregroundPackage = game,
                fullscreenSignal = true,
                fullscreenSinceMs = 10_000L,
                mirroringActive = false,
                nowMs = 10_000L + OverlayAutoHide.FULLSCREEN_HIDE_DELAY_MS,
            )
        )
        assertTrue(fullscreen.hide)
        assertEquals(OverlayAutoHide.HideReason.FULLSCREEN, fullscreen.reason)
    }
}
