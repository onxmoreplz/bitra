package com.habittracker.bitra.feature.hourglass.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.feature.hourglass.HourglassRoute

const val HOURGLASS_ROUTE = "hourglass"

/** 알림을 눌러 들어올 때 이미 열려 있으면 하나 더 쌓지 않는다. */
fun NavController.navigateToHourglass() = navigate(HOURGLASS_ROUTE) { launchSingleTop = true }

fun NavGraphBuilder.hourglassScreen(dayPart: () -> DayPart?, onBack: () -> Unit) {
    composable(route = HOURGLASS_ROUTE) { HourglassRoute(onBack = onBack, dayPart = dayPart()) }
}
