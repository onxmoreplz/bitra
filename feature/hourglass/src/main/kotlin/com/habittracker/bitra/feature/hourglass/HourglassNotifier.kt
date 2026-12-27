package com.habittracker.bitra.feature.hourglass

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.annotation.StringRes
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
        createChannel(RUNNING_CHANNEL, NotificationManagerCompat.IMPORTANCE_LOW, R.string.hourglass_channel_running) {
            setVibrationEnabled(false)
        }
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
        // 알림음은 채널을 만들 때만 정해진다: 기본 알림음이던 첫 채널은 지우고 새 이름으로 만든다
        NotificationManagerCompat.from(context).deleteNotificationChannel(OLD_DONE_CHANNEL)
        createChannel(DONE_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH, R.string.hourglass_channel_done) {
            setSound(bowl(), BowlAudio)
            setVibrationEnabled(true)
            setVibrationPattern(longArrayOf(0, SOFT_VIBRATION_MILLIS))
        }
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

    private fun createChannel(
        id: String,
        importance: Int,
        @StringRes name: Int,
        finish: NotificationChannelCompat.Builder.() -> Unit,
    ) = NotificationManagerCompat.from(context).createNotificationChannel(
        NotificationChannelCompat.Builder(id, importance).setName(context.getString(name)).apply(finish).build(),
    )

    /** 놋그릇을 한 번 친 소리. 리소스 번호는 빌드마다 바뀔 수 있어 이름으로 가리킨다. */
    private fun bowl(): Uri = Uri.Builder()
        .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
        .authority(context.packageName)
        .appendPath("raw")
        .appendPath(context.resources.getResourceEntryName(R.raw.hourglass_bowl))
        .build()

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
        private const val OLD_DONE_CHANNEL = "hourglass_done"
        private const val DONE_CHANNEL = "hourglass_bowl"
        private const val SOFT_VIBRATION_MILLIS = 300L
        private val BowlAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        private val DONE_ID = DONE_CHANNEL.hashCode()

        /** 다 떨어진 것을 화면에서 보았으면 알림은 치운다. */
        fun clearFinished(context: Context) = NotificationManagerCompat.from(context).cancel(DONE_ID)
    }
}
