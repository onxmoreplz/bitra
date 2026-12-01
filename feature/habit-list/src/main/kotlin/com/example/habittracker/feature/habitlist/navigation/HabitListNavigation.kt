package com.example.habittracker.feature.habitlist.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.habittracker.feature.habitlist.HabitListRoute

const val HABIT_LIST_ROUTE = "habits"

fun NavGraphBuilder.habitListScreen(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
) {
    composable(route = HABIT_LIST_ROUTE) {
        HabitListRoute(onOpenHabit = onOpenHabit, onCreateHabit = onCreateHabit)
    }
}
