package com.example.foldisland

import kotlin.math.roundToInt

/**
 * AOD(화면 꺼짐)·충전 중에 배터리 % 표시를 실제 충전량과 맞추기 위한 **순수 정책** (v1.5.8).
 *
 * 2026-12-20 사용자가 "갤럭시 Z 폴드에서 충전 중 화면이 꺼진 AOD 상태에 떠 있는 다이나믹 아일랜드의
 * 배터리 % 숫자가 실제 충전량과 맞지 않는다"고 제보해 시작했습니다. 안드로이드는 배터리 1% 마다
 * `ACTION_BATTERY_CHANGED` 를 보내지만, 삼성 One UI AOD 상태(`AOD_SHOW_STATE`)에서는 OS 가 일반 앱의
 * 프레임 갱신(Choreographer / Compose 리컴포지션)을 멈추거나 브로드캐스트 전달을 미뤄, 화면 끄기 직전
 * 숫자에 멈춰 있는 경우가 많습니다.
 *
 * 그래서:
 * 1. **충전 중일 때만** [CHARGING_POLL_INTERVAL_MS](15초) 마다 `BatteryManager.BATTERY_PROPERTY_CAPACITY`
 *    와 sticky `ACTION_BATTERY_CHANGED` 를 직접 다시 읽습니다(비충전 시에는 폴링하지 않음).
 * 2. 화면이 꺼져(`screenInteractive == false`) 있을 때 배터리 %·충전 상태가 바뀌면 Compose 리컴포지션에만
 *    기대지 않고 오버레이 창에 새 프레임을 강제로 요청합니다([needsForcedRedraw]).
 * 3. 화면이 다시 켜지면([IslandOverlayService] 의 `ACTION_SCREEN_ON`) 즉시 최신 값을 한 번 읽습니다.
 *
 * 안드로이드 클래스 없이 숫자만 보므로 JVM 단위 테스트(`BatterySyncPolicyTest`)로 규칙을 고정합니다.
 */
object BatterySyncPolicy {

    /** `BatteryManager.getIntProperty` 가 값을 못 읽을 때 돌려주는 기본값(`Integer.MIN_VALUE`). */
    const val INVALID_CAPACITY = Int.MIN_VALUE

    /** 충전 중일 때 배터리 잔량을 직접 다시 읽는 간격(ms). */
    const val CHARGING_POLL_INTERVAL_MS = 15_000L

    /**
     * 화면 꺼짐에서 강제 다시 그리기를 요청한 뒤, 실제로 프레임이 그려졌는지 확인하기까지 기다리는 시간(ms).
     * 이 시간 안에 그려지지 않으면 오버레이 창을 잠깐 떼었다 다시 붙입니다.
     */
    const val REDRAW_VERIFY_MS = 450L

    // BatteryManager.BATTERY_STATUS_CHARGING / FULL 값 — 안드로이드 클래스 없이 테스트하기 위해 숫자로 둡니다.
    const val STATUS_CHARGING = 2
    const val STATUS_FULL = 5

    /** 지금 읽은 배터리 상태. 잔량을 못 읽으면 [percent] 가 -1 입니다. */
    data class Reading(
        val percent: Int = -1,
        val charging: Boolean = false,
    ) {
        val hasPercent: Boolean get() = percent in 0..100
    }

    /** `EXTRA_LEVEL`·`EXTRA_SCALE` 로 % 를 계산합니다. 읽을 수 없으면 -1. */
    fun percentOf(level: Int, scale: Int): Int =
        if (level >= 0 && scale > 0) {
            (level * 100f / scale).roundToInt().coerceIn(0, 100)
        } else {
            -1
        }

    /** `EXTRA_STATUS`·`EXTRA_PLUGGED` 로 충전 중인지 판정합니다(충전 중·만충·전원 연결). */
    fun isCharging(status: Int, plugged: Int): Boolean =
        status == STATUS_CHARGING || status == STATUS_FULL || plugged != 0

    /**
     * `BATTERY_PROPERTY_CAPACITY`(신선한 직접 조회)와 sticky `ACTION_BATTERY_CHANGED` 를 합쳐
     * 최종 값으로 정합니다.
     *
     * - 잔량: 0~100 이면 [capacity], 아니면 [stickyPercent], 둘 다 없으면 [fallback] 의 잔량(직전 값).
     * - 충전: 어느 쪽이든 충전 중이면 true. 읽은 값이 아예 없으면 [fallback] 의 충전 상태.
     */
    fun resolveReading(
        capacity: Int,
        stickyPercent: Int,
        stickyCharging: Boolean?,
        managerCharging: Boolean? = null,
        fallback: Reading = Reading(),
    ): Reading {
        val percent = when {
            capacity in 0..100 -> capacity
            stickyPercent in 0..100 -> stickyPercent
            else -> fallback.percent
        }
        val charging = when {
            stickyCharging == true || managerCharging == true -> true
            stickyCharging != null -> stickyCharging
            managerCharging != null -> managerCharging
            else -> fallback.charging
        }
        return Reading(percent = percent, charging = charging)
    }

    /**
     * 지금 직접 배터리를 다시 읽어야 하는지. **충전 중일 때만**, 마지막 조회에서
     * [intervalMs] 가 지났으면(또는 한 번도 잰 적이 없으면) true 입니다.
     */
    fun shouldPoll(
        charging: Boolean,
        nowMs: Long,
        lastPollAtMs: Long,
        intervalMs: Long = CHARGING_POLL_INTERVAL_MS,
    ): Boolean {
        if (!charging) return false
        if (lastPollAtMs <= 0L) return true
        return nowMs - lastPollAtMs >= intervalMs
    }

    enum class Change { NONE, PERCENT, CHARGING, BOTH }

    /** 직전 값([previous])과 새로 읽은 값([next]) 사이에 무엇이 바뀌었는지. */
    fun changeBetween(previous: Reading, next: Reading): Change {
        val percentChanged = previous.percent != next.percent
        val chargingChanged = previous.charging != next.charging
        return when {
            percentChanged && chargingChanged -> Change.BOTH
            percentChanged -> Change.PERCENT
            chargingChanged -> Change.CHARGING
            else -> Change.NONE
        }
    }

    /**
     * 배터리 표시가 바뀌었을 때 오버레이 창을 강제로 다시 그려야 하는지.
     * 화면이 켜져 있으면 평소 프레임 갱신으로 그려지므로 false, **화면이 꺼진 AOD** 상태에서만 true 입니다.
     */
    fun needsForcedRedraw(change: Change, screenInteractive: Boolean): Boolean =
        change != Change.NONE && !screenInteractive
}
