package com.habittracker.bitra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.feature.account.navigation.deleteAccountScreen
import com.habittracker.bitra.feature.account.navigation.navigateToDeleteAccount
import com.habittracker.bitra.feature.account.navigation.navigateToSignIn
import com.habittracker.bitra.feature.account.navigation.signInSheet
import com.habittracker.bitra.feature.archive.navigation.archiveScreen
import com.habittracker.bitra.feature.archive.navigation.navigateToArchive
import com.habittracker.bitra.feature.habitcreate.navigation.HABIT_CREATE_ROUTE
import com.habittracker.bitra.feature.habitcreate.navigation.habitCreateScreen
import com.habittracker.bitra.feature.habitcreate.navigation.navigateToHabitCreate
import com.habittracker.bitra.feature.habitdetail.navigation.HABIT_DETAIL_ROUTE
import com.habittracker.bitra.feature.habitdetail.navigation.habitDetailScreen
import com.habittracker.bitra.feature.habitdetail.navigation.navigateToHabitDetail
import com.habittracker.bitra.feature.habitlist.navigation.HABIT_LIST_ROUTE
import com.habittracker.bitra.feature.habitlist.navigation.HabitLimitDestinations
import com.habittracker.bitra.feature.habitlist.navigation.HabitListShortcuts
import com.habittracker.bitra.feature.habitlist.navigation.habitListScreen
import com.habittracker.bitra.feature.joinjar.navigation.JOIN_JAR_ROUTE
import com.habittracker.bitra.feature.joinjar.navigation.joinJarScreen
import com.habittracker.bitra.feature.joinjar.navigation.navigateToJoinJar
import com.habittracker.bitra.feature.onboarding.navigation.ONBOARDING_ROUTE
import com.habittracker.bitra.feature.onboarding.navigation.onboardingScreen
import com.habittracker.bitra.feature.paywall.navigation.navigateToPaywall
import com.habittracker.bitra.feature.paywall.navigation.paywallSheet
import com.habittracker.bitra.feature.diary.navigation.diaryScreens
import com.habittracker.bitra.feature.diary.navigation.navigateToDiary
import com.habittracker.bitra.feature.diary.navigation.navigateToDiaryEntry
import com.habittracker.bitra.feature.settings.navigation.licensesScreen
import com.habittracker.bitra.feature.settings.navigation.navigateToLicenses
import com.habittracker.bitra.feature.settings.navigation.navigateToSettings
import com.habittracker.bitra.feature.settings.navigation.settingsScreen

/** 새 화면이 들어올 때 화면 너비의 1/3 만큼 오른쪽에서 출발한다. */
private const val ENTER_OFFSET_DIVISOR = 3

/** 아래에 깔린 화면은 너비의 1/5 만큼만 왼쪽으로 물러난다. */
private const val BACKDROP_OFFSET_DIVISOR = 5

// 화면 이동 (2026-12-07): 새 화면이 오른쪽에서 밀려 들어오고, 아래 화면은 살짝 왼쪽으로 물러난다. 되돌아갈 때는 반대로.
// 들어오는 화면과 나가는 화면은 흐려지며 움직여, 아래 화면과 겹치는 순간이 부드럽다
private val PushEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideInHorizontally(BitraMotion.screen()) { it / ENTER_OFFSET_DIVISOR } + fadeIn(BitraMotion.screenFade())
}
private val PushExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutHorizontally(BitraMotion.screen()) { -it / BACKDROP_OFFSET_DIVISOR }
}
private val PopEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    slideInHorizontally(BitraMotion.screen()) { -it / BACKDROP_OFFSET_DIVISOR }
}
private val PopExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    slideOutHorizontally(BitraMotion.screen()) { it / ENTER_OFFSET_DIVISOR } + fadeOut(BitraMotion.screenFade())
}

