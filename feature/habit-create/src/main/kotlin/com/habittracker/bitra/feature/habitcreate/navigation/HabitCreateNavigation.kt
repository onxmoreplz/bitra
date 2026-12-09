package com.habittracker.bitra.feature.habitcreate.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.habitcreate.HabitCreateRoute

const val HABIT_CREATE_ROUTE = "habit-create"

fun NavController.navigateToHabitCreate() = navigate(HABIT_CREATE_ROUTE)

fun NavGraphBuilder.habitCreateScreen(
    onBack: () -> Unit,
    onOpenCreatedHabit: (habitId: String, openInvite: Boolean) -> Unit,
    onRequireSignIn: () -> Unit,
    onRequireUpgrade: () -> Unit,
) {
    composable(route = HABIT_CREATE_ROUTE) {
        HabitCreateRoute(
            onBack = onBack,
            onOpenCreatedHabit = onOpenCreatedHabit,
            onRequireSignIn = onRequireSignIn,
            onRequireUpgrade = onRequireUpgrade,
        )
    }
}
