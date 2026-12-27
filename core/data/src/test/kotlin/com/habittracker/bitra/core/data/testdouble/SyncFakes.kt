package com.habittracker.bitra.core.data.testdouble

import com.habittracker.bitra.core.data.sync.LocalGoalSync
import com.habittracker.bitra.core.data.sync.LocalScheduleSync
import com.habittracker.bitra.core.data.sync.LocalSyncStore
import com.habittracker.bitra.core.data.sync.MonthlyGoal
import com.habittracker.bitra.core.data.sync.Pulled
import com.habittracker.bitra.core.data.sync.RemoteGoalStore
import com.habittracker.bitra.core.data.sync.RemoteJar
import com.habittracker.bitra.core.data.sync.RemoteScheduleStore
import com.habittracker.bitra.core.data.sync.RemoteSyncStore
import com.habittracker.bitra.core.data.sync.SharedJarRemote
import com.habittracker.bitra.core.data.sync.SyncCursors
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.DiaryEntry
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.Schedule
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
    val diaries = mutableMapOf<String, DiaryEntry>()

    val members = mutableMapOf<Pair<String, String>, JarMember>()

    override suspend fun allHabits(): List<Habit> = habits.values.filterNot { it.isShared }

    override suspend fun sharedHabits(): List<Habit> = habits.values.filter { it.isShared }

    override suspend fun saveMembers(members: List<JarMember>) =
        members.forEach { this.members[it.jarId to it.uid] = it }

    override suspend fun habits(ids: Collection<String>): List<Habit> = ids.mapNotNull { habits[it] }

    override suspend fun saveHabits(habits: List<Habit>) = habits.forEach { this.habits[it.id] = it }

    override suspend fun allBeads(): List<BeadDrop> {
        val shared = habits.values.filter { it.isShared }.map { it.id }.toSet()
        return beads.values.filterNot { it.habitId in shared }
    }

    override suspend fun beads(ids: Collection<String>): List<BeadDrop> = ids.mapNotNull { beads[it] }

    override suspend fun saveBeads(beads: List<BeadDrop>) = beads.forEach { this.beads[it.id] = it }

    override suspend fun discardHabits(ids: Collection<String>) {
        ids.forEach { habits.remove(it) }
        beads.values.removeAll { it.habitId in ids }
    }

    override suspend fun allDiaries(): List<DiaryEntry> = diaries.values.toList()

    override suspend fun diaries(ids: Collection<String>): List<DiaryEntry> = ids.mapNotNull { diaries[it] }

    override suspend fun saveDiaries(entries: List<DiaryEntry>) = entries.forEach { this.diaries[it.syncId] = it }
}

/** 서버 흉내. 쓸 때마다 서버 시각(syncedAt)이 1초씩 흐르고, 받기는 그 시각으로 고른다. 몇 건 읽었는지도 센다. */
class FakeRemoteSyncStore : RemoteSyncStore {
    private var serverClock = Instant.parse("2026-12-06T00:00:00Z")
    private val habits = mutableMapOf<String, Pair<Habit, Instant>>()
    private val beads = mutableMapOf<String, Pair<BeadDrop, Instant>>()
    private val diaries = mutableMapOf<String, Pair<DiaryEntry, Instant>>()
    var failPush = false
    var reads = 0
        private set

    /** 올리는 도중에 할 일 (예: 그 사이 이 기기에서 기록이 바뀜). */
    var duringPush: suspend () -> Unit = {}

    /** 다이어리만 거절한다 (서버 규칙을 아직 게시하지 않은 것처럼). */
    var refusesDiaries = false

    val habitValues: Map<String, Habit> get() = habits.mapValues { it.value.first }
    val beadValues: Map<String, BeadDrop> get() = beads.mapValues { it.value.first }
    val diaryValues: Map<String, DiaryEntry> get() = diaries.mapValues { it.value.first }

    /** 다른 기기가 올린 것처럼 서버에 넣는다. */
    fun putFromAnotherDevice(habit: Habit) {
        habits[habit.id] = habit to tick()
    }

    fun putFromAnotherDevice(bead: BeadDrop) {
        beads[bead.id] = bead to tick()
    }

    fun putFromAnotherDevice(entry: DiaryEntry) {
        diaries[entry.syncId] = entry to tick()
    }

    override suspend fun pullDiaries(uid: String, after: Instant?): Pulled<DiaryEntry> {
        check(!refusesDiaries) { "permission denied" }
        return pull(diaries, after)
    }

