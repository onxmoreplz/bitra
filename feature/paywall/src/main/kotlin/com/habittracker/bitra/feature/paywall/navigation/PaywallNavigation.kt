package com.habittracker.bitra.feature.paywall.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.dialog
import androidx.navigation.navArgument
import com.habittracker.bitra.core.designsystem.component.FullScreenDialogProperties
import com.habittracker.bitra.core.domain.PaywallSource
import com.habittracker.bitra.feature.paywall.PaywallRoute

/** 어느 화면에서 열었는지 ([PaywallSource.code]). 이용 통계에만 쓴다. */
internal const val SOURCE_ARG = "source"
const val PAYWALL_ROUTE = "paywall?$SOURCE_ARG={$SOURCE_ARG}"

fun NavController.navigateToPaywall(source: PaywallSource) = navigate("paywall?$SOURCE_ARG=${source.code}")

/** 결제 화면은 앞 화면 위에 뜨는 시트라 로그인 시트처럼 대화상자 목적지로 둔다. */
fun NavGraphBuilder.paywallSheet(onClose: () -> Unit, onRequireSignIn: () -> Unit) {
    dialog(
        route = PAYWALL_ROUTE,
        arguments = listOf(
            navArgument(SOURCE_ARG) {
                type = NavType.StringType
                defaultValue = PaywallSource.UNKNOWN.code
            },
        ),
        dialogProperties = FullScreenDialogProperties,
    ) {
        PaywallRoute(onClose = onClose, onRequireSignIn = onRequireSignIn)
    }
}
