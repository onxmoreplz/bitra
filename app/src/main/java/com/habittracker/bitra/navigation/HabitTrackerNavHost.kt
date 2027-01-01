package com.habittracker.bitra.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.DialogNavigator
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.habittracker.bitra.core.designsystem.component.LargeScreenFrame
import com.habittracker.bitra.core.designsystem.component.MAX_CONTENT_WIDTH_DP
import com.habittracker.bitra.core.designsystem.component.WIDE_SHELF_WIDTH_DP
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.domain.PaywallSource
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.feature.account.navigation.DELETE_ACCOUNT_ROUTE
import com.habittracker.bitra.feature.account.navigation.SIGN_IN_ROUTE
import com.habittracker.bitra.feature.account.navigation.deleteAccountScreen
import com.habittracker.bitra.feature.account.navigation.navigateToDeleteAccount
import com.habittracker.bitra.feature.account.navigation.navigateToSignIn
import com.habittracker.bitra.feature.account.navigation.signInSheet
import com.habittracker.bitra.feature.archive.navigation.ARCHIVE_ROUTE
import com.habittracker.bitra.feature.archive.navigation.BEAD_CABINET_ROUTE
import com.habittracker.bitra.feature.archive.navigation.archiveScreen
import com.habittracker.bitra.feature.archive.navigation.beadCabinetScreen
import com.habittracker.bitra.feature.archive.navigation.navigateToArchive
import com.habittracker.bitra.feature.archive.navigation.navigateToBeadCabinet
import com.habittracker.bitra.feature.diary.navigation.DIARY_BOOK_ROUTE
import com.habittracker.bitra.feature.diary.navigation.DIARY_ENTRY_ROUTE
import com.habittracker.bitra.feature.diary.navigation.DIARY_ROUTE
import com.habittracker.bitra.feature.diary.navigation.diaryScreens
import com.habittracker.bitra.feature.diary.navigation.navigateToDiary
import com.habittracker.bitra.feature.diary.navigation.navigateToDiaryBook
import com.habittracker.bitra.feature.diary.navigation.navigateToDiaryEntry
import com.habittracker.bitra.feature.diary.navigation.navigateToDiaryFeed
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
import com.habittracker.bitra.feature.hourglass.navigation.HOURGLASS_ROUTE
import com.habittracker.bitra.feature.hourglass.navigation.hourglassScreen
import com.habittracker.bitra.feature.hourglass.navigation.navigateToHourglass
import com.habittracker.bitra.feature.joinjar.navigation.JOIN_JAR_ROUTE
import com.habittracker.bitra.feature.joinjar.navigation.joinJarScreen
import com.habittracker.bitra.feature.joinjar.navigation.navigateToJoinJar
import com.habittracker.bitra.feature.onboarding.navigation.ONBOARDING_ROUTE
import com.habittracker.bitra.feature.onboarding.navigation.onboardingScreen
import com.habittracker.bitra.feature.paywall.navigation.PAYWALL_ROUTE
import com.habittracker.bitra.feature.paywall.navigation.navigateToPaywall
import com.habittracker.bitra.feature.paywall.navigation.paywallSheet
import com.habittracker.bitra.feature.settings.navigation.LICENSES_ROUTE
import com.habittracker.bitra.feature.settings.navigation.SETTINGS_ROUTE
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
    dayPart: DayPart?,
    onScreenShow: (entryId: String, route: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    ReportScreens(navController, onScreenShow)
    val dayPartNow = rememberDayPartReader(dayPart)
    OpenPendingDestination(navController, pendingDestination, onPendingConsume)
    val start = if (showOnboarding) ONBOARDING_ROUTE else HABIT_LIST_ROUTE
    // 펼친 폴드·태블릿에서는 창을 끝까지 채우고, 옆으로 눕힌 폰에서는 화면을 가운데에 둔다
    LargeScreenFrame(maxWidth = rememberFrameWidth(navController)) { frame ->
        NavHost(
            navController = navController,
            startDestination = start,
            modifier = frame.then(modifier),
            enterTransition = PushEnter,
            exitTransition = PushExit,
            popEnterTransition = PopEnter,
            popExitTransition = PopExit,
        ) {
            onboardingDestination(navController)
            habitListDestination(navController)
            joinJarDestination(navController)
            settingsScreen(
                onBack = { navController.leave(SETTINGS_ROUTE) },
                onOpenSignIn = { navController.from(SETTINGS_ROUTE) { navigateToSignIn() } },
                onOpenDeleteAccount = { navController.from(SETTINGS_ROUTE) { navigateToDeleteAccount() } },
                onOpenLicenses = { navController.from(SETTINGS_ROUTE) { navigateToLicenses() } },
                onOpenPaywall = { navController.from(SETTINGS_ROUTE) { navigateToPaywall(PaywallSource.SETTINGS) } },
            )
            licensesScreen(onBack = { navController.leave(LICENSES_ROUTE) })
            archiveDestination(navController, dayPartNow)
            hourglassScreen(dayPart = dayPartNow, onBack = { navController.leave(HOURGLASS_ROUTE) })
            diaryDestination(navController, dayPartNow)
            signInSheet(onClose = { navController.leave(SIGN_IN_ROUTE) })
            paywallSheet(
                onClose = { navController.leave(PAYWALL_ROUTE) },
                onRequireSignIn = { navController.from(PAYWALL_ROUTE) { navigateToSignIn() } },
            )
            deleteAccountScreen(
                onClose = { navController.leave(DELETE_ACCOUNT_ROUTE) },
                // 계정을 지우면 쌓인 화면을 모두 비우고 빈 목록 위에 새 병 만들기를 연다
                onStartNewJar = {
                    navController.navigate(HABIT_LIST_ROUTE) { popUpTo(navController.graph.id) { inclusive = true } }
                    navController.navigateToHabitCreate()
                },
            )
            habitCreateScreen(
                onBack = { navController.leave(HABIT_CREATE_ROUTE) },
                onOpenCreatedHabit = { habitId, openInvite ->
                    // 만들고 나면 뒤로 가기 시 만들기 화면이 아니라 목록으로 돌아가게 한다
                    navController.navigateToHabitDetail(habitId, openInvite) {
                        popUpTo(HABIT_CREATE_ROUTE) { inclusive = true }
                    }
                },
                onRequireSignIn = { navController.from(HABIT_CREATE_ROUTE) { navigateToSignIn() } },
                onRequireUpgrade = {
                    navController.from(HABIT_CREATE_ROUTE) { navigateToPaywall(PaywallSource.HABIT_CREATE) }
                },
            )
            habitDetailDestination(navController, dayPartNow)
        }
    }
}

