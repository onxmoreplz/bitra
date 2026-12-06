package com.habittracker.bitra.core.data.testdouble

import com.habittracker.bitra.core.data.sync.LocalSyncStore
import com.habittracker.bitra.core.data.sync.Pulled
import com.habittracker.bitra.core.data.sync.RemoteSyncStore
import com.habittracker.bitra.core.data.sync.SyncCursors
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import java.time.Duration
import java.time.Instant

class FakeSyncOutbox : SyncOutbox {
    private val entries = mutableMapOf<Pair<SyncKind, String>, Instant>()
    override val changes: Flow<Unit> = MutableSharedFlow()

    override fun record(kind: SyncKind, id: String, updatedAt: Instant) {
        entries[kind to id] = updatedAt
    }

    override fun pending(kind: SyncKind): Map<String, Instant> =
        entries.filterKeys { it.first == kind }.mapKeys { it.key.second }

    override fun markUploaded(kind: SyncKind, uploaded: Map<String, Instant>) {
        uploaded.forEach { (id, at) -> if (entries[kind to id] == at) entries.remove(kind to id) }
    }

    override fun isEmpty(): Boolean = entries.isEmpty()

    override fun clear() = entries.clear()
}

class FakeSyncCursors : SyncCursors {
    private val values = mutableMapOf<Pair<String, SyncKind>, Instant>()

    override fun lastPulled(uid: String, kind: SyncKind): Instant? = values[uid to kind]

    override fun setLastPulled(uid: String, kind: SyncKind, at: Instant) {
        values[uid to kind] = at
    }

    override fun clear() = values.clear()
}

class FakeLocalSyncStore : LocalSyncStore {
    val habits = mutableMapOf<String, Habit>()
    val beads = mutableMapOf<String, BeadDrop>()

    override suspend fun allHabits(): List<Habit> = habits.values.toList()

    override suspend fun habits(ids: Collection<String>): List<Habit> = ids.mapNotNull { habits[it] }

    override suspend fun saveHabits(habits: List<Habit>) = habits.forEach { this.habits[it.id] = it }

    override suspend fun allBeads(): List<BeadDrop> = beads.values.toList()

    override suspend fun beads(ids: Collection<String>): List<BeadDrop> = ids.mapNotNull { beads[it] }

    override suspend fun saveBeads(beads: List<BeadDrop>) = beads.forEach { this.beads[it.id] = it }
}

/** 서버 흉내. 쓸 때마다 서버 시각(syncedAt)이 1초씩 흐르고, 받기는 그 시각으로 고른다. 몇 건 읽었는지도 센다. */
class FakeRemoteSyncStore : RemoteSyncStore {
    private var serverClock = Instant.parse("2026-12-06T00:00:00Z")
    private val habits = mutableMapOf<String, Pair<Habit, Instant>>()
    private val beads = mutableMapOf<String, Pair<BeadDrop, Instant>>()
    var failPush = false
    var reads = 0
        private set

    /** 올리는 도중에 할 일 (예: 그 사이 이 기기에서 기록이 바뀜). */
    var duringPush: () -> Unit = {}

    val habitValues: Map<String, Habit> get() = habits.mapValues { it.value.first }
    val beadValues: Map<String, BeadDrop> get() = beads.mapValues { it.value.first }

    /** 다른 기기가 올린 것처럼 서버에 넣는다. */
    fun putFromAnotherDevice(habit: Habit) {
        habits[habit.id] = habit to tick()
    }

    fun putFromAnotherDevice(bead: BeadDrop) {
        beads[bead.id] = bead to tick()
    }

    override suspend fun pullHabits(uid: String, after: Instant?): Pulled<Habit> = pull(habits, after)

    override suspend fun pullBeads(uid: String, after: Instant?): Pulled<BeadDrop> = pull(beads, after)

    override suspend fun push(uid: String, habits: List<Habit>, beads: List<BeadDrop>) {
        duringPush()
        check(!failPush) { "offline" }
        val at = tick()
        habits.forEach { this.habits[it.id] = it to at }
        beads.forEach { this.beads[it.id] = it to at }
    }

    override suspend fun deleteAll(uid: String) {
        habits.clear()
        beads.clear()
    }

    private fun <T> pull(store: Map<String, Pair<T, Instant>>, after: Instant?): Pulled<T> {
        val picked = store.values.filter { after == null || it.second > after }
        reads += picked.size
        return Pulled(picked.map { it.first }, picked.maxOfOrNull { it.second })
    }

    private fun tick(): Instant = serverClock.also { serverClock = serverClock.plus(Duration.ofSeconds(1)) }
}
