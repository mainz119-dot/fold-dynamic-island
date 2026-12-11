package com.example.foldisland

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.annotation.RequiresApi

/**
 * 알림 접근 권한(NotificationListenerService).
 *
 * - 새 일반 알림 → 최근 알림 칸(최대 5개)에 넣고, 알림 액션(읽음·확인·답장)을 함께 캐시합니다.
 * - 내비·배달·호출 진행 알림 → 음악과 별도인 LIVE 칸으로 넘깁니다.
 * - 알림이 사라지면(`onNotificationRemoved`) 아일랜드에서도 함께 지웁니다.
 * - 리스너가 (재)연결되면 상태바에 이미 떠 있던 알림을 목록에 채웁니다(`syncActiveNotifications`).
 *   이때 채운 알림은 '새 알림'이 아니므로 전자 앨범을 접거나 화면을 빼앗지 않습니다.
 */
class IslandNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandNotificationGateway.attach(this)
        syncActiveNotifications()
        // 재부팅·업데이트 뒤 시스템이 리스너를 다시 붙여 줄 때 아일랜드도 함께 깨웁니다 (v1.4.2).
        // 사용자가 앱에서 꺼 두었거나 오버레이 권한이 없으면 IslandAutoStart 가 알아서 거릅니다.
        IslandAutoStart.request(this, AutoStartPolicy.Trigger.LISTENER_CONNECTED)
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
        val (live, card) = read(sbn, fromSync = false) ?: return
        if (live != null) {
            IslandBridge.pushLive(live)
            return
        }
        if (card != null) IslandBridge.pushNotification(card)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        IslandBridge.removeNotification(sbn.key)
        IslandBridge.removeLive(sbn.key)
    }

    /**
     * 리스너가 켜지거나 다시 붙을 때, 상태바에 이미 떠 있던 알림을 아일랜드 목록에 맞춰 둡니다.
     *
     * 앱(오버레이 서비스)이 늦게 뜨거나 알림 접근 서비스가 잠깐 끊겼다 돌아오면 그동안 올라온 알림을
     * 받지 못했습니다. 그래서 지금 상태바에 남아 있는 일반 알림을 [IslandBridge.syncNotifications] 로
     * 조용히 채웁니다(새 알림 알림·전자 앨범 접힘 없음).
     */
    private fun syncActiveNotifications() {
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        if (active.isEmpty()) return
        val cards = active
            .filter { it.packageName != packageName }
            .sortedByDescending { it.postTime }
            .mapNotNull { sbn -> read(sbn, fromSync = true)?.second }
            .take(IslandBridge.MAX_RECENT)
        IslandBridge.syncNotifications(cards)
    }

    /**
     * 알림 한 건을 읽어 (LIVE, 일반 카드) 로 돌려줍니다. 둘 다 아니면 둘 다 null 입니다.
     * 앱 이름·아이콘은 한 번만 읽어 두고 같이 씁니다.
     */
    private fun read(
        sbn: StatusBarNotification,
        fromSync: Boolean,
    ): Pair<LiveActivity?, IslandNotification?>? {
        val notification = sbn.notification ?: return null
        // 앱 이름은 가벼우므로 먼저 읽고, 아이콘(비트맵)은 실제로 카드/LIVE 로 남을 때만 읽습니다.
        // (리스너 재연결 때 상태바 알림 전체의 아이콘을 한꿄로 읽지 않게)
        val appLabel = loadAppLabel(sbn.packageName)
        val live = LiveActivityParser.parse(sbn, notification, appLabel, icon = null)
        if (live != null) return live.copy(icon = loadAppIcon(sbn.packageName)) to null
        // 일반 알림 카드 규칙은 새 알림과 재연결 동기화에 똑같이 적용됩니다.
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val flags = notification.flags
        val accepted = NotificationCardFilter.accepts(
            isOwnNotification = sbn.packageName == packageName,
            isGroupSummary = flags and Notification.FLAG_GROUP_SUMMARY != 0,
            isOngoing = flags and Notification.FLAG_ONGOING_EVENT != 0,
            isProgress = notification.category == Notification.CATEGORY_PROGRESS,
            title = title,
            text = text,
        )
        if (!accepted) return null to null
        return null to IslandNotification(
            key = sbn.key,
            appLabel = appLabel,
            title = title,
            text = text,
            icon = loadAppIcon(sbn.packageName),
            timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis(),
            contentIntent = notification.contentIntent,
            packageName = sbn.packageName,
            actions = readActions(notification),
            fromSync = fromSync,
        )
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
 * 알림 액션 실행기. 오버레이 서비스가 알림 열기·닫기·답장을 실제로 보낼 때 씁니다.
 *
 * `NotificationListenerService` 인스턴스가 살아 있으면 그 객체의 `cancelNotification` 을,
 * 아니면 액션의 `PendingIntent` 만으로 동작합니다.
 *
 * **Android 14(API 34) 백그라운드 액티비티 실행(BAL) 제한** — 오버레이 서비스는 '백그라운드 앱'이라
 * `PendingIntent.send()` 로 알림 화면을 열려 하면 시스템이 그 액티비티 실행을 막습니다. 그러면 앱 첫 화면만
 * 열리거나(런처 인텐트 폴백) 아무 일도 일어나지 않습니다(v1.2.2 제보 버그). API 34+ 에서는
 * `ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED` 를 붙여 보내야 알림의 `contentIntent` 가
 * 실제로 그 화면을 엽니다.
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

    /**
     * `PendingIntent` 를 보냅니다. API 34+ 에서는 BAL 허용 옵션을 붙입니다.
     *
     * - API 34+: `MODE_BACKGROUND_ACTIVITY_START_ALLOWED` — 앱이 가진 백그라운드 액티비티 실행(BAL)
     *   권한을 그대로 넘겨 줍니다(Android 14 부터는 이렇게 명시적으로 옵트인해야 합니다).
     * - API 33 이하: 지금처럼 `intent.send()`
     *
     * @param fillIn 빠른 답장의 `RemoteInput` 결과를 담은 인텐트(없으면 null)
     */
    fun sendPending(context: Context?, intent: PendingIntent?, fillIn: Intent? = null): Boolean {
        if (intent == null) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                sendWithBal(context, intent, fillIn)
            } else if (fillIn != null) {
                intent.send(null, 0, fillIn)
            } else {
                intent.send()
            }
        }.isSuccess
    }

    /** API 34+ — 백그라운드 액티비티 실행(BAL) 허용을 명시해 보냅니다. */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun sendWithBal(context: Context?, intent: PendingIntent, fillIn: Intent?) {
        val options = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            )
            .toBundle()
        intent.send(context, 0, fillIn, null, null, null, options)
    }

    /** 일반 액션(읽음·확인)을 실행합니다. */
    fun sendAction(action: IslandNotificationAction, context: Context? = null): Boolean =
        sendPending(context, action.actionIntent)

    /**
     * 빠른 답장을 실제로 보냅니다.
     *
     * `RemoteInput.addResultsToIntent` 로 resultKey 에 문구를 넣고 액션 PendingIntent 를 보냅니다.
     * 오버레이 창은 포커스를 잡지 않아 키보드가 못 뜨므로, 키보드 대신 원터치 칩으로 답합니다.
     */
    fun sendQuickReply(action: IslandNotificationAction, text: String, context: Context? = null): Boolean {
        val intent = action.actionIntent ?: return false
        if (action.replyKey.isBlank()) return false
        val remoteInput = RemoteInput.Builder(action.replyKey).build()
        val results = Bundle().apply { putCharSequence(action.replyKey, text) }
        val fillIn = Intent()
        RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, results)
        return sendPending(context, intent, fillIn)
    }

    /**
     * 알림 본문(알림이 가리키는 화면)을 엽니다.
     *
     * `contentIntent` 를 실제로 보낸 뒤에만 true 를 돌려줍니다. 실패했을 때만 앱 런처 화면으로
     * 폴백하며, 폴백까지 실패하면 false 입니다(카드를 남겨 다시 시도할 수 있게 하기 위함).
     */
    fun openContent(context: Context, notification: IslandNotification): Boolean {
        val intent = notification.contentIntent
        if (intent != null && sendPending(context, intent)) return true
        return notification.packageName.isNotBlank() && context.openApp(notification.packageName)
    }

    fun openContent(context: Context, live: LiveActivity): Boolean {
        val intent = live.contentIntent
        if (intent != null && sendPending(context, intent)) return true
        return live.packageName.isNotBlank() && context.openApp(live.packageName)
    }
}
