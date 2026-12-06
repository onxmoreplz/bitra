package com.habittracker.bitra.core.database.model

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import java.time.Instant
import java.time.LocalDate

fun HabitEntity.asModel(): Habit = Habit(
    id = id,
    title = title,
    subtitle = subtitle,
    startDate = LocalDate.ofEpochDay(startEpochDay),
    beadStyle = BeadStyle.fromStored(beadStyle),
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    deletedAt = deletedAt?.let(Instant::ofEpochMilli),
    jarSize = JarSize.fromBeads(jarCapacity),
    dailyLimit = dailyLimit,
    sealedAtBeads = sealedAtBeads,
)

fun Habit.asEntity(): HabitEntity = HabitEntity(
    id = id,
    title = title,
    subtitle = subtitle,
    startEpochDay = startDate.toEpochDay(),
    beadStyle = beadStyle.name,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    deletedAt = deletedAt?.toEpochMilli(),
    jarCapacity = jarSize.beads,
    dailyLimit = dailyLimit,
    sealedAtBeads = sealedAtBeads,
)

fun BeadDropEntity.asModel(): BeadDrop = BeadDrop(
    id = id,
    habitId = habitId,
    droppedAt = Instant.ofEpochMilli(droppedAt),
    restingPosition = restingPositionOrNull(),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    deletedAt = deletedAt?.let(Instant::ofEpochMilli),
    note = note,
)

fun BeadDrop.asEntity(): BeadDropEntity = BeadDropEntity(
    id = id,
    habitId = habitId,
    droppedAt = droppedAt.toEpochMilli(),
    restX = restingPosition?.x,
    restY = restingPosition?.y,
    restZ = restingPosition?.z,
    updatedAt = updatedAt.toEpochMilli(),
    deletedAt = deletedAt?.toEpochMilli(),
    note = note,
)

/** 세 좌표가 모두 있어야 위치로 본다. 일부만 있는 행은 정지 전 기록으로 취급한다. */
private fun BeadDropEntity.restingPositionOrNull(): BeadPosition? =
    if (restX != null && restY != null && restZ != null) BeadPosition(restX, restY, restZ) else null
