package com.habittracker.bitra.feature.joinjar.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.habittracker.bitra.feature.joinjar.JoinJarRoute

internal const val INVITE_CODE_ARG = "code"
const val JOIN_JAR_ROUTE = "join?$INVITE_CODE_ARG={$INVITE_CODE_ARG}"

/** 참여 화면을 연다. 링크로 들어왔으면 [code] 를 넘겨 바로 확인하고, 없으면 코드부터 받는다. */
fun NavController.navigateToJoinJar(code: String? = null, builder: NavOptionsBuilder.() -> Unit = {}) =
    navigate(if (code == null) "join" else "join?$INVITE_CODE_ARG=$code", builder)

fun NavGraphBuilder.joinJarScreen(
    onOpenJar: (jarId: String) -> Unit,
    onRequireSignIn: () -> Unit,
    onClose: () -> Unit,
) {
    composable(
        route = JOIN_JAR_ROUTE,
        arguments = listOf(
            navArgument(INVITE_CODE_ARG) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            },
        ),
    ) {
        JoinJarRoute(onOpenJar = onOpenJar, onRequireSignIn = onRequireSignIn, onClose = onClose)
    }
}
