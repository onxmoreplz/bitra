package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.model.ReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 습관마다의 알림 설정. 이 기기에만 둔다 (Room·서버가 아니라 SharedPreferences).
 * 알림 예약이 기기마다 따로이기도 하고, DB 버전을 올리지 않고 붙이기 위해서다.
 * 로그아웃·계정 삭제로 기기 기록을 지울 때 함께 지운다.
 */
interface ReminderRepository {
    /** 습관 id → 설정. 설정한 적 없는 습관은 없다(= 꺼짐). */
    fun observeAll(): Flow<Map<String, ReminderSettings>>

    fun get(habitId: String): ReminderSettings

    fun set(habitId: String, settings: ReminderSettings)

    fun clear()
}

/** 값 모양: "1;20:00;1,2,3,4,5,6,7" (켜짐;시각;요일 번호). */
@Singleton
internal class PreferencesReminderRepository @Inject constructor(
    @ApplicationContext context: Context,
) : ReminderRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(readAll())

    override fun observeAll(): Flow<Map<String, ReminderSettings>> = state.asStateFlow()

    override fun get(habitId: String): ReminderSettings = state.value[habitId] ?: ReminderSettings()

    override fun set(habitId: String, settings: ReminderSettings) {
        preferences.edit().putString(habitId, encode(settings)).apply()
        state.value = state.value + (habitId to settings)
    }

    override fun clear() {
        preferences.edit().clear().apply()
        state.value = emptyMap()
    }

    private fun readAll(): Map<String, ReminderSettings> = preferences.all.mapNotNull { (id, value) ->
        (value as? String)?.let(::decode)?.let { id to it }
    }.toMap()

    private fun encode(settings: ReminderSettings): String = listOf(
        if (settings.enabled) "1" else "0",
        settings.time.toString(),
        settings.days.sorted().joinToString(",") { it.value.toString() },
    ).joinToString(SEPARATOR)

    private fun decode(raw: String): ReminderSettings? = runCatching {
        val (enabled, time, days) = raw.split(SEPARATOR)
        ReminderSettings(
            enabled = enabled == "1",
            time = LocalTime.parse(time),
            days = days.split(",").filter(String::isNotEmpty).map { DayOfWeek.of(it.toInt()) }.toSet(),
        )
    }.getOrNull()

    private companion object {
        const val FILE = "bitra_reminders"
        const val SEPARATOR = ";"
    }
}
