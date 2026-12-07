package com.example.foldisland

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 전자 앨범에 등록된 사진 한 장. [thumb] 은 목록·알약에 보여 줄 작은 비트맵입니다. */
data class AlbumPhoto(
    val file: File,
    val thumb: Bitmap? = null,
)

/**
 * 전자 앨범 저장소.
 *
 * - 사용자가 고른 사진을 앱 내부 `filesDir/album/` 에 **긴 변 1080px 이하 JPEG** 로 다시 저장합니다.
 *   (갤러리 URI 권한이 만료돼도 사진이 사라지지 않습니다.)
 * - 순서는 SharedPreferences 에 파일 이름 목록으로 남겨, 앱을 다시 켜도 같은 순서로 돌아갑니다.
 * - `photos` StateFlow 가 바뀌면 오버레이 서비스가 바로 새 목록으로 다시 그립니다.
 */
object AlbumStore {

    /** 앨범에 담을 수 있는 최대 장수. 넘치면 오래된 사진부터 정리합니다. */
    const val MAX_PHOTOS = 30

    private const val TAG = "AlbumStore"
    private const val DIR = "album"
    private const val PREFS = "fold_island_album"
    private const val KEY_ORDER = "album_order"
    private const val MAX_LONG_SIDE = 1080

    private var appContext: Context? = null

    private val _photos = MutableStateFlow<List<File>>(emptyList())
    val photos: StateFlow<List<File>> = _photos.asStateFlow()

