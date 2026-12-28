package com.habittracker.bitra.feature.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.habittracker.bitra.core.data.time.elapsedAt
import com.habittracker.bitra.core.model.DayPart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZonedDateTime

/** 위젯의 모습이 다음에 바뀌는 때: 아침(낮의 색), 밤(밤의 색), 자정(오늘 담은 수가 0). */
internal fun nextWidgetTurn(now: ZonedDateTime): ZonedDateTime {
    val today = now.toLocalDate()
    val turns = listOf(DayPart.MORNING, DayPart.NIGHT).map { today.atTime(it.from).atZone(now.zone) } +
        today.plusDays(1).atStartOfDay(now.zone)
    return turns.first { it.isAfter(now) }
}

/**
 * 앱이 꺼져 있어도 밤과 아침, 자정에 위젯을 다시 그린다 (2026-12-28). 1시간 주기 갱신만으로는 한 시간 넘게 늦을 수 있다.
 * 기기를 깨우지 않는 예약이라 배터리를 쓰지 않는다: 화면이 꺼져 있으면 다음에 깨어날 때 바뀐다.
 */
class WidgetTurnReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        scheduleWidgetTurn(context)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                runCatching { BitraWidget().updateAll(context) }
                    .onFailure { Log.w("WidgetTurn", "widget refresh failed", it) }
            } finally {
                pending.finish()
            }
        }
    }
}

internal fun scheduleWidgetTurn(context: Context) {
    val time = context.widgetEntryPoint().timeSource()
    val next = nextWidgetTurn(time.now().atZone(time.zone())).toInstant()
    alarms(context).setWindow(AlarmManager.ELAPSED_REALTIME, time.elapsedAt(next), WINDOW_MILLIS, turnIntent(context))
}

internal fun cancelWidgetTurn(context: Context) = alarms(context).cancel(turnIntent(context))

private fun alarms(context: Context): AlarmManager = requireNotNull(context.getSystemService(AlarmManager::class.java))

private fun turnIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
    context,
    0,
    Intent(context, WidgetTurnReceiver::class.java),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)

/** 시스템이 허용하는 가장 짧은 폭 (Android 12+). */
private const val WINDOW_MILLIS = 10 * 60 * 1000L
