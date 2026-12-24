package com.habittracker.bitra.feature.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.habittracker.bitra.core.data.time.TrustedClockSync
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 리시버는 Hilt 가 만드는 객체가 아니라서 진입점으로 꺼낸다. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ReminderEntryPoint {
    fun coordinator(): ReminderCoordinator

    fun notifier(): ReminderNotifier

    fun pending(): ReminderPending

    fun schedules(): ScheduleReminderCoordinator

    fun diary(): DiaryReminderCoordinator

    fun clock(): TrustedClockSync
}

private fun Context.reminders(): ReminderEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, ReminderEntryPoint::class.java)

/** 리시버의 일은 DB 를 잠깐 읽는 정도라 goAsync 로 끝날 때까지 프로세스를 붙잡아 둔다 (최대 약 10초). */
private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private fun BroadcastReceiver.runAsync(work: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        runCatching { work() }.onFailure { Log.w("Reminder", "reminder work failed", it) }
        pending.finish()
    }
}

/** 예약한 시각: 보낼지 판단해 보내고, 다음 알림을 예약한다. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getStringExtra(ReminderScheduler.EXTRA_HABIT_ID) ?: return
        val entryPoint = context.reminders()
        runAsync {
            // 알림을 보내다 실패해도 다음 알림은 예약한다. 예약이 한 번 끊기면 앱을 다시 열 때까지 알림이 멈춘다
            try {
                // 이 알림은 울렸다: 늦어진 알림으로 남지 않게 먼저 지운다
                entryPoint.pending().remove(habitId)
                entryPoint.notifier().remindIfDue(habitId)
            } finally {
                entryPoint.coordinator().rescheduleAll()
            }
        }
    }
}

/** 재부팅·시각 변경·앱 업데이트: 예약이 사라지거나 어긋나므로 다시 예약한다. */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val entryPoint = context.reminders()
        // 기기 시각이 바뀐 것이면 앱의 시계(서버 시각 기준)는 그대로 두고 기기 시계와의 차이만 새로 적는다
        entryPoint.clock().onDeviceTimeChanged()
        runAsync {
            entryPoint.coordinator().rescheduleAll()
            entryPoint.schedules().reschedule()
            entryPoint.diary().reschedule()
        }
    }
}

/** 달력 일정 알림 시각이 되었다. */
class ScheduleReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val entryPoint = context.reminders()
        runAsync { entryPoint.schedules().ring() }
    }
}

/** 저녁 일기 알림 시각이 되었다. */
class DiaryReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val entryPoint = context.reminders()
        runAsync { entryPoint.diary().ring() }
    }
}
