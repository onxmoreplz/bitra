package com.habittracker.bitra.feature.habitlist.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.habitlist.HabitListRoute

const val HABIT_LIST_ROUTE = "habits"

/** 습관을 더 만들 수 없을 때 어디로 보낼지: 비회원이면 로그인, 한도에 닿았으면 결제. */
class HabitLimitDestinations(val onRequireSignIn: () -> Unit, val onRequireUpgrade: () -> Unit)

/** 목록에서 가는 다른 화면: 설정, 다이어리, 보관함, 모래시계, 구슬 장식장. */
class HabitListShortcuts(
    val onOpenSettings: () -> Unit,
    val onOpenDiary: () -> Unit,
    val onOpenArchive: () -> Unit,
    val onOpenHourglass: () -> Unit,
    val onOpenBeadCabinet: () -> Unit,
)

fun NavGraphBuilder.habitListScreen(
    onOpenHabit: (String) -> Unit,
    onCreateHabit: () -> Unit,
    shortcuts: HabitListShortcuts,
    onJoinWithCode: () -> Unit,
    limits: HabitLimitDestinations,
) {
    composable(route = HABIT_LIST_ROUTE) {
        HabitListRoute(
            onOpenHabit = onOpenHabit,
            onCreateHabit = onCreateHabit,
            onOpenSettings = shortcuts.onOpenSettings,
            onOpenDiary = shortcuts.onOpenDiary,
            onOpenArchive = shortcuts.onOpenArchive,
            onOpenHourglass = shortcuts.onOpenHourglass,
            onOpenBeadCabinet = shortcuts.onOpenBeadCabinet,
            onJoinWithCode = onJoinWithCode,
            onRequireSignIn = limits.onRequireSignIn,
            onRequireUpgrade = limits.onRequireUpgrade,
        )
    }
}
