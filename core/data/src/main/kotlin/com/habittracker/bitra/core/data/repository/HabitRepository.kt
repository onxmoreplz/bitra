package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

interface HabitRepository {
    fun observeHabits(): Flow<List<Habit>>

    fun observeHabit(id: String): Flow<Habit?>

    /** 지금 새 습관을 만들 수 있는지. 생성 화면에 들어가기 전에 로그인 시트를 띄울지 판단한다. */
    suspend fun checkCreate(): HabitCreation

    suspend fun createHabit(draft: HabitDraft): CreateHabitResult

    /**
     * 제목·병 크기·하루 한도를 바꾼다. 병은 키울 수만 있고 줄일 수 없다(담은 구슬이 넘칠 수 있어서).
     * 제목이 비어 있으면 제목은 그대로 둔다.
     */
    suspend fun updateHabit(id: String, edit: HabitEdit)

    /**
     * 꽉 찬 병을 봉인했다고 저장한다. [totalBeads] 는 봉인할 때 담겨 있던 구슬 수다.
     * 저장해 두어야 화면을 다시 열거나 다른 기기·위젯에서도 새 병이 이어진다.
     */
    suspend fun sealJar(id: String, totalBeads: Int)

    /**
     * 로그인하며 계정에 옮기지 못하고 이 기기에서 지운 비회원 습관 수 (무료 한도, 2026-12-16). 0 이면 알릴 것이 없다.
     * 목록 화면이 한 번 안내하고 [acknowledgeDroppedGuestHabits] 를 부른다.
     */
    val droppedGuestHabits: Flow<Int> get() = flowOf(0)

    fun acknowledgeDroppedGuestHabits() = Unit

    /** 습관을 지운다. 기록은 `deletedAt` 만 찍는 소프트 삭제라 다른 기기와 병합해도 되살아나지 않는다 (ARCH-05). */
    suspend fun deleteHabit(id: String)
}

data class HabitDraft(
    val title: String,
    val subtitle: String?,
    val startDate: LocalDate,
    val beadStyle: BeadStyle,
    val jarSize: JarSize = JarSize.LARGE,
    val dailyLimit: Int = DailyLimits.FALLBACK,
)

data class HabitEdit(
    val title: String,
    val jarSize: JarSize,
    val dailyLimit: Int,
)

sealed interface CreateHabitResult {
    data class Created(val habit: Habit) : CreateHabitResult

    /** 제한에 걸려 만들지 않았다. [reason]은 NeedsSignIn 또는 NeedsUpgrade. */
    data class Blocked(val reason: HabitCreation) : CreateHabitResult
}
