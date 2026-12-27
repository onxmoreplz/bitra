package com.habittracker.bitra.core.data.sync

import android.content.Context
import com.habittracker.bitra.core.data.di.SignedInUid
import com.habittracker.bitra.core.database.KeptDatabases
import com.habittracker.bitra.core.database.KeptRecords
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.model.Syncable
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.YearMonth
import javax.inject.Inject

/**
 * 로그아웃할 때 서버에 아직 못 올린 기록을 계정별로 치워 두는 곳 (2026-12-27 사용자 결정: 로그아웃은 언제든 된다).
 * 전에는 못 올린 기록이 하나라도 있으면 로그아웃을 막았다. 지우면 어디에도 남지 않아서였는데, 서버가 한 종류를 계속
 * 거절하면(보안 규칙 미게시) 영영 나갈 수 없었다. 치워 둔 기록은 화면에 보이지 않고, 같은 계정으로 로그인하면 돌아와 올라간다.
 */
interface UnsentVault {
    /** 못 올린 기록을 [uid] 의 것으로 치워 둔다. 치워 둔 것이 있으면 true. 이 기기의 기록은 그대로 두며, 지우는 것은 부르는 쪽이 한다. */
    suspend fun keep(uid: String): Boolean

    /**
     * 치워 둔 기록을 이 기기로 되돌리고 올릴 목록에 남긴다. 그 사이 이 기기에서 더 늦게 바뀐 기록은 건드리지 않는다.
     * 되돌린 습관의 id 를 돌려준다. 치워 둔 것이 없으면 null. [discard] 전까지 몇 번을 불러도 결과가 같다.
     * [uid] 가 지금 로그인한 계정이 아니면 아무것도 하지 않는다 (로그아웃 뒤 늦게 도는 동기화가 남의 기록을 펼치지 않게).
     */
    suspend fun bringBack(uid: String): Set<String>?

    /** 되돌리기가 끝났거나 계정을 지울 때: 치워 둔 기록을 지운다. */
    suspend fun discard(uid: String)

    companion object {
        /** 치워 두지 않는다 (테스트용). */
        val NONE: UnsentVault = object : UnsentVault {
            override suspend fun keep(uid: String): Boolean = false

            override suspend fun bringBack(uid: String): Set<String>? = null

            override suspend fun discard(uid: String) = Unit
        }
    }
}

/** 이 기기의 기록 전부: 습관·구슬·다이어리, 일정, 월 목표. */
class LocalRecords @Inject constructor(
    val store: LocalSyncStore,
    val schedules: LocalScheduleSync,
    val goals: LocalGoalSync,
)

