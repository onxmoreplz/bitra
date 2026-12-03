package com.habittracker.bitra.feature.settings.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.settings.SettingsRoute

const val SETTINGS_ROUTE = "settings"

fun NavController.navigateToSettings() = navigate(SETTINGS_ROUTE)

fun NavGraphBuilder.settingsScreen(
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
) {
    composable(route = SETTINGS_ROUTE) {
        SettingsRoute(onBack = onBack, onOpenSignIn = onOpenSignIn, onOpenDeleteAccount = onOpenDeleteAccount)
    }
}
