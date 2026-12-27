package com.habittracker.bitra.core.designsystem.component

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 밤에는 벽이 어두워 상태 바와 내비게이션 바의 아이콘을 밝게 바꾼다. 화면마다 하나씩 두고, 밝은 화면은 [night] 를 거짓으로 준다.
 * 화면을 넘기는 동안에는 두 화면이 함께 있으므로 나중에 생긴 화면의 것을 따른다. 모두 사라지면 어두운 아이콘으로 돌아온다.
 */
@Composable
fun NightSystemBars(night: Boolean) {
    val view = LocalView.current
    val order = remember { BarIcons.next() }
    DisposableEffect(view, night) {
        BarIcons.ask(view, order, night)
        onDispose { BarIcons.leave(view, order) }
    }
}

/** 시작 화면이 끝나면 시스템이 아이콘을 테마의 어두운 색으로 되돌린다. 그 뒤에 불러 지금 화면의 색으로 다시 맞춘다. */
fun Window.restoreBarIcons() = BarIcons.show(this)

/** 지금 보이는 화면들이 원하는 아이콘. 메인 스레드에서만 쓴다. */
private object BarIcons {
    private var last = 0
    private val asked = sortedMapOf<Int, Boolean>()

    fun next(): Int = ++last

    fun ask(view: View, order: Int, night: Boolean) {
        asked[order] = night
        show(view)
    }

    fun leave(view: View, order: Int) {
        asked.remove(order)
        show(view)
    }

    private fun show(view: View) {
        view.context.activity()?.window?.let(::show)
    }

    fun show(window: Window) {
        val night = asked.isNotEmpty() && asked.getValue(asked.lastKey())
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !night
            isAppearanceLightNavigationBars = !night
        }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}
