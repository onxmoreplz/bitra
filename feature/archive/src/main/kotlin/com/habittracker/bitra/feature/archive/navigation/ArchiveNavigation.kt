package com.habittracker.bitra.feature.archive.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.feature.archive.ArchiveRoute

const val ARCHIVE_ROUTE = "archive"

fun NavController.navigateToArchive() = navigate(ARCHIVE_ROUTE)

fun NavGraphBuilder.archiveScreen(
    dayPart: () -> DayPart?,
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenDiary: (year: Int) -> Unit,
) {
    composable(route = ARCHIVE_ROUTE) {
        ArchiveRoute(
            onBack = onBack,
            onOpenHabit = onOpenHabit,
            onOpenDiary = onOpenDiary,
            dayPart = dayPart(),
        )
    }
}
