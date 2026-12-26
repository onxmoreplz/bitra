package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.HourglassRun
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import javax.inject.Inject

/** SharedPreferences 에 둔다. 화면·알림·메인 선반이 같은 값을 보도록 메모리 상태를 함께 갖는다 (싱글턴). */
internal class PreferencesHourglassRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val timeSource: TimeSource,
) : HourglassRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val mutableMinutes = MutableStateFlow(
        preferences.getInt(KEY_MINUTES, HourglassRun.DEFAULT_MINUTES)
            .coerceIn(HourglassRun.MIN_MINUTES, HourglassRun.MAX_MINUTES),
    )
    private val mutableRun = MutableStateFlow(readRun())

    override val run: StateFlow<HourglassRun?> = mutableRun.asStateFlow()
    override val minutes: StateFlow<Int> = mutableMinutes.asStateFlow()
    override val askedForNotifications: Boolean get() = preferences.getBoolean(KEY_ASKED, false)

    override fun turnOver(minutes: Int) {
        val poured = minutes.coerceIn(HourglassRun.MIN_MINUTES, HourglassRun.MAX_MINUTES)
        val run = HourglassRun(timeSource.now(), poured)
        mutableMinutes.value = poured
        mutableRun.value = run
        preferences.edit().putInt(KEY_MINUTES, poured).putLong(KEY_STARTED_AT, run.startedAt.toEpochMilli()).apply()
    }

    override fun clear() {
        mutableRun.value = null
        preferences.edit().remove(KEY_STARTED_AT).apply()
    }

    override fun markAskedForNotifications() = preferences.edit().putBoolean(KEY_ASKED, true).apply()

    private fun readRun(): HourglassRun? {
        val startedAt = preferences.getLong(KEY_STARTED_AT, 0L)
        return if (startedAt == 0L) null else HourglassRun(Instant.ofEpochMilli(startedAt), mutableMinutes.value)
    }

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_MINUTES = "hourglass_minutes"
        const val KEY_STARTED_AT = "hourglass_started_at"
        const val KEY_ASKED = "hourglass_asked_notifications"
    }
}
