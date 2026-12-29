package com.habittracker.bitra.feature.habitdetail.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.feature.habitdetail.HabitDetailRoute

internal const val HABIT_ID_ARG = "habitId"

/** 함께 채우는 병을 막 만들었을 때 초대 시트를 바로 띄운다. */
internal const val OPEN_INVITE_ARG = "invite"
const val HABIT_DETAIL_ROUTE = "habit/{$HABIT_ID_ARG}?$OPEN_INVITE_ARG={$OPEN_INVITE_ARG}"

fun NavController.navigateToHabitDetail(
    habitId: String,
    openInvite: Boolean = false,
    builder: NavOptionsBuilder.() -> Unit = {},
) = navigate("habit/$habitId?$OPEN_INVITE_ARG=$openInvite", builder)

fun NavGraphBuilder.habitDetailScreen(
    dayPart: () -> DayPart?,
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onRequireUpgrade: () -> Unit,
    onOpenBeadCabinet: () -> Unit,
) {
    composable(
        route = HABIT_DETAIL_ROUTE,
        arguments = listOf(
            navArgument(HABIT_ID_ARG) { type = NavType.StringType },
            navArgument(OPEN_INVITE_ARG) {
                type = NavType.BoolType
                defaultValue = false
            },
        ),
    ) {
        HabitDetailRoute(
            onBack = onBack,
            onOpenHabit = onOpenHabit,
            onRequireUpgrade = onRequireUpgrade,
            onOpenBeadCabinet = onOpenBeadCabinet,
            dayPart = dayPart(),
        )
    }
}
