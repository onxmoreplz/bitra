package com.example.habittracker.feature.habitlist

import com.example.habittracker.core.model.Habit
import com.example.habittracker.core.model.JarProgress

/** 저장소에서 온 데이터를 화면 상태로 바꾼다. ViewModel 없이 테스트한다 (MVI-03). */
internal object HabitListReducer {

    fun reduce(state: HabitListState, habits: List<Habit>, beadCounts: Map<String, Int>): HabitListState =
        state.copy(
            isLoading = false,
            habits = habits.map { habit ->
                val progress = JarProgress(beadCounts[habit.id] ?: 0)
                HabitCardUi(
                    id = habit.id,
                    title = habit.title,
                    subtitle = habit.subtitle,
                    beadStyle = habit.beadStyle,
                    beadsInCurrentJar = progress.beadsInCurrentJar,
                    completedJars = progress.completedJars,
                )
            },
        )
}
