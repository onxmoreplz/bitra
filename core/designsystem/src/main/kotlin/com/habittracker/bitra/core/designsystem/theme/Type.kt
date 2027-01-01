package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.material3.Typography
import com.habittracker.bitra.core.designsystem.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak

/** 제목·습관 이름용 세리프 (마루부리 SemiBold, 한글 음절 전부 — scripts/fonts/subset_fonts.py). */
val MaruBuri = FontFamily(
    Font(R.font.maruburi_semibold, FontWeight.SemiBold),
    Font(R.font.maruburi_bold, FontWeight.Bold),
)

/** 화면 글, 숫자, 짧은 안내용 고딕 (Pretendard). 숫자 폭은 `tnum` 으로 맞춘다. */
val Pretendard = FontFamily(
    Font(R.font.pretendard_regular, FontWeight.Normal),
    Font(R.font.pretendard_medium, FontWeight.Medium),
    Font(R.font.pretendard_semibold, FontWeight.SemiBold),
)

private const val TABULAR_NUMBERS = "tnum"

/**
 * 다이어리 본문과 구슬 메모처럼 사용자가 적는 글의 글꼴: 고운돋움 (SIL OFL, 2026-12-12).
 * 앱의 한글 글꼴은 모두 음절 11,172자를 담는다 (2026-12-23). 이모지·한자만 기기 글꼴로 대신한다.
 */
val GowunDodum = FontFamily(Font(R.font.gowun_dodum_regular, FontWeight.Normal))

/** 숫자용 가는 세리프 (시안의 Fraunces). 담은 수처럼 크게 보여줄 숫자에만 쓴다. 굵은 것은 다이어리에서 고른 날의 숫자다. */
val Fraunces = FontFamily(
    Font(R.font.fraunces_light, FontWeight.Light),
    Font(R.font.fraunces_bold, FontWeight.Bold),
)

private val BaseTypography = Typography(
    // 쓰지 않는 크기도 기기 기본 글꼴로 떨어지지 않게 앱 글꼴로 채운다 (2026-12-17)
    displayLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 57.textDp,
        lineHeight = 64.textDp,
    ),
    displayMedium = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 45.textDp,
        lineHeight = 52.textDp,
    ),
    headlineLarge = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.textDp,
        lineHeight = 40.textDp,
    ),
    headlineMedium = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.textDp,
        lineHeight = 32.textDp,
        letterSpacing = (-0.4).textDp,
    ),
    titleLarge = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.textDp,
        lineHeight = 30.textDp,
        letterSpacing = (-0.4).textDp,
    ),
    titleMedium = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.textDp,
        lineHeight = 24.textDp,
    ),
    titleSmall = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Medium,
        fontSize = 14.textDp,
        lineHeight = 20.textDp,
    ),
    displaySmall = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 44.textDp,
        lineHeight = 48.textDp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 24.textDp,
        lineHeight = 28.textDp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 16.textDp,
        lineHeight = 24.textDp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 14.textDp,
        lineHeight = 20.textDp,
    ),
    labelLarge = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Medium,
        fontSize = 15.textDp,
        lineHeight = 20.textDp,
    ),
    bodySmall = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 12.textDp,
        lineHeight = 16.textDp,
        letterSpacing = 0.4.textDp,
    ),
    labelSmall = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Medium,
        fontSize = 11.textDp,
        lineHeight = 16.textDp,
        letterSpacing = 0.5.textDp,
    ),
    labelMedium = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 12.textDp,
        lineHeight = 16.textDp,
    ),
)

/**
 * 모든 글 스타일의 줄바꿈: 줄 길이를 고르게 나누고, 낱말(한국어는 어절) 안에서 끊지 않는다 (2026-12-24).
 * `Text(style = …)` 는 테마가 깔아 둔 기본 글 스타일을 물려받지 않아, 스타일마다 적어 두어야 듣는다.
 * 한국어 어절은 Android 15 부터 듣는다. 그 아래 기기까지 지키는 일은 [com.habittracker.bitra.core.designsystem.component.Text] 가 맡는다.
 */
internal val BitraLineBreak = LineBreak(
    strategy = LineBreak.Strategy.HighQuality,
    strictness = LineBreak.Strictness.Strict,
    wordBreak = LineBreak.WordBreak.Phrase,
)

private fun TextStyle.wrapped() = copy(lineBreak = BitraLineBreak)

val Typography = with(BaseTypography) {
    copy(
        displayLarge = displayLarge.wrapped(),
        displayMedium = displayMedium.wrapped(),
        displaySmall = displaySmall.wrapped(),
        headlineLarge = headlineLarge.wrapped(),
        headlineMedium = headlineMedium.wrapped(),
        headlineSmall = headlineSmall.wrapped(),
        titleLarge = titleLarge.wrapped(),
        titleMedium = titleMedium.wrapped(),
        titleSmall = titleSmall.wrapped(),
        bodyLarge = bodyLarge.wrapped(),
        bodyMedium = bodyMedium.wrapped(),
        bodySmall = bodySmall.wrapped(),
        labelLarge = labelLarge.wrapped(),
        labelMedium = labelMedium.wrapped(),
        labelSmall = labelSmall.wrapped(),
    )
}
