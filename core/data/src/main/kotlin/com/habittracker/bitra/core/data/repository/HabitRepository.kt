package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeHabits(): Flow<List<Habit>>

    fun observeHabit(id: String): Flow<Habit?>

    /** 지금 새 습관을 만들 수 있는지. 생성 화면에 들어가기 전에 로그인 시트를 띄울지 판단한다. */
    suspend fun checkCreate(): HabitCreation

    suspend fun createHabit(draft: HabitDraft): CreateHabitResult

    /** 습관을 지운다. 기록은 `deletedAt` 만 찍는 소프트 삭제라 다른 기기와 병합해도 되살아나지 않는다 (ARCH-05). */
    suspend fun deleteHabit(id: String)
}

data class HabitDraft(
    val title: String,
    val subtitle: String?,
    val startDate: LocalDate,
    val beadStyle: BeadStyle,
    val jarSize: JarSize = JarSize.LARGE,
    val dailyLimit: Int? = null,
)

sealed interface CreateHabitResult {
    data class Created(val habit: Habit) : CreateHabitResult

    /** 제한에 걸려 만들지 않았다. [reason]은 NeedsSignIn 또는 NeedsUpgrade. */
    data class Blocked(val reason: HabitCreation) : CreateHabitResult
}
