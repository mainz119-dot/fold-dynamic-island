package com.example.foldisland

/**
 * 상태바 터치용 **접근성 오버레이**가 끊겼을 때 한 번만 알리고, 다시 연결되면 알림을 거두는 정책 (v1.5.9).
 *
 * 갤럭시 Z 폴드(One UI)에서 하루 이틀에 한 번꼴로 시스템이 `IslandAccessibilityService` 연결을 끊어,
 * 오버레이가 `TYPE_APPLICATION_OVERLAY` 로 폴백되고 상태바 맨 위 터치가 안 먹히는 일이 반복됩니다.
 * 안드로이드는 일반 앱이 자기 접근성 서비스를 다시 켜 줄 수 없으므로, 사용자가 알림을 **한 번 탭해**
 * 접근성 설정으로 바로 갈 수 있게 알려 줍니다.
 *
 * 안드로이드 클래스 없이 숫자·불리언만 보므로 JVM 단위 테스트(`AccessibilityAlertPolicyTest`)로
 * 규칙을 고정합니다. 실제 알림 표시·취소는 [IslandOverlayService] 가 맡습니다.
 *
 * ## 규칙
 * 1. **새 설치 직후에는 조용합니다** — 접근성 서비스를 한 번도 쓴 적이 없으면(`armed == false`,
 *    설정에도 꺼져 있으면 `enabledInSettings == false`) 아무리 연결이 없어도 알리지 않습니다.
 * 2. **아일랜드를 끄면** 알림을 거두고 `armed` 를 풉니다. 앱에서 직접 끈 뒤 다시 켰을 때 접근성이
 *    꺼져 있어도 알리지 않습니다.
 * 3. **연결되면** `armed = true`, `notified = false` 로 되돌리고 떠 있던 알림을 취소합니다
 *    ([Action.CANCEL]).
 * 4. **끊긴 뒤 바로 알리지 않고** [DISCONNECT_CONFIRM_MS] 만큼 이어질 때만 한 번([Action.NOTIFY])
 *    알립니다. 짧은 재연결(부팅·업데이트 직후 등)을 끊김으로 오인하지 않기 위해서입니다.
 * 5. **같은 끊김에는 한 번만** — 알린 뒤에는 `notified = true` 로 잠가 두고, 다시 연결되기 전까지
 *    반복해서 알리지 않습니다. 다음 끊김은 재연결로 `notified` 가 풀린 뒤에만 새로 알립니다.
 * 6. **알림 토글을 끄면** 떠 있던 알림만 거두고(`CANCEL`) 연결 기억(`armed`)은 유지합니다.
 *
 * ## v1.6.3 — 잠깐 붙었다 끊기는 '튐' 에도 알림이 빠지지 않게
 * 7. **짧은 재연결은 진짜 복구로 치지 않습니다** — 끊김 에피소드가 진행 중(알림을 띄웠거나 끊김 시계가
 *    돌고 있음)인데 `connected` 가 아주 잠깐(**RECONNECT_STABLE_MS** 미만) 참이었다 다시 꺼지면,
 *    끊김 시계와 알림 가드를 그대로 둡니다. One UI 가 접근성 서비스를 잠깐 다시 붙였다 놓기를
 *    반복하면 확인 시간(2초)이 매번 처음부터 다시 시작되어 알림이 영영 뜨지 않던 문제를 막습니다.
 *    재연결이 **RECONNECT_STABLE_MS 이상** 이어지면 그때 진짜 복구로 보고 알림을 거두고 가드를 풉니다.
 *    (`connectedSinceMs` 를 넘기지 않는 호출에서는 예전처럼 연결을 곧바로 복구로 봅니다.)
 */
object AccessibilityAlertPolicy {

    /**
     * 접근성이 끊긴 채 이만큼(ms) 이어져야 진짜 끊김으로 보고 알립니다.
     *
     * 부팅·앱 업데이트·설정에서 접근성을 막 켠 직후처럼 서비스가 다시 붙는 동안의 짧은 틈을
     * 오탐으로 잡지 않기 위한 확인 시간입니다. 사람이 느끼기에는 바로 뜨는 것과 같습니다.
     */
    const val DISCONNECT_CONFIRM_MS = 2_000L

    /**
     * 재연결이 진짜 복구인지 보기 위한 최소 유지 시간(ms, v1.6.3).
     * 이보다 짧게 붙었다 끊기면 '튐' 으로 보고 끊김 에피소드(시계·가드)를 그대로 둡니다.
     */
    const val RECONNECT_STABLE_MS = 1_500L

    enum class Action {
        /** 할 일 없음. */
        NONE,

        /** 접근성 끊김 알림을 새로 띄웁니다. */
        NOTIFY,

        /** 떠 있던 접근성 끊김 알림을 거둡니다(재연결·아일랜드 끄기·토글 끄기). */
        CANCEL,
    }

