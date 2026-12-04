package com.habittracker.bitra.feature.habitdetail

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * 이 화면이 보이는 동안만 상태 바를 투명하게 해 창가 사진이 상태 바 뒤까지 보이게 한다 (2026-12-04).
 * 다른 화면은 흰 상태 바이므로 화면을 떠나면 원래 색으로 되돌린다.
 * Android 15 이상은 상태 바가 늘 투명하므로 아무 일도 하지 않는 것과 같다.
 */
@Composable
internal fun TransparentStatusBar() {
    val activity = LocalContext.current.findActivity() ?: return
    DisposableEffect(activity) {
        val window = activity.window
        @Suppress("DEPRECATION") // reason: API 35 미만에서 상태 바 색을 정하는 방법
        val previous = window.statusBarColor
        @Suppress("DEPRECATION") // reason: 위와 같음
        window.statusBarColor = Color.TRANSPARENT
        onDispose {
            @Suppress("DEPRECATION") // reason: 위와 같음
            window.statusBarColor = previous
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
