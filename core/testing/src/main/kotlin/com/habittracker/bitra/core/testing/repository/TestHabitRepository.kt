package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.CreateHabitResult
import com.habittracker.bitra.core.data.repository.HabitDraft
import com.habittracker.bitra.core.data.repository.HabitEdit
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.model.Habit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.Instant

/** 저장 규칙 없이 메모리에 담는 습관 저장소. [creation]으로 생성 허용 여부를 정한다. */
class TestHabitRepository(
    var creation: HabitCreation = HabitCreation.Allowed,
) : HabitRepository {
    val habits = MutableStateFlow<List<Habit>>(emptyList())
    val createdDrafts = mutableListOf<HabitDraft>()
    val deletedIds = mutableListOf<String>()

    /** 로그인하며 옮기지 못한 비회원 습관 수. 테스트가 직접 넣는다. */
    val guestsOverLimitCount = MutableStateFlow(0)

    override val guestsOverLimit: Flow<Int> = guestsOverLimitCount

    override fun acknowledgeGuestsOverLimit() {
        guestsOverLimitCount.value = 0
    }

    override fun observeHabits(): Flow<List<Habit>> = habits

    override fun observeHabit(id: String): Flow<Habit?> = habits.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun checkCreate(): HabitCreation = creation

    override suspend fun updateHabit(id: String, edit: HabitEdit) {
        habits.value = habits.value.map { habit ->
            if (habit.id != id) {
                habit
            } else {
                habit.copy(
                    title = edit.title.trim().ifEmpty { habit.title },
                    jarSize = if (edit.jarSize.beads > habit.jarSize.beads) edit.jarSize else habit.jarSize,
                    dailyLimit = edit.dailyLimit,
                )
            }
        }
    }

    override suspend fun sealJar(id: String, totalBeads: Int) {
        habits.value = habits.value.map { if (it.id == id) it.copy(sealedAtBeads = totalBeads) else it }
    }

    override suspend fun deleteHabit(id: String) {
        deletedIds += id
        habits.value = habits.value.filterNot { it.id == id }
    }

    override suspend fun createHabit(draft: HabitDraft): CreateHabitResult {
        if (creation != HabitCreation.Allowed) return CreateHabitResult.Blocked(creation)
        createdDrafts += draft
        val habit = Habit(
            id = "habit-${createdDrafts.size}",
            title = draft.title,
            subtitle = draft.subtitle,
            startDate = draft.startDate,
            beadStyle = draft.beadStyle,
            createdAt = Instant.EPOCH,
            updatedAt = Instant.EPOCH,
            jarSize = draft.jarSize,
            dailyLimit = draft.dailyLimit,
        )
        habits.value = habits.value + habit
        return CreateHabitResult.Created(habit)
    }
}
