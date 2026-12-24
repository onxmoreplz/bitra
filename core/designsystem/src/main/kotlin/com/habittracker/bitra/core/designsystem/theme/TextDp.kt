package com.habittracker.bitra.core.designsystem.theme

import android.app.Activity
import android.content.res.Configuration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * dp 로 적은 글자 크기 (CMP-04). 이 앱은 글자에도 sp 를 쓰지 않는다 (2026-12-23 사용자 요청).
 * Compose 의 글자 크기 타입에는 dp 가 없어 이 파일에서만 sp 로 옮긴다. 앱의 모든 창이 글꼴 배율 1 이라 1sp 는 늘 1dp 다:
 * 화면은 [HabitTrackerTheme] 이, 대화상자·시트처럼 따로 뜨는 창까지는 [fixFontScale] 이 배율을 고정한다.
 */
val Int.textDp: TextUnit get() = sp

/** 소수로 적은 dp 글자 크기·자간. */
val Double.textDp: TextUnit get() = sp
val Float.textDp: TextUnit get() = sp

/** 화면 크기에 맞춰 계산한 dp 를 그대로 글자 크기로 쓴다. `Dp.toSp()` 를 대신한다. */
fun Dp.toTextDp(): TextUnit = value.textDp

/**
 * 이 액티비티와 그 위에 뜨는 모든 창(대화상자·바텀 시트·메뉴)의 글꼴 배율을 1 로 고정한다.
 * 창은 테마가 준 배율을 물려받지 않고 액티비티의 설정을 다시 읽으므로, 테마에서만 고정하면 팝업 글자가 기기 설정을 따라 커졌다.
 * `attachBaseContext` 에서 `super` 다음에 부른다. 배율 말고는 정하지 않아 화면 크기·언어 변화는 그대로 따른다.
 */
fun Activity.fixFontScale() {
    applyOverrideConfiguration(Configuration().apply { fontScale = FIXED_FONT_SCALE })
}

internal const val FIXED_FONT_SCALE = 1f
