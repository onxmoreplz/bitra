package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.IdGenerator
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.database.dao.HabitDao
import com.habittracker.bitra.core.database.model.HabitEntity
import com.habittracker.bitra.core.database.model.asEntity
import com.habittracker.bitra.core.database.model.asModel
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 화면은 항상 Room만 읽는다. 서버 동기화는 이 저장소 밖([com.habittracker.bitra.core.data.sync.SyncManager])이 맡고,
 * 이 저장소는 바꾼 기록을 [SyncOutbox] 에 남기기만 한다.
 */
@Singleton
internal class OfflineFirstHabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val creationRules: HabitCreationRules,
    private val timeSource: TimeSource,
    private val idGenerator: IdGenerator,
    private val outbox: SyncOutbox,
    private val analytics: AnalyticsTracker,
) : HabitRepository {

    override val droppedGuestHabits: Flow<Int> = creationRules.guestNotice.dropped

    override fun acknowledgeDroppedGuestHabits() = creationRules.guestNotice.acknowledge()

    // 개수 확인과 저장 사이에 다른 생성이 끼어들면 제한을 넘을 수 있어서 직렬화한다
    private val createMutex = Mutex()

    override fun observeHabits(): Flow<List<Habit>> =
        habitDao.observeActive().map { habits -> habits.map { it.asModel() } }

    override fun observeHabit(id: String): Flow<Habit?> =
        habitDao.observe(id).map { it?.asModel()?.takeIf(Habit::isActive) }

    override suspend fun checkCreate(): HabitCreation = creationRules.check().also { logLimitHit(it) }

    override suspend fun createHabit(draft: HabitDraft): CreateHabitResult = createMutex.withLock {
        val check = checkCreate()
        if (check != HabitCreation.Allowed) return@withLock CreateHabitResult.Blocked(check)

        val now = timeSource.now()
        val habit = Habit(
            id = idGenerator.newId(),
            title = draft.title.trim(),
            subtitle = draft.subtitle?.trim()?.takeIf(String::isNotEmpty),
            startDate = draft.startDate,
            beadStyle = draft.beadStyle,
            createdAt = now,
            updatedAt = now,
            jarSize = draft.jarSize,
            dailyLimit = draft.dailyLimit,
        )
        save(habit.asEntity())
        analytics.log(AnalyticsEvent.HabitCreated(jarBeads = habit.jarSize.beads, dailyLimit = habit.dailyLimit))
        CreateHabitResult.Created(habit)
    }

    override suspend fun updateHabit(id: String, edit: HabitEdit) {
        val habit = habitDao.observe(id).first()?.takeIf { it.deletedAt == null } ?: return
        val grown = edit.jarSize.beads > habit.jarCapacity
        save(
            habit.copy(
                title = edit.title.trim().takeIf(String::isNotEmpty) ?: habit.title,
                jarCapacity = if (grown) edit.jarSize.beads else habit.jarCapacity,
                dailyLimit = edit.dailyLimit,
                updatedAt = nextUpdate(habit),
            ),
        )
    }

    override suspend fun sealJar(id: String, totalBeads: Int) {
        val habit = habitDao.observe(id).first()?.takeIf { it.deletedAt == null } ?: return
        if (habit.sealedAtBeads == totalBeads) return
        save(habit.copy(sealedAtBeads = totalBeads, updatedAt = nextUpdate(habit)))
        analytics.log(AnalyticsEvent.JarSealed(jarBeads = habit.jarCapacity))
    }

    override suspend fun deleteHabit(id: String) {
        val habit = habitDao.observe(id).first() ?: return
        // 함께 채우는 병은 지우지 않고 떠나기만 한다 (한 사람이 지우면 상대 기록까지 사라지므로)
        if (habit.deletedAt != null || habit.sharedJarId != null) return
        val now = nextUpdate(habit)
        save(habit.copy(deletedAt = now, updatedAt = now))
    }

    /** 한도에 닿아 로그인·결제를 요구받은 것만 센다 (허용된 확인은 사건이 아니다). */
    private fun logLimitHit(check: HabitCreation) {
        when (check) {
            HabitCreation.Allowed -> Unit
            HabitCreation.NeedsSignIn -> analytics.log(AnalyticsEvent.HabitLimitSignIn)
            HabitCreation.NeedsUpgrade -> analytics.log(AnalyticsEvent.HabitLimitUpgrade)
        }
    }

    /** 이 습관을 다시 고칠 때의 updatedAt (밀리초). 시계가 되감겨도 이전 값보다 늦다 ([TimeSource.after]). */
    private fun nextUpdate(habit: HabitEntity): Long =
        timeSource.after(Instant.ofEpochMilli(habit.updatedAt)).toEpochMilli()

    private suspend fun save(habit: HabitEntity) {
        habitDao.upsert(habit)
        outbox.record(SyncKind.forHabit(habit.sharedJarId != null), habit.id, Instant.ofEpochMilli(habit.updatedAt))
    }
}
