package com.habittracker.bitra.core.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** 달력의 일정. [minuteOfDay] 는 자정부터 센 분이고, 하루 종일이면 NULL 이다. 삭제는 소프트 삭제다. */
@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "date_epoch_day") val dateEpochDay: Long,
    @ColumnInfo(name = "minute_of_day") val minuteOfDay: Int?,
    val title: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
    @ColumnInfo(defaultValue = "EVENT") val kind: String = ScheduleKind.EVENT.name,
    @ColumnInfo(defaultValue = "0") val yearly: Boolean = false,
    @ColumnInfo(defaultValue = "NONE") val reminder: String = ScheduleReminder.NONE.name,
)

fun ScheduleEntity.asModel(): Schedule = Schedule(
    id = id,
    date = LocalDate.ofEpochDay(dateEpochDay),
    time = minuteOfDay?.let { LocalTime.of(it / MINUTES_PER_HOUR, it % MINUTES_PER_HOUR) },
    title = title,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    deletedAt = deletedAt?.let(Instant::ofEpochMilli),
    kind = ScheduleKind.fromStored(kind),
    yearly = yearly,
    reminder = ScheduleReminder.fromStored(reminder),
)

fun Schedule.asEntity(): ScheduleEntity = ScheduleEntity(
    id = id,
    dateEpochDay = date.toEpochDay(),
    minuteOfDay = time?.let { it.hour * MINUTES_PER_HOUR + it.minute },
    title = title,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    deletedAt = deletedAt?.toEpochMilli(),
    kind = kind.name,
    yearly = yearly,
    reminder = reminder.name,
)

private const val MINUTES_PER_HOUR = 60
