package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.Habit
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.JarProgress
import com.habittracker.bitra.core.model.SharedJar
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

    /** 함께 채우는 병마다 두 색 비율을 카드에 붙인다 (습관 id → 원목색 비율, [woodShareOf] 로 만든다). 없는 카드는 null. */
    fun withWoodShares(state: HabitListState, woodShares: Map<String, Float>): HabitListState =
        state.copy(habits = state.habits.map { it.copy(woodShare = woodShares[it.id]) })

    /** 함께 채우는 병의 지금 병 원목색 비율. 상세 화면처럼 병 순서로 마지막 [JarProgress.beadsInCurrentJar] 알을 센다. */
    fun woodShareOf(habit: Habit, drops: List<BeadDrop>, members: List<JarMember>): Float? {
        val inJar = JarProgress(drops.count { it.isActive }, habit.jarSize.beads).beadsInCurrentJar
        return SharedJar.woodShare(drops, members, habit.beadStyle.colorAt(0), inJar)
    }
}
