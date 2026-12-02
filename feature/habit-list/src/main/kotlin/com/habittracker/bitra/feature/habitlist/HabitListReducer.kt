package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarProgress
import java.time.LocalDate

/** 저장소에서 온 데이터를 화면 상태로 바꾼다. ViewModel 없이 테스트한다 (MVI-03). */
internal object HabitListReducer {

    fun reduce(
        state: HabitListState,
        habits: List<Habit>,
        beadCounts: Map<String, Int>,
        todayCounts: Map<String, Int> = emptyMap(),
        today: LocalDate? = state.today,
    ): HabitListState =
        state.copy(
            isLoading = false,
            today = today,
            habits = habits.map { habit ->
                val progress = JarProgress(beadCounts[habit.id] ?: 0, habit.jarSize.beads)
                HabitCardUi(
                    id = habit.id,
                    title = habit.title,
                    subtitle = habit.subtitle,
                    beadStyle = habit.beadStyle,
                    beadsInCurrentJar = progress.beadsInCurrentJar,
                    jarCapacity = habit.jarSize.beads,
                    completedJars = progress.completedJars,
                    todayBeads = todayCounts[habit.id] ?: 0,
                )
            },
        )
}
