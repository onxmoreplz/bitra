package com.example.habittracker.core.data.repository

import com.example.habittracker.core.domain.HabitCreation
import com.example.habittracker.core.model.BeadStyle
import com.example.habittracker.core.model.Habit
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeHabits(): Flow<List<Habit>>

    fun observeHabit(id: String): Flow<Habit?>

    /** 지금 새 습관을 만들 수 있는지. 생성 화면에 들어가기 전에 로그인 시트를 띄울지 판단한다. */
    suspend fun checkCreate(): HabitCreation

    suspend fun createHabit(draft: HabitDraft): CreateHabitResult
}

data class HabitDraft(
    val title: String,
    val subtitle: String?,
    val startDate: LocalDate,
    val beadStyle: BeadStyle,
)

sealed interface CreateHabitResult {
    data class Created(val habit: Habit) : CreateHabitResult

    /** 제한에 걸려 만들지 않았다. [reason]은 NeedsSignIn 또는 NeedsUpgrade. */
    data class Blocked(val reason: HabitCreation) : CreateHabitResult
}
