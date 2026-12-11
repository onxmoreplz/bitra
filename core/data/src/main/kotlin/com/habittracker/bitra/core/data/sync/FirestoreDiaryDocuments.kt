package com.habittracker.bitra.core.data.sync

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.habittracker.bitra.core.data.sync.FirestoreDocuments.instant
import com.habittracker.bitra.core.model.DiaryEntry
import java.time.Instant
import java.time.LocalDate

/** 다이어리 문서 모양: users/{uid}/diaries/{날짜}. 공통 필드 이름은 [FirestoreDocuments] 와 같다. */
internal object FirestoreDiaryDocuments {
    const val DIARIES = "diaries"
    private const val EPOCH_DAY = "epochDay"
    private const val BODY = "body"

    fun DiaryEntry.toDocument(): Map<String, Any?> = mapOf(
        FirestoreDocuments.ID to syncId,
        EPOCH_DAY to date.toEpochDay(),
        BODY to body,
        FirestoreDocuments.CREATED_AT to createdAt.toEpochMilli(),
        FirestoreDocuments.UPDATED_AT to updatedAt.toEpochMilli(),
        FirestoreDocuments.DELETED_AT to deletedAt?.toEpochMilli(),
        FirestoreDocuments.SYNCED_AT to FieldValue.serverTimestamp(),
    )

    /** 읽지 못하거나 id 가 날짜와 맞지 않는 문서는 버린다 (null). */
    fun DocumentSnapshot.toDiaryEntry(): DiaryEntry? = runCatching {
        val id = requireNotNull(getString(FirestoreDocuments.ID))
        DiaryEntry(
            date = LocalDate.ofEpochDay(requireNotNull(getLong(EPOCH_DAY))),
            body = DiaryEntry.clip(requireNotNull(getString(BODY))),
            createdAt = instant(FirestoreDocuments.CREATED_AT),
            updatedAt = instant(FirestoreDocuments.UPDATED_AT),
            deletedAt = getLong(FirestoreDocuments.DELETED_AT)?.let(Instant::ofEpochMilli),
        ).takeIf { it.syncId == id }
    }.getOrNull()
}
