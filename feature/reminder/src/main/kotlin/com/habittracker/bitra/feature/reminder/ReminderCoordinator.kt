package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 습관·알림 설정이 바뀔 때마다 예약을 맞춘다. 화면들은 설정을 저장만 하고 예약은 여기서 한다
 * (기능 모듈끼리 서로를 모르게: ARCH-01).
 *
 * 한계: 지난번 실행에서 예약했다가 그 뒤 꺼진 알림은 이번 실행에서 모를 수 있다. 그런 예약이 울려도
 * [ReminderNotifier] 가 설정을 다시 보고 보내지 않으므로 화면에 드러나지 않는다.
 */
@Singleton
class ReminderCoordinator @Inject internal constructor(
    private val habitRepository: HabitRepository,
    private val reminderRepository: ReminderRepository,
    private val scheduler: ReminderScheduler,
    private val pending: ReminderPending,
    private val timeSource: TimeSource,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private var scheduled: Set<String> = emptySet()

    fun start() {
        scope.launch {
            combine(
                habitRepository.observeHabits(),
                reminderRepository.observeAll(),
                timeSource.corrections,
            ) { habits, reminders, _ ->
                ReminderPlan.next(habits, reminders, now(), pending.all())
            }.collect { applyPlan(it) }
        }
    }

    /** 재부팅이나 알림을 보낸 직후처럼, 지금 값으로 한 번 다시 예약한다. */
    suspend fun rescheduleAll() {
        val habits = habitRepository.observeHabits().first()
        applyPlan(ReminderPlan.next(habits, reminderRepository.observeAll().first(), now(), pending.all()))
    }

    private suspend fun applyPlan(plan: Map<String, ReminderPlan.Entry>) = mutex.withLock {
        (scheduled - plan.keys).forEach { habitId ->
            scheduler.cancel(habitId)
            pending.remove(habitId)
        }
        plan.forEach { (habitId, entry) ->
            pending.put(habitId, entry.target)
            scheduler.schedule(habitId, entry.fireAt)
        }
        scheduled = plan.keys
    }

    private fun now(): ZonedDateTime = ZonedDateTime.ofInstant(timeSource.now(), timeSource.zone())
}
