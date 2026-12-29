package com.example.foldisland.ui

import com.example.foldisland.FakeSharedPreferences
import com.example.foldisland.IslandSettings
import com.example.foldisland.IslandUiState
import com.example.foldisland.IslandPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.6.6 — 펼침(확장) 카드 크기 조절 계산 검증.
 *
 * 알약을 눌러 펼쳤을 때의 크기(`expandedWidth`·`expandedHeight`)를 사용자가 슬라이더로 조절하는
 * 설정(펼침 가로·세로 크기 배율, 0.75~1.35×, 기본 1.00×)에 대해:
 * - 기본 1.00× 는 v1.6.5 크기와 정확히 같아야 합니다.
 * - 화면(가로·세로)을 넘지 않도록 잘려야 합니다.
 * - 줄인 만큼만 내용 배율이 함께 줄어 잘리지 않아야 합니다.
 * - 저장/읽기/초기화가 실제 저장소에서 왕복해야 합니다.
 */
class ExpandedSizeTest {

    private fun box(
        baseHeightDp: Float = 208f,
        scale: Float = 1f,
        widthFactor: Float = 1f,
        heightFactor: Float = 1f,
        screenWidthDp: Int = 700,
        screenHeightDp: Int = 640,
    ) = ExpandedSize.box(
        baseWidthDp = ExpandedSize.BASE_WIDTH_DP,
        baseHeightDp = baseHeightDp,
        scale = scale,
        widthFactor = widthFactor,
        heightFactor = heightFactor,
        screenWidthDp = screenWidthDp,
        screenHeightDp = screenHeightDp,
    )

    @Test
    fun `기본 배율은 1_00 이고 범위는 0_75에서 1_35 이다`() {
        assertEquals(1f, ExpandedSize.DEFAULT_WIDTH_FACTOR, 0.0001f)
        assertEquals(1f, ExpandedSize.DEFAULT_HEIGHT_FACTOR, 0.0001f)
        assertEquals(0.75f, ExpandedSize.WIDTH_FACTOR_MIN, 0.0001f)
        assertEquals(1.35f, ExpandedSize.WIDTH_FACTOR_MAX, 0.0001f)
        assertEquals(0.75f, ExpandedSize.HEIGHT_FACTOR_MIN, 0.0001f)
        assertEquals(1.35f, ExpandedSize.HEIGHT_FACTOR_MAX, 0.0001f)
        assertEquals(1f, IslandSettings().expandWidthScale, 0.0001f)
        assertEquals(1f, IslandSettings().expandHeightScale, 0.0001f)
        assertEquals(1f, IslandUiState().expandWidthScale, 0.0001f)
        assertEquals(1f, IslandUiState().expandHeightScale, 0.0001f)
    }

    @Test
    fun `배율 클램프는 범위 밖과 NaN 을 안전하게 자른다`() {
        assertEquals(0.75f, ExpandedSize.clampWidthFactor(-3f), 0.0001f)
        assertEquals(1.35f, ExpandedSize.clampWidthFactor(9f), 0.0001f)
        assertEquals(1f, ExpandedSize.clampWidthFactor(Float.NaN), 0.0001f)
        assertEquals(0.75f, ExpandedSize.clampHeightFactor(0.1f), 0.0001f)
        assertEquals(1.35f, ExpandedSize.clampHeightFactor(4f), 0.0001f)
        assertEquals(1f, ExpandedSize.clampHeightFactor(Float.NaN), 0.0001f)
        assertEquals(1.12f, ExpandedSize.clampWidthFactor(1.12f), 0.0001f)
    }

