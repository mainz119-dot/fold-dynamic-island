package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * v1.3.1: 전자 앨범 ✕·닫기 뒤에 `전자 앨범 17 / 20` 카드가 그대로 보이던 문제와 관련된
 * [IslandRepository] 선택 규칙 테스트.
 *
 * - 앨범 카드는 (다른 카드가 있을 때) 스와이프로 다시 만날 수 있게 목록에 남습니다.
 * - 대신 [IslandRepository.selectAside] 로 닫은 카드가 아닌 이웃 카드를 봅니다.
 * - 다른 카드가 하나도 없으면 목록이 비어 IDLE(시계·날씨) 알약이 됩니다.
 */
class IslandRepositoryTest {

    @Before
    fun clear() = IslandRepository.clear()

    private fun album() = IslandData(
        mode = IslandMode.ALBUM,
        key = "album",
        title = "전자 앨범",
        photoIndex = 16,
        photoCount = 20,
    )

    private fun notification(key: String) = IslandData(
        mode = IslandMode.NOTIFICATION,
        key = key,
        title = "새 알림",
    )

    private fun music() = IslandData(
        mode = IslandMode.MUSIC,
        key = "media:com.spotify.music",
        title = "곡",
        isPlaying = true,
    )

    @Test
    fun `앨범을 보다 닫으면 다음 카드(음악)로 돌아간다`() {
        IslandRepository.update(listOf(music(), album()))
        IslandRepository.select("album")
        assertEquals(IslandMode.ALBUM, IslandRepository.current?.mode)

        assertTrue(IslandRepository.selectAside("album"))

        assertEquals("media:com.spotify.music", IslandRepository.current?.key)
        assertEquals(0, IslandRepository.index)
    }

    @Test
    fun `앨범이 목록 끝에 있으면 닫을 때 첫 카드로 돌아간다`() {
        IslandRepository.update(listOf(notification("ntf:a"), notification("ntf:b"), album()))
        IslandRepository.select("album")

        assertTrue(IslandRepository.selectAside("album"))

        assertEquals("ntf:a", IslandRepository.current?.key)
        assertEquals(0, IslandRepository.index)
    }

    @Test
    fun `앨범을 보다 닫으면 알림 카드가 보인다`() {
        IslandRepository.update(listOf(album(), notification("ntf:a")))
        IslandRepository.select("album")

        assertTrue(IslandRepository.selectAside("album"))

        assertEquals(IslandMode.NOTIFICATION, IslandRepository.current?.mode)
        assertEquals("ntf:a", IslandRepository.current?.key)
    }

    @Test
    fun `앨범 카드 하나뿐이면 옮겨 갈 곳이 없고, 목록이 비면 IDLE 이 된다`() {
        IslandRepository.update(listOf(album()))
        IslandRepository.select("album")

        assertFalse(IslandRepository.selectAside("album"))
        assertEquals(IslandMode.ALBUM, IslandRepository.current?.mode)

        // 서비스의 refreshIsland(): albumActive=false 이고 다른 카드가 없으면 앨범 카드를 넣지 않습니다.
        IslandRepository.update(emptyList())

        assertNull(IslandRepository.current)
        assertEquals(0, IslandRepository.count)
    }

    @Test
    fun `옮길 카드가 없거나 목록에 없는 키면 false`() {
        IslandRepository.update(listOf(notification("ntf:a")))
        assertFalse(IslandRepository.selectAside("album"))

        assertEquals("ntf:a", IslandRepository.current?.key)
    }

    @Test
    fun `닫은 뒤 다시 스와이프하면 앨범 카드를 다시 만날 수 있다`() {
        IslandRepository.update(listOf(music(), album()))
        IslandRepository.select("album")
        IslandRepository.selectAside("album")

        IslandRepository.next()

        assertEquals(IslandMode.ALBUM, IslandRepository.current?.mode)
        assertEquals("album", IslandRepository.current?.key)
    }
}
