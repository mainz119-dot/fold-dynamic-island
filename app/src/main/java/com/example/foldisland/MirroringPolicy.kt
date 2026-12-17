package com.example.foldisland

/**
 * 디스플레이 목록 스냅샷에서 **실제 화면 미러링(스마트뷰)·외부 화면 출력**만 골라내는 **순수 정책** (v1.5.7).
 *
 * 2026-12-17 밤 "다이나믹 아일랜드 미러링 그러니까 삼성에서는 스마트뷰 이게 동작할때는 사라지게 할 수
 * 있어?" 라는 요청으로 시작했습니다. 폰 화면이 TV·PC 로 그대로 비칠 때 아일랜드가 같이 비치면
 * 상대 화면에서 거슬리고 카메라 홀 자리 계산도 의미가 없어서, 미러링 중에는 알약을 내립니다.
 *
 * 안드로이드 클래스 없이 숫자만 보므로 JVM 단위 테스트(`MirroringPolicyTest`)로 규칙을 고정합니다.
 * 실제 디스플레이 목록 수집은 [IslandOverlayService.refreshMirroringState] 가 `DisplayManager` 로 맡습니다.
 *
 * ## 미러링으로 보는 것
 * - `TYPE_WIFI` — 무선 미러링/스마트뷰.
 * - `TYPE_HDMI`·`TYPE_EXTERNAL` — 케이블(HDMI)·DeX 같은 유·무선 외부 출력.
 * - `FLAG_PRESENTATION` 이 붙은 비공개가 아닌 디스플레이 — 삼성 스마트뷰가 `TYPE_VIRTUAL` +
 *   `FLAG_PRESENTATION`(non-private) 형태로 잡히는 경우까지 잡습니다. `DISPLAY_CATEGORY_PRESENTATION`
 *   으로 조회한 디스플레이도 같은 목록에 합쳐 판정합니다.
 *
 * ## 미러링으로 보지 않는 것 (오탐 방지)
 * - 기본 디스플레이(`displayId == 0`) — 폰 화면 자체.
 * - `FLAG_PRIVATE` 가 붙은 디스플레이 — 화면 녹화·캡처·화면 공유용 비공개 가상 디스플레이와
 *   갤럭시 폴드 내부 보조 디스플레이가 여기 해당합니다. 사용자가 녹화 중이라고 아일랜드를 내리면 안 됩니다.
 * - `TYPE_BUILT_IN`·`TYPE_OVERLAY` 등 프레젠테이션 표시가 없는 내부 디스플레이.
 * - 아직 유효하지 않은(`isValid == false`) 디스플레이 — 연결·해제 중 과도기.
 */
object MirroringPolicy {

    /** `Display.DEFAULT_DISPLAY` — 폰 화면 자체. */
    const val DEFAULT_DISPLAY_ID = 0

    // android.view.Display 의 TYPE_* 값과 같습니다(단위 테스트가 안드로이드 없이 돌도록 숫자로 둡니다).
    const val TYPE_UNKNOWN = 0
    const val TYPE_BUILT_IN = 1
    const val TYPE_HDMI = 2
    const val TYPE_WIFI = 3
    const val TYPE_OVERLAY = 4
    const val TYPE_VIRTUAL = 5
    const val TYPE_EXTERNAL = 6

    // android.view.Display 의 FLAG_* 값과 같습니다.
    /** `Display.FLAG_PRIVATE` — 이 앱(또는 이 사용자)만 쓰는 비공개 디스플레이(녹화·캡처·보조 화면). */
    const val FLAG_PRIVATE = 1 shl 2
    /** `Display.FLAG_PRESENTATION` — 프레젠테이션(발표·미러링)용으로 띄운 디스플레이. */
    const val FLAG_PRESENTATION = 1 shl 3

    /** 디스플레이 하나를 미러링/외부 출력으로 볼지. */
    fun isMirroringDisplay(display: DisplayInfo): Boolean {
        if (!display.isValid) return false
        // 폰 화면 자체는 언제나 제외합니다.
        if (display.displayId == DEFAULT_DISPLAY_ID) return false
        // 녹화·캡처용 비공개 가상 디스플레이(폴드 보조 화면 포함)는 미러링이 아닙니다.
        if (display.isPrivate) return false
        return when (display.type) {
            TYPE_WIFI, TYPE_HDMI, TYPE_EXTERNAL -> true
            // 스마트뷰가 TYPE_VIRTUAL + FLAG_PRESENTATION(non-private) 으로 잡히는 경우.
            else -> display.isPresentation
        }
    }

    /** 디스플레이 목록에 미러링/외부 출력이 하나라도 있는지. */
    fun isMirroringActive(displays: List<DisplayInfo>): Boolean =
        displays.any { isMirroringDisplay(it) }

    /**
     * 같은 디스플레이가 `getDisplays()` 와 `DISPLAY_CATEGORY_PRESENTATION` 양쪽에 잡혀도 한 번만 남깁니다.
     * 서비스가 두 목록을 합쳐 넘길 때 씁니다.
     */
    fun snapshot(vararg lists: List<DisplayInfo>): List<DisplayInfo> =
        lists.flatMap { it }.distinctBy { it.displayId }
}

/**
 * `DisplayManager` 디스플레이 하나의 **순수 스냅샷** (v1.5.7).
 *
 * 안드로이드 `Display` 를 그대로 쓰면 JVM 단위 테스트에서 "not mocked" 로 죽으므로, 판정에 필요한
 * 값만 옮겨 담습니다.
 */
data class DisplayInfo(
    val displayId: Int,
    /** `Display.FLAG_*` 비트 합. */
    val flags: Int = 0,
    /** `Display.TYPE_*`. */
    val type: Int = MirroringPolicy.TYPE_UNKNOWN,
    val name: String = "",
    val isValid: Boolean = true,
) {
    val isPrivate: Boolean get() = flags and MirroringPolicy.FLAG_PRIVATE != 0

    val isPresentation: Boolean get() = flags and MirroringPolicy.FLAG_PRESENTATION != 0
}
