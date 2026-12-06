package com.example.foldisland

import android.app.PendingIntent
import android.graphics.Bitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 알림 접근 권한 서비스가 받은 알림 한 건. */
data class IslandNotification(
    val appLabel: String,
    val title: String,
    val text: String,
    val icon: Bitmap?,
    val timestamp: Long,
    val contentIntent: PendingIntent?,
)

/** 앱 안에서 들어온 알림을 오버레이 서비스로 넘기는 다리 역할. */
object IslandBridge {

    private val _notification = MutableStateFlow<IslandNotification?>(null)
    val notification: StateFlow<IslandNotification?> = _notification.asStateFlow()

    fun push(item: IslandNotification) {
        _notification.value = item
    }

    fun toIslandData(item: IslandNotification): IslandData = IslandData(
        mode = IslandMode.NOTIFICATION,
        title = item.title.ifBlank { item.appLabel },
        subtitle = item.text,
        badge = "방금",
        glyph = "💬",
        appLabel = item.appLabel,
        icon = item.icon,
    )
}
