package com.habittracker.bitra.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** 하루 한 편의 다이어리. id 는 날짜 문자열이다 (DiaryEntry). 삭제는 소프트 삭제다. */
@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    val body: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)
