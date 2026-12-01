package com.example.habittracker.feature.habitdetail

import com.example.habittracker.core.model.BeadDrop
import com.example.habittracker.core.model.Habit
import java.time.LocalDate
import java.time.ZoneId

internal object HabitDetailReducer {

    fun reduce(state: HabitDetailState, intent: HabitDetailIntent): HabitDetailState = when (intent) {
        HabitDetailIntent.DropBead -> if (state.canDropBead) state.copy(showUndo = true) else state
        HabitDetailIntent.UndoLastBead -> state.copy(showUndo = false)
        HabitDetailIntent.StartNewJar ->
            if (state.isJarFullPending) state.copy(acknowledgedFullAt = state.totalBeads) else state
        HabitDetailIntent.DismissUndo -> state.copy(showUndo = false)
    }

    fun reduce(
        state: HabitDetailState,
        habit: Habit?,
        drops: List<BeadDrop>,
        today: LocalDate,
        zone: ZoneId,
    ): HabitDetailState {
        if (habit == null) return state.copy(isLoading = false, isMissing = true)
        val active = drops.filter { it.isActive }
        return state.copy(
            isLoading = false,
            isMissing = false,
            title = habit.title,
            subtitle = habit.subtitle,
            beadStyle = habit.beadStyle,
            startDate = habit.startDate,
            today = today,
            totalBeads = active.size,
            todayBeads = active.count { it.droppedAt.atZone(zone).toLocalDate() == today },
        )
    }
}
