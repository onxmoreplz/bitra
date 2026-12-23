package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.material3.Typography
import com.habittracker.bitra.core.designsystem.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 제목·습관 이름용 세리프 (마루부리 SemiBold, 필요한 글자만 남긴 것 — scripts/fonts/subset_fonts.py). */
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
 * 무엇이든 적을 수 있는 글이라 한글 음절 11,172자를 모두 담았다 (2026-12-23). 이모지·한자만 기기 글꼴로 대신한다.
 */
val GowunDodum = FontFamily(Font(R.font.gowun_dodum_regular, FontWeight.Normal))

/** 숫자용 가는 세리프 (시안의 Fraunces). 담은 수처럼 크게 보여줄 숫자에만 쓴다. */
val Fraunces = FontFamily(Font(R.font.fraunces_light, FontWeight.Light))

val Typography = Typography(
    // 쓰지 않는 크기도 기기 기본 글꼴로 떨어지지 않게 앱 글꼴로 채운다 (2026-12-17)
    displayLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 57.sp,
        lineHeight = 64.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 45.sp,
        lineHeight = 52.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        lineHeight = 48.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.Light,
        fontSize = 24.sp,
        lineHeight = 28.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = Pretendard,
        fontFeatureSettings = TABULAR_NUMBERS,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)
