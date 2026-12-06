package com.example.foldisland

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 아일랜드에 동시에 살아 있는 카드들을 순서대로 보관하고, 좌우 스와이프로 고른 위치를 기억합니다.
 *
 * - 음악, 내비·배달, 타이머, 최근 일반 알림(최대 5개), 블루투스 팝업이 각각 한 칸을 차지합니다.
 * - 서비스는 0.5초마다 살아 있는 카드 목록을 [update] 로 갈아 끼우고,
 *   사용자가 스와이프하면 [next] / [prev] 로 위치만 옮깁니다.
 *   선택은 인덱스가 아니라 **키**로 기억하므로, 목록 앞에 새 카드가 끼어들어도 보던 카드를 계속 봅니다.
 */
object IslandRepository {

    private val _activeItems = MutableStateFlow<List<IslandData>>(emptyList())
    val activeItems: StateFlow<List<IslandData>> = _activeItems.asStateFlow()

    private val _activeIndex = MutableStateFlow(0)
    val activeIndex: StateFlow<Int> = _activeIndex.asStateFlow()

    private var selectedKey: String? = null

    val items: List<IslandData> get() = _activeItems.value
    val index: Int get() = _activeIndex.value
    val count: Int get() = _activeItems.value.size
    val current: IslandData? get() = _activeItems.value.getOrNull(_activeIndex.value)

    /** 같은 카드를 가리키는 키. 비어 있으면 모드 이름으로 대신합니다. */
    fun keyOf(data: IslandData): String = data.key.ifEmpty { data.mode.name }

    /** 살아 있는 카드 목록을 갈아 끼웁니다. 보던 카드가 남아 있으면 그 자리를 계속 봅니다. */
    fun update(items: List<IslandData>) {
        _activeItems.value = items
        val wanted = selectedKey
        val found = if (wanted != null) items.indexOfFirst { keyOf(it) == wanted } else -1
        val next = if (found >= 0) {
            found
        } else {
            _activeIndex.value.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        }
        _activeIndex.value = next
        selectedKey = items.getOrNull(next)?.let { keyOf(it) }
    }

    /** 특정 카드로 바로 이동합니다(새 알림·블루투스 팝업이 방금 들어왔을 때). */
    fun select(key: String) {
        val target = _activeItems.value.indexOfFirst { keyOf(it) == key }
        if (target < 0) {
            selectedKey = key
            return
        }
        _activeIndex.value = target
        selectedKey = key
    }

    fun next() = shift(1)

    fun prev() = shift(-1)

    private fun shift(delta: Int) {
        val items = _activeItems.value
        if (items.size < 2) return
        val target = ((_activeIndex.value + delta) % items.size + items.size) % items.size
        _activeIndex.value = target
        selectedKey = keyOf(items[target])
    }

    fun clear() {
        _activeItems.value = emptyList()
        _activeIndex.value = 0
        selectedKey = null
    }
}
