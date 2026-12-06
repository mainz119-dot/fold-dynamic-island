package com.example.foldisland

import android.app.Notification
import android.app.PendingIntent
import android.graphics.Bitmap
import android.service.notification.StatusBarNotification

/** 내비·배달·호출 앱이 띄운 진행 중 알림 한 건. 음악과 별도 칸으로 살아 있습니다. */
data class LiveActivity(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val kind: LiveKind,
    val title: String,
    val detail: String,
    val etaText: String,
    val destination: String,
    val progress: Float,
    val icon: Bitmap?,
    val contentIntent: PendingIntent?,
    val updatedAt: Long,
)

/**
 * 내비·배달 알림을 LiveActivity 로 파싱합니다.
 *
 * 판정 기준
 * 1. 주요 내비/배달/호출 패키지(아래 표) → 무조건 LIVE
 * 2. `CATEGORY_NAVIGATION` → LIVE
 * 3. 그 밖의 앱이라도 `FLAG_ONGOING_EVENT` 이면서 `CATEGORY_SERVICE`/`CATEGORY_TRANSPORT` 이고
 *    본문에 안내·도착·배달·주행 같은 단어가 있을 때만 LIVE (음악 알림이 LIVE 로 새지 않도록)
 *
 * 표에 없는 앱도 위 2·3번으로 걸리므로, 새 앱이 생겨도 코드 수정 없이 대부분 잡힙니다.
 */
object LiveActivityParser {

    private val NAVIGATION_PACKAGES = setOf(
        "com.skt.tmap.ku",           // 티맵
        "com.locnall.KimGiSa",       // 카카오내비
        "com.nhn.android.nmap",      // 네이버 지도
        "com.google.android.apps.maps", // 구글 지도 내비
    )

    private val DELIVERY_PACKAGES = setOf(
        "com.sampleapp",             // 배달의민족
        "com.coupang.mobile.eats",   // 쿠팡이츠
        "com.ubercab.eats",          // Uber Eats
        "com.yogiyo.android",        // 요기요
    )

    private val RIDE_PACKAGES = setOf(
        "com.ubercab",               // Uber
        "com.kakaomobility.kakaot",  // 카카오 T
    )

    private val TRANSPORT_PACKAGES = setOf(
        "com.kakao.taxi.driver",     // 카카오 T 드라이버
        "com.ubercab.driver",        // Uber Driver
    )

    private val ETA_PATTERNS = listOf(
        Regex("""(\d{1,3})\s*분(?:\s*(\d{1,2})\s*초)?"""),
        Regex("""(\d{1,2}):(\d{2})\s*(?:후|남음|remaining)?"""),
        Regex("""(\d{1,3})\s*(?:min|mins|minutes)""", RegexOption.IGNORE_CASE),
        Regex("""(?:남은\s*시간|도착\s*까지)\D{0,6}(\d{1,3})\s*분?"""),
    )

    private val LIVE_KEYWORDS = listOf(
        "안내", "도착", "배달", "픽업", "주행", "경로", "목적지", "출발", "운행", "배송", "내비",
    )

    fun kindFor(packageName: String): LiveKind? = when (packageName) {
        in NAVIGATION_PACKAGES -> LiveKind.NAVIGATION
        in DELIVERY_PACKAGES -> LiveKind.DELIVERY
        in RIDE_PACKAGES -> LiveKind.RIDE
        in TRANSPORT_PACKAGES -> LiveKind.TRANSPORT
        else -> null
    }

    fun parse(
        sbn: StatusBarNotification,
        notification: Notification,
        appLabel: String,
        icon: Bitmap?,
    ): LiveActivity? {
        val packageName = sbn.packageName
        val kind = kindFor(packageName) ?: heuristicKind(notification) ?: return null
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = bigText.ifEmpty {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        }
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim().orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val eta = extractEta(listOf(title, text, subText, infoText))
        val destination = extractDestination(subText, text, infoText)
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progressValue = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val progress = if (progressMax > 0 && !indeterminate) {
            (progressValue.toFloat() / progressMax.toFloat()).coerceIn(0f, 1f)
        } else {
            -1f
        }
        // 목적지가 본문에 그대로 들어 있는 앱도 많아, 제목과 같은 문장이면 상세에서 덜어 냅니다.
        val detail = text.ifEmpty { subText }.ifEmpty { title }

        return LiveActivity(
            key = sbn.key,
            packageName = packageName,
            appLabel = appLabel,
            kind = kind,
            title = title.ifEmpty { appLabel },
            detail = detail,
            etaText = eta,
            destination = destination,
            progress = progress,
            icon = icon,
            contentIntent = notification.contentIntent,
            updatedAt = System.currentTimeMillis(),
        )
    }

    /** 패키지를 모르는 앱도 진행 중 알림 + 안내/배달 단어면 LIVE 로 봅니다. */
    private fun heuristicKind(notification: Notification): LiveKind? {
        val ongoing = notification.flags and Notification.FLAG_ONGOING_EVENT != 0
        val category = notification.category
        if (category == Notification.CATEGORY_NAVIGATION) return LiveKind.NAVIGATION
        if (!ongoing) return null
        if (category != Notification.CATEGORY_SERVICE && category != Notification.CATEGORY_TRANSPORT) return null
        val extras = notification.extras
        val body = buildString {
            append(extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty())
            append(' ')
            append(extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty())
            append(' ')
            append(extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty())
        }
        return if (LIVE_KEYWORDS.any { body.contains(it) }) LiveKind.NAVIGATION else null
    }

    private fun extractEta(candidates: List<String>): String {
        for (candidate in candidates) {
            if (candidate.isBlank()) continue
            ETA_PATTERNS.forEach { pattern ->
                val match = pattern.find(candidate) ?: return@forEach
                val groups = match.groupValues
                return when {
                    groups.size >= 3 && groups[1].isNotEmpty() && groups[2].isNotEmpty() && match.value.contains(':') ->
                        "${groups[1]}:${groups[2].padStart(2, '0')}"
                    groups.size >= 2 && groups[1].isNotEmpty() -> "${groups[1]}분"
                    else -> match.value.trim()
                }
            }
        }
        return ""
    }

    private fun extractDestination(subText: String, text: String, infoText: String): String {
        if (subText.isNotBlank()) return subText.take(24)
        if (infoText.isNotBlank() && infoText.length <= 24) return infoText
        val arrow = text.substringAfterLast("→").trim()
        if (arrow.isNotEmpty() && arrow != text && arrow.length <= 24) return arrow
        val to = text.substringAfterLast("까지").trim()
        if (to.isNotEmpty() && to.length <= 24 && to != text) return "${to}까지"
        return ""
    }

    /** 아일랜드에 그릴 데이터로 변환합니다. */
    fun toIslandData(live: LiveActivity): IslandData {
        val glyph = when (live.kind) {
            LiveKind.NAVIGATION -> "🧭"
            LiveKind.DELIVERY -> "🛵"
            LiveKind.RIDE -> "🚕"
            LiveKind.TRANSPORT -> "🚗"
        }
        // 알약 왼쪽에 '앱명', 오른쪽에 '남은 시간 · 목적지'가 오도록 나눕니다.
        return IslandData(
            mode = IslandMode.LIVE,
            key = "live:" + live.packageName,
            title = live.title,
            subtitle = live.detail,
            appLabel = live.appLabel,
            glyph = glyph,
            icon = live.icon,
            packageName = live.packageName,
            etaText = live.etaText,
            destination = live.destination,
            progressFraction = live.progress,
            liveKind = live.kind,
        )
    }
}
