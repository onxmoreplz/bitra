package com.habittracker.bitra.feature.account.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import com.habittracker.bitra.core.designsystem.component.FullScreenDialogProperties
import com.habittracker.bitra.feature.account.DeleteAccountRoute
import com.habittracker.bitra.feature.account.SignInRoute

const val SIGN_IN_ROUTE = "account/sign-in"
const val DELETE_ACCOUNT_ROUTE = "account/delete"

fun NavController.navigateToSignIn() = navigate(SIGN_IN_ROUTE)

fun NavController.navigateToDeleteAccount() = navigate(DELETE_ACCOUNT_ROUTE)

/** 로그인 시트는 앞 화면 위에 뜨도록 대화상자 목적지로 둔다. 시트 모양은 화면 쪽이 그린다. */
fun NavGraphBuilder.signInSheet(onClose: () -> Unit) {
    dialog(route = SIGN_IN_ROUTE, dialogProperties = FullScreenDialogProperties) {
        SignInRoute(onClose = onClose)
    }
}

fun NavGraphBuilder.deleteAccountScreen(onClose: () -> Unit, onStartNewJar: () -> Unit) {
    composable(route = DELETE_ACCOUNT_ROUTE) {
        DeleteAccountRoute(onClose = onClose, onStartNewJar = onStartNewJar)
    }
}
