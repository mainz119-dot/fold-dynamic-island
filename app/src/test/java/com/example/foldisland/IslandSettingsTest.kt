package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.3.5 — `가로모드 아일랜드` 토글의 기본값 검증.
 *
 * 설정 저장은 안드로이드 `SharedPreferences` 를 쓰므로 JVM 테스트에서는 값 객체(`IslandSettings`)의
 * 기본값과 복사 동작만 고정합니다. 저장값 읽기(`IslandPrefs.read`)는 이 기본값을 그대로 기본 인자로
 * 씁니다.
 */
class IslandSettingsTest {

    @Test
    fun `가로모드 아일랜드 토글은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_LANDSCAPE_ISLAND)
        assertEquals(DEFAULT_LANDSCAPE_ISLAND, IslandSettings().landscapeIsland)
    }

    @Test
    fun `토글을 끈 설정은 다른 값과 함께 복사해도 유지된다`() {
        val off = IslandSettings().copy(landscapeIsland = false)
        assertEquals(false, off.landscapeIsland)
        // 시계·배터리 알약처럼 다른 토글과 섞이지 않습니다.
        assertTrue(off.showStatusBarInIdle)
        assertNotEquals(IslandSettings().landscapeIsland, off.landscapeIsland)
    }

    // ---------------------------------------- v1.3.8 분리형 미니 버블

    @Test
    fun `분리형 미니 버블은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_MINI_BUBBLE)
        assertTrue(IslandSettings().miniBubble)
    }

    @Test
    fun `미니 버블을 끈 설정은 다른 토글과 섞이지 않는다`() {
        val off = IslandSettings().copy(miniBubble = false)
        assertEquals(false, off.miniBubble)
        // 가로모드·시계 배터리 토글은 그대로입니다.
        assertTrue(off.landscapeIsland)
        assertTrue(off.showStatusBarInIdle)
        assertEquals(true, IslandSettings().miniBubble)
    }

    // ---------------------------------------- v1.4.0 무지개 테두리

    @Test
    fun `무지개 테두리 두 토글은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_RAINBOW_NOTIFICATION)
        assertTrue(DEFAULT_RAINBOW_MUSIC)
        val settings = IslandSettings()
        assertTrue(settings.rainbowNotification)
        assertTrue(settings.rainbowMusic)
    }

    @Test
    fun `무지개 토글은 서로 섞이지 않는다`() {
        val notificationOff = IslandSettings().copy(rainbowNotification = false)
        assertEquals(false, notificationOff.rainbowNotification)
        // 음악 토글·미니 버블은 그대로입니다.
        assertTrue(notificationOff.rainbowMusic)
        assertTrue(notificationOff.miniBubble)

        val musicOff = IslandSettings().copy(rainbowMusic = false)
        assertEquals(false, musicOff.rainbowMusic)
        assertTrue(musicOff.rainbowNotification)
    }

    // ---------------------------------------- v1.3.7 가로 길이·카메라 홀 위치

    @Test
    fun `커버는 1_00배 메인은 1_25배로 시작한다`() {
        val settings = IslandSettings()
        assertEquals(1f, settings.cover.widthScale, 0.001f)
        assertEquals(1.25f, settings.main.widthScale, 0.001f)
        assertEquals(1f, ScreenProfile.COVER_DEFAULT.widthScale, 0.001f)
        assertEquals(1.25f, ScreenProfile.MAIN_DEFAULT.widthScale, 0.001f)
        // 메인 화면은 넓으니 처음부터 조금 더 길게 — 커버 기본값은 그대로입니다.
        assertTrue(settings.main.widthScale > settings.cover.widthScale)
    }

    @Test
    fun `카메라 홀 위치는 두 화면 모두 가운데(0dp)에서 시작한다`() {
        val settings = IslandSettings()
        assertEquals(0, settings.cover.cameraGapOffsetDp)
        assertEquals(0, settings.main.cameraGapOffsetDp)
    }

    @Test
    fun `화면별 기본 프로필은 초기화 버튼과 같은 값이다`() {
        assertEquals(ScreenProfile.COVER_DEFAULT, ScreenProfile.defaultFor(false))
        assertEquals(ScreenProfile.MAIN_DEFAULT, ScreenProfile.defaultFor(true))
        // 기존 기본값(X·Y·배율)은 v1.3.6 과 같습니다.
        assertEquals(0, ScreenProfile.COVER_DEFAULT.offsetX)
        assertEquals(74, ScreenProfile.MAIN_DEFAULT.offsetX)
        assertEquals(4, ScreenProfile.COVER_DEFAULT.offsetY)
        assertEquals(1f, ScreenProfile.MAIN_DEFAULT.scale, 0.001f)
    }

    @Test
    fun `저장값이 범위를 벗어나도 0_7~1_8 밖으로 나가지 않는다`() {
        assertEquals(WIDTH_SCALE_MIN, clampWidthScale(-3f), 0.001f)
        assertEquals(WIDTH_SCALE_MAX, clampWidthScale(9f), 0.001f)
        assertEquals(1f, clampWidthScale(Float.NaN), 0.001f)
        assertEquals(1.25f, clampWidthScale(1.25f), 0.001f)
    }

    @Test
    fun `카메라 홀 위치는 ±40dp 로 잘린다`() {
        assertEquals(40, clampCameraGapOffsetDp(999))
        assertEquals(-40, clampCameraGapOffsetDp(-999))
        assertEquals(-12, clampCameraGapOffsetDp(-12))
        assertEquals(40, CAMERA_GAP_OFFSET_LIMIT_DP)
    }

    @Test
    fun `가로 길이와 홀 위치는 다른 값과 섞이지 않는다`() {
        val tuned = ScreenProfile().copy(widthScale = 1.5f, cameraGapOffsetDp = -12)
        assertEquals(1.5f, tuned.widthScale, 0.001f)
        assertEquals(-12, tuned.cameraGapOffsetDp)
        assertEquals(1f, ScreenProfile().widthScale, 0.001f)
        assertEquals(0, ScreenProfile().cameraGapOffsetDp)
    }

    // ---------------------------------------- v1.5.0 전체화면·제외 앱·메인 가로모드 UDC 폴백

    @Test
    fun `전체화면 자동 숨김 토글은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_AUTO_HIDE_FULLSCREEN)
        assertTrue(IslandSettings().autoHideFullscreen)
        val off = IslandSettings().copy(autoHideFullscreen = false)
        assertEquals(false, off.autoHideFullscreen)
        // 다른 토글은 그대로입니다.
        assertTrue(off.rainbowNotification)
        assertTrue(off.miniBubble)
    }

    @Test
    fun `제외 앱 목록은 기본이 비어 있고 복사해도 섞이지 않는다`() {
        val settings = IslandSettings()
        assertTrue(settings.excludedPackages.isEmpty())
        val picked = settings.copy(excludedPackages = listOf("com.sec.android.app.camera", "com.kakao.talk"))
        assertEquals(2, picked.excludedPackages.size)
        assertTrue(picked.excludedPackages.contains("com.kakao.talk"))
        assertTrue(IslandSettings().excludedPackages.isEmpty())
        // 다른 설정은 유지됩니다.
        assertTrue(picked.autoHideFullscreen)
    }

    @Test
    fun `메인 화면 가로 UDC 폴백 기본값은 회전 따라 자동이고 하나만 바뀐다`() {
        assertEquals(MainLandscapeFallback.FOLLOW_ROTATION, DEFAULT_MAIN_LANDSCAPE_FALLBACK)
        assertEquals(MainLandscapeFallback.FOLLOW_ROTATION, IslandSettings().mainLandscapeFallback)

        val right = IslandSettings().copy(mainLandscapeFallback = MainLandscapeFallback.RIGHT)
        assertEquals(MainLandscapeFallback.RIGHT, right.mainLandscapeFallback)
        assertTrue(right.landscapeIsland)
        assertTrue(right.autoHideFullscreen)

        val top = IslandSettings().copy(mainLandscapeFallback = MainLandscapeFallback.TOP)
        assertEquals(MainLandscapeFallback.TOP, top.mainLandscapeFallback)

        val left = IslandSettings().copy(mainLandscapeFallback = MainLandscapeFallback.LEFT)
        assertEquals(MainLandscapeFallback.LEFT, left.mainLandscapeFallback)
        assertEquals(MainLandscapeFallback.FOLLOW_ROTATION, IslandSettings().mainLandscapeFallback)
    }

    @Test
    fun `가로모드 UDC 상하 미세 조정은 기본 0 이고 범위를 벗어나면 자른다`() {
        assertEquals(0, IslandSettings().mainLandscapeYOffsetDp)
        assertEquals(-200, clampMainLandscapeYOffsetDp(-999))
        assertEquals(200, clampMainLandscapeYOffsetDp(999))
        assertEquals(-37, clampMainLandscapeYOffsetDp(-37))
        assertEquals(0, MAIN_LANDSCAPE_Y_LIMIT_DP - 200)
    }
}
