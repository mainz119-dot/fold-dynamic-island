package com.example.foldisland

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

/** 현재 재생 중인 미디어의 스냅샷. */
data class MediaSnapshot(
    val title: String,
    val artist: String,
    val source: String,
    val isPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val art: Bitmap?,
    val packageName: String,
) {
    fun toIslandData(): IslandData = IslandData(
        mode = IslandMode.MUSIC,
        title = title,
        subtitle = listOf(artist, source)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" · "),
        glyph = "🎧",
        isPlaying = isPlaying,
        positionMs = positionMs,
        durationMs = durationMs,
        art = art,
        mediaPackageName = packageName,
    )
}

/**
 * 알림 접근 권한이 켜져 있을 때 MediaSessionManager 로 재생 세션을 읽고
 * 이전/재생/다음 곡을 제어합니다. 1초마다 폴링합니다.
 */
class MediaMonitor(
    private val context: Context,
    private val onSnapshot: (MediaSnapshot?) -> Unit,
) {

    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null
    private var token: MediaSession.Token? = null
    private var snapshot: MediaSnapshot? = null
    private var started = false

    private val poller = object : Runnable {
        override fun run() {
            poll()
            handler.postDelayed(this, 1_000L)
        }
    }

    fun start() {
        if (started) return
        started = true
        handler.post(poller)
    }

    fun stop() {
        started = false
        handler.removeCallbacks(poller)
        controller = null
        token = null
        snapshot = null
    }

    fun togglePlayPause() {
        val c = controller ?: return
        val state = c.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING) {
            c.transportControls.pause()
        } else {
            c.transportControls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }

    /**
     * 지금 재생 중인 앱을 화면 앞으로 엽니다.
     * 1) 세션이 준 sessionActivity 가 있으면 그대로 실행하고(앱이 스스로 맞는 화면을 엽니다),
     * 2) 없거나 실패하면 패키지의 런처 인텐트로 앱을 엽니다.
     */
    fun launchCurrentApp(): Boolean {
        val c = controller ?: return false
        val sessionActivity = runCatching { c.sessionActivity }.getOrNull()
        if (sessionActivity != null && runCatching { sessionActivity.send() }.isSuccess) return true
        return context.openApp(c.packageName)
    }

    private fun poll() {
        val sessions = try {
            val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            manager.getActiveSessions(ComponentName(context, IslandNotificationListener::class.java))
        } catch (e: Exception) {
            emptyList()
        }

        val chosen = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull { it.metadata != null }

        if (chosen?.sessionToken != token) {
            controller = chosen
            token = chosen?.sessionToken
        }

        val next = chosen?.let { buildSnapshot(it) }
        if (next != snapshot) {
            snapshot = next
            onSnapshot(next)
        }
    }

    private fun buildSnapshot(c: MediaController): MediaSnapshot? {
        val metadata = c.metadata ?: return null
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return null
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: ""
        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val playback = c.playbackState
        return MediaSnapshot(
            title = title,
            artist = artist,
            source = appLabel(c.packageName),
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            positionMs = playback?.position ?: 0L,
            durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION),
            art = art,
            packageName = c.packageName,
        )
    }

    private fun appLabel(packageName: String): String = try {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    } catch (e: Exception) {
        packageName
    }
}

/** 패키지의 런처 화면을 엽니다. (오버레이 권한이 있으면 백그라운드 실행도 허용됩니다.) */
fun Context.openApp(packageName: String): Boolean = runCatching {
    val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return@runCatching false
    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    startActivity(launch)
    true
}.getOrDefault(false)

/** 앱 아이콘을 작은 비트맵으로 그려 아일랜드에 표시합니다. */
fun Context.loadAppIcon(packageName: String, sizePx: Int = 96): Bitmap? = try {
    val drawable = packageManager.getApplicationIcon(packageName)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    drawable.setBounds(0, 0, sizePx, sizePx)
    drawable.draw(canvas)
    bitmap
} catch (e: Exception) {
    null
}

fun Context.loadAppLabel(packageName: String): String = try {
    val pm = packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
} catch (e: Exception) {
    packageName
}
