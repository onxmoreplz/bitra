package com.habittracker.bitra.feature.diary.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.habittracker.bitra.feature.diary.DiaryEditorRoute
import com.habittracker.bitra.feature.diary.DiaryListRoute
import java.time.LocalDate

const val DIARY_ROUTE = "diary"
internal const val DATE_ARG = "date"
const val DIARY_ENTRY_ROUTE = "diary/{$DATE_ARG}"

fun NavController.navigateToDiary() = navigate(DIARY_ROUTE)

fun NavController.navigateToDiaryEntry(date: LocalDate) = navigate("diary/$date")

fun NavGraphBuilder.diaryScreens(onBack: () -> Unit, onOpenEntry: (LocalDate) -> Unit) {
    composable(route = DIARY_ROUTE) {
        DiaryListRoute(onBack = onBack, onOpenEntry = onOpenEntry)
    }
    composable(
        route = DIARY_ENTRY_ROUTE,
        arguments = listOf(navArgument(DATE_ARG) { type = NavType.StringType }),
    ) {
        DiaryEditorRoute(onBack = onBack)
    }
}
