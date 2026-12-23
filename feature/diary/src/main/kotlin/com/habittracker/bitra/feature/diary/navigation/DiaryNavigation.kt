package com.habittracker.bitra.feature.diary.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.habittracker.bitra.feature.diary.DiaryEditorRoute
import com.habittracker.bitra.feature.diary.DiaryFeedRoute
import com.habittracker.bitra.feature.diary.DiaryListRoute
import com.habittracker.bitra.feature.diary.DiaryLockGate
import java.time.LocalDate

const val DIARY_ROUTE = "diary"
internal const val DATE_ARG = "date"
const val DIARY_ENTRY_ROUTE = "diary/{$DATE_ARG}"

/** 모아보기. "diary/{date}" 와 겹치지 않는 주소를 쓴다. */
const val DIARY_FEED_ROUTE = "diary-feed"

/** 다이어리를 보던 중에 알림을 눌러도 같은 화면이 겹쳐 쌓이지 않는다. */
fun NavController.navigateToDiary() = navigate(DIARY_ROUTE) { launchSingleTop = true }

fun NavController.navigateToDiaryEntry(date: LocalDate) = navigate("diary/$date")

fun NavController.navigateToDiaryFeed() = navigate(DIARY_FEED_ROUTE)

fun NavGraphBuilder.diaryScreens(
    onBack: () -> Unit,
    onOpenEntry: (LocalDate) -> Unit,
    onOpenFeed: () -> Unit,
) {
    composable(route = DIARY_ROUTE) {
        DiaryLockGate(onBack = onBack) {
            DiaryListRoute(onBack = onBack, onOpenEntry = onOpenEntry, onOpenFeed = onOpenFeed)
        }
    }
    composable(route = DIARY_FEED_ROUTE) {
        DiaryLockGate(onBack = onBack) { DiaryFeedRoute(onBack = onBack, onOpenEntry = onOpenEntry) }
    }
    composable(
        route = DIARY_ENTRY_ROUTE,
        arguments = listOf(navArgument(DATE_ARG) { type = NavType.StringType }),
    ) {
        DiaryLockGate(onBack = onBack) { DiaryEditorRoute(onBack = onBack) }
    }
}
