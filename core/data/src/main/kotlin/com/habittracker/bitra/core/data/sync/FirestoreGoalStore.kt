package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.instant
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.syncedAt
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toTimestamp
import com.habittracker.bitra.core.model.DiaryGoals
import kotlinx.coroutines.tasks.await
import java.time.Instant
import java.time.YearMonth
import javax.inject.Inject

/** 월 목표의 Firestore 구현. 문서 id 는 달(`2026-12`). */
internal class FirestoreGoalStore @Inject constructor(
    private val firestore: FirebaseFirestore,
) : RemoteGoalStore {

    override suspend fun pullGoals(uid: String, after: Instant?): Pulled<MonthlyGoal> {
        val goals = collection(uid)
        val query: Query = after?.let { goals.whereGreaterThan(FirestoreDocuments.SYNCED_AT, it.toTimestamp()) }
            ?: goals
        val documents = query.get(Source.SERVER).await().documents
        return Pulled(
            items = documents.mapNotNull { it.toGoal() },
            latestSyncedAt = documents.mapNotNull { it.syncedAt() }.maxOrNull(),
        )
    }

    /** 달마다 한 건이라 묶음 쓰기 한도(500)를 넘을 일이 없다. */
    override suspend fun pushGoals(uid: String, goals: List<MonthlyGoal>) {
        val refs = collection(uid)
        val batch = firestore.batch()
        goals.forEach { batch.set(refs.document(it.syncId), it.toDocument()) }
        batch.commit().await()
    }

    private fun collection(uid: String) =
        firestore.collection(FirestoreDocuments.USERS).document(uid).collection(GOALS)

    private fun MonthlyGoal.toDocument(): Map<String, Any?> = mapOf(
        FirestoreDocuments.ID to syncId,
        TEXT to text,
        FirestoreDocuments.UPDATED_AT to updatedAt.toEpochMilli(),
        FirestoreDocuments.SYNCED_AT to FieldValue.serverTimestamp(),
    )

    /** 읽지 못하는 문서는 버린다 (null). */
    private fun DocumentSnapshot.toGoal(): MonthlyGoal? = runCatching {
        MonthlyGoal(
            month = YearMonth.parse(id),
            text = DiaryGoals.normalize(requireNotNull(getString(TEXT))),
            updatedAt = instant(FirestoreDocuments.UPDATED_AT),
        )
    }.getOrNull()

    companion object {
        const val GOALS = "goals"
        private const val TEXT = "text"
    }
}
