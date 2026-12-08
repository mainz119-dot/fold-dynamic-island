package com.example.foldisland

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** `가로모드 아일랜드` 토글의 기본값 — 켜 둡니다 (v1.3.5). */
const val DEFAULT_LANDSCAPE_ISLAND = true

/** 한 화면(커버 또는 메인)에 대한 위치/크기 보정값. X·Y는 dp, scale은 배율입니다. */
data class ScreenProfile(
    val offsetX: Int = 0,
    val offsetY: Int = 4,
    val scale: Float = 1f,
)

data class IslandSettings(
    val enabled: Boolean = false,
    val showCharging: Boolean = true,
    /** 음악·알림·타이머가 없을 때 시계·배터리·상태 아이콘 알약을 보여 줍니다. */
    val showStatusBarInIdle: Boolean = true,
    /**
     * 커버 화면을 가로로 돌렸을 때 옆면 90° 회전 알약을 쓸지 (v1.3.5, 기본 ON).
     *
     * - ON: 카메라 홀이 옆면으로 가면 가로 알약을 90° 돌린 32dp 날씬 알약을 옆면에 붙입니다.
     * - OFF: 가로로 돌려도 세로 모드와 같은 상단 가로 알약을 그대로 씁니다.
     *
     * 어느 쪽이든 **펼친 메인 화면**은 항상 가로 알약입니다.
     */
    val landscapeIsland: Boolean = DEFAULT_LANDSCAPE_ISLAND,
    val cover: ScreenProfile = ScreenProfile(offsetX = 0, offsetY = 4, scale = 1f),
    val main: ScreenProfile = ScreenProfile(offsetX = 74, offsetY = 4, scale = 1f),
    /** 꾹 눌러 여는 앱 서랍에 놓인 패키지들(최대 5개). */
    val drawerPackages: List<String> = emptyList(),
    /** 한 번이라도 기본값을 채웠는지. 전부 지운 뒤에도 다시 채우지 않습니다. */
    val drawerInitialized: Boolean = false,
    /** 마지막으로 보던 패널 탭. 다음에 꾹 누를 때 그 탭으로 바로 엽니다. */
    val drawerTab: DrawerTab = DrawerTab.APPS,
)

/**
 * 커버 화면과 메인 화면의 보정값을 각각 독립 저장합니다.
 * 값이 바뀌면 StateFlow로 알려 오버레이가 즉시 위치를 다시 잡습니다.
 */
object IslandPrefs {

    private const val FILE = "fold_island_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_SHOW_CHARGING = "show_charging"
    private const val KEY_SHOW_STATUS_IN_IDLE = "show_status_in_idle"
    private const val KEY_LANDSCAPE_ISLAND = "landscape_island"
    private const val KEY_DRAWER_PACKAGES = "drawer_packages"
    private const val KEY_DRAWER_INIT = "drawer_initialized"
    private const val KEY_DRAWER_TAB = "drawer_tab"

    private var prefs: SharedPreferences? = null
    private val _flow = MutableStateFlow(IslandSettings())
    val flow: StateFlow<IslandSettings> = _flow.asStateFlow()

    val settings: IslandSettings get() = _flow.value

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        prefs = p
        _flow.value = read(p)
    }

    fun profileFor(isMainScreen: Boolean): ScreenProfile =
        if (isMainScreen) settings.main else settings.cover

    fun setEnabled(enabled: Boolean) {
        commit { it.putBoolean(KEY_ENABLED, enabled) }
    }

    fun setShowCharging(show: Boolean) {
        commit { it.putBoolean(KEY_SHOW_CHARGING, show) }
    }

    fun setShowStatusBarInIdle(show: Boolean) {
        commit { it.putBoolean(KEY_SHOW_STATUS_IN_IDLE, show) }
    }

    /** 커버 화면 가로 회전 시 옆면 90° 회전 알약을 쓸지 저장합니다. */
    fun setLandscapeIsland(enabled: Boolean) {
        commit { it.putBoolean(KEY_LANDSCAPE_ISLAND, enabled) }
    }

    /** 앱 서랍 바로가기를 통째로 저장합니다. 직접 고른 뒤에는 기본값으로 돌아가지 않습니다. */
    fun setDrawerPackages(packages: List<String>) {
        commit {
            it.putString(
                KEY_DRAWER_PACKAGES,
                packages.filter { pkg -> pkg.isNotBlank() }.distinct().take(5).joinToString("\n"),
            )
            it.putBoolean(KEY_DRAWER_INIT, true)
        }
    }

    /** 마지막으로 보던 패널 탭을 기억합니다. */
    fun setDrawerTab(tab: DrawerTab) {
        commit { it.putString(KEY_DRAWER_TAB, tab.name) }
    }

    fun updateProfile(isMainScreen: Boolean, profile: ScreenProfile) {
        commit {
            if (isMainScreen) {
                it.putInt("main_x", profile.offsetX)
                it.putInt("main_y", profile.offsetY)
                it.putFloat("main_scale", profile.scale)
            } else {
                it.putInt("cover_x", profile.offsetX)
                it.putInt("cover_y", profile.offsetY)
                it.putFloat("cover_scale", profile.scale)
            }
        }
    }

    fun resetProfile(isMainScreen: Boolean) {
        updateProfile(
            isMainScreen,
            if (isMainScreen) ScreenProfile(offsetX = 74, offsetY = 4, scale = 1f)
            else ScreenProfile(offsetX = 0, offsetY = 4, scale = 1f),
        )
    }

    private fun read(p: SharedPreferences): IslandSettings = IslandSettings(
        enabled = p.getBoolean(KEY_ENABLED, false),
        showCharging = p.getBoolean(KEY_SHOW_CHARGING, true),
        showStatusBarInIdle = p.getBoolean(KEY_SHOW_STATUS_IN_IDLE, true),
        landscapeIsland = p.getBoolean(KEY_LANDSCAPE_ISLAND, DEFAULT_LANDSCAPE_ISLAND),
        cover = ScreenProfile(
            offsetX = p.getInt("cover_x", 0),
            offsetY = p.getInt("cover_y", 4),
            scale = p.getFloat("cover_scale", 1f),
        ),
        main = ScreenProfile(
            offsetX = p.getInt("main_x", 74),
            offsetY = p.getInt("main_y", 4),
            scale = p.getFloat("main_scale", 1f),
        ),
        drawerPackages = p.getString(KEY_DRAWER_PACKAGES, "")
            .orEmpty()
            .split("\n")
            .filter { it.isNotBlank() },
        drawerInitialized = p.getBoolean(KEY_DRAWER_INIT, false),
        drawerTab = runCatching {
            DrawerTab.valueOf(p.getString(KEY_DRAWER_TAB, DrawerTab.APPS.name).orEmpty())
        }.getOrDefault(DrawerTab.APPS),
    )

    private fun commit(block: (SharedPreferences.Editor) -> Unit) {
        val p = prefs ?: return
        val editor = p.edit()
        block(editor)
        editor.apply()
        _flow.value = read(p)
    }
}
