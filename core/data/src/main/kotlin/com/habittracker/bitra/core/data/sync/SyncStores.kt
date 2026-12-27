package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/**
 * 동기화하는 기록의 종류. 서버에서는 컬렉션 하나씩이다.
 * 함께 채우는 병의 기록은 `users/{uid}` 가 아니라 `jars/{jarId}` 로 가므로 종류를 따로 둔다 (2026-12-07).
 * 저장소가 기록을 남길 때 [forHabit] 으로 고른다.
 */
enum class SyncKind {
    HABIT,
    BEAD,
    SHARED_HABIT,
    SHARED_BEAD,
    DIARY,
    GOAL,
    SCHEDULE,
    ;

    companion object {
        fun forHabit(shared: Boolean): SyncKind = if (shared) SHARED_HABIT else HABIT

        fun forBead(shared: Boolean): SyncKind = if (shared) SHARED_BEAD else BEAD
    }
}

/**
 * 아직 서버에 올리지 않은 이 기기의 변경 목록 (id → 바꾼 시각).
 *
 * 저장소(Repository)가 기록을 바꿀 때마다 남기고, 올리는 데 성공하면 지운다.
 * "마지막으로 올린 시각 이후에 바뀐 것" 으로 고르지 않는 이유: 다른 기기에서 받은 기록의 시각은
 * 그 기기의 시계라서, 이 기기 시계보다 앞서 있으면 이후의 로컬 변경이 기준보다 이른 시각이 되어 빠진다.
 */
interface SyncOutbox {
    /** 무언가 새로 남겨질 때마다 신호를 보낸다. 동기화 예약에 쓴다. */
    val changes: Flow<Unit>

    fun record(kind: SyncKind, id: String, updatedAt: Instant)

    fun pending(kind: SyncKind): Map<String, Instant>

    /** 올린 값과 시각이 같은 항목만 지운다. 올리는 동안 다시 바뀐 기록은 남겨서 다음에 올린다. */
    fun markUploaded(kind: SyncKind, uploaded: Map<String, Instant>)

    fun isEmpty(): Boolean

    fun clear()
}

/**
 * 올린 것을 목록에서 뺀다. [pending] 은 올리기 전에 본 목록, [sent] 는 실제로 올린 기록의 시각이다.
 * 둘 중 하나와 시각이 같으면 뺀다: 올리는 사이 다시 바뀐 기록만 남는다.
 * [sent] 만 보면, 받기가 더 새로운 서버 값으로 바꾼 기록은 남긴 시각과 달라져 목록에서 영영 빠지지 않았다 (2026-12-27).
 */
internal fun SyncOutbox.settle(kind: SyncKind, pending: Map<String, Instant>, sent: Map<String, Instant>) {
    markUploaded(kind, pending)
    markUploaded(kind, sent)
}

/**
 * 계정마다 "서버에서 어디까지 받았는지". 서버가 찍은 시각(syncedAt)이라 기기 시계와 무관하다.
 * 값이 없으면 그 계정은 이 기기에서 처음 동기화하는 것이고, 양쪽 기록 전체를 합친다.
 */
interface SyncCursors {
    fun lastPulled(uid: String, kind: SyncKind): Instant?

    fun setLastPulled(uid: String, kind: SyncKind, at: Instant)

    fun clear()
}

/** 이 기기의 다이어리 (지운 글 포함). 기본 구현은 비어 있다 (다이어리를 모르는 구현·테스트용 대역이 그대로 컴파일되게). */
interface LocalDiarySync {
    suspend fun allDiaries(): List<DiaryEntry> = emptyList()

    suspend fun diaries(ids: Collection<String>): List<DiaryEntry> = emptyList()

    suspend fun saveDiaries(entries: List<DiaryEntry>) = Unit
}

/**
 * 이 기기의 DB. 서버에서 받은 기록을 쓸 때는 [SyncOutbox] 에 남기지 않는다 (다시 올릴 이유가 없다).
 * [allHabits]·[allBeads] 는 개인 병의 기록만 돌려준다: 첫 동기화에서 함께 채우는 병이 `users/{uid}` 로 올라가지 않게.
 */
interface LocalSyncStore : LocalDiarySync {
    suspend fun allHabits(): List<Habit>

    /** 함께 채우는 병 (지운 것 포함). */
    suspend fun sharedHabits(): List<Habit>

    suspend fun saveMembers(members: List<JarMember>)

    suspend fun habits(ids: Collection<String>): List<Habit>

    suspend fun saveHabits(habits: List<Habit>)

    suspend fun allBeads(): List<BeadDrop>

    suspend fun beads(ids: Collection<String>): List<BeadDrop>

    suspend fun saveBeads(beads: List<BeadDrop>)

    /** 서버에 올린 적 없는 습관과 그 구슬을 이 기기에서 아예 지운다 (계정 한도를 넘어 옮기지 않을 비회원 습관). */
    suspend fun discardHabits(ids: Collection<String>) = Unit
}

/** 서버(Firestore). 실패하면 예외를 던진다. */
interface RemoteSyncStore {
    /** [after] 보다 늦게 서버에 기록된 습관. null이면 전부. */
    suspend fun pullHabits(uid: String, after: Instant?): Pulled<Habit>

    suspend fun pullBeads(uid: String, after: Instant?): Pulled<BeadDrop>

    suspend fun push(uid: String, habits: List<Habit>, beads: List<BeadDrop>)

    /** 다이어리 받기·올리기 (`users/{uid}/diaries/{날짜}`). 기본 구현은 아무것도 하지 않는다. */
    suspend fun pullDiaries(uid: String, after: Instant?): Pulled<DiaryEntry> = Pulled(emptyList(), null)

    suspend fun pushDiaries(uid: String, entries: List<DiaryEntry>) = Unit

    /** 계정 삭제용. 그 계정의 기록을 서버에서 모두 지운다. */
    suspend fun deleteAll(uid: String)
}

/** 받은 기록과, 그중 가장 늦은 서버 기록 시각(다음에 받을 기준). 받은 게 없으면 null. */
data class Pulled<T>(val items: List<T>, val latestSyncedAt: Instant?)
