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
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** 저녁 일기 알림 한 장. 글의 내용은 담지 않는다. 누르면 다이어리가 열린다. */
internal class DiaryReminderNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    /** `notify()` 는 모든 객체가 가진 이름(Object.notify)과 겹쳐 쓸 수 없다. */
    fun remind() {
        val manager = NotificationManagerCompat.from(context)
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!permitted || !manager.areNotificationsEnabled()) {
            Log.i("Reminder", "skip diary reminder: notifications are off for this app")
            return
        }
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.diary_channel_name))
                .setDescription(context.getString(R.string.diary_channel_description))
                .setVibrationEnabled(true)
                .build(),
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setColor(context.getColor(R.color.notification_accent))
            .setContentTitle(context.getString(R.string.diary_reminder_title))
            .setContentText(context.getString(R.string.diary_reminder_text))
            .setContentIntent(openDiary())
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        manager.notify(CHANNEL_ID.hashCode(), notification)
    }

    private fun openDiary(): PendingIntent {
        val launch = requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            .putExtra(AppIntents.EXTRA_OPEN_DIARY, true)
        return PendingIntent.getActivity(
            context,
            CHANNEL_ID.hashCode(),
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val CHANNEL_ID = "diary_reminders"
    }
}
