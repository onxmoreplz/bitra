package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.DiaryDao
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.DiaryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject

internal class OfflineFirstDiaryRepository @Inject constructor(
    private val diaryDao: DiaryDao,
    private val timeSource: TimeSource,
    private val outbox: SyncOutbox,
) : DiaryRepository {

    override fun observeEntries(): Flow<List<DiaryEntry>> =
        diaryDao.observeActive().map { entries -> entries.map { it.asModel() } }

    override fun observeLatest(limit: Int): Flow<List<DiaryEntry>> =
        diaryDao.observeLatest(limit).map { entries -> entries.map { it.asModel() } }

    override fun observe(date: LocalDate): Flow<DiaryEntry?> =
        diaryDao.observeActiveById(DiaryEntry.idFor(date)).map { it?.asModel() }

    override fun today(): LocalDate = timeSource.today()

    override suspend fun save(date: LocalDate, text: String): Boolean {
        val next = nextVersion(date, text) ?: return false
        diaryDao.upsert(next.asEntity())
        outbox.record(SyncKind.DIARY, next.syncId, next.updatedAt)
        return true
    }

    /** 저장할 새 버전. 오늘이 아니거나 바뀐 게 없으면 null. */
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
