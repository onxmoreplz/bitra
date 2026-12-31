package com.habittracker.bitra.feature.archive.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.DiaryHalf
import com.habittracker.bitra.feature.archive.ArchiveRoute
import com.habittracker.bitra.feature.archive.BeadCabinetRoute

const val ARCHIVE_ROUTE = "archive"

/** 보관함을 거치지 않고 바로 여는 구슬 장식장: 메인 선반의 기념일 구슬이나, 구슬을 받은 순간에서 온다. */
const val BEAD_CABINET_ROUTE = "bead-cabinet"

fun NavController.navigateToBeadCabinet() = navigate(BEAD_CABINET_ROUTE)

fun NavGraphBuilder.beadCabinetScreen(dayPart: () -> DayPart?, onBack: () -> Unit) {
    composable(route = BEAD_CABINET_ROUTE) { BeadCabinetRoute(onBack = onBack, dayPart = dayPart()) }
}

fun NavController.navigateToArchive() = navigate(ARCHIVE_ROUTE)

fun NavGraphBuilder.archiveScreen(
    dayPart: () -> DayPart?,
    onBack: () -> Unit,
    onOpenHabit: (String) -> Unit,
    onOpenDiary: (book: DiaryHalf) -> Unit,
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
