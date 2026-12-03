package com.habittracker.bitra.core.designsystem.theme

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
    ) {
        // 누를 때 물결(ripple)을 쓰지 않는다 (2026-12-03). 눌림은 각 컴포넌트가 살짝 옅어지는 것으로만 보여준다.
        // foundation 의 clickable 은 LocalIndication 을, Material 3 컴포넌트는 LocalRippleConfiguration 을 본다
        CompositionLocalProvider(
            LocalIndication provides NoIndication,
            LocalRippleConfiguration provides null,
            content = content,
        )
    }
}

/** 아무것도 그리지 않는 눌림 표시. */
private object NoIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node() {}

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = javaClass.hashCode()
}
