package com.habittracker.bitra.feature.calendar.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.calendar.CalendarRoute

const val CALENDAR_ROUTE = "calendar"

fun NavController.navigateToCalendar() = navigate(CALENDAR_ROUTE)

/** [onRequireUpgrade] 는 구독 없이 아이콘을 붙이려 할 때 결제 시트를 연다. */
fun NavGraphBuilder.calendarScreen(onBack: () -> Unit, onRequireUpgrade: () -> Unit) {
    composable(route = CALENDAR_ROUTE) { CalendarRoute(onBack = onBack, onRequireUpgrade = onRequireUpgrade) }
}