    /** 확장 화면용(긴 변 720px) 미리보기 캐시. */
    private val previewCache = object : LinkedHashMap<String, Bitmap>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean =
            size > 6
    }

    /** 알약·카드용(96px) 썸네일 캐시. */
    private val thumbCache = object : LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean =
            size > 24
    }

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        reload(context.applicationContext)
    }

    /** 갤러리에서 고른 사진들을 저장하고, 실제로 추가된 장수를 돌려줍니다. (IO 스레드에서 호출) */
    fun add(context: Context, uris: List<Uri>): Int {
        val ctx = context.applicationContext
        appContext = ctx
        val dir = albumDir(ctx)
        if (!dir.exists() && !dir.mkdirs()) return 0

        val existing = currentOrder(ctx)
        val added = mutableListOf<String>()
        uris.forEachIndexed { index, uri ->
            val bitmap = runCatching { decodeForStore(ctx, uri) }.getOrNull() ?: return@forEachIndexed
            val name = "album_${System.currentTimeMillis()}_$index.jpg"
            val file = File(dir, name)
            val saved = runCatching {
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
            }.isSuccess
            bitmap.recycle()
            if (saved && file.length() > 0L) {
                added += name
            } else {
                runCatching { file.delete() }
            }
        }
        if (added.isEmpty()) {
            reload(ctx)
            return 0
        }

        val merged = (existing + added).takeLast(MAX_PHOTOS)
        // 넘친 오래된 사진은 파일도 함께 정리합니다.
        (existing + added).dropLast(MAX_PHOTOS).forEach { name ->
            runCatching { File(dir, name).delete() }
            previewCache.remove(File(dir, name).absolutePath)
            thumbCache.remove(File(dir, name).absolutePath)
        }
        saveOrder(ctx, merged)
        reload(ctx)
        return added.size
    }

    /** 사진 한 장을 앨범에서 지웁니다. */
    fun remove(context: Context, file: File) {
        val ctx = context.applicationContext
        runCatching { if (file.exists()) file.delete() }
        previewCache.remove(file.absolutePath)
        thumbCache.remove(file.absolutePath)
        val rest = currentOrder(ctx).filterNot { it == file.name }
        saveOrder(ctx, rest)
        reload(ctx)
    }

    fun contains(context: Context, file: File): Boolean = currentOrder(context).contains(file.name)

    /** 확장 화면에 꽉 채울 사진. 긴 변 720px 로 줄여 읽습니다. */
    fun loadPreview(file: File): Bitmap? {
        val key = file.absolutePath
        synchronized(previewCache) { previewCache[key] }?.let { return it }
        val bitmap = runCatching { decodeFile(file, 720) }.getOrNull() ?: return null
        synchronized(previewCache) { previewCache[key] = bitmap }
        return bitmap
    }

    /** 알약·카드에 쓸 작은 썸네일. 원본을 읽지 못하면 null 입니다. */
    fun loadThumb(file: File): Bitmap? = loadThumb(file, 96)

    fun loadThumb(file: File, sizePx: Int): Bitmap? {
        val key = file.absolutePath + "@" + sizePx
        synchronized(thumbCache) { thumbCache[key] }?.let { return it }
        val bitmap = runCatching { decodeFile(file, sizePx) }.getOrNull() ?: return null
        synchronized(thumbCache) { thumbCache[key] = bitmap }
        return bitmap
    }

    private fun reload(context: Context) {
        val dir = albumDir(context)
        val files = currentOrder(context)
            .map { File(dir, it) }
            .filter { it.exists() && it.length() > 0L }
        _photos.value = files
    }

    private fun albumDir(context: Context): File = File(context.filesDir, DIR).apply {
        if (!exists()) runCatching { mkdirs() }
    }

    private fun currentOrder(context: Context): List<String> = context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(KEY_ORDER, "")
        .orEmpty()
        .split("\n")
        .filter { it.isNotBlank() }

    private fun saveOrder(context: Context, names: List<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ORDER, names.joinToString("\n"))
            .apply()
    }

    // ----------------------------------------------------------------- 디코딩

    /** 고른 사진을 저장용 비트맵으로 만듭니다. EXIF 회전을 반영하고 긴 변을 1080px 이하로 줄입니다. */
    private fun decodeForStore(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_LONG_SIDE)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null

        val rotation = readRotation(context, uri)
        if (rotation != 0) {
            val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
            val rotated = runCatching {
                Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            }.getOrNull()
            if (rotated != null && rotated !== bitmap) {
                bitmap.recycle()
                bitmap = rotated
            }
        }

        val longSide = max(bitmap.width, bitmap.height)
        if (longSide > MAX_LONG_SIDE) {
            val ratio = MAX_LONG_SIDE.toFloat() / longSide.toFloat()
            val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
            val scaled = runCatching {
                Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
            }.getOrNull()
            if (scaled != null && scaled !== bitmap) {
                bitmap.recycle()
                bitmap = scaled
            }
        }
        return bitmap
    }

    /** 앱 내부에 저장된 JPEG 을 원하는 긴 변 길이로 읽습니다. */
    private fun decodeFile(file: File, maxLongSide: Int): Bitmap? {
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxLongSide)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampled = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val longSide = max(sampled.width, sampled.height)
        if (longSide <= maxLongSide) return sampled

        val ratio = maxLongSide.toFloat() / longSide.toFloat()
        val targetW = (sampled.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (sampled.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = runCatching {
            Bitmap.createScaledBitmap(sampled, targetW, targetH, true)
        }.getOrNull() ?: return sampled
        if (scaled !== sampled) sampled.recycle()
        return scaled
    }

    private fun sampleSize(width: Int, height: Int, maxLongSide: Int): Int {
        var sample = 1
        var longSide = max(width, height)
        while (longSide / 2 >= maxLongSide) {
            sample *= 2
            longSide /= 2
        }
        return min(sample, 16)
    }

    /** EXIF 회전값(0/90/180/270). 읽지 못하면 0. */
    @Suppress("DEPRECATION")
    @android.annotation.SuppressLint("ExifInterface")
    private fun readRotation(context: Context, uri: Uri): Int = runCatching {
        val exif = context.contentResolver.openInputStream(uri)?.use {
            android.media.ExifInterface(it)
        } ?: return 0
        when (
            exif.getAttributeInt(
                android.media.ExifInterface.TAG_ORIENTATION,
                android.media.ExifInterface.ORIENTATION_NORMAL,
            )
        ) {
            android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
            android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
            android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }.getOrElse {
        Log.w(TAG, "EXIF 를 읽지 못했습니다: ${it.message}")
        0
    }
}
