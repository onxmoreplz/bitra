package com.habittracker.bitra.feature.onboarding.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.onboarding.OnboardingRoute

const val ONBOARDING_ROUTE = "onboarding"

fun NavGraphBuilder.onboardingScreen(
    onOpenHabit: (String) -> Unit,
    onOpenHabitList: () -> Unit,
) {
    composable(route = ONBOARDING_ROUTE) {
        OnboardingRoute(onOpenHabit = onOpenHabit, onOpenHabitList = onOpenHabitList)
    }
}
