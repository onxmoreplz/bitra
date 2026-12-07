package com.habittracker.bitra.feature.habitlist.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.habitlist.HabitListRoute

const val HABIT_LIST_ROUTE = "habits"

fun NavGraphBuilder.habitListScreen(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onJoinWithCode: () -> Unit,
    onRequireSignIn: () -> Unit,
) {
    composable(route = HABIT_LIST_ROUTE) {
        HabitListRoute(
            onOpenHabit = onOpenHabit,
            onCreateHabit = onCreateHabit,
            onOpenSettings = onOpenSettings,
            onJoinWithCode = onJoinWithCode,
            onRequireSignIn = onRequireSignIn,
        )
    }
}