    override suspend fun pushDiaries(uid: String, entries: List<DiaryEntry>) {
        check(!failPush) { "offline" }
        val at = tick()
        entries.forEach { diaries[it.syncId] = it to at }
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
        diaries.clear()
    }

    private fun <T> pull(store: Map<String, Pair<T, Instant>>, after: Instant?): Pulled<T> {
        val picked = store.values.filter { after == null || it.second > after }
        reads += picked.size
        return Pulled(picked.map { it.first }, picked.maxOfOrNull { it.second })
    }

    private fun tick(): Instant = serverClock.also { serverClock = serverClock.plus(Duration.ofSeconds(1)) }
}

/** 함께 채우는 병 서버 흉내. [FakeRemoteSyncStore] 처럼 쓸 때마다 서버 시각이 1초씩 흐른다. */
class FakeSharedJarRemote : SharedJarRemote {
    private var serverClock = Instant.parse("2026-12-07T00:00:00Z")
    val jars = mutableMapOf<String, RemoteJar>()
    private val beads = mutableMapOf<String, Pair<BeadDrop, Instant>>()
    var failPush = false

    val beadValues: Map<String, BeadDrop> get() = beads.mapValues { it.value.first }

    /** 상대 기기가 올린 것처럼 서버에 넣는다. */
    fun putFromPartner(bead: BeadDrop) {
        beads[bead.id] = bead to tick()
    }

    override suspend fun pullJars(uid: String): List<RemoteJar> =
        jars.values.filter { jar -> jar.members.any { it.uid == uid && it.isActive } }

    override suspend fun pullBeads(jarId: String, after: Instant?): Pulled<BeadDrop> {
        val picked = beads.values.filter { it.first.habitId == jarId && (after == null || it.second > after) }
        return Pulled(picked.map { it.first }, picked.maxOfOrNull { it.second })
    }

    override suspend fun push(habits: List<Habit>, beads: List<BeadDrop>) {
        check(!failPush) { "offline" }
        val at = tick()
        habits.forEach { habit -> jars[habit.id]?.let { jars[habit.id] = it.copy(habit = habit) } }
        beads.forEach { this.beads[it.id] = it to at }
    }

    val left = mutableListOf<Triple<String, String, Boolean>>()

    override suspend fun leave(jarId: String, uid: String, now: Instant, forAccountDeletion: Boolean) {
        left += Triple(jarId, uid, forAccountDeletion)
        val jar = jars[jarId] ?: return
        jars[jarId] = jar.copy(members = jar.members.map { if (it.uid == uid) it.copy(leftAt = now) else it })
    }

    private fun tick(): Instant = serverClock.also { serverClock = serverClock.plus(Duration.ofSeconds(1)) }
}

class FakeLocalGoalSync : LocalGoalSync {
    val goals = mutableMapOf<String, MonthlyGoal>()

    override fun allGoals(): List<MonthlyGoal> = goals.values.toList()

    override fun saveGoals(goals: List<MonthlyGoal>) {
        goals.forEach { this.goals[it.syncId] = it }
    }
}

class FakeRemoteGoalStore : RemoteGoalStore {
    val goals = mutableMapOf<String, MutableMap<String, MonthlyGoal>>()

    override suspend fun pullGoals(uid: String, after: Instant?): Pulled<MonthlyGoal> =
        Pulled(goals[uid]?.values?.toList().orEmpty(), latestSyncedAt = null)

    override suspend fun pushGoals(uid: String, goals: List<MonthlyGoal>) {
        goals.forEach { this.goals.getOrPut(uid) { mutableMapOf() }[it.syncId] = it }
    }
}

class FakeLocalScheduleSync : LocalScheduleSync {
    val schedules = mutableMapOf<String, Schedule>()

    override suspend fun allSchedules(): List<Schedule> = schedules.values.toList()

    override suspend fun schedules(ids: Collection<String>): List<Schedule> = ids.mapNotNull { schedules[it] }

    override suspend fun saveSchedules(schedules: List<Schedule>) = schedules.forEach { this.schedules[it.id] = it }
}

class FakeRemoteScheduleStore : RemoteScheduleStore {
    val schedules = mutableMapOf<String, Schedule>()

    /** 서버 규칙을 아직 게시하지 않은 것처럼 거절한다. */
    var refuses = false

    override suspend fun pullSchedules(uid: String, after: Instant?): Pulled<Schedule> {
        check(!refuses) { "permission denied" }
        return Pulled(schedules.values.toList(), latestSyncedAt = null)
    }

    override suspend fun pushSchedules(uid: String, schedules: List<Schedule>) =
        schedules.forEach { this.schedules[it.id] = it }
}