    @Test
    fun `기본 1_00배는 v1_6_5 크기와 같다`() {
        // v1.6.5: min(376dp × scale, 화면폭 − 16dp)
        val cover = box(scale = 1f, screenWidthDp = 368)
        assertEquals(352f, cover.widthDp, 0.001f)
        // v1.6.5: (기본 높이 208~242dp + 답장 칩 34dp) × scale
        assertEquals(208f, cover.heightDp, 0.001f)
        assertEquals(1f, cover.contentScale, 0.001f)

        val main = box(baseHeightDp = 240f, scale = 1.25f, screenWidthDp = 673)
        assertEquals(470f, main.widthDp, 0.001f) // 376 × 1.25
        assertEquals(300f, main.heightDp, 0.001f) // 240 × 1.25
        assertEquals(1.25f, main.contentScale, 0.001f)

        // 앨범(242dp) · 날씨 상태(236dp) · 답장 알림(208+34dp) 도 scale 만 곱해집니다.
        assertEquals(242f, box(baseHeightDp = 242f).heightDp, 0.001f)
        assertEquals(236f, box(baseHeightDp = 236f).heightDp, 0.001f)
        assertEquals(242f, box(baseHeightDp = 208f + 34f).heightDp, 0.001f)
    }

    @Test
    fun `가로 배율을 곱하면 폭이 그만큼 늘고 줄어든다`() {
        val wide = box(widthFactor = 1.2f, screenWidthDp = 700)
        assertEquals(451.2f, wide.widthDp, 0.001f) // 376 × 1.2
        // 높이는 그대로입니다.
        assertEquals(208f, wide.heightDp, 0.001f)

        val narrow = box(widthFactor = 0.8f, screenWidthDp = 700)
        assertEquals(300.8f, narrow.widthDp, 0.001f)
        assertEquals(208f, narrow.heightDp, 0.001f)
    }

    @Test
    fun `세로 배율을 곱하면 높이가 그만큼 늘고 줄어든다`() {
        val tall = box(heightFactor = 1.3f)
        assertEquals(270.4f, tall.heightDp, 0.001f) // 208 × 1.3
        assertEquals(376f, tall.widthDp, 0.001f)

        val short = box(heightFactor = 0.8f)
        assertEquals(166.4f, short.heightDp, 0.001f)
        assertEquals(376f, short.widthDp, 0.001f)
    }

    @Test
    fun `가로는 화면폭에서 16dp 를 뺀 값을 넘지 않는다`() {
        // 커버 화면(368dp) — 1.00× 기본도 이미 352dp 로 잘리고, 키워도 그대로입니다.
        val coverWide = box(widthFactor = 1.35f, screenWidthDp = 368)
        assertEquals(352f, coverWide.widthDp, 0.001f)
        assertTrue(coverWide.widthDp <= 368f - ExpandedSize.WIDTH_SCREEN_MARGIN_DP)

        // 아주 좁은 화면에서도 최소 200dp 아래로 내려가지 않고 화면 밖으로 나가지 않습니다.
        assertEquals(200f, ExpandedSize.maxWidthDp(180), 0.001f)
        assertEquals(344f, ExpandedSize.maxWidthDp(360), 0.001f)

        // 어떤 배율·화면폭에서도 화면폭 − 16dp 이하입니다.
        for (screen in listOf(320, 368, 480, 673, 840)) {
            for (scale in listOf(0.7f, 1f, 1.25f, 1.35f)) {
                for (factor in listOf(0.75f, 1f, 1.2f, 1.35f)) {
                    val w = box(scale = scale, widthFactor = factor, screenWidthDp = screen).widthDp
                    assertTrue("screen=$screen scale=$scale factor=$factor w=$w", w <= ExpandedSize.maxWidthDp(screen) + 0.001f)
                }
            }
        }
    }

    @Test
    fun `세로는 화면높이에서 16dp 를 뺀 값을 넘지 않는다`() {
        // 짧은 화면(300dp)에서 1.35× → 208×1.35 = 280.8 이지만 상한은 284dp 라 그대로이고,
        // 아주 큰 카드(242×1.35=326.7)는 284dp 로 잘립니다.
        assertEquals(284f, box(baseHeightDp = 242f, heightFactor = 1.35f, screenHeightDp = 300).heightDp, 0.001f)
        assertTrue(
            box(baseHeightDp = 242f, heightFactor = 1.35f, screenHeightDp = 300).heightDp <=
                ExpandedSize.maxHeightDp(300) + 0.001f,
        )
        // 최소 높이 보호
        assertEquals(120f, ExpandedSize.maxHeightDp(100), 0.001f)
    }