/** 기록은 계정별 DB([KeptDatabases])에, DB 에 없는 월 목표만 SharedPreferences 에 둔다. 둘 다 앱 전용 저장소이고 백업되지 않는다. */
internal class RoomUnsentVault @Inject constructor(
    @ApplicationContext private val context: Context,
    private val databases: KeptDatabases,
    private val local: LocalRecords,
    private val outbox: SyncOutbox,
    private val signedInUid: SignedInUid,
) : UnsentVault {

    override suspend fun keep(uid: String): Boolean {
        if (outbox.isEmpty()) return false
        val beads = local.store.beads(ids(SyncKind.BEAD, SyncKind.SHARED_BEAD))
        // 구슬만 못 올렸어도 그 병을 함께 둔다: 되돌릴 때 개인 병의 구슬인지 함께 채우는 병의 구슬인지 알아야 한다
        val habits = local.store.habits(ids(SyncKind.HABIT, SyncKind.SHARED_HABIT) + beads.map { it.habitId })
        val diaries = local.store.diaries(ids(SyncKind.DIARY))
        val schedules = local.schedules.schedules(ids(SyncKind.SCHEDULE))
        databases.use(uid) { kept ->
            kept.habits.upsertAll(habits.map { it.asEntity() })
            kept.beads.upsertAll(beads.map { it.asEntity() })
            kept.diaries.upsertAll(diaries.map { it.asEntity() })
            kept.schedules.upsertAll(schedules.map { it.asEntity() })
        }
        val goalIds = ids(SyncKind.GOAL)
        keepGoals(uid, local.goals.allGoals().filter { it.syncId in goalIds })
        return true
    }

    override suspend fun bringBack(uid: String): Set<String>? {
        if (signedInUid.get() != uid || !databases.exists(uid)) return null
        return databases.use(uid) { kept ->
            val habitIds = bringBackJars(kept)
            bringBackPages(kept)
            bringBackGoals(uid)
            habitIds
        }
    }

    override suspend fun discard(uid: String) {
        // 치워 둔 것이 있으면 DB 파일은 늘 있다 ([keep])
        if (!databases.exists(uid)) return
        goalFile(uid).edit().clear().apply()
        databases.delete(uid)
    }

    private suspend fun bringBackJars(kept: KeptRecords): Set<String> {
        val habits = kept.habits.getAll().map { it.asModel() }
        val newerHabits = habits.newerThan(local.store.habits(habits.map { it.id }))
        local.store.saveHabits(newerHabits)
        newerHabits.forEach { outbox.record(SyncKind.forHabit(it.isShared), it.id, it.updatedAt) }

        val sharedIds = habits.filter { it.isShared }.mapTo(HashSet()) { it.id }
        val beads = kept.beads.getAll().map { it.asModel() }
        val newerBeads = beads.newerThan(local.store.beads(beads.map { it.id }))
        local.store.saveBeads(newerBeads)
        newerBeads.forEach { outbox.record(SyncKind.forBead(it.habitId in sharedIds), it.id, it.updatedAt) }
        return habits.mapTo(HashSet()) { it.id }
    }

    /** 다이어리와 달력 일정. */
    private suspend fun bringBackPages(kept: KeptRecords) {
        val diaries = kept.diaries.getAll().map { it.asModel() }
        val newerDiaries = diaries.newerThan(local.store.diaries(diaries.map { it.syncId }))
        local.store.saveDiaries(newerDiaries)
        newerDiaries.forEach { outbox.record(SyncKind.DIARY, it.syncId, it.updatedAt) }

        val schedules = kept.schedules.getAll().map { it.asModel() }
        val newerSchedules = schedules.newerThan(local.schedules.schedules(schedules.map { it.id }))
        local.schedules.saveSchedules(newerSchedules)
        newerSchedules.forEach { outbox.record(SyncKind.SCHEDULE, it.id, it.updatedAt) }
    }

    private fun bringBackGoals(uid: String) {
        val mine = local.goals.allGoals().associate { it.syncId to it.updatedAt }
        val newer = keptGoals(uid).filter { goal -> mine[goal.syncId]?.let { goal.updatedAt > it } != false }
        if (newer.isEmpty()) return
        local.goals.saveGoals(newer)
        newer.forEach { outbox.record(SyncKind.GOAL, it.syncId, it.updatedAt) }
    }

    private fun ids(vararg kinds: SyncKind): Set<String> = kinds.flatMapTo(HashSet()) { outbox.pending(it).keys }

    private fun keepGoals(uid: String, goals: List<MonthlyGoal>) {
        val editor = goalFile(uid).edit()
        goals.forEach { editor.putString(it.syncId, "${it.updatedAt.toEpochMilli()}$SEPARATOR${it.text}") }
        editor.apply()
    }

    private fun keptGoals(uid: String): List<MonthlyGoal> = goalFile(uid).all.map { (month, value) ->
        val (millis, text) = (value as String).split(SEPARATOR, limit = 2)
        MonthlyGoal(YearMonth.parse(month), text, Instant.ofEpochMilli(millis.toLong()))
    }

    private fun goalFile(uid: String) = context.getSharedPreferences("kept_goals_$uid", Context.MODE_PRIVATE)

    private companion object {
        const val SEPARATOR = "|"
    }
}

/** 이 기기에 없거나, 이 기기의 것보다 늦게 바뀐 기록. */
private fun <T : Syncable> List<T>.newerThan(mine: List<T>): List<T> {
    val times = mine.associate { it.syncId to it.syncUpdatedAt }
    return filter { item -> times[item.syncId]?.let { item.syncUpdatedAt > it } != false }
}
