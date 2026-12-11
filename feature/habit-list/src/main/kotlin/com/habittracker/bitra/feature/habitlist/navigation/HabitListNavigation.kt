package com.habittracker.bitra.feature.habitlist.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.habitlist.HabitListRoute

const val HABIT_LIST_ROUTE = "habits"

/** 습관을 더 만들 수 없을 때 어디로 보낼지: 비회원이면 로그인, 한도에 닿았으면 결제. */
class HabitLimitDestinations(val onRequireSignIn: () -> Unit, val onRequireUpgrade: () -> Unit)

fun NavGraphBuilder.habitListScreen(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDiary: () -> Unit,
    onJoinWithCode: () -> Unit,
    limits: HabitLimitDestinations,
) {
    composable(route = HABIT_LIST_ROUTE) {
        HabitListRoute(
            onOpenHabit = onOpenHabit,
            onCreateHabit = onCreateHabit,
            onOpenSettings = onOpenSettings,
            onOpenDiary = onOpenDiary,
            onJoinWithCode = onJoinWithCode,
            onRequireSignIn = limits.onRequireSignIn,
            onRequireUpgrade = limits.onRequireUpgrade,
        )
    }
}
