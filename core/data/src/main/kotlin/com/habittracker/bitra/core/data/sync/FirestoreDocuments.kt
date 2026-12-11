package com.habittracker.bitra.core.data.sync

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import java.time.Instant
import java.time.LocalDate

/**
 * Firestore 문서 모양. 경로는 users/{uid}/habits/{id}, users/{uid}/beads/{id} 이다.
 * 시각은 Room 과 같은 epoch millis(Long)로 두고, 서버가 찍는 [SYNCED_AT] 만 Firestore 시각이다.
 * 필드 이름을 바꾸면 이미 올라간 기록을 읽지 못하므로, 바꿀 때는 옛 이름도 함께 읽어야 한다.
 * 보안 규칙(firebase/firestore.rules)도 이 이름을 쓴다.
 */
internal object FirestoreDocuments {
    const val USERS = "users"
    const val HABITS = "habits"
    const val BEADS = "beads"
    const val DIARIES = "diaries"

    /** 서버가 기록한 시각. "어디까지 받았는지" 의 기준이라 기기 시계와 무관해야 한다. */
    const val SYNCED_AT = "syncedAt"

    private const val ID = "id"
    private const val TITLE = "title"
    private const val SUBTITLE = "subtitle"
    private const val START_EPOCH_DAY = "startEpochDay"
    private const val BEAD_STYLE = "beadStyle"
    private const val CREATED_AT = "createdAt"
    const val UPDATED_AT = "updatedAt"
    private const val DELETED_AT = "deletedAt"
    private const val JAR_CAPACITY = "jarCapacity"
    private const val DAILY_LIMIT = "dailyLimit"
    private const val HABIT_ID = "habitId"
    private const val DROPPED_AT = "droppedAt"
    private const val REST_X = "restX"
    private const val REST_Y = "restY"
    private const val REST_Z = "restZ"
    private const val SEALED_AT_BEADS = "sealedAtBeads"
    const val NOTE = "note"
    const val OWNER_UID = "ownerUid"
    private const val EPOCH_DAY = "epochDay"
    private const val BODY = "body"

    fun Habit.toDocument(): Map<String, Any?> = mapOf(
        ID to id,
        TITLE to title,
        SUBTITLE to subtitle,
        START_EPOCH_DAY to startDate.toEpochDay(),
        BEAD_STYLE to beadStyle.name,
        CREATED_AT to createdAt.toEpochMilli(),
        UPDATED_AT to updatedAt.toEpochMilli(),
        DELETED_AT to deletedAt?.toEpochMilli(),
        JAR_CAPACITY to jarSize.beads,
        DAILY_LIMIT to dailyLimit,
        SEALED_AT_BEADS to sealedAtBeads,
        SYNCED_AT to FieldValue.serverTimestamp(),
    )

    fun BeadDrop.toDocument(): Map<String, Any?> = mapOf(
        ID to id,
        HABIT_ID to habitId,
        DROPPED_AT to droppedAt.toEpochMilli(),
        REST_X to restingPosition?.x?.toDouble(),
        REST_Y to restingPosition?.y?.toDouble(),
        REST_Z to restingPosition?.z?.toDouble(),
        UPDATED_AT to updatedAt.toEpochMilli(),
        DELETED_AT to deletedAt?.toEpochMilli(),
        NOTE to note,
        OWNER_UID to ownerUid,
        SYNCED_AT to FieldValue.serverTimestamp(),
    )

    fun DiaryEntry.toDocument(): Map<String, Any?> = mapOf(
        ID to syncId,
        EPOCH_DAY to date.toEpochDay(),
        BODY to body,
        CREATED_AT to createdAt.toEpochMilli(),
        UPDATED_AT to updatedAt.toEpochMilli(),
        DELETED_AT to deletedAt?.toEpochMilli(),
        SYNCED_AT to FieldValue.serverTimestamp(),
    )

    /** 필수 필드가 없거나 모양이 다른 문서는 건너뛴다 (null). 한 문서 때문에 동기화 전체가 멈추지 않게. */
    fun DocumentSnapshot.toHabit(): Habit? = runCatching {
        Habit(
            id = requireNotNull(getString(ID)),
            title = requireNotNull(getString(TITLE)),
            subtitle = getString(SUBTITLE),
            startDate = LocalDate.ofEpochDay(requireNotNull(getLong(START_EPOCH_DAY))),
            beadStyle = BeadStyle.fromStored(requireNotNull(getString(BEAD_STYLE))),
            createdAt = instant(CREATED_AT),
            updatedAt = instant(UPDATED_AT),
            deletedAt = getLong(DELETED_AT)?.let(Instant::ofEpochMilli),
            jarSize = JarSize.fromBeads(requireNotNull(getLong(JAR_CAPACITY)).toInt()),
            dailyLimit = getLong(DAILY_LIMIT)?.toInt() ?: DailyLimits.FALLBACK,
            // 2026-12-07 이전에 올라간 문서에는 없다: 봉인한 적 없음으로 읽는다
            sealedAtBeads = getLong(SEALED_AT_BEADS)?.toInt(),
        )
    }.getOrNull()

    fun DocumentSnapshot.toBeadDrop(): BeadDrop? = runCatching {
        BeadDrop(
            id = requireNotNull(getString(ID)),
            habitId = requireNotNull(getString(HABIT_ID)),
            droppedAt = instant(DROPPED_AT),
            restingPosition = position(),
            updatedAt = instant(UPDATED_AT),
            deletedAt = getLong(DELETED_AT)?.let(Instant::ofEpochMilli),
            note = BeadDrop.normalizeNote(getString(NOTE)),
            ownerUid = getString(OWNER_UID),
        )
    }.getOrNull()

    fun DocumentSnapshot.toDiaryEntry(): DiaryEntry? = runCatching {
        val id = requireNotNull(getString(ID))
        DiaryEntry(
            date = LocalDate.ofEpochDay(requireNotNull(getLong(EPOCH_DAY))),
            body = DiaryEntry.clip(requireNotNull(getString(BODY))),
            createdAt = instant(CREATED_AT),
            updatedAt = instant(UPDATED_AT),
            deletedAt = getLong(DELETED_AT)?.let(Instant::ofEpochMilli),
        ).takeIf { it.syncId == id }
    }.getOrNull()

    fun DocumentSnapshot.syncedAt(): Instant? = getTimestamp(SYNCED_AT)?.toInstantValue()

    fun Instant.toTimestamp(): Timestamp = Timestamp(epochSecond, nano)

    private fun Timestamp.toInstantValue(): Instant = Instant.ofEpochSecond(seconds, nanoseconds.toLong())

    internal fun DocumentSnapshot.instant(field: String): Instant =
        Instant.ofEpochMilli(requireNotNull(getLong(field)))

    /** Room 과 같이 세 좌표가 모두 있어야 위치로 본다. Float 를 Double 로 올렸다 내려도 값은 그대로다. */
    private fun DocumentSnapshot.position(): BeadPosition? {
        val x = getDouble(REST_X)
        val y = getDouble(REST_Y)
        val z = getDouble(REST_Z)
        return if (x != null && y != null && z != null) BeadPosition(x.toFloat(), y.toFloat(), z.toFloat()) else null
    }
}
