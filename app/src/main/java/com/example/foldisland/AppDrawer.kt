package com.example.foldisland

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.os.Build
import java.text.Collator
import java.util.Locale

/** 아일랜드 앱 서랍에 놓는 바로가기 한 칸. */
data class IslandAppShortcut(
    val packageName: String,
    val label: String,
    val icon: Bitmap? = null,
)

/**
 * 아일랜드 앱 서랍(꾹 누르기)에 들어갈 앱 4~5개를 고르고 준비합니다.
 *
 * - Android 11+ 패키지 공개 범위 제한을 피하려면 `AndroidManifest.xml` 의 `<queries>` 에
 *   MAIN/LAUNCHER 인텐트를 선언해야 합니다. (이 모듈에는 선언돼 있습니다.)
 * - 최초 실행 기본값은 전화·메시지·카메라·브라우저·설정 순서로 설치된 앱을 찾고,
 *   빈자리는 카카오톡·유튜브·시계·계산기·갤러리 같은 흔한 앱으로 채웁니다.
 */
object AppDrawer {

    /** 아일랜드 앱 서랍 최대 개수. */
    const val MAX = 5

    private val DEFAULT_CANDIDATES = listOf(
        listOf("com.samsung.android.dialer", "com.android.dialer", "com.google.android.dialer"),
        listOf("com.samsung.android.messaging", "com.google.android.apps.messaging", "com.android.mms"),
        listOf("com.sec.android.app.camera", "com.google.android.GoogleCamera", "com.android.camera"),
        listOf("com.sec.android.app.sbrowser", "com.android.chrome", "org.mozilla.firefox"),
        listOf("com.android.settings"),
    )

    private val FILL_CANDIDATES = listOf(
        "com.kakao.talk",
        "com.google.android.youtube",
        "com.sec.android.app.clockpackage",
        "com.sec.android.gallery3d",
        "com.sec.android.app.popupcalculator",
    )

    /** 설치된 런처 앱 (패키지, 이름) 목록. 이름 순으로 정렬합니다. */
    fun launcherActivities(context: Context): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            }
        }.getOrDefault(emptyList())

        val collator = Collator.getInstance(Locale.KOREAN)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: pkg
                pkg to label
            }
            .distinctBy { it.first }
            .sortedWith { a, b -> collator.compare(a.second, b.second) }
    }

    /** 앱 선택 다이얼로그에 보여 줄 전체 목록(아이콘 포함). IO 스레드에서 부릅니다. */
    fun installedApps(context: Context): List<IslandAppShortcut> =
        launcherActivities(context).map { (pkg, label) ->
            IslandAppShortcut(
                packageName = pkg,
                label = label,
                icon = context.loadAppIcon(pkg, ICON_PX),
            )
        }

    /** 저장된 패키지 목록을 실제 아이콘·이름으로 풀어 줍니다. IO 스레드에서 부릅니다. */
    fun shortcuts(context: Context, packages: List<String>): List<IslandAppShortcut> =
        packages
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX)
            .map { pkg ->
                IslandAppShortcut(
                    packageName = pkg,
                    label = context.loadAppLabel(pkg),
                    icon = context.loadAppIcon(pkg, ICON_PX),
                )
            }

    /** 최초 실행 기본값: 전화·메시지·카메라·브라우저·설정 → 흔한 앱 → 설치된 앱 순. */
    fun defaultPackages(context: Context): List<String> {
        val installed = launcherActivities(context).map { it.first }
        val installedSet = installed.toSet()
        val picked = mutableListOf<String>()

        DEFAULT_CANDIDATES.forEach { candidates ->
            if (picked.size >= MAX) return@forEach
            candidates.firstOrNull { it in installedSet && it !in picked }?.let { picked += it }
        }
        FILL_CANDIDATES.forEach { pkg ->
            if (picked.size < MAX && pkg in installedSet && pkg !in picked) picked += pkg
        }
        installed.forEach { pkg ->
            if (picked.size < MAX && pkg !in picked) picked += pkg
        }
        return picked.take(MAX)
    }

    /**
     * 처음 켠 앱이면 기본 바로가기를 자동으로 채워 둡니다.
     * 사용자가 한 번이라도 고른 뒤에는(전부 지운 경우 포함) 다시 채우지 않습니다.
     */
    fun ensureDefaults(context: Context) {
        IslandPrefs.init(context)
        if (IslandPrefs.settings.drawerInitialized) return
        IslandPrefs.setDrawerPackages(defaultPackages(context))
    }

    private const val ICON_PX = 96
}
