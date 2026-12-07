package com.example.foldisland

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v1.2.2 알림 카드 판정 규칙 테스트.
 *
 * 새 알림과 리스너 재연결 시의 기존 알림(`activeNotifications`)이 **같은 규칙**을 쓰도록
 * [NotificationCardFilter] 로 뽑아 둔 규칙을 검증합니다. 여기서 걸러지지 않은 알림이
 * 아일랜드 목록을 밀어내며 60초 만료·카드 교체 문제를 키웠습니다.
 */
class NotificationCardFilterTest {

    @Test
    fun `제목이나 본문이 있으면 카드로 보여 준다`() {
        assertTrue(NotificationCardFilter.accepts(false, false, false, false, "카톡", "안녕"))
        assertTrue(NotificationCardFilter.accepts(false, false, false, false, "제목만", ""))
        assertTrue(NotificationCardFilter.accepts(false, false, false, false, "", "본문만"))
    }

    @Test
    fun `제목과 본문이 모두 비면 보여 줄 내용이 없다`() {
        assertFalse(NotificationCardFilter.accepts(false, false, false, false, "  ", ""))
    }

    @Test
    fun `이 앱이 띄운 알림은 제외한다`() {
        // 포그라운드 서비스 안내 알림이 아일랜드 카드로 올라오지 않게 합니다.
        assertFalse(NotificationCardFilter.accepts(true, false, false, false, "다이나믹 아일랜드", "실행 중"))
    }

    @Test
    fun `묶음 요약과 진행 중 알림은 제외한다`() {
        assertFalse(NotificationCardFilter.accepts(false, isGroupSummary = true, false, false, "요약", "3개"))
        assertFalse(NotificationCardFilter.accepts(false, false, isOngoing = true, false, "재생 중", "곡"))
        assertFalse(NotificationCardFilter.accepts(false, false, false, isProgress = true, "다운로드", "42%"))
    }

    @Test
    fun `리스너 재연결 동기화에도 같은 규칙이 적용된다`() {
        // 상태바에 남아 있던 알림을 채울 때도 진행 중·요약 알림이 카드로 올라오면 안 됩니다.
        val cases = listOf(
            Triple("카톡", "안녕", false),   // 일반 알림 → 카드
            Triple("음악", "재생 중", true),  // ongoing → 제외
            Triple("", "", false),        // 내용 없음 → 제외
        )
        val kept = cases.filter { (title, text, ongoing) ->
            NotificationCardFilter.accepts(
                isOwnNotification = false,
                isGroupSummary = false,
                isOngoing = ongoing,
                isProgress = false,
                title = title,
                text = text,
            )
        }
        assertTrue(kept == listOf(Triple("카톡", "안녕", false)))
    }
}
