package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.5.7 — 스마트뷰(무선 미러링)·외부 디스플레이 출력 판정 검증.
 *
 * 실기기에서 `DisplayManager.getDisplays()` 가 돌려주는 모양을 그대로 흉내 냅니다. 삼성 스마트뷰가
 * `TYPE_WIFI`(플래그 없음), `TYPE_WIFI + FLAG_PRESENTATION`, `TYPE_VIRTUAL + FLAG_PRESENTATION`
 * 중 어느 형태로 잡혀도 미러링으로 보고, 반대로 폰 화면·녹화용 비공개 가상 디스플레이·폴드 보조
 * 내장 디스플레이는 미러링으로 보지 않는지 고정합니다.
 */
class MirroringPolicyTest {

    private fun display(
        displayId: Int,
        type: Int = MirroringPolicy.TYPE_UNKNOWN,
        private: Boolean = false,
        presentation: Boolean = false,
        name: String = "",
        isValid: Boolean = true,
    ) = DisplayInfo(
        displayId = displayId,
        flags = (if (private) MirroringPolicy.FLAG_PRIVATE else 0) or
            (if (presentation) MirroringPolicy.FLAG_PRESENTATION else 0),
        type = type,
        name = name,
        isValid = isValid,
    )

    private val builtIn = display(0, MirroringPolicy.TYPE_BUILT_IN, name = "Built-in Screen")

    // ------------------------------------------------------------ 기본 디스플레이

    @Test
    fun `폰 화면 하나뿐이면 미러링이 아니다`() {
        assertFalse(MirroringPolicy.isMirroringActive(listOf(builtIn)))
        assertFalse(MirroringPolicy.isMirroringDisplay(builtIn))
    }

    @Test
    fun `기본 디스플레이는 어떤 플래그가 붙어도 제외한다`() {
        // 일부 기기는 기본 디스플레이에 FLAG_PRESENTATION 을 달고 나옵니다 — 그래도 폰 화면입니다.
        val odd = display(0, MirroringPolicy.TYPE_BUILT_IN, presentation = true)
        assertFalse(MirroringPolicy.isMirroringDisplay(odd))
        assertFalse(MirroringPolicy.isMirroringActive(listOf(odd)))
    }

    @Test
    fun `빈 목록은 미러링이 아니다`() {
        assertFalse(MirroringPolicy.isMirroringActive(emptyList()))
    }

    // ------------------------------------------------------------ 스마트뷰(무선 미러링)

    @Test
    fun `TYPE_WIFI 디스플레이는 미러링이다`() {
        val smartView = display(2, MirroringPolicy.TYPE_WIFI, name = "SMARTVIEW")
        assertTrue(MirroringPolicy.isMirroringDisplay(smartView))
        assertTrue(MirroringPolicy.isMirroringActive(listOf(builtIn, smartView)))
    }

    @Test
    fun `TYPE_WIFI 에 FLAG_PRESENTATION 이 붙어도 미러링이다`() {
        val smartView = display(2, MirroringPolicy.TYPE_WIFI, presentation = true)
        assertTrue(MirroringPolicy.isMirroringDisplay(smartView))
    }

    @Test
    fun `TYPE_VIRTUAL 에 FLAG_PRESENTATION 이 붙은 비공개 아닌 디스플레이도 미러링이다`() {
        // 삼성 스마트뷰가 이 형태로 잡히는 경우까지 놓치지 않습니다.
        val mirrored = display(3, MirroringPolicy.TYPE_VIRTUAL, presentation = true)
        assertTrue(MirroringPolicy.isMirroringDisplay(mirrored))
        assertTrue(MirroringPolicy.isMirroringActive(listOf(builtIn, mirrored)))
    }

    // ------------------------------------------------------------ 케이블·DeX

    @Test
    fun `TYPE_EXTERNAL 디스플레이는 외부 출력이다`() {
        assertTrue(MirroringPolicy.isMirroringDisplay(display(4, MirroringPolicy.TYPE_EXTERNAL)))
    }

