package com.habittracker.bitra.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 달력의 일정이던 표. 달력은 2026-12-29 에 없앴고 이제 아무도 읽거나 쓰지 않는다.
 * 표를 지우려면 DB 버전을 올려야 해서, 이미 설치한 기기의 DB 가 그대로 열리도록 구조만 남긴다.
 */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    @ColumnInfo(name = "minute_of_day") val minuteOfDay: Int?,
    val title: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(defaultValue = "EVENT") val kind: String,
    @ColumnInfo(defaultValue = "0") val yearly: Boolean,
    @ColumnInfo(defaultValue = "NONE") val reminder: String,
    @ColumnInfo(name = "more_days", defaultValue = "0") val moreDays: Long,
    @ColumnInfo(name = "end_minute_of_day") val endMinuteOfDay: Int?,
)
