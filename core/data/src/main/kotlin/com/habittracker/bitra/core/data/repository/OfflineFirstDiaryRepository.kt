package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.DiaryVolume
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

internal class OfflineFirstDiaryRepository @Inject constructor(
    private val diaryDao: DiaryDao,
    private val timeSource: TimeSource,
    private val outbox: SyncOutbox,
) : DiaryRepository {

    override fun observeEntries(): Flow<List<DiaryEntry>> =
        timeSource.recheck(diaryDao.observeActive()).map { entries -> entries.map { it.asModel() } }

    override fun observeLatest(limit: Int, query: String, year: Int?): Flow<List<DiaryEntry>> {
        val from = if (year == null) Long.MIN_VALUE else LocalDate.ofYearDay(year, 1).toEpochDay()
        val to = if (year == null) Long.MAX_VALUE else LocalDate.ofYearDay(year + 1, 1).toEpochDay() - 1
        return diaryDao.observeLatest(limit, containing(query), from, to)
            .map { entries -> entries.map { it.asModel() } }
    }

    override fun observeVolumes(): Flow<List<DiaryVolume>> =
        timeSource.recheck(diaryDao.observeWrittenDays())
            .map { days -> DiaryVolume.of(days.map(LocalDate::ofEpochDay)) }

    override fun observe(date: LocalDate): Flow<DiaryEntry?> =
        diaryDao.observeActiveById(DiaryEntry.idFor(date)).map { it?.asModel() }

    override fun today(): LocalDate = timeSource.today()

    override fun time(): LocalTime = timeSource.now().atZone(timeSource.zone()).toLocalTime()

    override fun zone(): ZoneId = timeSource.zone()

    override suspend fun save(date: LocalDate, text: String): Boolean {
        val next = nextVersion(date, text) ?: return false
        diaryDao.upsert(next.asEntity())
        outbox.record(SyncKind.DIARY, next.syncId, next.updatedAt)
        return true
    }

    /** [query] 가 들어 있는 글을 찾는 LIKE 무늬. 글에 쓴 `%` 와 `_` 는 글자 그대로 찾는다. */
    private fun containing(query: String): String =
        "%" + query.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"

    /** 저장할 새 버전. 쓸 수 없는 날이거나 바뀐 게 없으면 null. */
    private suspend fun nextVersion(date: LocalDate, text: String): DiaryEntry? {
        if (!DiaryEntry.canEdit(date, timeSource.today())) return null
        val existing = diaryDao.get(DiaryEntry.idFor(date))?.asModel()
        return when {
            existing == null -> DiaryEntry.create(date, text, timeSource.now()).takeIf { it.isActive }
            existing.body == DiaryEntry.normalize(text) -> null
            else -> existing.rewritten(text, timeSource.after(existing.updatedAt))
        }
    }
}
