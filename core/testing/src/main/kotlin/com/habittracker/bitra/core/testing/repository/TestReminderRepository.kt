package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.model.ReminderSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** 메모리 알림 설정. */
class TestReminderRepository : ReminderRepository {
    val all = MutableStateFlow<Map<String, ReminderSettings>>(emptyMap())

    override fun observeAll(): Flow<Map<String, ReminderSettings>> = all

    override fun get(habitId: String): ReminderSettings = all.value[habitId] ?: ReminderSettings()

    override fun set(habitId: String, settings: ReminderSettings) {
        all.value = all.value + (habitId to settings)
    }

    override fun clear() {
        all.value = emptyMap()
    }
}
