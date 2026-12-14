package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.data.sync.LocalGoalSync
import com.habittracker.bitra.core.data.sync.MonthlyGoal
import com.habittracker.bitra.core.data.sync.SyncKind
import com.habittracker.bitra.core.data.sync.SyncOutbox
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.DiaryGoals
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 다이어리의 월 목표. 기기에는 SharedPreferences 에 두고(DB 버전을 올리지 않으려는 선택),
 * 로그인하면 계정의 서버 기록과 맞춘다 (2026-12-15). 로그아웃·계정 삭제 때는 기기에서만 지운다.
 */
interface DiaryGoalRepository {
    fun observe(): Flow<DiaryGoals>

    fun setMonthly(month: YearMonth, text: String)

    fun clear()
}

/**
 * 키: 글은 `m:2026-12`, 바꾼 시각은 `u:2026-12`. 지운 목표는 빈 글로 남긴다.
 * 시각이 없는 옛 목표는 가장 오래된 것으로 봐서, 서버에 같은 달이 있으면 서버 쪽이 이긴다.
 */
@Singleton
internal class PreferencesDiaryGoalRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val outbox: SyncOutbox,
    private val timeSource: TimeSource,
) : DiaryGoalRepository, LocalGoalSync {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(readGoals())

    override fun observe(): Flow<DiaryGoals> = state.asStateFlow()

    override fun setMonthly(month: YearMonth, text: String) {
        val goal = MonthlyGoal(month, DiaryGoals.normalize(text), timeSource.now())
        saveGoals(listOf(goal))
        outbox.record(SyncKind.GOAL, goal.syncId, goal.updatedAt)
    }

    override fun allGoals(): List<MonthlyGoal> = preferences.all.mapNotNull { (key, value) ->
        val month = key.removePrefix(MONTH_PREFIX).takeIf { key.startsWith(MONTH_PREFIX) }
            ?.let { runCatching { YearMonth.parse(it) }.getOrNull() }
        val text = value as? String
        if (month != null && text != null) {
            MonthlyGoal(month, text, Instant.ofEpochMilli(preferences.getLong(UPDATED_PREFIX + month, 0L)))
        } else {
            null
        }
    }

    override fun saveGoals(goals: List<MonthlyGoal>) {
        val editor = preferences.edit()
        goals.forEach {
            editor.putString(MONTH_PREFIX + it.month, it.text)
            editor.putLong(UPDATED_PREFIX + it.month, it.updatedAt.toEpochMilli())
        }
        editor.apply()
        state.value = readGoals()
    }

    override fun clear() {
        preferences.edit().clear().apply()
        state.value = DiaryGoals()
    }

    private fun readGoals(): DiaryGoals =
        DiaryGoals(monthly = allGoals().filter { it.text.isNotEmpty() }.associate { it.month to it.text })

    private companion object {
        const val FILE = "diary_goals"
        const val MONTH_PREFIX = "m:"
        const val UPDATED_PREFIX = "u:"
    }
}
