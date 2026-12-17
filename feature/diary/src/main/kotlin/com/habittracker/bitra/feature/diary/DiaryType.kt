package com.habittracker.bitra.feature.diary

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.Pretendard

/**
 * 다이어리 화면의 글꼴 (2026-12-17 요청): 앱 공통 본문 글꼴(Pretendard)을 쓰던 곳을 모두 고운돋움으로 바꾼다.
 * 제목의 세리프(마루부리·Fraunces)는 그대로 둔다. 목표 창(Dialog)도 이 안에서 열려 같은 글꼴을 쓴다.
 */
@Composable
internal fun DiaryTypography(content: @Composable () -> Unit) {
    val base = MaterialTheme.typography
    val diary = remember(base) { base.withBodyFont() }
    MaterialTheme(colorScheme = MaterialTheme.colorScheme, typography = diary) {
        ProvideTextStyle(TextStyle(fontFamily = GowunDodum), content = content)
    }
}

private fun Typography.withBodyFont(): Typography = copy(
    displayLarge = displayLarge.swap(),
    displayMedium = displayMedium.swap(),
    displaySmall = displaySmall.swap(),
    headlineLarge = headlineLarge.swap(),
    headlineMedium = headlineMedium.swap(),
    headlineSmall = headlineSmall.swap(),
    titleLarge = titleLarge.swap(),
    titleMedium = titleMedium.swap(),
    titleSmall = titleSmall.swap(),
    bodyLarge = bodyLarge.swap(),
    bodyMedium = bodyMedium.swap(),
    bodySmall = bodySmall.swap(),
    labelLarge = labelLarge.swap(),
    labelMedium = labelMedium.swap(),
    labelSmall = labelSmall.swap(),
)

/** Pretendard 만 고운돋움으로. 고운돋움은 굵기가 하나라 숫자 폭 고정(tnum) 설정은 뺀다. */
private fun TextStyle.swap(): TextStyle =
    if (fontFamily == Pretendard) copy(fontFamily = GowunDodum, fontFeatureSettings = null) else this
