package com.habittracker.bitra.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.habittracker.bitra.core.domain.Screen
import com.habittracker.bitra.feature.account.navigation.DELETE_ACCOUNT_ROUTE
import com.habittracker.bitra.feature.account.navigation.SIGN_IN_ROUTE
import com.habittracker.bitra.feature.archive.navigation.ARCHIVE_ROUTE
import com.habittracker.bitra.feature.archive.navigation.BEAD_CABINET_ROUTE
import com.habittracker.bitra.feature.diary.navigation.DIARY_BOOK_ROUTE
import com.habittracker.bitra.feature.diary.navigation.DIARY_ENTRY_ROUTE
import com.habittracker.bitra.feature.diary.navigation.DIARY_FEED_ROUTE
import com.habittracker.bitra.feature.diary.navigation.DIARY_ROUTE
import com.habittracker.bitra.feature.habitcreate.navigation.HABIT_CREATE_ROUTE
import com.habittracker.bitra.feature.habitdetail.navigation.HABIT_DETAIL_ROUTE
import com.habittracker.bitra.feature.habitlist.navigation.HABIT_LIST_ROUTE
import com.habittracker.bitra.feature.hourglass.navigation.HOURGLASS_ROUTE
import com.habittracker.bitra.feature.joinjar.navigation.JOIN_JAR_ROUTE
import com.habittracker.bitra.feature.onboarding.navigation.ONBOARDING_ROUTE
import com.habittracker.bitra.feature.paywall.navigation.PAYWALL_ROUTE
import com.habittracker.bitra.feature.settings.navigation.LICENSES_ROUTE
import com.habittracker.bitra.feature.settings.navigation.SETTINGS_ROUTE

/** 이동 그래프의 주소와 이용 통계의 화면 이름. 화면을 더하면 여기에도 더한다 (ScreenRoutesTest). */
internal val ScreenRoutes: Map<String, Screen> = mapOf(
    ONBOARDING_ROUTE to Screen.ONBOARDING,
    HABIT_LIST_ROUTE to Screen.HABIT_LIST,
    HABIT_CREATE_ROUTE to Screen.HABIT_CREATE,
    HABIT_DETAIL_ROUTE to Screen.HABIT_DETAIL,
    JOIN_JAR_ROUTE to Screen.JOIN_JAR,
    SETTINGS_ROUTE to Screen.SETTINGS,
    LICENSES_ROUTE to Screen.LICENSES,
    ARCHIVE_ROUTE to Screen.ARCHIVE,
    BEAD_CABINET_ROUTE to Screen.BEAD_CABINET,
    HOURGLASS_ROUTE to Screen.HOURGLASS,
    DIARY_ROUTE to Screen.DIARY,
    DIARY_BOOK_ROUTE to Screen.DIARY_BOOK,
    DIARY_FEED_ROUTE to Screen.DIARY_FEED,
    DIARY_ENTRY_ROUTE to Screen.DIARY_ENTRY,
    SIGN_IN_ROUTE to Screen.SIGN_IN,
    PAYWALL_ROUTE to Screen.PAYWALL,
    DELETE_ACCOUNT_ROUTE to Screen.DELETE_ACCOUNT,
)

internal fun screenOf(route: String?): Screen? = route?.let(ScreenRoutes::get)

/** 맨 위 화면(시트 포함)이 바뀔 때마다 알린다. */
@Composable
internal fun ReportScreens(navController: NavController, onScreenShow: (entryId: String, route: String?) -> Unit) {
    val entry = navController.currentBackStackEntryAsState().value
    val currentOnScreenShow by rememberUpdatedState(onScreenShow)
    LaunchedEffect(entry?.id) { entry?.let { currentOnScreenShow(it.id, it.destination.route) } }
}
