package com.example.foldisland

/**
 * 알림·LIVE 목록에서 **정말 새로 생긴 키**만 가려내는 작은 도우미.
 *
 * v1.2.0 은 "새 알림인지"를 `IslandRepository.items.none { it.key == key }` 로 판단했습니다.
 * 그런데 전자 앨범을 보는 동안에는 `IslandRepository.items` 에 `ALBUM` 카드 한 장만 들어 있어서
 * 이 검사가 항상 true 가 됐고, **같은 알림이 내용만 갱신되거나 다른 알림이 지워지기만 해도**
 * 앨범이 저절로 접혔습니다(v1.2.0 버그).
 *
 * 그래서 판단 기준을 `IslandRepository` 가 아니라 **지금까지 본 키 집합**으로 옮깁니다.
 *
 * - [freshKeys] 는 이번 목록에서 처음 보는 키만 돌려줍니다. 같은 키의 내용 갱신은 새 알림이 아닙니다.
 * - 목록에서 사라진 키는 기억에서 지웁니다. 그래서 나중에 같은 키로 다시 뜨면(지웠다가 새로 온 알림)
 *   그때는 새 알림으로 봅니다.
 *
 * Android 클래스에 기대지 않는 순수 Kotlin 이라 단위 테스트로 그대로 검증합니다.
 */
class AlertKeyTracker(initial: Collection<String> = emptyList()) {

    private val known = LinkedHashSet<String>()

    init {
        known.addAll(initial)
    }

    /**
     * 이번 목록([current])의 키 중 처음 보는 키만 **목록 순서대로** 돌려주고,
     * 기억은 이번 목록에 남아 있는 키로 맞춥니다.
     */
    fun freshKeys(current: Collection<String>): List<String> {
        val ids = LinkedHashSet(current)
        val fresh = ids.filterNot { it in known }
        // 사라진 키는 잊습니다(지웠다가 다시 뜨면 새 알림). 남은 키는 그대로 기억합니다.
        known.retainAll(ids)
        known.addAll(ids)
        return fresh
    }

    /** 처음부터 알고 있는 키로 다시 맞춥니다(서비스가 켜질 때 이미 떠 있던 알림). */
    fun reset(newKeys: Collection<String> = emptyList()) {
        known.clear()
        known.addAll(newKeys)
    }

    /** 지금 기억하고 있는 키(테스트·디버그용). */
    fun knownKeys(): Set<String> = known.toSet()
}
