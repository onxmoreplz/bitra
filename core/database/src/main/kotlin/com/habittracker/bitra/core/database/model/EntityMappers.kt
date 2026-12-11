package com.habittracker.bitra.core.database.model

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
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
    // 옛 기록의 null(제한 없음)은 읽을 때 기본값으로 본다 (2026-12-09)
    dailyLimit = dailyLimit ?: DailyLimits.FALLBACK,
    sealedAtBeads = sealedAtBeads,
    sharedJarId = sharedJarId,
    sharedOwnerUid = sharedOwnerUid,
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
    sharedJarId = sharedJarId,
    sharedOwnerUid = sharedOwnerUid,
)

fun BeadDropEntity.asModel(): BeadDrop = BeadDrop(
    id = id,
    habitId = habitId,
    droppedAt = Instant.ofEpochMilli(droppedAt),
    restingPosition = restingPositionOrNull(),
    updatedAt = Instant.ofEpochMilli(updatedAt),
    deletedAt = deletedAt?.let(Instant::ofEpochMilli),
    note = note,
    ownerUid = ownerUid,
    receivedAt = receivedAt?.let(Instant::ofEpochMilli),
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
    ownerUid = ownerUid,
    receivedAt = receivedAt?.toEpochMilli(),
)

fun JarMemberEntity.asModel(): JarMember = JarMember(
    jarId = jarId,
    uid = uid,
    displayName = displayName,
    // 모르는 색(뒤 버전에서 색이 늘어난 경우)은 흰색으로 읽는다
    color = BeadColor.entries.firstOrNull { it.name == color } ?: BeadColor.WHITE,
    joinedAt = Instant.ofEpochMilli(joinedAt),
    leftAt = leftAt?.let(Instant::ofEpochMilli),
    accountDeleted = accountDeleted,
)

fun JarMember.asEntity(): JarMemberEntity = JarMemberEntity(
    jarId = jarId,
    uid = uid,
    displayName = displayName,
    color = color.name,
    joinedAt = joinedAt.toEpochMilli(),
    leftAt = leftAt?.toEpochMilli(),
    accountDeleted = accountDeleted,
)

/** 세 좌표가 모두 있어야 위치로 본다. 일부만 있는 행은 정지 전 기록으로 취급한다. */
private fun BeadDropEntity.restingPositionOrNull(): BeadPosition? =
    if (restX != null && restY != null && restZ != null) BeadPosition(restX, restY, restZ) else null

fun DiaryEntryEntity.asModel(): DiaryEntry = DiaryEntry(
    date = LocalDate.ofEpochDay(dateEpochDay),
        body = body,
        createdAt = Instant.ofEpochMilli(createdAt),
        updatedAt = Instant.ofEpochMilli(updatedAt),
        deletedAt = deletedAt?.let(Instant::ofEpochMilli),
    )

fun DiaryEntry.asEntity(): DiaryEntryEntity = DiaryEntryEntity(
    id = syncId,
    dateEpochDay = date.toEpochDay(),
    body = body,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    deletedAt = deletedAt?.toEpochMilli(),
)
