package com.example.foldisland

import com.example.foldisland.ui.CutoutPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(0, RotationProfile.DEFAULT.yOffsetDp)
        // v1.5.5: 실기기에서 카메라 홀이 화면 아래쪽에 있는 경우도 닿도록 ±200 → ±240dp 로 넓혔습니다.
        assertEquals(-240, clampMainLandscapeYOffsetDp(-999))
        assertEquals(240, clampMainLandscapeYOffsetDp(999))
        assertEquals(-37, clampMainLandscapeYOffsetDp(-37))
        assertEquals(0, MAIN_LANDSCAPE_Y_LIMIT_DP - 240)
    }

    // ---------------------------------------- v1.5.2 회전 각도별(0°/90°/270°) 위치

    @Test
    fun `회전 각도별 프로필은 90도와 270도가 서로 섞이지 않는다`() {
        val settings = IslandSettings()
        assertEquals(RotationProfile.DEFAULT, settings.mainRotation90)
        assertEquals(RotationProfile.DEFAULT, settings.mainRotation270)

        val only90 = settings.copy(
            mainRotation90 = RotationProfile(yOffsetDp = 48, edgeOffsetDp = 12, gapOffsetDp = -8),
        )
        assertEquals(48, only90.mainRotation90.yOffsetDp)
        assertEquals(12, only90.mainRotation90.edgeOffsetDp)
        assertEquals(-8, only90.mainRotation90.gapOffsetDp)
        // 270° 와 세로 프로필은 그대로입니다.
        assertEquals(RotationProfile.DEFAULT, only90.mainRotation270)
        assertEquals(ScreenProfile.MAIN_DEFAULT, only90.main)
        assertEquals(ScreenProfile.COVER_DEFAULT, only90.cover)

        val only270 = settings.copy(
            mainRotation270 = RotationProfile(yOffsetDp = -120, edgeOffsetDp = -20, gapOffsetDp = 15),
        )
        assertEquals(RotationProfile.DEFAULT, only270.mainRotation90)
        assertEquals(-120, only270.mainRotation270.yOffsetDp)
        assertEquals(15, only270.mainRotation270.gapOffsetDp)
        // 0° 세로 값은 따로 남아 있습니다.
        assertEquals(74, only270.main.offsetX)
        assertEquals(0, only270.main.cameraGapOffsetDp)
    }

    @Test
    fun `디스플레이 회전으로 그 각도의 프로필을 고른다`() {
        val settings = IslandSettings().copy(
            mainRotation90 = RotationProfile(yOffsetDp = 30),
            mainRotation270 = RotationProfile(yOffsetDp = -30),
        )
        assertEquals(30, settings.rotationProfileFor(CutoutPlacement.ROTATION_90).yOffsetDp)
        assertEquals(-30, settings.rotationProfileFor(CutoutPlacement.ROTATION_270).yOffsetDp)
        // 세로(0°/180°)는 세로 프로필이 맡으므로 보정 없음입니다.
        assertEquals(RotationProfile.DEFAULT, settings.rotationProfileFor(CutoutPlacement.ROTATION_0))
        assertEquals(
            RotationProfile.DEFAULT,
            settings.rotationProfileFor(CutoutPlacement.ROTATION_180),
        )
    }

    @Test
    fun `회전 각도별 값은 저장 전에 범위 안으로 잘린다`() {
        val sanitized = RotationProfile.sanitized(
            RotationProfile(yOffsetDp = 999, edgeOffsetDp = -999, gapOffsetDp = 999),
        )
        assertEquals(MAIN_LANDSCAPE_Y_LIMIT_DP, sanitized.yOffsetDp)
        assertEquals(-MAIN_ROTATION_EDGE_LIMIT_DP, sanitized.edgeOffsetDp)
        assertEquals(CAMERA_GAP_OFFSET_LIMIT_DP, sanitized.gapOffsetDp)
        // 범위 안 값은 그대로입니다.
        assertEquals(
            RotationProfile(yOffsetDp = 17, edgeOffsetDp = 6, gapOffsetDp = -3),
            RotationProfile.sanitized(RotationProfile(17, 6, -3)),
        )
        assertEquals(40, MAIN_ROTATION_EDGE_LIMIT_DP)
    }

    @Test
    fun `가장자리 여백은 플러스 마이너스 40dp 로 자른다`() {
        assertEquals(-40, clampMainRotationEdgeOffsetDp(-999))
        assertEquals(40, clampMainRotationEdgeOffsetDp(999))
        assertEquals(0, clampMainRotationEdgeOffsetDp(0))
        assertEquals(-13, clampMainRotationEdgeOffsetDp(-13))
    }

    @Test
    fun `90도와 270도는 서로 다른 저장 키를 쓴다`() {
        // 같은 키를 쓰면 한 각도를 맞출 때 다른 각도까지 움직입니다.
        assertNotEquals(
            MainRotationKeys.y(CutoutPlacement.ROTATION_90),
            MainRotationKeys.y(CutoutPlacement.ROTATION_270),
        )
        assertNotEquals(
            MainRotationKeys.edge(CutoutPlacement.ROTATION_90),
            MainRotationKeys.edge(CutoutPlacement.ROTATION_270),
        )
        assertNotEquals(
            MainRotationKeys.gap(CutoutPlacement.ROTATION_90),
            MainRotationKeys.gap(CutoutPlacement.ROTATION_270),
        )
        // 상하·가장자리·홀은 같은 각도에서도 키가 다릅니다.
        assertEquals(3, setOf(
            MainRotationKeys.y(CutoutPlacement.ROTATION_270),
            MainRotationKeys.edge(CutoutPlacement.ROTATION_270),
            MainRotationKeys.gap(CutoutPlacement.ROTATION_270),
        ).size)
        // 세로(0°/180°)는 각도별로 저장하지 않습니다.
        assertTrue(MainRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_90))
        assertTrue(MainRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_270))
        assertTrue(!MainRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_0))
        assertTrue(!MainRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_180))
    }

    // ---------------------------------------- v1.5.3 커버 화면 가로보정 + 가이드 원

    @Test
    fun `커버 화면 90도와 270도 보정은 서로 섞이지 않고 메인 화면과도 따로다`() {
        val settings = IslandSettings()
        assertEquals(RotationProfile.DEFAULT, settings.coverRotation90)
        assertEquals(RotationProfile.DEFAULT, settings.coverRotation270)

        val only90 = settings.copy(
            coverRotation90 = RotationProfile(yOffsetDp = 22, edgeOffsetDp = -6, gapOffsetDp = 9),
        )
        assertEquals(22, only90.coverRotation90.yOffsetDp)
        assertEquals(-6, only90.coverRotation90.edgeOffsetDp)
        assertEquals(9, only90.coverRotation90.gapOffsetDp)
        // 커버 270° 와 메인 90°/270° 는 그대로입니다.
        assertEquals(RotationProfile.DEFAULT, only90.coverRotation270)
        assertEquals(RotationProfile.DEFAULT, only90.mainRotation90)
        assertEquals(RotationProfile.DEFAULT, only90.mainRotation270)
        assertEquals(ScreenProfile.COVER_DEFAULT, only90.cover)

        val only270 = settings.copy(
            coverRotation270 = RotationProfile(yOffsetDp = -70, edgeOffsetDp = 15, gapOffsetDp = -12),
        )
        assertEquals(RotationProfile.DEFAULT, only270.coverRotation90)
        assertEquals(-70, only270.coverRotation270.yOffsetDp)
        assertEquals(-12, only270.coverRotation270.gapOffsetDp)
    }

    @Test
    fun `커버 화면도 디스플레이 회전으로 그 각도의 프로필을 고른다`() {
        val settings = IslandSettings().copy(
            coverRotation90 = RotationProfile(yOffsetDp = 24),
            coverRotation270 = RotationProfile(yOffsetDp = -44),
            mainRotation90 = RotationProfile(yOffsetDp = 100),
        )
        assertEquals(24, settings.coverRotationProfileFor(CutoutPlacement.ROTATION_90).yOffsetDp)
        assertEquals(-44, settings.coverRotationProfileFor(CutoutPlacement.ROTATION_270).yOffsetDp)
        // 세로(0°/180°)는 커버 세로 프로필([ScreenProfile])이 맡으므로 보정 없음입니다.
        assertEquals(RotationProfile.DEFAULT, settings.coverRotationProfileFor(CutoutPlacement.ROTATION_0))
        assertEquals(RotationProfile.DEFAULT, settings.coverRotationProfileFor(CutoutPlacement.ROTATION_180))
        // 메인 화면 값은 커버 화면에 새지 않습니다.
        assertEquals(100, settings.rotationProfileFor(CutoutPlacement.ROTATION_90).yOffsetDp)
    }

    @Test
    fun `커버 화면 각도별 저장 키는 메인 화면과도 각도별로도 다르다`() {
        assertNotEquals(
            CoverRotationKeys.y(CutoutPlacement.ROTATION_90),
            CoverRotationKeys.y(CutoutPlacement.ROTATION_270),
        )
        assertNotEquals(
            CoverRotationKeys.y(CutoutPlacement.ROTATION_90),
            MainRotationKeys.y(CutoutPlacement.ROTATION_90),
        )
        assertNotEquals(
            CoverRotationKeys.gap(CutoutPlacement.ROTATION_270),
            MainRotationKeys.gap(CutoutPlacement.ROTATION_270),
        )
        assertEquals(3, setOf(
            CoverRotationKeys.y(CutoutPlacement.ROTATION_90),
            CoverRotationKeys.edge(CutoutPlacement.ROTATION_90),
            CoverRotationKeys.gap(CutoutPlacement.ROTATION_90),
        ).size)
        assertTrue(CoverRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_90))
        assertTrue(CoverRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_270))
        assertTrue(!CoverRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_0))
        assertTrue(!CoverRotationKeys.isStoredRotation(CutoutPlacement.ROTATION_180))
    }

    @Test
    fun `카메라 홀 가이드 원 토글은 기본 OFF 이고 다른 값과 섞이지 않는다`() {
        assertEquals(false, DEFAULT_SHOW_HOLE_GUIDE)
        assertEquals(false, IslandSettings().showHoleGuide)
        val on = IslandSettings().copy(showHoleGuide = true)
        assertTrue(on.showHoleGuide)
        // 다른 토글은 그대로입니다.
        assertEquals(IslandSettings().rainbowNotification, on.rainbowNotification)
        assertEquals(IslandSettings().coverRotation90, on.coverRotation90)
    }

    // ---------------------------------------- v1.5.7 스마트뷰·미러링 자동 숨김

    @Test
    fun `스마트뷰·미러링 자동 숨김 토글은 기본으로 켜져 있다`() {
        assertTrue(DEFAULT_AUTO_HIDE_MIRRORING)
        assertTrue(IslandSettings().autoHideMirroring)

        val off = IslandSettings().copy(autoHideMirroring = false)
        assertEquals(false, off.autoHideMirroring)
        // 전체화면 자동 숨김은 따로입니다(서로 섞이지 않음).
        assertTrue(off.autoHideFullscreen)
        assertTrue(off.excludedPackages.isEmpty())
    }

    @Test
    fun `미러링 자동 숨김 저장은 실제 저장소에 쓰이고 읽힌다`() {
        // v1.5.0 의 `auto_hide_fullscreen` 과 다른 키를 써서 서로 덮어쓰지 않는지까지 봅니다.
        val storage = FakeSharedPreferences()
        IslandPrefs.attachStorageForTest(storage)
        assertTrue("기본값은 켜짐", IslandPrefs.settings.autoHideMirroring)

        IslandPrefs.setAutoHideMirroring(false)

        assertEquals(false, storage.getBoolean("auto_hide_mirroring", true))
        assertFalse(IslandPrefs.settings.autoHideMirroring)
        // 전체화면 토글은 기본값 그대로입니다.
        assertTrue(IslandPrefs.settings.autoHideFullscreen)

        IslandPrefs.setAutoHideMirroring(true)
        assertTrue(storage.getBoolean("auto_hide_mirroring", false))
        assertTrue(IslandPrefs.settings.autoHideMirroring)
    }
}
