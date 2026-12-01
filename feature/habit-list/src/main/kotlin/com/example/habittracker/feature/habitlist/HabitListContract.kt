package com.example.habittracker.feature.habitlist

import com.example.habittracker.core.model.BeadStyle

data class HabitListState(
    val isLoading: Boolean = true,
    val habits: List<HabitCardUi> = emptyList(),
)

data class HabitCardUi(
    val id: String,
    val title: String,
    val subtitle: String?,
    val beadStyle: BeadStyle,
    val beadsInCurrentJar: Int,
    val completedJars: Int,
)

sealed interface HabitListIntent {
    data class OpenHabit(val habitId: String) : HabitListIntent

    data object CreateHabit : HabitListIntent
}

sealed interface HabitListSideEffect {
    data class NavigateToDetail(val habitId: String) : HabitListSideEffect

    data object NavigateToCreate : HabitListSideEffect

    /** 비로그인 사용자가 두 번째 습관을 만들려 함. 로그인이 붙기 전까지는 안내만 띄운다. */
    data object ShowSignInRequired : HabitListSideEffect

    data object ShowUpgradeRequired : HabitListSideEffect
}
