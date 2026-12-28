package com.habittracker.bitra.feature.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.elapsedAt
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AlarmManager 로 알림 시각을 예약한다. 정확한 알람 권한(SCHEDULE_EXACT_ALARM)은 쓰지 않는다 (Android 14부터 기본 거부).
 * 대신 Doze(절전) 중에도 울리는 부정확한 예약(setAndAllowWhileIdle)을 써서, 몇 분 늦을 수 있다 (화면에 그렇게 적었다).
 * 기기가 Doze 에 들어가 있으면 시스템 제한으로 더 늦어질 수 있다 (보통 최대 십여 분).
 */
@Singleton
internal class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeSource: TimeSource,
) {
    private val alarms: AlarmManager = requireNotNull(context.getSystemService(AlarmManager::class.java))

    fun schedule(habitId: String, at: Instant) {
        // 알림이 안 온다는 제보를 추적할 수 있게 남긴다 (adb logcat -s Reminder)
        Log.i("Reminder", "schedule habit=$habitId at=$at")
        val fireAt = timeSource.elapsedAt(at)
        alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, fireAt, pendingIntent(habitId))
    }

    fun cancel(habitId: String) {
        alarms.cancel(pendingIntent(habitId))
    }

    /** 습관마다 다른 예약이 되도록 주소(data)에 습관 id 를 넣는다. 같은 id 로 다시 예약하면 앞 예약을 바꾼다. */
    private fun pendingIntent(habitId: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, ReminderReceiver::class.java)
            .setData(Uri.parse("$URI_SCHEME://$habitId"))
            .putExtra(EXTRA_HABIT_ID, habitId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val EXTRA_HABIT_ID = "habit_id"
        private const val URI_SCHEME = "bitra-reminder"
    }
}
