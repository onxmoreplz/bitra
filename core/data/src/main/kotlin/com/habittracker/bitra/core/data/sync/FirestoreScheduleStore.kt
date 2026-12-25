package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.instant
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.syncedAt
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toTimestamp
import com.habittracker.bitra.core.model.Schedule
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/** 달력 일정의 Firestore 구현. 문서 id 는 일정 id 다. */
internal class FirestoreScheduleStore @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RemoteScheduleStore {

    override suspend fun pullSchedules(uid: String, after: Instant?): Pulled<Schedule> {
        val schedules = collection(uid)
        val query: Query = after?.let { schedules.whereGreaterThan(FirestoreDocuments.SYNCED_AT, it.toTimestamp()) }
            ?: schedules
        val documents = query.get(Source.SERVER).await().documents
        return Pulled(
            items = documents.mapNotNull { it.toSchedule() },
            latestSyncedAt = documents.mapNotNull { it.syncedAt() }.maxOrNull(),
        )
    }

    override suspend fun pushSchedules(uid: String, schedules: List<Schedule>) {
        val refs = collection(uid)
        schedules.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { batch.set(refs.document(it.id), it.toDocument()) }
            batch.commit().await()
        }
    }

    private fun collection(uid: String) =
        firestore.collection(FirestoreDocuments.USERS).document(uid).collection(SCHEDULES)

    private fun Schedule.toDocument(): Map<String, Any?> = mapOf(
        FirestoreDocuments.ID to id,
        EPOCH_DAY to date.toEpochDay(),
        SECOND_OF_DAY to time?.toSecondOfDay(),
        TITLE to title,
        KIND to kind.name,
        YEARLY to yearly,
        REMINDER to reminder.name,
        MORE_DAYS to moreDays,
        END_SECOND_OF_DAY to endTime?.toSecondOfDay(),
        FirestoreDocuments.CREATED_AT to createdAt.toEpochMilli(),
        FirestoreDocuments.UPDATED_AT to updatedAt.toEpochMilli(),
        FirestoreDocuments.DELETED_AT to deletedAt?.toEpochMilli(),
        FirestoreDocuments.SYNCED_AT to FieldValue.serverTimestamp(),
    )

    /** 읽지 못하는 문서는 버린다 (null). */
    private fun DocumentSnapshot.toSchedule(): Schedule? = runCatching {
        Schedule(
            id = id,
            date = LocalDate.ofEpochDay(requireNotNull(getLong(EPOCH_DAY))),
            time = getLong(SECOND_OF_DAY)?.let(LocalTime::ofSecondOfDay),
            title = Schedule.normalize(requireNotNull(getString(TITLE))),
            createdAt = instant(FirestoreDocuments.CREATED_AT),
            updatedAt = instant(FirestoreDocuments.UPDATED_AT),
            deletedAt = getLong(FirestoreDocuments.DELETED_AT)?.let(Instant::ofEpochMilli),
            kind = ScheduleKind.fromStored(getString(KIND)),
            yearly = getBoolean(YEARLY) ?: false,
            reminder = ScheduleReminder.fromStored(getString(REMINDER)),
            moreDays = (getLong(MORE_DAYS) ?: 0).coerceIn(0, Schedule.MAX_MORE_DAYS),
            endTime = getLong(END_SECOND_OF_DAY)?.let(LocalTime::ofSecondOfDay),
        )
    }.getOrNull()

    companion object {
        const val SCHEDULES = "schedules"
        private const val EPOCH_DAY = "epochDay"
        private const val SECOND_OF_DAY = "secondOfDay"
        private const val TITLE = "title"
        private const val KIND = "kind"
        private const val YEARLY = "yearly"
        private const val REMINDER = "reminder"
        private const val MORE_DAYS = "moreDays"
        private const val END_SECOND_OF_DAY = "endSecondOfDay"

        /** 한 번에 묶을 수 있는 쓰기 수(500)보다 작게 나눈다. */
        private const val BATCH_LIMIT = 400
    }
}
