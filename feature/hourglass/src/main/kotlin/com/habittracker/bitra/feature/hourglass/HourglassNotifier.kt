package com.habittracker.bitra.feature.hourglass

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.AppIntents
import com.habittracker.bitra.core.model.HourglassRun
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Date
import javax.inject.Inject

/** 모래시계 알림 두 가지: 흐르는 동안 조용히 떠 있는 카운트다운과, 다 떨어졌을 때 울리는 알림. */
internal class HourglassNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeSource: TimeSource,
) {
    /** 흐르는 동안의 알림. 남은 시간은 시스템이 세므로 초마다 다시 보내지 않는다. */
    fun running(run: HourglassRun): Notification {
        channel(RUNNING_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW, R.string.hourglass_channel_running)
        val end = timeSource.onDeviceClock(run.endsAt)
        val until = DateFormat.getTimeFormat(context).format(Date(end))
        return builder(RUNNING_CHANNEL)
            .setContentTitle(context.getString(R.string.hourglass_running_title))
            .setContentText(context.getString(R.string.hourglass_running_text, run.minutes, until))
            .setWhen(end)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, context.getString(R.string.hourglass_stop), HourglassService.stopIntent(context))
            .build()
    }

    fun finished(run: HourglassRun) {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!permitted) return
        channel(DONE_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH, R.string.hourglass_channel_done)
        val notification = builder(DONE_CHANNEL)
            .setContentTitle(context.getString(R.string.hourglass_done_title))
            .setContentText(
                context.resources.getQuantityString(R.plurals.hourglass_done_text, run.minutes, run.minutes),
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(DONE_ID, notification)
    }

    private fun builder(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_reminder)
        .setColor(context.getColor(R.color.notification_accent))
        .setContentIntent(openHourglass())

    private fun channel(id: String, importance: Int, name: Int) = NotificationManagerCompat.from(context)
        .createNotificationChannel(
            NotificationChannelCompat.Builder(id, importance)
                .setName(context.getString(name))
                .setVibrationEnabled(importance == NotificationManagerCompat.IMPORTANCE_HIGH)
                .build(),
        )

    private fun openHourglass(): PendingIntent {
        val launch = requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
            .putExtra(AppIntents.EXTRA_OPEN_HOURGLASS, true)
        return PendingIntent.getActivity(
            context,
            RUNNING_ID,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        val RUNNING_ID = "hourglass_running".hashCode()
        private const val RUNNING_CHANNEL = "hourglass_running"
        private const val DONE_CHANNEL = "hourglass_done"
        private val DONE_ID = DONE_CHANNEL.hashCode()

        /** 다 떨어진 것을 화면에서 보았으면 알림은 치운다. */
        fun clearFinished(context: Context) = NotificationManagerCompat.from(context).cancel(DONE_ID)
    }
}
