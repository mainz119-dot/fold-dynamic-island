package com.example.foldisland

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/** 상용구 한 개. 아일랜드에서 한 번 탭하면 [body] 가 클립보드로 복사됩니다. */
data class Snippet(
    val id: String,
    val title: String,
    val body: String,
    val updatedAt: Long = 0L,
)

/** 빠른 메모 한 줄. 아일랜드·설정 앱에서 적고, 복사하거나 지웁니다. */
data class QuickMemo(
    val id: String,
    val text: String,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/**
 * 상용구·메모의 순수 규칙(안드로이드에 기대지 않음).
 *
 * - 제목·본문·메모를 같은 규칙으로 다듬어(정규화) 저장합니다.
 * - 메모는 최근에 손댄 것이 위로 오도록 정렬합니다.
 * - 같은 제목의 상용구를 다시 추가하면 새로 쌓지 않고 그 항목을 고칩니다.
 *   (실수로 같은 인사말을 여러 개 만들지 않도록)
 */
object SnippetRules {

    const val MAX_SNIPPETS = 30
    const val MAX_MEMOS = 50
    const val MAX_TITLE = 30
    const val MAX_BODY = 2000
    private const val MAX_MEMO = 500

    private val whitespace = Regex("\\s+")

    /** 제목: 줄바꿈·연속 공백을 한 칸으로 접고, 앞뒤 공백을 지웁니다. */
    fun normalizeTitle(raw: String): String =
        raw.replace(whitespace, " ").trim().take(MAX_TITLE)

    /** 본문: 줄바꿈은 살리고(\r\n → \n), 앞뒤 공백만 지웁니다. */
    fun normalizeBody(raw: String): String =
        raw.replace("\r\n", "\n").replace('\r', '\n').trim().take(MAX_BODY)

    /** 메모: 본문과 같은 규칙에 길이만 짧게 제한합니다. */
    fun normalizeMemo(raw: String): String = normalizeBody(raw).take(MAX_MEMO).trim()

    /** 제목이 비어 있으면 본문 첫 줄로 대신합니다. (제목 없이 저장해도 목록에서 구분되게) */
    fun titleFor(title: String, body: String): String {
        val cleaned = normalizeTitle(title)
        if (cleaned.isNotEmpty()) return cleaned
        val firstLine = normalizeBody(body).lineSequence().firstOrNull().orEmpty()
        return normalizeTitle(firstLine)
    }

    /** 메모 정렬: 최근 수정 → 최근 작성 → id 순. (같은 시각이어도 순서가 흔들리지 않게) */
    fun sortMemos(list: List<QuickMemo>): List<QuickMemo> =
        list.sortedWith(
            compareByDescending<QuickMemo> { it.updatedAt }
                .thenByDescending { it.createdAt }
                .thenBy { it.id },
        )

    /**
     * 상용구를 추가(id == null)하거나 수정합니다.
     *
     * - 본문이 비면 아무 것도 바꾸지 않습니다.
     * - 제목이 비면 본문 첫 줄을 제목으로 씁니다.
     * - 같은 제목(대소문자 무시)이 이미 있으면 그 항목을 고칩니다.
     * - [MAX_SNIPPETS] 를 넘기면 새 항목은 받지 않습니다.
     */
    fun upsertSnippet(
        list: List<Snippet>,
        id: String?,
        newId: String,
        title: String,
        body: String,
        now: Long,
    ): List<Snippet> {
        val text = normalizeBody(body)
        if (text.isEmpty()) return list
        val name = titleFor(title, text)
        val sameTitle = list.firstOrNull { it.title.equals(name, ignoreCase = true) }
        val targetId = id ?: sameTitle?.id ?: newId
        val exists = list.any { it.id == targetId }
        if (!exists && list.size >= MAX_SNIPPETS) return list
        val updated = Snippet(id = targetId, title = name, body = text, updatedAt = now)
        return if (exists) {
            list.map { if (it.id == targetId) updated else it }
        } else {
            list + updated
        }
    }

    /**
     * 메모를 추가(id == null)하거나 수정합니다. 내용이 비면 아무 것도 바꾸지 않습니다.
     * 새 메모는 [MAX_MEMOS] 를 넘기면 가장 오래된 것부터 밀어냅니다.
     */
    fun upsertMemo(
        list: List<QuickMemo>,
        id: String?,
        newId: String,
        text: String,
        now: Long,
    ): List<QuickMemo> {
        val cleaned = normalizeMemo(text)
        if (cleaned.isEmpty()) return list
        val existing = id?.let { target -> list.firstOrNull { it.id == target } }
        if (existing != null) {
            return sortMemos(
                list.map {
                    if (it.id == existing.id) {
                        it.copy(text = cleaned, updatedAt = now)
                    } else {
                        it
                    }
                },
            )
        }
        val added = QuickMemo(id = newId, text = cleaned, createdAt = now, updatedAt = now)
        return sortMemos(list + added).take(MAX_MEMOS)
    }

    fun removeById(list: List<Snippet>, id: String): List<Snippet> = list.filterNot { it.id == id }

    fun removeMemoById(list: List<QuickMemo>, id: String): List<QuickMemo> =
        list.filterNot { it.id == id }

    /**
     * 처음 켰을 때 넣어 두는 예시 상용구.
     * 주소·회사명처럼 확인되지 않은 정보는 넣지 않고, 누구에게나 쓸 수 있는 문장만 둡니다.
     */
    fun seedSnippets(now: Long = 0L): List<Snippet> = listOf(
        Snippet(
            id = "seed-greeting",
            title = "인사말",
            body = "안녕하세요. 잘 지내시죠? 연락드릴 일이 있어 메시지 드렸어요.",
            updatedAt = now,
        ),
        Snippet(
            id = "seed-thanks",
            title = "감사 인사",
            body = "확인했습니다. 감사합니다. 좋은 하루 보내세요!",
            updatedAt = now,
        ),
        Snippet(
            id = "seed-away",
            title = "자리 비움",
            body = "지금 자리를 비우고 있어요. 확인하는 대로 연락드릴게요.",
            updatedAt = now,
        ),
    )
}

/**
 * 상용구·메모를 앱 안(SharedPreferences)에 남기는 형식.
 *
 * 제목·본문에 탭·줄바꿈이 들어가도 한 줄씩 안전하게 읽히도록 직접 인코딩합니다.
 * (`org.json` 은 단위 테스트 JVM 에서 쓸 수 없어, 테스트 가능한 순수 코덱으로 둡니다.)
 */
object SnippetCodec {

    private const val FIELDS = 4

    fun encodeSnippets(list: List<Snippet>): String =
        list.joinToString("\n") { snippet ->
            listOf(
                snippet.id,
                snippet.updatedAt.toString(),
                snippet.title,
                snippet.body,
            ).joinToString("\t") { escape(it) }
        }

    fun decodeSnippets(raw: String): List<Snippet> =
        raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < FIELDS) return@mapNotNull null
                val id = unescape(parts[0])
                if (id.isBlank()) return@mapNotNull null
                val at = parts[1].toLongOrNull() ?: 0L
                val title = SnippetRules.normalizeTitle(unescape(parts[2]))
                val body = SnippetRules.normalizeBody(unescape(parts[3]))
                if (body.isEmpty()) null else Snippet(id, title, body, at)
            }
            .distinctBy { it.id }
            .toList()

    fun encodeMemos(list: List<QuickMemo>): String =
        list.joinToString("\n") { memo ->
            listOf(
                memo.id,
                memo.createdAt.toString(),
                memo.updatedAt.toString(),
                memo.text,
            ).joinToString("\t") { escape(it) }
        }

    fun decodeMemos(raw: String): List<QuickMemo> =
        SnippetRules.sortMemos(
            raw.lineSequence()
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    if (parts.size < FIELDS) return@mapNotNull null
                    val id = unescape(parts[0])
                    if (id.isBlank()) return@mapNotNull null
                    val createdAt = parts[1].toLongOrNull() ?: 0L
                    val updatedAt = parts[2].toLongOrNull() ?: createdAt
                    val text = SnippetRules.normalizeMemo(unescape(parts[3]))
                    if (text.isEmpty()) null else QuickMemo(id, text, createdAt, updatedAt)
                }
                .distinctBy { it.id }
                .toList(),
        )

    private fun escape(value: String): String {
        val out = StringBuilder(value.length + 8)
        value.forEach { ch ->
            when (ch) {
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\t' -> out.append("\\t")
                '\r' -> Unit
                else -> out.append(ch)
            }
        }
        return out.toString()
    }

    private fun unescape(value: String): String {
        val out = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val ch = value[index]
            if (ch == '\\' && index + 1 < value.length) {
                when (val next = value[index + 1]) {
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    '\\' -> out.append('\\')
                    else -> out.append(next)
                }
                index += 2
                continue
            }
            out.append(ch)
            index++
        }
        return out.toString()
    }
}

