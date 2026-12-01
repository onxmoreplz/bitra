package com.example.habittracker.feature.habitdetail

import com.example.habittracker.core.model.BeadDrop
import com.example.habittracker.core.model.BeadPosition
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
        is HabitDetailIntent.PileSettled -> state
    }

    /** 무더기가 멈췄을 때 저장할 위치: 장면과 병의 구슬 수가 같고, 아직 위치가 없는 구슬만. */
    fun positionsToSave(state: HabitDetailState, positions: List<BeadPosition>): Map<String, BeadPosition> {
        val jar = state.jarDrops
        if (positions.size != jar.size) return emptyMap()
        return jar.zip(positions)
            .filter { (drop, _) -> drop.restingPosition == null }
            .associate { (drop, position) -> drop.id to position }
    }

    fun reduce(
        state: HabitDetailState,
        habit: Habit?,
        drops: List<BeadDrop>,
        today: LocalDate,
        zone: ZoneId,
    ): HabitDetailState {
        if (habit == null) return state.copy(isLoading = false, isMissing = true)
        val active = drops.filter { it.isActive }.sortedWith(compareBy<BeadDrop> { it.droppedAt }.thenBy { it.id })
        return state.copy(
            isLoading = false,
            isMissing = false,
            title = habit.title,
            subtitle = habit.subtitle,
            beadStyle = habit.beadStyle,
            startDate = habit.startDate,
            today = today,
            drops = active,
            totalBeads = active.size,
            todayBeads = active.count { it.droppedAt.atZone(zone).toLocalDate() == today },
        )
    }
}
