package com.example.foldisland

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 상용구·빠른 메모의 저장·정렬·정규화 규칙 테스트. */
class SnippetStoreTest {

    // ------------------------------------------------------------ 정규화

    @Test
    fun `제목은 연속 공백을 한 칸으로 접고 앞뒤를 지운다`() {
        assertEquals("회의 일정", SnippetRules.normalizeTitle("  회의   일정  "))
        assertEquals("한 줄 제목", SnippetRules.normalizeTitle("\n 한 줄\t제목 \n"))
    }

    @Test
    fun `제목은 최대 길이에서 자른다`() {
        val long = "가".repeat(50)
        assertEquals(SnippetRules.MAX_TITLE, SnippetRules.normalizeTitle(long).length)
    }

    @Test
    fun `본문은 줄바꿈을 살리고 앞뒤 공백만 지운다`() {
        assertEquals(
            "첫 줄\n둘째 줄",
            SnippetRules.normalizeBody("\r\n첫 줄\r\n둘째 줄\r\n"),
        )
    }

    @Test
    fun `메모는 500자까지만 저장한다`() {
        val long = "가".repeat(700)
        assertEquals(500, SnippetRules.normalizeMemo(long).length)
    }

    @Test
    fun `제목이 비면 본문 첫 줄이 제목이 된다`() {
        assertEquals("안녕하세요", SnippetRules.titleFor("  ", "안녕하세요\n좋은 하루"))
        assertEquals("지정한 제목", SnippetRules.titleFor(" 지정한 제목 ", "안녕하세요"))
    }

    // ------------------------------------------------------------ 상용구 저장

    @Test
    fun `새 상용구는 뒤에 추가된다`() {
        val list = SnippetRules.upsertSnippet(
            list = emptyList(),
            id = null,
            newId = "a",
            title = "인사",
            body = "안녕하세요",
            now = 10L,
        )
        assertEquals(1, list.size)
        assertEquals("a", list[0].id)
        assertEquals("인사", list[0].title)
        assertEquals(10L, list[0].updatedAt)
    }

    @Test
    fun `같은 제목을 다시 추가하면 새로 쌓지 않고 그 항목을 고친다`() {
        val first = SnippetRules.upsertSnippet(emptyList(), null, "a", "인사", "안녕하세요", 1L)
        val second = SnippetRules.upsertSnippet(first, null, "b", "인사", "좋은 아침입니다", 2L)
        assertEquals(1, second.size)
        assertEquals("a", second[0].id)
        assertEquals("좋은 아침입니다", second[0].body)
        assertEquals(2L, second[0].updatedAt)
    }

    @Test
    fun `id로 수정하면 제목도 바뀌고 순서는 그대로다`() {
        val list = listOf(
            Snippet("a", "인사", "안녕하세요", 1L),
            Snippet("b", "감사", "고맙습니다", 1L),
        )
        val updated = SnippetRules.upsertSnippet(list, "b", "c", "감사 인사", "정말 감사합니다", 5L)
        assertEquals(2, updated.size)
        assertEquals(listOf("a", "b"), updated.map { it.id })
        assertEquals("감사 인사", updated[1].title)
    }

    @Test
    fun `본문이 빈 상용구는 저장하지 않는다`() {
        val list = listOf(Snippet("a", "인사", "안녕하세요", 1L))
        assertEquals(list, SnippetRules.upsertSnippet(list, null, "b", "새 제목", "   ", 2L))
    }

    @Test
    fun `상용구 최대 개수를 넘기면 더 받지 않는다`() {
        val full = (1..SnippetRules.MAX_SNIPPETS).map { Snippet("id$it", "제목$it", "본문$it", 0L) }
        val result = SnippetRules.upsertSnippet(full, null, "extra", "새 제목", "새 본문", 9L)
        assertEquals(SnippetRules.MAX_SNIPPETS, result.size)
        assertNull(result.firstOrNull { it.id == "extra" })
    }

    @Test
    fun `상용구를 지운다`() {
        val list = listOf(
            Snippet("a", "인사", "안녕하세요", 1L),
            Snippet("b", "감사", "고맙습니다", 1L),
        )
        assertEquals(listOf("b"), SnippetRules.removeById(list, "a").map { it.id })
    }

    // ------------------------------------------------------------ 메모 저장·정렬

    @Test
    fun `새 메모는 최근 것이 위로 온다`() {
        var list = SnippetRules.upsertMemo(emptyList(), null, "m1", "첫 메모", 10L)
        list = SnippetRules.upsertMemo(list, null, "m2", "둘째 메모", 20L)
        assertEquals(listOf("m2", "m1"), list.map { it.id })
    }

