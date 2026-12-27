package com.habittracker.bitra.core.designsystem.component

import android.graphics.Color
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.habittracker.bitra.core.designsystem.theme.isNight

/** 화면 전체를 덮는 대화상자(로그인·결제 시트)의 창 설정. 안에는 [BitraDialogSheet] 를 놓는다. */
val FullScreenDialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)

/** 대화상자 창을 시스템 바 뒤까지 넓히고 바를 투명하게 한다. 아이콘은 [BitraWindowBarIcons] 가 정한다. */
@Composable
internal fun BitraDialogSystemBars() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // 이 표시가 없으면 시스템이 "바 자리를 그리지 않는 창"으로 보고 상태 바·내비게이션 바를 새까맣게 칠한다 (2026-12-24)
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        // 어두운 막은 시트와 함께 서서히 나타나도록 화면이 그린다
        window.setDimAmount(0f)
        @Suppress("DEPRECATION") // reason: API 35 미만에서 대화상자 창의 바 색을 정하는 유일한 방법
        window.statusBarColor = Color.TRANSPARENT
        @Suppress("DEPRECATION") // reason: 위와 같음
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
    }
}

/** 따로 뜨는 창(시트, 전체 화면 대화상자) 위의 시스템 바 아이콘: 낮에는 어둡게, 밤에는 밝게. 창의 내용 안에서 부른다. */
@Composable
internal fun BitraWindowBarIcons() {
    val night = MaterialTheme.colorScheme.isNight
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !night
            isAppearanceLightNavigationBars = !night
        }
    }
}
