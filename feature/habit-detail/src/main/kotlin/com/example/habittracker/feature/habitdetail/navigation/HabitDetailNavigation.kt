package com.example.habittracker.feature.habitdetail.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.habittracker.feature.habitdetail.HabitDetailRoute

internal const val HABIT_ID_ARG = "habitId"
const val HABIT_DETAIL_ROUTE = "habit/{$HABIT_ID_ARG}"

fun NavController.navigateToHabitDetail(habitId: String, builder: NavOptionsBuilder.() -> Unit = {}) =
    navigate("habit/$habitId", builder)

fun NavGraphBuilder.habitDetailScreen(onBack: () -> Unit) {
    composable(
        route = HABIT_DETAIL_ROUTE,
        arguments = listOf(navArgument(HABIT_ID_ARG) { type = NavType.StringType }),
    ) {
        HabitDetailRoute(onBack = onBack)
    }
}