/** 화면 간 이동은 app이 조립한다. feature끼리는 서로를 모른다 (ARCH-01). */
@Composable
fun HabitTrackerNavHost(
    showOnboarding: Boolean,
    pendingDestination: PendingDestination?,
    onPendingConsume: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    OpenPendingDestination(navController, pendingDestination, onPendingConsume)
    val start = if (showOnboarding) ONBOARDING_ROUTE else HABIT_LIST_ROUTE
    NavHost(
        navController = navController,
        startDestination = start,
        modifier = modifier,
        enterTransition = PushEnter,
        exitTransition = PushExit,
        popEnterTransition = PopEnter,
        popExitTransition = PopExit,
    ) {
        // 온보딩을 마치면 뒤로 가기로 돌아오지 않게 지우고 목록으로 간다 (첫 병은 목록의 선반에 있다)
        onboardingScreen(
            onOpenHabitList = {
                navController.navigate(HABIT_LIST_ROUTE) { popUpTo(ONBOARDING_ROUTE) { inclusive = true } }
            },
        )
        habitListDestination(navController)
        joinJarDestination(navController)
        settingsScreen(
            onBack = { navController.popBackStack() },
            onOpenSignIn = { navController.navigateToSignIn() },
            onOpenDeleteAccount = { navController.navigateToDeleteAccount() },
            onOpenLicenses = { navController.navigateToLicenses() },
            onOpenPaywall = { navController.navigateToPaywall() },
        )
        licensesScreen(onBack = { navController.popBackStack() })
        archiveDestination(navController)
        diaryScreens(
            onBack = { navController.popBackStack() },
            onOpenEntry = { date -> navController.navigateToDiaryEntry(date) },
        )
        signInSheet(onClose = { navController.popBackStack() })
        paywallSheet(
            onClose = { navController.popBackStack() },
            onRequireSignIn = { navController.navigateToSignIn() },
        )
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
            onRequireUpgrade = { navController.navigateToPaywall() },
        )
        habitDetailDestination(navController)
    }
}

/** 위젯의 병이나 초대 링크로 이동한다. 지금 화면 위에 쌓으므로 뒤로 가기로 원래 화면에 돌아온다. */
@Composable
private fun OpenPendingDestination(
    navController: NavController,
    pendingDestination: PendingDestination?,
    onPendingConsume: () -> Unit,
) {
    val currentOnPendingConsume by rememberUpdatedState(onPendingConsume)
    LaunchedEffect(pendingDestination) {
        when (val destination = pendingDestination) {
            is PendingDestination.OpenHabit -> navController.navigateToHabitDetail(destination.habitId)
            is PendingDestination.JoinJar -> navController.navigateToJoinJar(destination.code)
            null -> return@LaunchedEffect
        }
        currentOnPendingConsume()
    }
}

/** 습관 목록. 한도에 닿으면 비회원은 로그인, 로그인한 사람은 결제 시트로 보낸다. */
private fun NavGraphBuilder.habitListDestination(navController: NavController) {
    habitListScreen(
        onOpenHabit = { habitId -> navController.navigateToHabitDetail(habitId) },
        onCreateHabit = { navController.navigateToHabitCreate() },
        shortcuts = HabitListShortcuts(
            onOpenSettings = { navController.navigateToSettings() },
            onOpenDiary = { navController.navigateToDiary() },
            onOpenArchive = { navController.navigateToArchive() },
        ),
        onJoinWithCode = { navController.navigateToJoinJar() },
        limits = HabitLimitDestinations(
            onRequireSignIn = { navController.navigateToSignIn() },
            onRequireUpgrade = { navController.navigateToPaywall() },
        ),
    )
}

/** 보관함: 봉인한 병을 누르면 그 습관 상세로 간다 (뒤로 가면 보관함). */
private fun NavGraphBuilder.archiveDestination(navController: NavController) {
    archiveScreen(
        onBack = { navController.popBackStack() },
        onOpenHabit = { habitId -> navController.navigateToHabitDetail(habitId) },
    )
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