    @Test
    fun `TYPE_HDMI 디스플레이는 외부 출력이다`() {
        assertTrue(MirroringPolicy.isMirroringDisplay(display(5, MirroringPolicy.TYPE_HDMI)))
    }

    @Test
    fun `DeX 처럼 외부 디스플레이에 프레젠테이션 플래그가 붙어도 외부 출력이다`() {
        val dex = display(6, MirroringPolicy.TYPE_EXTERNAL, presentation = true)
        assertTrue(MirroringPolicy.isMirroringDisplay(dex))
    }

    // ------------------------------------------------------------ 오탐 방지

    @Test
    fun `비공개 가상 디스플레이(화면 녹화·캡처)는 미러링이 아니다`() {
        val recorder = display(7, MirroringPolicy.TYPE_VIRTUAL, private = true, name = "Recorder")
        assertFalse(MirroringPolicy.isMirroringDisplay(recorder))
        assertFalse(MirroringPolicy.isMirroringActive(listOf(builtIn, recorder)))
    }

    @Test
    fun `비공개이면서 프레젠테이션 플래그가 붙은 가상 디스플레이도 제외한다`() {
        // 화면 공유·녹화 앱이 FLAG_PRESENTATION 을 함께 다는 경우가 있어 private 를 먼저 봅니다.
        val sharing = display(8, MirroringPolicy.TYPE_VIRTUAL, private = true, presentation = true)
        assertFalse(MirroringPolicy.isMirroringDisplay(sharing))
    }

    @Test
    fun `폴드 내부 보조 디스플레이(TYPE_BUILT_IN)는 미러링이 아니다`() {
        val cover = display(1, MirroringPolicy.TYPE_BUILT_IN, name = "Cover Screen")
        assertFalse(MirroringPolicy.isMirroringDisplay(cover))
        assertFalse(MirroringPolicy.isMirroringActive(listOf(builtIn, cover)))
    }

    @Test
    fun `프레젠테이션 표시가 없는 오버레이 디스플레이는 미러링이 아니다`() {
        // TYPE_OVERLAY 는 기기 안에서만 뜨는 창 계층입니다.
        assertFalse(MirroringPolicy.isMirroringDisplay(display(9, MirroringPolicy.TYPE_OVERLAY)))
    }

    @Test
    fun `아직 유효하지 않은 디스플레이는 연결 과도기라 무시한다`() {
        val pending = display(10, MirroringPolicy.TYPE_WIFI, isValid = false)
        assertFalse(MirroringPolicy.isMirroringDisplay(pending))
        assertFalse(MirroringPolicy.isMirroringActive(listOf(builtIn, pending)))
    }

    // ------------------------------------------------------------ 목록 합치기

    @Test
    fun `일반 목록과 프레젠테이션 목록에 같은 디스플레이가 있어도 한 번만 남긴다`() {
        val smartView = display(2, MirroringPolicy.TYPE_WIFI, presentation = true)
        val merged = MirroringPolicy.snapshot(listOf(builtIn, smartView), listOf(smartView))
        assertEquals(2, merged.size)
        assertEquals(listOf(0, 2), merged.map { it.displayId })
    }

    @Test
    fun `프레젠테이션 목록에서만 잡힌 미러링 디스플레이도 판정한다`() {
        val presentationOnly = display(11, MirroringPolicy.TYPE_VIRTUAL, presentation = true)
        val merged = MirroringPolicy.snapshot(listOf(builtIn), listOf(presentationOnly))
        assertTrue(MirroringPolicy.isMirroringActive(merged))
    }

    @Test
    fun `스냅샷 데이터 모델이 플래그를 비트로 읽는다`() {
        val info = display(12, MirroringPolicy.TYPE_WIFI, private = true, presentation = true)
        assertTrue(info.isPrivate)
        assertTrue(info.isPresentation)
        assertEquals(MirroringPolicy.FLAG_PRIVATE or MirroringPolicy.FLAG_PRESENTATION, info.flags)
    }
}
