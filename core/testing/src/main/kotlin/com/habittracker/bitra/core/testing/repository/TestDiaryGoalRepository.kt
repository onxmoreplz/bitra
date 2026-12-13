package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.model.DiaryGoals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.YearMonth

/** 메모리 다이어리 목표. */
class TestDiaryGoalRepository : DiaryGoalRepository {
    val goals = MutableStateFlow(DiaryGoals())

    override fun observe(): Flow<DiaryGoals> = goals

    override fun setLifetime(text: String) {
        goals.value = goals.value.copy(lifetime = DiaryGoals.normalize(text))
    }

    override fun setMonthly(month: YearMonth, text: String) {
        val clean = DiaryGoals.normalize(text)
        goals.value = goals.value.copy(
            monthly = if (clean.isEmpty()) goals.value.monthly - month else goals.value.monthly + (month to clean),
        )
    }

    override fun clear() {
        goals.value = DiaryGoals()
    }
}
