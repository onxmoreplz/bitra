package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.syncedAt
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toBeadDrop
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toDocument
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.toTimestamp
import com.habittracker.bitra.core.data.sync.JarDocuments.toRemoteJar
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.tasks.await
import java.time.Instant
import javax.inject.Inject

/**
 * 함께 채우는 병의 Firestore 구현. [FirestoreSyncStore] 처럼 받기는 늘 서버에 직접 묻는다.
 *
 * 병 정보를 올릴 때는 병 문서에 합쳐 쓴다(merge): 멤버 목록([JarDocuments.MEMBERS], [JarDocuments.MEMBER_UIDS])은
 * 참여·떠나기 때만 바뀌어야 해서 여기서는 보내지 않는다. 보안 규칙도 멤버가 병 정보를 고칠 때 멤버 목록이 그대로인지 본다.
 */
internal class FirestoreSharedJarRemote @Inject constructor(
    private val firestore: FirebaseFirestore,
) : SharedJarRemote {

    override suspend fun pullJars(uid: String): List<RemoteJar> =
        jars().whereArrayContains(JarDocuments.MEMBER_UIDS, uid)
            .get(Source.SERVER).await()
            .documents.mapNotNull { it.toRemoteJar() }

    override suspend fun pullBeads(jarId: String, after: Instant?): Pulled<BeadDrop> {
        val collection = beads(jarId)
        val query: Query = after?.let { collection.whereGreaterThan(FirestoreDocuments.SYNCED_AT, it.toTimestamp()) }
            ?: collection
        val documents = query.get(Source.SERVER).await().documents
        return Pulled(
            items = documents.mapNotNull { it.toBeadDrop() },
            latestSyncedAt = documents.mapNotNull { it.syncedAt() }.maxOrNull(),
        )
    }

    override suspend fun push(habits: List<Habit>, beads: List<BeadDrop>) {
        val writes = habits.mapNotNull { habit ->
            habit.sharedJarId?.let { jarId -> jars().document(jarId) to habit.toDocument() }
        } + beads.map { bead -> beads(bead.habitId).document(bead.id) to bead.toDocument() }
        writes.chunked(BATCH_LIMIT).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { (ref, data) -> batch.set(ref, data, SetOptions.merge()) }
            batch.commit().await()
        }
    }

    private fun jars(): CollectionReference = firestore.collection(JarDocuments.JARS)

    // 이 기기에서 함께 채우는 병의 습관 id 는 병 id 와 같다 (Habit.sharedJarId)
    private fun beads(jarId: String): CollectionReference =
        jars().document(jarId).collection(JarDocuments.BEADS)

    private companion object {
        const val BATCH_LIMIT = 400
    }
}
