package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Wood,
    onPrimary = WoodGrain,
    secondary = Sage,
    onSecondary = Paper,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperSunken,
    onSurfaceVariant = InkQuiet,
    surfaceContainer = PaperRaised,
    // 지정하지 않으면 Material 기본(보랏빛 회색)이 대화상자·시트에 쓰인다. 모두 흰색으로
    surfaceContainerLowest = PaperRaised,
    surfaceContainerLow = PaperRaised,
    surfaceContainerHigh = PaperRaised,
    surfaceContainerHighest = PaperRaised,
    surfaceBright = Paper,
    surfaceTint = Paper,
    outline = Hairline,
    outlineVariant = Hairline,
)

private val DarkColors = darkColorScheme(
    primary = NightInk,
    onPrimary = NightPaper,
    secondary = Sage,
    onSecondary = NightInk,
    background = NightPaper,
    onBackground = NightInk,
    surface = NightPaper,
    onSurface = NightInk,
    surfaceVariant = NightPaperSunken,
    onSurfaceVariant = NightInkQuiet,
    surfaceContainer = NightPaperRaised,
    outline = NightHairline,
    outlineVariant = NightHairline,
)

/**
 * 앱 테마. 시안의 톤을 유지하려고 Material You 동적 색상은 쓰지 않는다.
 *
 * 다크 디자인이 정해지기 전까지 기본은 라이트로 고정한다. 3D 장면(흰 바닥)은 다크를 모르기 때문에,
 * 시스템을 따르면 시트만 검게 바뀌어 화면이 둘로 갈라져 보인다 (2026-12-01 실기기 확인).
 */
@Composable
fun HabitTrackerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
