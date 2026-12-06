package com.example.foldisland

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * 알림 접근 권한(NotificationListenerService).
 *
 * - 새 일반 알림 → 최근 알림 칸(최대 5개)에 넣고, 알림 액션(읽음·확인·답장)을 함께 캐시합니다.
 * - 내비·배달·호출 진행 알림 → 음악과 별도인 LIVE 칸으로 넘깁니다.
 * - 알림이 사라지면(`onNotificationRemoved`) 아일랜드에서도 함께 지웁니다.
 */
class IslandNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandNotificationGateway.attach(this)
    }

    override fun onListenerDisconnected() {
        IslandNotificationGateway.detach(this)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        IslandNotificationGateway.detach(this)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        val notificationPackage = sbn.packageName
        val appLabel = loadAppLabel(notificationPackage)
        val icon = loadAppIcon(notificationPackage)
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()

        // 1) 내비·배달·호출 앱의 진행 상황은 음악과 별도 칸으로.
        val live = LiveActivityParser.parse(sbn, notification, appLabel, icon)
        if (live != null) {
            IslandBridge.pushLive(live)
            return
        }

        // 2) 나머지는 일반 알림 팝업.
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (notification.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        if (notification.category == Notification.CATEGORY_PROGRESS) return
        if (title.isBlank() && text.isBlank()) return

        IslandBridge.pushNotification(
            IslandNotification(
                key = sbn.key,
                appLabel = appLabel,
                title = title,
                text = text,
                icon = icon,
                timestamp = System.currentTimeMillis(),
                contentIntent = notification.contentIntent,
                packageName = notificationPackage,
                actions = readActions(notification),
            )
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        IslandBridge.removeNotification(sbn.key)
        IslandBridge.removeLive(sbn.key)
    }

    /** 알림에 달린 액션(빠른 답장은 RemoteInput 여부까지)을 읽습니다. */
    private fun readActions(notification: Notification): List<IslandNotificationAction> {
        val actions = notification.actions ?: return emptyList()
        return actions.mapNotNull { action ->
            val title = action.title?.toString()?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null
            val remoteInputs = action.remoteInputs
            val replyInput = remoteInputs?.firstOrNull { it.resultKey.isNotBlank() }
            IslandNotificationAction(
                title = title,
                actionIntent = action.actionIntent,
                isReply = replyInput != null,
                replyKey = replyInput?.resultKey.orEmpty(),
            )
        }
    }
}

/**
 * 알림 액션 실행기. 오버레이 서비스가 알림 닫기·답장을 실제로 보낼 때 씁니다.
 *
 * `NotificationListenerService` 인스턴스가 살아 있으면 그 객체의 `cancelNotification` 을,
 * 아니면 액션의 `PendingIntent` 만으로 동작합니다.
 */
object IslandNotificationGateway {

    @Volatile
    private var listener: IslandNotificationListener? = null

    fun attach(service: IslandNotificationListener) {
        listener = service
    }

    fun detach(service: IslandNotificationListener) {
        if (listener === service) listener = null
    }

    /** 상태바 알림을 지웁니다(액션을 누른 뒤 호출). 서비스가 없으면 무시합니다. */
    fun dismiss(key: String) {
        if (key.isBlank()) return
        runCatching { listener?.cancelNotification(key) }
        IslandBridge.removeNotification(key)
    }

    /** 일반 액션(읽음·확인)을 실행합니다. */
    fun sendAction(action: IslandNotificationAction): Boolean {
        val intent = action.actionIntent ?: return false
        return runCatching { intent.send() }.isSuccess
    }

    /**
     * 빠른 답장을 실제로 보냅니다.
     *
     * `RemoteInput.addResultsToIntent` 로 resultKey 에 문구를 넣고 액션 PendingIntent 를 보냅니다.
     * 오버레이 창은 포커스를 잡지 않아 키보드가 못 뜨므로, 키보드 대신 원터치 칩으로 답합니다.
     */
    fun sendQuickReply(action: IslandNotificationAction, text: String): Boolean {
        val intent = action.actionIntent ?: return false
        if (action.replyKey.isBlank()) return false
        return runCatching {
            val remoteInput = RemoteInput.Builder(action.replyKey).build()
            val results = Bundle().apply { putCharSequence(action.replyKey, text) }
            val fillIn = Intent()
            RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, results)
            intent.send(null, 0, fillIn)
        }.isSuccess
    }

    /** 알림 본문(앱)을 엽니다. */
    fun openContent(context: Context, notification: IslandNotification): Boolean {
        val intent = notification.contentIntent
        if (intent != null && runCatching { intent.send() }.isSuccess) return true
        return notification.packageName.isNotBlank() && context.openApp(notification.packageName)
    }

    fun openContent(context: Context, live: LiveActivity): Boolean {
        val intent = live.contentIntent
        if (intent != null && runCatching { intent.send() }.isSuccess) return true
        return context.openApp(live.packageName)
    }

    fun sendPending(intent: PendingIntent?): Boolean {
        if (intent == null) return false
        return runCatching { intent.send() }.isSuccess
    }
}