    @Test
    fun `줄이면 내용 배율도 같은 비율로 줄어 잘리지 않는다`() {
        val smallHeight = box(heightFactor = 0.8f)
        assertEquals(0.8f, smallHeight.contentScale, 0.001f)
        assertEquals(0.8f, smallHeight.heightRatio, 0.001f)
        assertEquals(1f, smallHeight.widthRatio, 0.001f)

        val smallWidth = box(widthFactor = 0.75f)
        assertEquals(0.75f, smallWidth.contentScale, 0.001f)
        // 둘 다 줄이면 더 작은 쪽을 따릅니다.
        val both = box(widthFactor = 0.9f, heightFactor = 0.75f)
        assertEquals(0.75f, both.contentScale, 0.001f)

        // scale 배율 위에 곱해집니다.
        val scaled = box(scale = 1.2f, heightFactor = 0.8f)
        assertEquals(1.2f * 0.8f, scaled.contentScale, 0.001f)
    }

    @Test
    fun `키우면 내용 배율은 기본 scale 을 넘지 않고 여백만 넓어진다`() {
        val big = box(widthFactor = 1.35f, heightFactor = 1.35f)
        assertEquals(1f, big.contentScale, 0.001f)
        assertEquals(1.35f, big.widthRatio, 0.001f)
        assertEquals(1.35f, big.heightRatio, 0.001f)

        // 커버 화면처럼 화면폭에 막혀 실제로 커지지 못하면 내용 배율도 커지지 않습니다.
        val capped = box(widthFactor = 1.35f, heightFactor = 1f, screenWidthDp = 368)
        assertEquals(1f, capped.contentScale, 0.001f)
        assertEquals(1f, capped.widthRatio, 0.001f)
    }

    @Test
    fun `배율 저장과 읽기 그리고 초기화가 실제 저장소에서 왕복한다`() {
        val storage = FakeSharedPreferences()
        IslandPrefs.attachStorageForTest(storage)

        IslandPrefs.setExpandWidthScale(0.8f)
        IslandPrefs.setExpandHeightScale(1.2f)
        assertEquals(0.8f, storage.getFloat("expand_width_scale", -1f), 0.0001f)
        assertEquals(1.2f, storage.getFloat("expand_height_scale", -1f), 0.0001f)
        assertEquals(0.8f, IslandPrefs.settings.expandWidthScale, 0.0001f)
        assertEquals(1.2f, IslandPrefs.settings.expandHeightScale, 0.0001f)

        // 범위 밖 값은 저장 전에 잘립니다.
        IslandPrefs.setExpandWidthScale(5f)
        IslandPrefs.setExpandHeightScale(0.1f)
        assertEquals(ExpandedSize.WIDTH_FACTOR_MAX, IslandPrefs.settings.expandWidthScale, 0.0001f)
        assertEquals(ExpandedSize.HEIGHT_FACTOR_MIN, IslandPrefs.settings.expandHeightScale, 0.0001f)
        assertEquals(ExpandedSize.WIDTH_FACTOR_MAX, storage.getFloat("expand_width_scale", -1f), 0.0001f)

        // 초기화는 둘 다 1.00× 로 돌립니다.
        IslandPrefs.resetExpandSize()
        assertEquals(1f, IslandPrefs.settings.expandWidthScale, 0.0001f)
        assertEquals(1f, IslandPrefs.settings.expandHeightScale, 0.0001f)

        // 펼침 크기 설정은 다른 설정(알약 크기·가로 길이)과 섞이지 않습니다.
        val settings = IslandPrefs.settings
        assertEquals(IslandSettings().cover, settings.cover)
        assertEquals(IslandSettings().main, settings.main)

        // 새 저장소를 읽어도 잘못된 값은 클램프됩니다.
        val bad = FakeSharedPreferences()
        bad.edit().putFloat("expand_width_scale", 99f).putFloat("expand_height_scale", -5f).apply()
        IslandPrefs.attachStorageForTest(bad)
        assertEquals(ExpandedSize.WIDTH_FACTOR_MAX, IslandPrefs.settings.expandWidthScale, 0.0001f)
        assertEquals(ExpandedSize.HEIGHT_FACTOR_MIN, IslandPrefs.settings.expandHeightScale, 0.0001f)
    }
}