    /** 판단에 필요한 지금 상태. 시각은 모두 밀리초입니다. */
    data class State(
        /** 아일랜드가 켜져 있는지(`IslandPrefs.settings.enabled`). */
        val islandEnabled: Boolean,
        /** `접근성 꺼짐 알림` 토글(`IslandPrefs.settings.remindAccessibilityDrop`). */
        val alertEnabled: Boolean,
        /** `IslandAccessibilityService.isConnected()` — 지금 실제로 붙어 있는지. */
        val connected: Boolean,
        /** `IslandAccessibilityService.isEnabled(context)` — 시스템 설정의 접근성 목록에 있는지. */
        val enabledInSettings: Boolean = false,
        /** 접근성이 켜져 있을 것으로 기대하는 상태인지(한 번 연결되면 true, 아일랜드를 끄면 false). */
        val armed: Boolean = false,
        /** 이번 끊김에 대해 이미 알림을 띄웠는지(가드). */
        val notified: Boolean = false,
        /** 끊긴 것을 처음 확인한 시각. 연결 상태면 0. */
        val disconnectedSinceMs: Long = 0L,
        /**
         * 연결을 처음 확인한 시각(v1.6.3). 끊김 에피소드 도중의 짧은 재연결('튐')을 구분하는 데
         * 씁니다. 0 이면 연결 유지 시간을 모른다고 보고 예전처럼 곧바로 복구로 봅니다.
         */
        val connectedSinceMs: Long = 0L,
        val nowMs: Long = 0L,
    )

    /** [decide] 결과. 다음 상태(`armed`·`notified`·`disconnectedSinceMs`)를 함께 돌려줍니다. */
    data class Decision(
        val action: Action,
        val armed: Boolean,
        val notified: Boolean,
        val disconnectedSinceMs: Long,
    )

    fun decide(state: State): Decision {
        // 1) 아일랜드를 끄면 알림을 거두고 기대 상태를 풉니다.
        //    (앱에서 직접 껐다가 다시 켠 뒤 접근성이 꺼져 있어도 오탐 알림이 뜨지 않게 합니다)
        if (!state.islandEnabled) {
            return Decision(
                action = if (state.notified) Action.CANCEL else Action.NONE,
                armed = false,
                notified = false,
                disconnectedSinceMs = 0L,
            )
        }

        // 2) 알림 토글을 끄면 떠 있던 알림만 거두고, 연결 기억(armed)은 그대로 둡니다.
        if (!state.alertEnabled) {
            return Decision(
                action = if (state.notified) Action.CANCEL else Action.NONE,
                armed = state.armed,
                notified = false,
                disconnectedSinceMs = 0L,
            )
        }

        // 3) 연결됨 — 다시 무장하고 가드를 풉니다. 떠 있던 알림이 있으면 취소합니다.
        //    v1.6.3: 끊김 에피소드가 진행 중인데 방금(1.5초 미만) 붙은 '튐' 이라면 아직 복구로
        //    치지 않습니다 — 끊김 시계·알림 가드를 그대로 둬서 곧바로 다시 끊겨도 확인 시간이
        //    처음부터 다시 시작되지 않게 합니다.
        if (state.connected) {
            val episodeActive = state.notified || state.disconnectedSinceMs > 0L
            val freshConnection = state.connectedSinceMs > 0L &&
                state.nowMs - state.connectedSinceMs < RECONNECT_STABLE_MS
            if (episodeActive && freshConnection) {
                return Decision(
                    action = Action.NONE,
                    armed = true,
                    notified = state.notified,
                    disconnectedSinceMs = state.disconnectedSinceMs,
                )
            }
            return Decision(
                action = if (state.notified) Action.CANCEL else Action.NONE,
                armed = true,
                notified = false,
                disconnectedSinceMs = 0L,
            )
        }

        // 4) 연결 안 됨 — 접근성을 한 번도 쓴 적이 없고 설정에도 없으면(새 설치) 조용히 지나갑니다.
        val expected = state.armed || state.enabledInSettings
        if (!expected) {
            return Decision(
                action = if (state.notified) Action.CANCEL else Action.NONE,
                armed = false,
                notified = false,
                disconnectedSinceMs = 0L,
            )
        }

        // 5) 끊긴 채 유지 — 확인 시간이 지나야 한 번만 알립니다.
        val since = if (state.disconnectedSinceMs > 0L) state.disconnectedSinceMs else state.nowMs
        if (state.notified) {
            // 이미 알린 끊김입니다 — 다시 연결되기 전까지 반복하지 않습니다.
            return Decision(Action.NONE, armed = true, notified = true, disconnectedSinceMs = since)
        }
        val confirmed = state.nowMs - since >= DISCONNECT_CONFIRM_MS
        return if (confirmed) {
            Decision(Action.NOTIFY, armed = true, notified = true, disconnectedSinceMs = since)
        } else {
            Decision(Action.NONE, armed = true, notified = false, disconnectedSinceMs = since)
        }
    }
}
