package com.habittracker.bitra.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * 하루 한 편의 다이어리 (2026-12-12).
 *
 * id 는 날짜(`2026-12-11`)다. 두 기기에서 같은 날 쓴 글이 둘로 갈라지지 않고 한 편으로 합쳐지게 하려는 것이다
 * (병합은 늦게 고친 쪽이 이긴다 — `SyncMerger`). 글을 모두 지우면 물리 삭제하지 않고 [deletedAt] 을 찍는다 (ARCH-05 와 같은 이유).
 * 쓸 수 있는 날은 [FIRST_DATE](다이어리 표지의 해 첫날)부터 오늘까지다. 오지 않은 날은 쓰지 못한다 ([canEdit]).
 */
data class DiaryEntry(
    val date: LocalDate,
    val body: String,
    val createdAt: Instant,
    val updatedAt: Instant = createdAt,
    val deletedAt: Instant? = null,
) : Syncable {
    override val syncId: String get() = idFor(date)
    override val syncUpdatedAt: Instant get() = updatedAt
    val isActive: Boolean get() = deletedAt == null

    /** 이 글을 [now] 에 [text] 로 고친 사본. 비면 지운 글이 되고, 지운 글에 다시 쓰면 되살아난다. */
    fun rewritten(text: String, now: Instant): DiaryEntry {
        val clean = normalize(text)
        return copy(body = clean, updatedAt = now, deletedAt = if (clean.isEmpty()) now else null)
    }

    companion object {
        /** 한 편의 최대 글자 수. 서버 보안 규칙(`firebase/firestore.rules`)도 같은 값을 쓴다. */
        const val MAX_LENGTH = 5000

        fun idFor(date: LocalDate): String = date.toString()

        fun dateOf(id: String): LocalDate? = runCatching { LocalDate.parse(id) }.getOrNull()

        /** 다이어리가 시작하는 날. 첫 권이 2026년이라 2026-01-01 부터 보고 쓴다 (2026-12-21). */
        val FIRST_DATE: LocalDate = LocalDate.of(2026, 1, 1)

        /** [FIRST_DATE] 부터 오늘까지의 날에 쓰고 고칠 수 있다. 아직 오지 않은 날과 그 이전은 쓰지 못한다. */
        fun canEdit(date: LocalDate, today: LocalDate): Boolean = date >= FIRST_DATE && date <= today

        /**
         * [time] 에 잠들기 전 일기를 쓰는 사람에게 "오늘"인 날. 자정을 넘긴 새벽([NIGHT_ENDS] 전)은 아직 어제의 밤이다.
         */
        fun nightDay(today: LocalDate, time: LocalTime): LocalDate =
            if (time < NIGHT_ENDS) today.minusDays(1) else today

        /** 지금 쓰는 다이어리의 해. 새해 첫날도 새벽 4시까지는 지난해의 밤이라 지난해 권에 쓴다 (2026-12-25). */
        fun bookYear(today: LocalDate, time: LocalTime): Int =
            nightDay(today, time).year.coerceAtLeast(FIRST_DATE.year)

        /** 밤이 끝나는 시각. */
        val NIGHT_ENDS: LocalTime = LocalTime.of(4, 0)

        /** 저장할 글: 줄 끝 공백과 끝의 빈 줄을 지우고 [MAX_LENGTH] 자로 자른다 (이모지를 반만 남기지 않는다). */
        fun normalize(text: String): String = clip(text.lines().joinToString("\n") { it.trimEnd() }.trimEnd())

        /** 입력 중인 글을 [MAX_LENGTH] 자로 자른다. */
        fun clip(text: String): String {
            if (text.length <= MAX_LENGTH) return text
            val end = if (text[MAX_LENGTH - 1].isHighSurrogate()) MAX_LENGTH - 1 else MAX_LENGTH
            return text.substring(0, end)
        }

        /** 처음 쓰는 글. */
        fun create(date: LocalDate, text: String, now: Instant): DiaryEntry =
            DiaryEntry(date = date, body = "", createdAt = now, updatedAt = now, deletedAt = now).rewritten(text, now)
    }
}
