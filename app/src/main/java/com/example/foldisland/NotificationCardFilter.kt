package com.example.foldisland

/**
 * 알림 한 건을 아일랜드의 **일반 알림 카드**로 보여 줄지 정하는 규칙.
 *
 * `IslandNotificationListener` 는 이 규칙을 새 알림(`onNotificationPosted`)과 리스너 재연결 시의
 * 기존 알림(`activeNotifications` 동기화)에 **똑같이** 씁니다. 그래야 다시 붙었을 때 진행 중 알림이나
 * 묶음 요약 알림이 목록을 밀어내지 않습니다.
 *
 * Android 클래스에 기대지 않는 순수 Kotlin 이라 단위 테스트로 그대로 검증합니다.
 */
object NotificationCardFilter {

    /**
     * - 이 앱이 띄운 알림(포그라운드 서비스 안내)은 제외
     * - 묶음 요약(`FLAG_GROUP_SUMMARY`)·진행 중(`FLAG_ONGOING_EVENT`)·진행률(`CATEGORY_PROGRESS`) 알림 제외
     *   (내비·배달 진행 알림은 LIVE 칸에서 따로 다룹니다)
     * - 제목·본문이 모두 비어 있으면 보여 줄 내용이 없으므로 제외
     */
    fun accepts(
        isOwnNotification: Boolean,
        isGroupSummary: Boolean,
        isOngoing: Boolean,
        isProgress: Boolean,
        title: String,
        text: String,
    ): Boolean {
        if (isOwnNotification) return false
        if (isGroupSummary) return false
        if (isOngoing) return false
        if (isProgress) return false
        return title.isNotBlank() || text.isNotBlank()
    }
}
