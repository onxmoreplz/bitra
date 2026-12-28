package com.habittracker.bitra.feature.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.habittracker.bitra.core.data.repository.ScheduleRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.elapsedAt
import com.habittracker.bitra.core.model.Schedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 달력 일정이 바뀔 때마다 다음 알림 하나를 예약한다 (2026-12-22). 습관 알림처럼 기기 안에서만 울리고
 * 정확한 시각 권한을 쓰지 않아 몇 분 늦을 수 있다. 예약해 둔 시각은 이 기기에만 남긴다.
 */
@Singleton
class ScheduleReminderCoordinator @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val schedules: ScheduleRepository,
    private val notifier: ScheduleReminderNotifier,
    private val timeSource: TimeSource,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val alarms: AlarmManager = requireNotNull(context.getSystemService(AlarmManager::class.java))
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private var pending: Instant?
        get() = preferences.getLong(KEY_PENDING, NOTHING).takeIf { it != NOTHING }?.let(Instant::ofEpochMilli)
        set(value) = preferences.edit().putLong(KEY_PENDING, value?.toEpochMilli() ?: NOTHING).apply()

    fun start() {
        scope.launch { schedules.observeAll().collect(::plan) }
    }

    /** 재부팅·시각 변경 뒤에 다시 예약한다. */
    suspend fun reschedule() = plan(schedules.observeAll().first())

    /** 예약한 시각이 되었다: 오늘 알릴 것을 알리고 다음을 예약한다. */
    internal suspend fun ring() {
        val all = schedules.observeAll().first()
        pending = null
        try {
            notifier.notify(ScheduleReminderPlan.dueOn(all, timeSource.today()), timeSource.today())
        } finally {
            plan(all)
        }
    }

    private fun plan(all: List<Schedule>) {
        val now = ZonedDateTime.ofInstant(timeSource.now(), timeSource.zone())
        val at = ScheduleReminderPlan.next(all, now, pending)
        // 늦어진 알림은 원래 시각을 그대로 남겨, 울리기 전에 다시 계획해도 잃지 않는다
        if (at == null || at > now.toInstant()) pending = at
        Log.i(TAG, "schedule calendar at=$at")
        if (at == null) {
            alarms.cancel(alarm())
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, timeSource.elapsedAt(at), alarm())
        }
    }

    private fun alarm(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ScheduleReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val FILE = "bitra_calendar_reminder"
        const val KEY_PENDING = "pending"
        const val NOTHING = -1L
        const val TAG = "Reminder"
    }
}
