package com.habittracker.bitra.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.habittracker.bitra.core.database.model.DiaryEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {

    /** 지운 글을 뺀 모든 글, 최근 날짜부터. */
    @Query("SELECT * FROM diary_entries WHERE deleted_at IS NULL ORDER BY date_epoch_day DESC")
    fun observeActive(): Flow<List<DiaryEntryEntity>>

    /** 지운 글을 뺀, 글을 쓴 날들. 본문을 읽지 않아 해마다 몇 편인지 셀 때 가볍다. */
    @Query("SELECT date_epoch_day FROM diary_entries WHERE deleted_at IS NULL")
    fun observeWrittenDays(): Flow<List<Long>>

    /**
     * 지운 글을 뺀 [fromDay]~[toDay](epoch day, 양 끝 포함)의 최근 글 가운데 본문이 [pattern](LIKE, 이스케이프는 역슬래시)에
     * 맞는 [limit] 편. 모두 보려면 "%".
     */
    @Query(
        "SELECT * FROM diary_entries WHERE deleted_at IS NULL AND body LIKE :pattern ESCAPE '\\' " +
            "AND date_epoch_day BETWEEN :fromDay AND :toDay " +
            "ORDER BY date_epoch_day DESC LIMIT :limit",
    )
    fun observeLatest(limit: Int, pattern: String, fromDay: Long, toDay: Long): Flow<List<DiaryEntryEntity>>

    /** 그날의 글 (지운 글도 돌려준다: 다시 쓰면 같은 행을 되살린다). */
    @Query("SELECT * FROM diary_entries WHERE id = :id")
    suspend fun get(id: String): DiaryEntryEntity?

    @Query("SELECT * FROM diary_entries WHERE id = :id AND deleted_at IS NULL")
    fun observeActiveById(id: String): Flow<DiaryEntryEntity?>

    @Query("SELECT * FROM diary_entries WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<DiaryEntryEntity>

    /** 동기화용: 삭제된 글까지 전부. */
    @Query("SELECT * FROM diary_entries")
    suspend fun getAll(): List<DiaryEntryEntity>

    @Upsert
    suspend fun upsert(entry: DiaryEntryEntity)

    @Upsert
    suspend fun upsertAll(entries: List<DiaryEntryEntity>)
}
