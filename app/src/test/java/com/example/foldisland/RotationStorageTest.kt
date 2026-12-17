package com.example.foldisland

import com.example.foldisland.ui.CutoutPlacement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.5 — **가로모드(90°/270°) 위치 보정이 정말 저장되고 다시 읽히는지**를 저장 경로까지 통과시켜 봅니다.
 *
 * 실기기 제보: "카메라 홀 위치든 알약 위치든 가로 모드에서는 전혀 조절이 안 돼".
 * 원인은 설정 화면이 각도를 **각도 숫자**(`90`·`270`)로 넘기는데 저장소·서비스는 안드로이드 상수
 * (`ROTATION_90 == 1`, `ROTATION_270 == 3`)를 기대한 것이었습니다. 그래서
 * `if (!MainRotationKeys.isStoredRotation(90)) return` 에 걸려 저장이 **100% 무시**됐습니다.
 *
 * 이 테스트는 v1.5.4 처럼 각도 숫자로 불러도 실제 저장소에 값이 쓰이고, 서비스가 읽는 안드로이드 상수
 * 표기로도 같은 값이 읽히는지 확인합니다.
 */
class RotationStorageTest {

    private fun freshStorage(): FakeSharedPreferences {
        val storage = FakeSharedPreferences()
        IslandPrefs.attachStorageForTest(storage)
        return storage
    }

    @Test
    fun `90도로 저장해도 실제로 저장되고 안드로이드 상수로 읽힌다`() {
        val storage = freshStorage()
        val tuned = RotationProfile(yOffsetDp = 42, edgeOffsetDp = -12, gapOffsetDp = 9)

        IslandPrefs.setMainRotationProfile(90, tuned)

        // 1) 저장소에 실제로 쓰였습니다(키는 안드로이드 상수 ROTATION_90 = 1 기준).
        assertEquals(42, storage.getInt("main_rot1_y", Int.MIN_VALUE))
        assertEquals(-12, storage.getInt("main_rot1_edge", Int.MIN_VALUE))
        assertEquals(9, storage.getInt("main_rot1_gap", Int.MIN_VALUE))

        // 2) 서비스가 쓰는 표기(ROTATION_90)로 그대로 읽힙니다.
        val settings = IslandPrefs.settings
        assertEquals(tuned, settings.rotationProfileFor(CutoutPlacement.ROTATION_90))
        // 3) 다른 각도는 건드리지 않습니다.
        assertEquals(RotationProfile.DEFAULT, settings.rotationProfileFor(CutoutPlacement.ROTATION_270))
        assertEquals(RotationProfile.DEFAULT, settings.rotationProfileFor(CutoutPlacement.ROTATION_0))
    }

    @Test
    fun `270도 커버 화면 보정도 저장되고 270도 회전에서 읽힌다`() {
        val storage = freshStorage()
        val tuned = RotationProfile(yOffsetDp = -70, edgeOffsetDp = 20, gapOffsetDp = -14)

        IslandPrefs.setCoverRotationProfile(270, tuned)

        assertEquals(-70, storage.getInt("cover_rot3_y", Int.MIN_VALUE))
        assertEquals(20, storage.getInt("cover_rot3_edge", Int.MIN_VALUE))
        assertEquals(-14, storage.getInt("cover_rot3_gap", Int.MIN_VALUE))

        val settings = IslandPrefs.settings
        assertEquals(tuned, settings.coverRotationProfileFor(CutoutPlacement.ROTATION_270))
        assertEquals(RotationProfile.DEFAULT, settings.coverRotationProfileFor(CutoutPlacement.ROTATION_90))
        // 메인 화면 값으로 새지 않습니다.
        assertEquals(RotationProfile.DEFAULT, settings.rotationProfileFor(CutoutPlacement.ROTATION_270))
    }

    @Test
    fun `각도 숫자와 안드로이드 상수는 같은 키와 같은 값을 쓴다`() {
        freshStorage()
        // 각도 숫자로 저장 → 상수로 읽기
        IslandPrefs.setMainRotationProfile(270, RotationProfile(yOffsetDp = 33))
        assertEquals(33, IslandPrefs.settings.rotationProfileFor(CutoutPlacement.ROTATION_270).yOffsetDp)

        // 상수로 저장 → 각도 숫자로 읽기
        IslandPrefs.setMainRotationProfile(CutoutPlacement.ROTATION_90, RotationProfile(yOffsetDp = -21))
        assertEquals(-21, IslandPrefs.settings.rotationProfileFor(90).yOffsetDp)
        assertEquals(-21, IslandPrefs.settings.mainRotation90.yOffsetDp)

        // 키 자체도 두 표기가 같습니다.
        assertEquals(
            MainRotationKeys.y(90),
            MainRotationKeys.y(CutoutPlacement.ROTATION_90),
        )
        assertEquals(
            CoverRotationKeys.gap(270),
            CoverRotationKeys.gap(CutoutPlacement.ROTATION_270),
        )
    }

