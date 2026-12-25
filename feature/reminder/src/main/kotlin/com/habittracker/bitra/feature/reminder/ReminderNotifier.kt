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
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.BeadDropRule
import com.habittracker.bitra.core.domain.ReminderRule
import com.habittracker.bitra.core.model.AppIntents
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarProgress
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** 알림 시각이 되면 보낼지 판단하고([ReminderRule]) 알림을 띄운다. 오늘 이미 담았으면 보내지 않는다. */
internal class ReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val habitRepository: HabitRepository,
    private val beadRepository: BeadRepository,
    private val reminderRepository: ReminderRepository,
    private val habitLocks: HabitLocks,
    private val timeSource: TimeSource,
) {
    suspend fun remindIfDue(habitId: String) {
        val habit = habitRepository.observeHabit(habitId).first()
        val drops = beadRepository.observeDrops(habitId).first()
        val today = timeSource.today()
        val todayBeads = BeadDropRule.countOn(drops, today, timeSource.zone())
        // 구독이 끝나 담을 수 없는 습관은 재촉하지 않는다
        val locked = habitId in habitLocks.lockedIds.first()
        val due = ReminderRule.shouldRemind(habit, reminderRepository.get(habitId), todayBeads, today)
        if (habit != null && due && !locked) {
            post(habit, beadsInJar = JarProgress(drops.size, habit.jarSize.beads).beadsInCurrentJar)
        } else {
            // 알림이 안 온다는 제보를 추적할 수 있게, 보내지 않은 이유를 남긴다 (adb logcat -s Reminder)
            Log.i(TAG, "skip reminder: habit=${habit != null} locked=$locked todayBeads=$todayBeads")
        }
    }

    private fun post(habit: Habit, beadsInJar: Int) {
        val manager = NotificationManagerCompat.from(context)
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!permitted || !manager.areNotificationsEnabled()) {
            Log.i(TAG, "skip reminder: notifications are off for this app")
            return
        }
        // 채널 중요도는 한 번 만들면 앱이 못 올린다. 기본 중요도 채널은 상단바에만 조용히 쌓이므로,
        // 새 ID 로 높음(헤드업) 채널을 만들고 옛 채널은 지운다 (2026-12-15)
        manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.reminder_channel_name))
                .setDescription(context.getString(R.string.reminder_channel_description))
                .setVibrationEnabled(true)
                .build(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(context.getColor(R.color.notification_accent))
            .setContentTitle(habit.title)
            .setContentText(context.getString(R.string.reminder_notification_text, beadsInJar, habit.jarSize.beads))
            .setContentIntent(openHabit(habit.id))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(habit.id.hashCode(), notification)
    }

    /** 알림을 누르면 그 병 화면을 연다. 앱이 열려 있으면 새로 만들지 않고 그리로 보낸다. */
    private fun openHabit(habitId: String): PendingIntent {
        val launch = requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            .putExtra(AppIntents.EXTRA_OPEN_HABIT_ID, habitId)
        return PendingIntent.getActivity(
            context,
            habitId.hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val CHANNEL_ID = "habit_reminders_high"
        const val LEGACY_CHANNEL_ID = "habit_reminders"
        const val TAG = "Reminder"
    }
}