/**
 * 상용구·빠른 메모 저장소.
 *
 * - `snippets` / `memos` StateFlow 가 바뀌면 오버레이와 설정 앱이 바로 다시 그립니다.
 * - 처음 한 번만 예시 상용구를 채우고, 사용자가 모두 지운 뒤에는 다시 채우지 않습니다.
 */
object SnippetStore {

    private const val PREFS = "fold_island_snippets"
    private const val KEY_SNIPPETS = "snippets"
    private const val KEY_MEMOS = "memos"
    private const val KEY_SEEDED = "seeded"

    private var prefs: SharedPreferences? = null

    private val _snippets = MutableStateFlow<List<Snippet>>(emptyList())
    val snippets: StateFlow<List<Snippet>> = _snippets.asStateFlow()

    private val _memos = MutableStateFlow<List<QuickMemo>>(emptyList())
    val memos: StateFlow<List<QuickMemo>> = _memos.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p

        var list = SnippetCodec.decodeSnippets(p.getString(KEY_SNIPPETS, "").orEmpty())
        if (!p.getBoolean(KEY_SEEDED, false)) {
            if (list.isEmpty()) list = SnippetRules.seedSnippets(System.currentTimeMillis())
            p.edit()
                .putString(KEY_SNIPPETS, SnippetCodec.encodeSnippets(list))
                .putBoolean(KEY_SEEDED, true)
                .apply()
        }
        _snippets.value = list
        _memos.value = SnippetCodec.decodeMemos(p.getString(KEY_MEMOS, "").orEmpty())
    }

    fun snippet(id: String?): Snippet? = _snippets.value.firstOrNull { it.id == id }

    fun memo(id: String?): QuickMemo? = _memos.value.firstOrNull { it.id == id }

    /** 상용구 추가. 같은 제목이 있으면 그 항목을 고칩니다. */
    fun addSnippet(title: String, body: String) {
        saveSnippets(
            SnippetRules.upsertSnippet(
                list = _snippets.value,
                id = null,
                newId = newId(),
                title = title,
                body = body,
                now = System.currentTimeMillis(),
            ),
        )
    }

    fun updateSnippet(id: String, title: String, body: String) {
        saveSnippets(
            SnippetRules.upsertSnippet(
                list = _snippets.value,
                id = id,
                newId = newId(),
                title = title,
                body = body,
                now = System.currentTimeMillis(),
            ),
        )
    }

    fun removeSnippet(id: String) {
        saveSnippets(SnippetRules.removeById(_snippets.value, id))
    }

    fun addMemo(text: String): String {
        val id = newId()
        saveMemos(
            SnippetRules.upsertMemo(
                list = _memos.value,
                id = null,
                newId = id,
                text = text,
                now = System.currentTimeMillis(),
            ),
        )
        return id
    }

    fun updateMemo(id: String, text: String) {
        saveMemos(
            SnippetRules.upsertMemo(
                list = _memos.value,
                id = id,
                newId = newId(),
                text = text,
                now = System.currentTimeMillis(),
            ),
        )
    }

    fun removeMemo(id: String) {
        saveMemos(SnippetRules.removeMemoById(_memos.value, id))
    }

    private fun saveSnippets(list: List<Snippet>) {
        _snippets.value = list
        prefs?.edit()?.putString(KEY_SNIPPETS, SnippetCodec.encodeSnippets(list))?.apply()
    }

    private fun saveMemos(list: List<QuickMemo>) {
        _memos.value = list
        prefs?.edit()?.putString(KEY_MEMOS, SnippetCodec.encodeMemos(list))?.apply()
    }

    private fun newId(): String = UUID.randomUUID().toString()
}
