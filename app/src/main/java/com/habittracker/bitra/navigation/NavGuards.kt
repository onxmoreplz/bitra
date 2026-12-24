package com.habittracker.bitra.navigation

import androidx.navigation.NavController

/*
 * 화면이 넘어가는 동안에도 나가는 화면의 버튼은 눌린다. 뒤로를 빠르게 두 번 누르면 메인까지 지워져 흰 화면만 남고,
 * 병을 두 번 누르면 같은 화면이 두 장 쌓였다 (2026-12-24 점검). 지금 맨 위에 있는 화면이 한 요청만 받는다.
 */

/** [route] 화면이 맨 위일 때만 그 화면을 닫는다. */
internal fun NavController.leave(route: String) = from(route) { popBackStack() }

/** [route] 화면이 맨 위일 때만 [go] 로 넘어간다. */
internal inline fun NavController.from(route: String, go: NavController.() -> Unit) {
    if (currentDestination?.route == route) go()
}
