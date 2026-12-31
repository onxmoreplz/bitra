package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.data.time.TimeCorrections
import com.habittracker.bitra.core.model.EventBeads
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.MonthDay
import javax.inject.Inject

/** 값 모양은 "--12-25" (ISO 월·일). 병 속 구슬의 모양은 [EventBeads] 가 정하므로 읽거나 바꿀 때 거기에도 알린다. */
internal class PreferencesBirthdayRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val corrections: TimeCorrections,
) : BirthdayRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        preferences.getString(KEY, null)?.let { runCatching { MonthDay.parse(it) }.getOrNull() },
    )

    init {
        EventBeads.birthday = state.value
    }

    override val birthday: StateFlow<MonthDay?> = state.asStateFlow()

    override fun set(birthday: MonthDay?) {
        if (birthday == state.value) return
        preferences.edit().putString(KEY, birthday?.toString()).apply()
        EventBeads.birthday = birthday
        state.value = birthday
        // 이미 그려 둔 병과 오늘의 구슬을 새 생일로 다시 정한다
        corrections.corrected()
    }

    private companion object {
        const val FILE = "bitra_birthday"
        const val KEY = "birthday"
    }
}
