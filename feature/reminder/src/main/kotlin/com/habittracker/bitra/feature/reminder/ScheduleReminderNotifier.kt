package com.habittracker.bitra.feature.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habittracker.bitra.core.model.AppIntents
import com.habittracker.bitra.core.model.Schedule
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject

/** 달력 일정 알림: 일정마다 한 장. 제목은 일정 이름, 글은 오늘인지 내일인지. 누르면 달력이 열린다. */
internal class ScheduleReminderNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    fun notify(due: List<Schedule>, today: LocalDate) {
        if (due.isEmpty()) return
        val manager = NotificationManagerCompat.from(context)
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!permitted || !manager.areNotificationsEnabled()) {
            Log.i("Reminder", "skip calendar reminder: notifications are off for this app")
            return
        }
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.schedule_channel_name))
                .setDescription(context.getString(R.string.schedule_channel_description))
                .setVibrationEnabled(true)
                .build(),
        )
        due.forEach { schedule ->
            val text = if (schedule.startsOn(today)) R.string.schedule_today else R.string.schedule_tomorrow
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_reminder)
                .setColor(context.getColor(R.color.notification_accent))
                .setContentTitle(schedule.title)
                .setContentText(context.getString(text))
                .setContentIntent(openCalendar())
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            manager.notify(schedule.id.hashCode(), notification)
        }
    }

    private fun openCalendar(): PendingIntent {
        val launch = requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            .putExtra(AppIntents.EXTRA_OPEN_CALENDAR, true)
        return PendingIntent.getActivity(
            context,
            CHANNEL_ID.hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val CHANNEL_ID = "calendar_reminders"
    }
}
