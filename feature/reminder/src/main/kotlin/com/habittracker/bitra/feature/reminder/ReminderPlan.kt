package com.habittracker.bitra.feature.reminder

import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** 지금 예약해 둘 알림: 습관 id → 다음 알림. 지운 습관과 꺼진 알림은 빠진다. */
internal object ReminderPlan {
    /** 예약했던 시각이 지났는데 아직 울리지 않았으면 이 시간 안에서는 오늘 알림을 잃지 않고 바로 울린다. */
    private val OVERDUE_GRACE: Duration = Duration.ofHours(2)

    /**
     * @property target 알림이 원래 오기로 한 시각 (화면에서 고른 시각)
     * @property fireAt 알람을 실제로 맞출 시각. 늦어진 알림은 [target] 이 지났어도 지금으로 맞춘다
     */
    data class Entry(val target: Instant, val fireAt: Instant)

    /**
     * [pending] 은 지난번에 예약해 두고 아직 울리지 않은 [Entry.target] 이다.
     * Doze 로 알람이 몇 분 늦어지는 사이 앱이 켜지거나 기록이 동기화되어 계획을 다시 세우면, 지나간 시각 기준으로
     * 내일 시각을 새로 잡아 오늘 알림이 통째로 사라졌다. 같은 시각이 설정에서 그대로 나오고 늦은 지 2시간 안이면
     * 그 알림을 유지해 바로 울린다. 시각·요일을 고쳤거나 껐다면 그대로 새 설정을 따른다.
     */
    fun next(
        habits: List<Habit>,
        reminders: Map<String, ReminderSettings>,
        now: ZonedDateTime,
        pending: Map<String, Instant> = emptyMap(),
    ): Map<String, Entry> = habits
        .filter { it.isActive }
        .mapNotNull { habit ->
            val settings = reminders[habit.id] ?: return@mapNotNull null
            val overdue = pending[habit.id]?.takeIf { isStillDue(settings, it, now) }
            val entry = if (overdue != null) {
                Entry(overdue, now.toInstant())
            } else {
                settings.nextAfter(now)?.toInstant()?.let { Entry(it, it) }
            }
            entry?.let { habit.id to it }
        }
        .toMap()

    private fun isStillDue(settings: ReminderSettings, target: Instant, now: ZonedDateTime): Boolean {
        val late = Duration.between(target, now.toInstant())
        val sameSlot = settings.nextAfter(target.atZone(now.zone).minusSeconds(1))?.toInstant() == target
        return !late.isNegative && late <= OVERDUE_GRACE && sameSlot
    }
}