/** 벽 선반이나 책상처럼 화면을 가득 채우는 장면이라 넓은 틀을 쓰는 화면. */
private val WideRoutes = setOf(
    HABIT_LIST_ROUTE,
    ARCHIVE_ROUTE,
    BEAD_CABINET_ROUTE,
    DIARY_ROUTE,
    DIARY_BOOK_ROUTE,
    DIARY_ENTRY_ROUTE,
    HOURGLASS_ROUTE,
)

/**
 * 옆으로 눕힌 폰에서 화면 틀의 최대 폭. 선반 화면(목록·보관함)과 책상 화면(다이어리)만 넓은 화면에서 더 넓게 쓰고, 그 위에 뜨는 시트(대화상자)는
 * 아래 화면의 폭을 바꾸지 않는다 (2026-12-21).
 */
@Composable
private fun rememberFrameWidth(navController: NavController): Dp {
    val destination = navController.currentBackStackEntryAsState().value?.destination
    var wideShelf by remember { mutableStateOf(false) }
    if (destination != null && destination !is DialogNavigator.Destination) {
        wideShelf = destination.route in WideRoutes
    }
    val width by animateDpAsState(
        targetValue = (if (wideShelf) WIDE_SHELF_WIDTH_DP else MAX_CONTENT_WIDTH_DP).dp,
        label = "frameWidth",
    )
    return width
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
            PendingDestination.OpenDiary -> navController.navigateToDiary()
            PendingDestination.OpenHourglass -> navController.navigateToHourglass()
            null -> return@LaunchedEffect
        }
        currentOnPendingConsume()
    }
}

/** 온보딩을 마치면 뒤로 가기로 돌아오지 않게 지우고 목록으로 간다 (첫 병은 목록의 선반에 있다). */
private fun NavGraphBuilder.onboardingDestination(navController: NavController) {
    onboardingScreen(
        onOpenHabitList = {
            navController.navigate(HABIT_LIST_ROUTE) { popUpTo(ONBOARDING_ROUTE) { inclusive = true } }
        },
    )
}

