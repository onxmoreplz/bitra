package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.model.DiaryGoals
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 다이어리의 평생 목표·월 목표. 이 기기에만 둔다 (SharedPreferences, 서버로 동기화하지 않음).
 * DB 버전을 올리지 않고 붙이기 위해서다. 로그아웃·계정 삭제로 기기 기록을 지울 때 함께 지운다.
 */
interface DiaryGoalRepository {
    fun observe(): Flow<DiaryGoals>

    fun setLifetime(text: String)

    fun setMonthly(month: YearMonth, text: String)

    fun clear()
}

/** 키: 평생 목표는 `lifetime`, 월 목표는 `m:2026-12`. 값은 글자 그대로. 빈 글은 키를 지운다. */
@Singleton
internal class PreferencesDiaryGoalRepository @Inject constructor(
    @ApplicationContext context: Context,
) : DiaryGoalRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(readAll())

    override fun observe(): Flow<DiaryGoals> = state.asStateFlow()

    override fun setLifetime(text: String) {
        val clean = DiaryGoals.normalize(text)
        put(LIFETIME_KEY, clean)
        state.value = state.value.copy(lifetime = clean)
    }

    override fun setMonthly(month: YearMonth, text: String) {
        val clean = DiaryGoals.normalize(text)
        put(MONTH_PREFIX + month, clean)
        state.value = state.value.copy(
            monthly = if (clean.isEmpty()) state.value.monthly - month else state.value.monthly + (month to clean),
        )
    }

    override fun clear() {
        preferences.edit().clear().apply()
        state.value = DiaryGoals()
    }

    private fun put(key: String, text: String) {
        preferences.edit().apply { if (text.isEmpty()) remove(key) else putString(key, text) }.apply()
    }

    private fun readAll(): DiaryGoals {
        val all = preferences.all
        val monthly = all.mapNotNull { (key, value) ->
            val month = key.removePrefix(MONTH_PREFIX).takeIf { key.startsWith(MONTH_PREFIX) }
                ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
            val text = value as? String
            if (month != null && text != null) month to text else null
        }.toMap()
        return DiaryGoals(lifetime = all[LIFETIME_KEY] as? String ?: "", monthly = monthly)
    }

    private companion object {
        const val FILE = "diary_goals"
        const val LIFETIME_KEY = "lifetime"
        const val MONTH_PREFIX = "m:"
    }
}
