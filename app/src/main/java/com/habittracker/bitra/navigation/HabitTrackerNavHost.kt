package com.habittracker.bitra.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.habittracker.bitra.feature.habitcreate.navigation.HABIT_CREATE_ROUTE
import com.habittracker.bitra.feature.habitcreate.navigation.habitCreateScreen
import com.habittracker.bitra.feature.habitcreate.navigation.navigateToHabitCreate
import com.habittracker.bitra.feature.habitdetail.navigation.habitDetailScreen
import com.habittracker.bitra.feature.habitdetail.navigation.navigateToHabitDetail
import com.habittracker.bitra.feature.habitlist.navigation.HABIT_LIST_ROUTE
import com.habittracker.bitra.feature.habitlist.navigation.habitListScreen

/** 화면 간 이동은 app이 조립한다. feature끼리는 서로를 모른다 (ARCH-01). */
@Composable
fun HabitTrackerNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HABIT_LIST_ROUTE, modifier = modifier) {
        habitListScreen(
            onOpenHabit = { habitId -> navController.navigateToHabitDetail(habitId) },
            onCreateHabit = { navController.navigateToHabitCreate() },
        )
        habitCreateScreen(
            onBack = { navController.popBackStack() },
            onOpenCreatedHabit = { habitId ->
                // 만들고 나면 뒤로 가기 시 만들기 화면이 아니라 목록으로 돌아가게 한다
                navController.navigateToHabitDetail(habitId) {
                    popUpTo(HABIT_CREATE_ROUTE) { inclusive = true }
                }
            },
        )
        habitDetailScreen(onBack = { navController.popBackStack() })
    }
}
