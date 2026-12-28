package com.habittracker.bitra.feature.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.elapsedAt
import com.habittracker.bitra.core.model.ReminderSettings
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
 * 저녁 일기 알림 (2026-12-23). 설정이 바뀔 때마다 다음 알림 하나를 예약하고, 울릴 때 그날 글이 있는지 보고 없을 때만 알린다.
 * 다른 알림처럼 기기 안에서만 울리고 정확한 시각 권한을 쓰지 않아 몇 분 늦을 수 있다.
 */
@Singleton
class DiaryReminderCoordinator @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val diary: DiaryRepository,
    private val notifier: DiaryReminderNotifier,
    private val timeSource: TimeSource,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val alarms: AlarmManager = requireNotNull(context.getSystemService(AlarmManager::class.java))
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private var pending: Instant?
        get() = preferences.getLong(KEY_PENDING, NOTHING).takeIf { it != NOTHING }?.let(Instant::ofEpochMilli)
        set(value) = preferences.edit().putLong(KEY_PENDING, value?.toEpochMilli() ?: NOTHING).apply()

    fun start() {
        scope.launch { timeSource.recheck(settings.diaryReminder).collect { plan(it, now()) } }
    }

    /** 재부팅·시각 변경 뒤에 다시 예약한다. */
    suspend fun reschedule() = plan(settings.diaryReminder.first(), now())

    /** 예약한 시각이 되었다: 그날 글이 없으면 알리고 다음을 예약한다. */
    internal suspend fun ring() {
        val reminder = settings.diaryReminder.first()
        val planned = pending?.atZone(timeSource.zone()) ?: now()
        pending = null
        try {
            val day = DiaryReminderPlan.dayAt(planned)
            if (reminder.isActive && diary.observe(day).first() == null) notifier.remind()
        } finally {
            // 시계가 예약 시각보다 조금 앞서 있어도 방금 울린 알림을 다시 예약하지 않는다
            plan(reminder, now().let { if (it.isBefore(planned)) planned else it })
        }
    }

    private fun now(): ZonedDateTime = timeSource.now().atZone(timeSource.zone())

    private fun plan(reminder: ReminderSettings, from: ZonedDateTime) {
        val at = DiaryReminderPlan.next(reminder, from, pending)
        // 늦어진 알림은 원래 시각을 그대로 남겨, 울리기 전에 다시 계획해도 잃지 않는다
        if (at == null || at > from.toInstant()) pending = at
        Log.i(TAG, "schedule diary at=$at")
        if (at == null) {
            alarms.cancel(alarm())
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, timeSource.elapsedAt(at), alarm())
        }
    }

    private fun alarm(): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, DiaryReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val FILE = "bitra_diary_reminder"
        const val KEY_PENDING = "pending"
        const val NOTHING = -1L
        const val TAG = "Reminder"
    }
}
