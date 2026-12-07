package com.example.foldisland

import android.app.PendingIntent
import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 알림 접근 권한 서비스가 받은 알림 한 건. */
data class IslandNotification(
    /** 상태바 알림의 고유 키(`StatusBarNotification.key`). 닫기·답장에 씁니다. */
    val key: String = "",
    val appLabel: String,
    val title: String,
    val text: String,
    val icon: Bitmap?,
    val timestamp: Long,
    val contentIntent: PendingIntent?,
    val packageName: String = "",
    val actions: List<IslandNotificationAction> = emptyList(),
    /**
     * 리스너 재연결 시 상태바에 남아 있던 알림을 채우며 넣은 항목입니다.
     * '새 알림'이 아니므로 전자 앨범을 접거나 카드를 빼앗지 않습니다.
     */
    val fromSync: Boolean = false,
) {
    val replyable: Boolean get() = actions.any { it.isReply }
}

/**
 * 알림 접근 서비스가 받은 알림·내비·배달 진행 상황을 오버레이 서비스로 넘기는 다리 역할.
 *
 * 최근 알림은 최대 [MAX_RECENT] 개까지 남겨, 좌우 스와이프로 지난 알림까지 되돌아볼 수 있습니다.
 */
object IslandBridge {

    const val MAX_RECENT = 5
    private const val MAX_LIVE = 3

    private val _notifications = MutableStateFlow<List<IslandNotification>>(emptyList())
    val notifications: StateFlow<List<IslandNotification>> = _notifications.asStateFlow()

    private val _live = MutableStateFlow<List<LiveActivity>>(emptyList())
    val live: StateFlow<List<LiveActivity>> = _live.asStateFlow()

    /** 새 알림이 들어오면 맨 앞에 놓고, 같은 키는 갱신합니다. */
    fun pushNotification(item: IslandNotification) {
        _notifications.value = (listOf(item) + _notifications.value.filterNot { it.key == item.key })
            .take(MAX_RECENT)
    }

    fun removeNotification(key: String) {
        if (key.isEmpty()) return
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    /**
     * 리스너가 다시 붙었을 때 상태바에 이미 떠 있던 알림을 목록에 조용히 채웁니다.
     *
     * 이미 알고 있는 키는 건드리지 않고, 새로 안 키만 최신순(`timestamp`)으로 합칩니다.
     * 이렇게 들어온 항목은 `fromSync = true` 라 '새 알림'으로 보지 않습니다.
     */
    fun syncNotifications(items: List<IslandNotification>) {
        if (items.isEmpty()) return
        val current = _notifications.value
        val known = current.map { it.key }.toSet()
        val added = items.filterNot { it.key in known }
        if (added.isEmpty()) return
        _notifications.value = (current + added)
            .sortedByDescending { it.timestamp }
            .take(MAX_RECENT)
    }

    /** 내비·배달 진행 알림은 패키지당 한 칸으로 갱신합니다. */
    fun pushLive(item: LiveActivity) {
        _live.value = (listOf(item) + _live.value.filterNot {
            it.packageName == item.packageName || it.key == item.key
        }).take(MAX_LIVE)
    }

    fun removeLive(key: String) {
        if (key.isEmpty()) return
        _live.value = _live.value.filterNot { it.key == key }
    }

    fun notificationData(item: IslandNotification): IslandData = IslandData(
        mode = IslandMode.NOTIFICATION,
        key = "ntf:" + item.key,
        title = item.title.ifBlank { item.appLabel },
        subtitle = item.text,
        badge = "방금",
        glyph = "💬",
        appLabel = item.appLabel,
        icon = item.icon,
        packageName = item.packageName,
        actions = item.actions,
    )

    fun liveData(item: LiveActivity): IslandData = LiveActivityParser.toIslandData(item)

    fun clearAll() {
        _notifications.value = emptyList()
        _live.value = emptyList()
    }
}
