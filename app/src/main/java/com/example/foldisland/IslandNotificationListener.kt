package com.example.foldisland

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * 알림 접근 권한(NotificationListenerService).
 * 새 알림이 오면 아일랜드에 Compact 상태로 띄울 수 있도록 IslandBridge 로 넘깁니다.
 */
class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        if (notification.category == Notification.CATEGORY_PROGRESS) return

        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return

        IslandBridge.push(
            IslandNotification(
                appLabel = loadAppLabel(sbn.packageName),
                title = title,
                text = text,
                icon = loadAppIcon(sbn.packageName),
                timestamp = System.currentTimeMillis(),
                contentIntent = notification.contentIntent,
            )
        )
    }
}
