package com.habittracker.bitra.feature.paywall.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.dialog
import com.habittracker.bitra.core.designsystem.component.FullScreenDialogProperties
import com.habittracker.bitra.feature.paywall.PaywallRoute

const val PAYWALL_ROUTE = "paywall"

fun NavController.navigateToPaywall() = navigate(PAYWALL_ROUTE)

/** 결제 화면은 앞 화면 위에 뜨는 시트라 로그인 시트처럼 대화상자 목적지로 둔다. */
fun NavGraphBuilder.paywallSheet(onClose: () -> Unit, onRequireSignIn: () -> Unit) {
    dialog(route = PAYWALL_ROUTE, dialogProperties = FullScreenDialogProperties) {
        PaywallRoute(onClose = onClose, onRequireSignIn = onRequireSignIn)
    }
}
