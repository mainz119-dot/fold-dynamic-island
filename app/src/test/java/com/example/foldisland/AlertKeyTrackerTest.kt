package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.2.0 전자 앨범 자동 접힘 버그의 회귀 테스트.
 *
 * 전자 앨범을 보는 동안에는 아일랜드 카드 목록에 `ALBUM` 한 장만 있어서
 * "카드 목록에 이 키가 없으면 새 알림" 이라는 판단이 항상 참이 됐습니다.
 * 이제는 [AlertKeyTracker] 로 '처음 보는 키' 만 새 알림으로 봅니다.
 */
class AlertKeyTrackerTest {

    /** 앨범을 보는 도중, 이미 있던 알림이 내용만 갱신되어 다시 올라와도 새 알림이 아닙니다. */
    @Test
    fun `같은 키의 내용 갱신은 새 알림이 아니다`() {
        val tracker = AlertKeyTracker(listOf("0|com.kakao.talk|42", "0|com.android.systemui|7"))

        // 카카오톡 알림이 같은 키로 다시 push (timestamp·본문만 바뀜) → 목록은 그대로, 순서만 앞으로.
        val fresh = tracker.freshKeys(listOf("0|com.kakao.talk|42", "0|com.android.systemui|7"))

        assertTrue("같은 키의 갱신은 새 알림이 아니어야 합니다: $fresh", fresh.isEmpty())
    }

    /** 다른 알림이 지워지기만 해도 새 알림이 아닙니다(목록 변경만으로 앨범이 접히던 경우). */
    @Test
    fun `기존 알림의 삭제는 새 알림이 아니다`() {
        val tracker = AlertKeyTracker(listOf("a", "b", "c"))

        assertEquals(emptyList<String>(), tracker.freshKeys(listOf("b", "c")))
        assertEquals(emptyList<String>(), tracker.freshKeys(listOf("c")))
        assertEquals(emptyList<String>(), tracker.freshKeys(emptyList()))
    }

    /** 정말 처음 보는 키만, 목록 순서대로 새 알림으로 돌려줍니다. */
    @Test
    fun `처음 보는 키만 새 알림으로 돌려준다`() {
        val tracker = AlertKeyTracker(listOf("a"))

        assertEquals(listOf("new"), tracker.freshKeys(listOf("new", "a")))
        // 한 번 본 키는 다시 새 알림이 아닙니다.
        assertEquals(emptyList<String>(), tracker.freshKeys(listOf("new", "a")))
        assertEquals(listOf("newest"), tracker.freshKeys(listOf("newest", "new", "a")))
    }

    /** 서비스가 켜질 때 이미 떠 있던 알림은 처음부터 '알고 있는 키' 입니다. */
    @Test
    fun `초기 키는 새 알림이 아니다`() {
        val tracker = AlertKeyTracker()
        tracker.reset(listOf("old"))

        assertEquals(emptyList<String>(), tracker.freshKeys(listOf("old")))
        assertEquals(listOf("brand-new"), tracker.freshKeys(listOf("brand-new", "old")))
    }

    /** 지웠다가 같은 키로 새로 뜬 알림은 새 알림으로 봅니다. */
    @Test
    fun `사라졌다가 다시 뜬 키는 새 알림이다`() {
        val tracker = AlertKeyTracker(listOf("a", "b"))

        assertEquals(emptyList<String>(), tracker.freshKeys(listOf("a")))
        assertEquals(listOf("b"), tracker.freshKeys(listOf("b", "a")))
    }

    /** 목록이 잠깐 비어도(브릿지 초기화) 기억이 무너지지 않게, 사라진 키는 잊고 남은 키는 기억합니다. */
    @Test
    fun `목록이 비면 기억도 비운다`() {
        val tracker = AlertKeyTracker(listOf("a"))

        assertEquals(emptyList<String>(), tracker.freshKeys(emptyList()))
        assertEquals(listOf("a"), tracker.freshKeys(listOf("a")))
        assertEquals(setOf("a"), tracker.knownKeys())
    }
}