    @Test
    fun `메모를 고치면 내용이 바뀌고 맨 위로 올라간다`() {
        var list = SnippetRules.upsertMemo(emptyList(), null, "m1", "첫 메모", 10L)
        list = SnippetRules.upsertMemo(list, null, "m2", "둘째 메모", 20L)
        list = SnippetRules.upsertMemo(list, "m1", "x", "첫 메모 수정", 30L)
        assertEquals(2, list.size)
        assertEquals("m1", list[0].id)
        assertEquals("첫 메모 수정", list[0].text)
        assertEquals(10L, list[0].createdAt)
        assertEquals(30L, list[0].updatedAt)
    }

    @Test
    fun `빈 메모는 저장하지 않는다`() {
        val list = SnippetRules.upsertMemo(emptyList(), null, "m1", "첫 메모", 10L)
        assertEquals(list, SnippetRules.upsertMemo(list, null, "m2", "  \n ", 20L))
    }

    @Test
    fun `메모가 최대 개수를 넘으면 가장 오래된 것부터 밀려난다`() {
        var list = emptyList<QuickMemo>()
        repeat(SnippetRules.MAX_MEMOS + 5) { index ->
            list = SnippetRules.upsertMemo(list, null, "m$index", "메모 $index", index.toLong())
        }
        assertEquals(SnippetRules.MAX_MEMOS, list.size)
        assertNull(list.firstOrNull { it.id == "m0" })
        assertNotNull(list.firstOrNull { it.id == "m${SnippetRules.MAX_MEMOS + 4}" })
    }

    @Test
    fun `같은 시각의 메모는 id 순서로 안정 정렬된다`() {
        val list = listOf(
            QuickMemo("b", "B", 10L, 10L),
            QuickMemo("a", "A", 10L, 10L),
            QuickMemo("c", "C", 10L, 10L),
        )
        assertEquals(listOf("a", "b", "c"), SnippetRules.sortMemos(list).map { it.id })
    }

    @Test
    fun `메모를 지운다`() {
        val list = listOf(
            QuickMemo("m1", "첫 메모", 10L, 10L),
            QuickMemo("m2", "둘째 메모", 20L, 20L),
        )
        assertEquals(listOf("m2"), SnippetRules.removeMemoById(list, "m1").map { it.id })
    }

    // ------------------------------------------------------------ 저장 형식

    @Test
    fun `상용구는 탭과 줄바꿈이 있어도 그대로 다시 읽힌다`() {
        val list = listOf(
            Snippet("a", "제목", "첫 줄\n둘째 줄\t탭\\역슬래시", 123L),
            Snippet("b", "감사", "고맙습니다", 456L),
        )
        val decoded = SnippetCodec.decodeSnippets(SnippetCodec.encodeSnippets(list))
        assertEquals(list, decoded)
    }

    @Test
    fun `메모도 탭과 줄바꿈이 있어도 그대로 다시 읽힌다`() {
        val list = listOf(
            QuickMemo("m1", "장보기\t우유\n계란", 10L, 20L),
        )
        val decoded = SnippetCodec.decodeMemos(SnippetCodec.encodeMemos(list))
        assertEquals(list, decoded)
    }

    @Test
    fun `저장 형식이 깨진 줄은 건너뛴다`() {
        val raw = buildString {
            append("a\t10\t제목\t본문\n")
            append("broken line\n")
            append("\t10\t제목\t본문\n")
            append("b\t20\t제목2\t   \n")
            append("c\t30\t제목3\t본문3")
        }
        val decoded = SnippetCodec.decodeSnippets(raw)
        assertEquals(listOf("a", "c"), decoded.map { it.id })
    }

    @Test
    fun `빈 문자열은 빈 목록으로 읽힌다`() {
        assertTrue(SnippetCodec.decodeSnippets("").isEmpty())
        assertTrue(SnippetCodec.decodeMemos("").isEmpty())
    }

    @Test
    fun `읽을 때도 제목과 본문을 정규화한다`() {
        val raw = "a\t10\t  제목   입니다  \t\\n\\n본문  \\n\\n"
        val decoded = SnippetCodec.decodeSnippets(raw)
        assertEquals(1, decoded.size)
        assertEquals("제목 입니다", decoded[0].title)
        assertEquals("본문", decoded[0].body)
    }

    // ------------------------------------------------------------ 기본 예시

    @Test
    fun `기본 예시 상용구는 세 개이고 모두 본문이 있다`() {
        val seeds = SnippetRules.seedSnippets(7L)
        assertEquals(3, seeds.size)
        assertTrue(seeds.all { it.body.isNotBlank() })
        assertTrue(seeds.all { it.title.isNotBlank() })
        assertEquals(3, seeds.map { it.id }.distinct().size)
    }
}
