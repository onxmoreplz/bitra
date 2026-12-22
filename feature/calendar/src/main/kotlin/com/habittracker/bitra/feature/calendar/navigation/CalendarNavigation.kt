package com.habittracker.bitra.feature.calendar.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.calendar.CalendarRoute

const val CALENDAR_ROUTE = "calendar"

fun NavController.navigateToCalendar() = navigate(CALENDAR_ROUTE)

fun NavGraphBuilder.calendarScreen(onBack: () -> Unit) {
    composable(route = CALENDAR_ROUTE) { CalendarRoute(onBack = onBack) }
}
