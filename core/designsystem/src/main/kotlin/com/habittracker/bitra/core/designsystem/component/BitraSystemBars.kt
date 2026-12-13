package com.habittracker.bitra.core.designsystem.component

import android.graphics.Color
import android.os.Build
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * 화면 전체를 덮는 대화상자(로그인 시트)의 창 설정. 한 해 보기는 대화상자 대신 겹쳐 그린다 (YearBoardOverlay).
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
        // 창을 화면 끝까지 (상태 바·내비게이션 바 뒤까지) 넓힌다. 안 넓히면 바 자리에 뒤 화면이 어둡게 비친다
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // 대화상자 창은 시스템 바 자리를 자기 색(테마 기본: 검정·회색)으로 칠한다. 흰색으로 바꾼다.
        // Android 15 이상은 이 값을 무시하고 바를 투명하게 두므로, 그때는 화면이 칠한 흰 바탕이 보인다
        @Suppress("DEPRECATION") // reason: API 35 미만에서 대화상자 창의 바 색을 정하는 유일한 방법
        window.statusBarColor = Color.WHITE
        @Suppress("DEPRECATION") // reason: 위와 같음
        window.navigationBarColor = Color.TRANSPARENT
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }
}
