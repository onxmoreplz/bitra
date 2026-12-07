package com.habittracker.bitra.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.habittracker.bitra.feature.account.navigation.deleteAccountScreen
import com.habittracker.bitra.feature.account.navigation.navigateToDeleteAccount
import com.habittracker.bitra.feature.account.navigation.navigateToSignIn
import com.habittracker.bitra.feature.account.navigation.signInSheet
import com.habittracker.bitra.feature.habitcreate.navigation.HABIT_CREATE_ROUTE
import com.habittracker.bitra.feature.habitcreate.navigation.habitCreateScreen
import com.habittracker.bitra.feature.habitcreate.navigation.navigateToHabitCreate
import com.habittracker.bitra.feature.habitdetail.navigation.HABIT_DETAIL_ROUTE
import com.habittracker.bitra.feature.habitdetail.navigation.habitDetailScreen
import com.habittracker.bitra.feature.habitdetail.navigation.navigateToHabitDetail
import com.habittracker.bitra.feature.habitlist.navigation.HABIT_LIST_ROUTE
import com.habittracker.bitra.feature.habitlist.navigation.habitListScreen
import com.habittracker.bitra.feature.joinjar.navigation.JOIN_JAR_ROUTE
import com.habittracker.bitra.feature.joinjar.navigation.joinJarScreen
import com.habittracker.bitra.feature.joinjar.navigation.navigateToJoinJar
import com.habittracker.bitra.feature.onboarding.navigation.ONBOARDING_ROUTE
import com.habittracker.bitra.feature.onboarding.navigation.onboardingScreen
import com.habittracker.bitra.feature.settings.navigation.licensesScreen
import com.habittracker.bitra.feature.settings.navigation.navigateToLicenses
import com.habittracker.bitra.feature.settings.navigation.navigateToSettings
import com.habittracker.bitra.feature.settings.navigation.settingsScreen

/** 화면 간 이동은 app이 조립한다. feature끼리는 서로를 모른다 (ARCH-01). */
@Composable
fun HabitTrackerNavHost(
    showOnboarding: Boolean,
    pendingDestination: PendingDestination?,
    onPendingConsume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val currentOnPendingConsume by rememberUpdatedState(onPendingConsume)
    // 위젯의 병이나 초대 링크로 이동한다. 지금 화면 위에 쌓으므로 뒤로 가기로 원래 화면에 돌아온다
    LaunchedEffect(pendingDestination) {
        when (val destination = pendingDestination) {
            is PendingDestination.OpenHabit -> navController.navigateToHabitDetail(destination.habitId)
            is PendingDestination.JoinJar -> navController.navigateToJoinJar(destination.code)
            null -> return@LaunchedEffect
        }
        currentOnPendingConsume()
    }
    val start = if (showOnboarding) ONBOARDING_ROUTE else HABIT_LIST_ROUTE
    NavHost(navController = navController, startDestination = start, modifier = modifier) {
        // 온보딩을 마치면 뒤로 가기로 돌아오지 않게 지우고, 목록 위에 첫 병을 연다
        onboardingScreen(
            onOpenHabit = { habitId ->
                navController.navigate(HABIT_LIST_ROUTE) { popUpTo(ONBOARDING_ROUTE) { inclusive = true } }
                navController.navigateToHabitDetail(habitId)
            },
            onOpenHabitList = {
                navController.navigate(HABIT_LIST_ROUTE) { popUpTo(ONBOARDING_ROUTE) { inclusive = true } }
            },
        )
        habitListScreen(
            onOpenHabit = { habitId -> navController.navigateToHabitDetail(habitId) },
            onCreateHabit = { navController.navigateToHabitCreate() },
            onOpenSettings = { navController.navigateToSettings() },
            onJoinWithCode = { navController.navigateToJoinJar() },
            onRequireSignIn = { navController.navigateToSignIn() },
        )
        joinJarDestination(navController)
        settingsScreen(
            onBack = { navController.popBackStack() },
            onOpenSignIn = { navController.navigateToSignIn() },
            onOpenDeleteAccount = { navController.navigateToDeleteAccount() },
            onOpenLicenses = { navController.navigateToLicenses() },
        )
        licensesScreen(onBack = { navController.popBackStack() })
        signInSheet(onClose = { navController.popBackStack() })
        deleteAccountScreen(
            onClose = { navController.popBackStack() },
            // 계정을 지우면 쌓인 화면을 모두 비우고 빈 목록 위에 새 병 만들기를 연다
            onStartNewJar = {
                navController.navigate(HABIT_LIST_ROUTE) { popUpTo(navController.graph.id) { inclusive = true } }
                navController.navigateToHabitCreate()
            },
        )
        habitCreateScreen(
            onBack = { navController.popBackStack() },
            onOpenCreatedHabit = { habitId, openInvite ->
                // 만들고 나면 뒤로 가기 시 만들기 화면이 아니라 목록으로 돌아가게 한다
                navController.navigateToHabitDetail(habitId, openInvite) {
                    popUpTo(HABIT_CREATE_ROUTE) { inclusive = true }
                }
            },
            onRequireSignIn = { navController.navigateToSignIn() },
        )
        habitDetailDestination(navController)
    }
}

/** 습관 상세. 함께 채우던 병을 떠나면 그 화면을 걷고 새 개인 병을 연다 (뒤로 가면 목록). */
private fun NavGraphBuilder.habitDetailDestination(navController: NavController) {
    habitDetailScreen(
        onBack = { navController.popBackStack() },
        onOpenHabit = { habitId ->
            navController.navigateToHabitDetail(habitId) { popUpTo(HABIT_DETAIL_ROUTE) { inclusive = true } }
        },
    )
}

/** 함께 채우는 병 참여: 참여하면 참여 화면을 걷고 병을 연다 (뒤로 가면 목록). */
private fun NavGraphBuilder.joinJarDestination(navController: NavController) {
    joinJarScreen(
        onOpenJar = { jarId ->
            navController.navigateToHabitDetail(jarId) { popUpTo(JOIN_JAR_ROUTE) { inclusive = true } }
        },
        onRequireSignIn = { navController.navigateToSignIn() },
        onClose = { navController.popBackStack() },
    )
}