    @Test
    fun `세로 각도는 각도별로 저장하지 않는다`() {
        val storage = freshStorage()
        IslandPrefs.setMainRotationProfile(0, RotationProfile(yOffsetDp = 50))
        IslandPrefs.setMainRotationProfile(180, RotationProfile(yOffsetDp = 60))
        IslandPrefs.setCoverRotationProfile(0, RotationProfile(yOffsetDp = 70))

        assertTrue("0°·180° 는 각도별 키를 만들지 않습니다", storage.keys().isEmpty())
        assertEquals(RotationProfile.DEFAULT, IslandPrefs.settings.mainRotation90)
        assertEquals(RotationProfile.DEFAULT, IslandPrefs.settings.coverRotation270)
    }

    @Test
    fun `저장한 값은 앱을 다시 열어도 살아 있다`() {
        val storage = freshStorage()
        IslandPrefs.setCoverRotationProfile(90, RotationProfile(yOffsetDp = 18, gapOffsetDp = 5))

        // 같은 저장소로 다시 읽습니다(앱 재시작 흉내).
        IslandPrefs.attachStorageForTest(storage)

        val profile = IslandPrefs.settings.coverRotationProfileFor(CutoutPlacement.ROTATION_90)
        assertEquals(18, profile.yOffsetDp)
        assertEquals(5, profile.gapOffsetDp)
    }

    @Test
    fun `되돌리기는 그 각도만 0으로 만든다`() {
        freshStorage()
        IslandPrefs.setMainRotationProfile(90, RotationProfile(yOffsetDp = 40, gapOffsetDp = 6))
        IslandPrefs.setMainRotationProfile(270, RotationProfile(yOffsetDp = -30, gapOffsetDp = -4))

        IslandPrefs.resetMainRotationProfile(90)

        assertEquals(RotationProfile.DEFAULT, IslandPrefs.settings.rotationProfileFor(90))
        assertEquals(-30, IslandPrefs.settings.rotationProfileFor(270).yOffsetDp)
        assertEquals(-4, IslandPrefs.settings.rotationProfileFor(270).gapOffsetDp)
    }

    @Test
    fun `각도 숫자로 되돌려도 그 각도만 지워진다`() {
        freshStorage()
        IslandPrefs.setCoverRotationProfile(90, RotationProfile(yOffsetDp = 11))
        IslandPrefs.setCoverRotationProfile(270, RotationProfile(yOffsetDp = 22))

        IslandPrefs.resetCoverRotationProfile(270)

        assertEquals(11, IslandPrefs.settings.coverRotationProfileFor(90).yOffsetDp)
        assertEquals(RotationProfile.DEFAULT, IslandPrefs.settings.coverRotationProfileFor(270))
    }

    // ------------------------------------------------------------ 각도 정규화 규칙

    @Test
    fun `회전 정규화는 각도 숫자와 안드로이드 상수를 하나로 모은다`() {
        assertEquals(CutoutPlacement.ROTATION_90, normalizeRotation(90))
        assertEquals(CutoutPlacement.ROTATION_270, normalizeRotation(270))
        assertEquals(CutoutPlacement.ROTATION_180, normalizeRotation(180))
        assertEquals(CutoutPlacement.ROTATION_0, normalizeRotation(0))

        assertEquals(CutoutPlacement.ROTATION_90, normalizeRotation(CutoutPlacement.ROTATION_90))
        assertEquals(CutoutPlacement.ROTATION_270, normalizeRotation(CutoutPlacement.ROTATION_270))
        assertEquals(CutoutPlacement.ROTATION_180, normalizeRotation(CutoutPlacement.ROTATION_180))
        assertEquals(CutoutPlacement.ROTATION_0, normalizeRotation(CutoutPlacement.ROTATION_0))

        // 알 수 없는 값은 세로(0°)로 안전하게 떨어집니다.
        assertEquals(CutoutPlacement.ROTATION_0, normalizeRotation(-7))
        assertEquals(CutoutPlacement.ROTATION_0, normalizeRotation(45))
    }

    @Test
    fun `저장 각도 판정도 각도 숫자를 받아들인다`() {
        assertTrue(MainRotationKeys.isStoredRotation(90))
        assertTrue(MainRotationKeys.isStoredRotation(270))
        assertFalse(MainRotationKeys.isStoredRotation(0))
        assertFalse(MainRotationKeys.isStoredRotation(180))

        assertTrue(CoverRotationKeys.isStoredRotation(90))
        assertTrue(CoverRotationKeys.isStoredRotation(270))
        assertFalse(CoverRotationKeys.isStoredRotation(180))
    }

    @Test
    fun `가로 세로 위치는 플러스 마이너스 240dp 까지 맞출 수 있다`() {
        assertEquals(240, MAIN_LANDSCAPE_Y_LIMIT_DP)
        assertEquals(240, clampMainLandscapeYOffsetDp(999))
        assertEquals(-240, clampMainLandscapeYOffsetDp(-999))

        // 저장할 때도 240 을 넘지 않습니다(스크린샷처럼 홀이 화면 아래쪽에 있어도 닿을 수 있게).
        freshStorage()
        IslandPrefs.setMainRotationProfile(270, RotationProfile(yOffsetDp = 999))
        assertEquals(240, IslandPrefs.settings.rotationProfileFor(270).yOffsetDp)
    }
}
