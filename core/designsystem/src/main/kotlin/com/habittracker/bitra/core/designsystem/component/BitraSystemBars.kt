package com.habittracker.bitra.core.designsystem.component

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * 화면 전체를 덮는 대화상자(로그인 시트, 한 해 보기)의 창 설정.
 * 창을 시스템 바 뒤까지 넓히고([decorFitsSystemWindows] = false), 바 자리는 화면이 흰색으로 칠한다.
 * 그래야 상태 바·내비게이션 바가 앱의 다른 화면처럼 흰 바탕이 된다 (2026-12-03).
 */
val FullScreenDialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)

/** 대화상자 안에서 부른다: 시스템 바 아이콘을 어둡게(흰 바탕용), 3버튼 내비게이션의 회색 막을 끈다. */
@Composable
fun BitraDialogSystemBars() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }
}
