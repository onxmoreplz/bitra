package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.core.model.DiaryVolume
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** 메모리에 담는 다이어리 저장소. [today] 가 "오늘"이고 시작일부터 그날까지 쓸 수 있다 (실제 저장소와 같은 규칙). */
class TestDiaryRepository(var today: LocalDate = LocalDate.parse("2026-12-12")) : DiaryRepository {
    val entries = MutableStateFlow<List<DiaryEntry>>(emptyList())

    /** 지금 시각. 기본은 저녁이다. */
    var time: LocalTime = LocalTime.of(21, 0)
    val saved = mutableListOf<Pair<LocalDate, String>>()

    override fun observeEntries(): Flow<List<DiaryEntry>> = entries.map { list ->
        list.filter { it.isActive }.sortedByDescending { it.date }
    }

    override fun observeLatest(limit: Int, query: String, half: DiaryHalf?): Flow<List<DiaryEntry>> =
        observeEntries().map { list ->
            list.filter { it.body.contains(query.trim(), ignoreCase = true) && (half == null || it.date in half) }
                .take(limit)
        }

    override fun observeVolumes(): Flow<List<DiaryVolume>> =
        observeEntries().map { list -> DiaryVolume.of(list.map { it.date }) }

    override fun observe(date: LocalDate): Flow<DiaryEntry?> =
        entries.map { list -> list.firstOrNull { it.date == date && it.isActive } }

    override fun today(): LocalDate = today

    override fun time(): LocalTime = time

    override fun zone(): ZoneId = ZoneOffset.UTC

    override suspend fun save(date: LocalDate, text: String): Boolean {
        if (!DiaryEntry.canEdit(date, today)) return false
        saved += date to text
        val now = Instant.parse("2026-12-12T09:00:00Z")
        val existing = entries.value.firstOrNull { it.date == date }
        val next = existing?.rewritten(text, now) ?: DiaryEntry.create(date, text, now)
        entries.value = entries.value.filterNot { it.date == date } + next
        return true
    }
}
