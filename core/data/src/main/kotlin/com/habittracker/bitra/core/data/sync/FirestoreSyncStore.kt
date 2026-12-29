package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.syncedAt
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toBeadDrop
import com.habittracker.bitra.core.data.sync.FirestoreDiaryDocuments.toDiaryEntry
import com.habittracker.bitra.core.data.sync.FirestoreDiaryDocuments.toDocument
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toDocument
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toHabit
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toTimestamp
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.tasks.await
import java.time.Instant
import javax.inject.Inject

/**
 * Firestore 구현. 받기는 늘 서버에 직접 묻는다([Source.SERVER]). 화면의 데이터 출처는 Room 이라
 * Firestore 의 기기 캐시는 쓰지 않는다 (FirebaseModule 에서 메모리 캐시로 둔다).
 * 오프라인이면 받기가 예외로 끝나고, 동기화는 나중에 다시 시도한다.
 */
internal class FirestoreSyncStore @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RemoteSyncStore {

    override suspend fun pullHabits(uid: String, after: Instant?): Pulled<Habit> =
        pull(collection(uid, FirestoreDocuments.HABITS), after) { it.toHabit() }

    override suspend fun pullBeads(uid: String, after: Instant?): Pulled<BeadDrop> =
        pull(collection(uid, FirestoreDocuments.BEADS), after) { it.toBeadDrop() }

    override suspend fun push(uid: String, habits: List<Habit>, beads: List<BeadDrop>) {
        val habitRefs = collection(uid, FirestoreDocuments.HABITS)
        val beadRefs = collection(uid, FirestoreDocuments.BEADS)
        val writes = habits.map { habitRefs.document(it.id) to it.toDocument() } +
            beads.map { beadRefs.document(it.id) to it.toDocument() }
        commitInBatches(writes) { batch, (ref, data) -> batch.set(ref, data) }
    }

    override suspend fun pullDiaries(uid: String, after: Instant?): Pulled<DiaryEntry> =
        pull(collection(uid, FirestoreDiaryDocuments.DIARIES), after) { it.toDiaryEntry() }

    override suspend fun pushDiaries(uid: String, entries: List<DiaryEntry>) {
        val refs = collection(uid, FirestoreDiaryDocuments.DIARIES)
        commitInBatches(entries) { batch, entry -> batch.set(refs.document(entry.syncId), entry.toDocument()) }
    }

    override suspend fun deleteAll(uid: String) {
        val names = listOf(
            FirestoreDocuments.HABITS,
            FirestoreDocuments.BEADS,
            FirestoreDiaryDocuments.DIARIES,
            FirestoreGoalStore.GOALS,
            RETIRED_SCHEDULES,
        )
        val refs = names.flatMap { name ->
            collection(uid, name).get(Source.SERVER).await().documents.map { it.reference }
        }
        commitInBatches(refs) { batch, ref -> batch.delete(ref) }
    }

    private suspend fun <T> pull(
        collection: CollectionReference,
        after: Instant?,
        parse: (DocumentSnapshot) -> T?,
    ): Pulled<T> {
        val query: Query = after?.let { collection.whereGreaterThan(FirestoreDocuments.SYNCED_AT, it.toTimestamp()) }
            ?: collection
        val documents = query.get(Source.SERVER).await().documents
        return Pulled(
            items = documents.mapNotNull(parse),
            latestSyncedAt = documents.mapNotNull { it.syncedAt() }.maxOrNull(),
        )
    }

    /** 한 번에 묶을 수 있는 쓰기 수(500)를 넘지 않게 나눈다. 묶음마다 따로 확정되므로 중간에 실패하면 앞 묶음만 반영된다. */
    private suspend fun <T> commitInBatches(
        items: List<T>,
        write: (WriteBatch, T) -> Unit,
    ) {
        items.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { write(batch, it) }
            batch.send()
        }
    }

    private fun collection(uid: String, name: String): CollectionReference =
        userDocument(uid).collection(name)

    private fun userDocument(uid: String): DocumentReference =
        firestore.collection(FirestoreDocuments.USERS).document(uid)

    private companion object {
        const val BATCH_LIMIT = 400

        /** 없앤 달력의 일정 (2026-12-29). 전에 올라간 기록이 계정 삭제 뒤에 남지 않게 지우기만 한다. */
        const val RETIRED_SCHEDULES = "schedules"
    }
}
