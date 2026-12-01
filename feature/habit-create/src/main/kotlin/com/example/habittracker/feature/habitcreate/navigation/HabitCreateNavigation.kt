package com.example.habittracker.feature.habitcreate.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.habittracker.feature.habitcreate.HabitCreateRoute

const val HABIT_CREATE_ROUTE = "habit-create"

fun NavController.navigateToHabitCreate() = navigate(HABIT_CREATE_ROUTE)

fun NavGraphBuilder.habitCreateScreen(
    onBack: () -> Unit,
    onOpenCreatedHabit: (String) -> Unit,
) {
    composable(route = HABIT_CREATE_ROUTE) {
        HabitCreateRoute(onBack = onBack, onOpenCreatedHabit = onOpenCreatedHabit)
    }
}
