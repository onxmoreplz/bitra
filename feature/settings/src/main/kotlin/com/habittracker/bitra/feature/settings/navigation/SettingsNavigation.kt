package com.habittracker.bitra.feature.settings.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.habittracker.bitra.feature.settings.LicensesScreen
import com.habittracker.bitra.feature.settings.SettingsRoute

const val SETTINGS_ROUTE = "settings"
const val LICENSES_ROUTE = "settings/licenses"

fun NavController.navigateToSettings() = navigate(SETTINGS_ROUTE)

fun NavController.navigateToLicenses() = navigate(LICENSES_ROUTE)

fun NavGraphBuilder.settingsScreen(
    onBack: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenDeleteAccount: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    composable(route = SETTINGS_ROUTE) {
        SettingsRoute(
            onBack = onBack,
            onOpenSignIn = onOpenSignIn,
            onOpenDeleteAccount = onOpenDeleteAccount,
            onOpenLicenses = onOpenLicenses,
            onOpenPaywall = onOpenPaywall,
        )
    }
}

fun NavGraphBuilder.licensesScreen(onBack: () -> Unit) {
    composable(route = LICENSES_ROUTE) { LicensesScreen(onBack = onBack) }
}