/** 습관 목록. 한도에 닿으면 비회원은 로그인, 로그인한 사람은 결제 시트로 보낸다. */
private fun NavGraphBuilder.habitListDestination(navController: NavController) {
    habitListScreen(
        onOpenHabit = { habitId -> navController.from(HABIT_LIST_ROUTE) { navigateToHabitDetail(habitId) } },
        onCreateHabit = { navController.from(HABIT_LIST_ROUTE) { navigateToHabitCreate() } },
        shortcuts = HabitListShortcuts(
            onOpenSettings = { navController.from(HABIT_LIST_ROUTE) { navigateToSettings() } },
            onOpenDiary = { navController.from(HABIT_LIST_ROUTE) { navigateToDiary() } },
            onOpenArchive = { navController.from(HABIT_LIST_ROUTE) { navigateToArchive() } },
            onOpenHourglass = { navController.from(HABIT_LIST_ROUTE) { navigateToHourglass() } },
            onOpenBeadCabinet = { navController.from(HABIT_LIST_ROUTE) { navigateToBeadCabinet() } },
        ),
        onJoinWithCode = { navController.from(HABIT_LIST_ROUTE) { navigateToJoinJar() } },
        limits = HabitLimitDestinations(
            onRequireSignIn = { navController.from(HABIT_LIST_ROUTE) { navigateToSignIn() } },
            onRequireUpgrade = { navController.from(HABIT_LIST_ROUTE) { navigateToPaywall(PaywallSource.HABIT_LIST) } },
        ),
    )
}

private fun NavGraphBuilder.diaryDestination(navController: NavController, dayPart: () -> DayPart?) {
    diaryScreens(
        dayPart = dayPart,
        onBack = { route -> navController.leave(route) },
        onOpenEntry = { route, date -> navController.from(route) { navigateToDiaryEntry(date) } },
        onOpenFeed = { route, book -> navController.from(route) { navigateToDiaryFeed(book) } },
    )
}

/** 보관함: 크게 연 병에서 "습관 열기"를 누르면 그 습관 상세로, 지난 다이어리를 누르면 그해 다이어리로 간다 (뒤로 가면 보관함). */
private fun NavGraphBuilder.archiveDestination(navController: NavController, dayPart: () -> DayPart?) {
    archiveScreen(
        dayPart = dayPart,
        onBack = { navController.leave(ARCHIVE_ROUTE) },
        onOpenHabit = { habitId -> navController.from(ARCHIVE_ROUTE) { navigateToHabitDetail(habitId) } },
        onOpenDiary = { book -> navController.from(ARCHIVE_ROUTE) { navigateToDiaryBook(book) } },
    )
    beadCabinetScreen(dayPart = dayPart, onBack = { navController.leave(BEAD_CABINET_ROUTE) })
}

/** 습관 상세. 함께 채우던 병을 떠나면 그 화면을 걷고 새 개인 병을 연다 (뒤로 가면 목록). */
private fun NavGraphBuilder.habitDetailDestination(navController: NavController, dayPart: () -> DayPart?) {
    habitDetailScreen(
        dayPart = dayPart,
        onBack = { navController.leave(HABIT_DETAIL_ROUTE) },
        onOpenHabit = { habitId ->
            navController.navigateToHabitDetail(habitId) { popUpTo(HABIT_DETAIL_ROUTE) { inclusive = true } }
        },
        onRequireUpgrade = { navController.from(HABIT_DETAIL_ROUTE) { navigateToPaywall(PaywallSource.HABIT_DETAIL) } },
        onOpenBeadCabinet = { navController.from(HABIT_DETAIL_ROUTE) { navigateToBeadCabinet() } },
    )
}

/** 함께 채우는 병 참여: 참여하면 참여 화면을 걷고 병을 연다 (뒤로 가면 목록). */
private fun NavGraphBuilder.joinJarDestination(navController: NavController) {
    joinJarScreen(
        onOpenJar = { jarId ->
            navController.navigateToHabitDetail(jarId) { popUpTo(JOIN_JAR_ROUTE) { inclusive = true } }
        },
        onRequireSignIn = { navController.from(JOIN_JAR_ROUTE) { navigateToSignIn() } },
        onClose = { navController.leave(JOIN_JAR_ROUTE) },
    )
}

/** 시간대가 바뀔 때 화면 이동 그래프를 다시 만들지 않게, 값 대신 읽는 길을 넘긴다. */
@Composable
private fun rememberDayPartReader(dayPart: DayPart?): () -> DayPart? {
    val current = rememberUpdatedState(dayPart)
    return remember { { current.value } }
}
